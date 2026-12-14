// The SOBA API Lambda function. The build settings follow Helios's Java style guide: Java 25,
// JUnit, JaCoCo with at least 90% line coverage, google-java-format through Spotless, and
// Checkstyle with Google's checks.

plugins {
    java
    jacoco
    checkstyle
    alias(libs.plugins.spotless)
}

val mockitoAgent = configurations.create("mockitoAgent")

dependencies {
    implementation(libs.log4j.api)
    implementation(libs.log4j.core)
    runtimeOnly(libs.aws.lambda.log4j2)

    // Dependency injection
    implementation(libs.dagger)
    annotationProcessor(libs.javax.annotation.api)
    annotationProcessor(libs.dagger.compiler)

    // AWS Lambda and the AWS SDK
    implementation(libs.aws.lambda.core)
    implementation(libs.aws.lambda.events)
    implementation(platform(libs.aws.sdk.bom))

    // CRaC (Coordinated Restore at Checkpoint), for SnapStart
    implementation(libs.crac)

    implementation(libs.soba.dataformats)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.mockito.core)
    testImplementation(libs.mockito.junit.jupiter)
    mockitoAgent(libs.mockito.core) { isTransitive = false }
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 25
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-processing", "-Xlint:-serial"))
}

// Byte-for-byte reproducible jars and zips, so an unchanged Lambda keeps the same CDK asset hash
// and isn't redeployed.
tasks.withType<AbstractArchiveTask>().configureEach {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    // Mockito as a Java agent instead of self-attaching (required on JDK 21 and later).
    jvmArgs("-javaagent:${mockitoAgent.asPath}")
    finalizedBy(tasks.jacocoTestReport)
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

// Dagger-generated classes are excluded from coverage.
val coverageExcludes =
    listOf("**/Dagger*", "**/*_Factory*", "**/*_Provide*Factory*", "**/*_MembersInjector*")

tasks.jacocoTestReport {
    classDirectories.setFrom(
        files(classDirectories.files.map { fileTree(it) { exclude(coverageExcludes) } }),
    )
    reports {
        xml.required = true
        html.required = true
    }
}

// At least 90% line coverage of hand-written code.
tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.jacocoTestReport)
    classDirectories.setFrom(
        files(classDirectories.files.map { fileTree(it) { exclude(coverageExcludes) } }),
    )
    violationRules {
        rule {
            limit {
                counter = "LINE"
                minimum = "0.90".toBigDecimal()
            }
        }
    }
}

tasks.check {
    dependsOn(tasks.jacocoTestCoverageVerification)
}

// Checkstyle with google_checks.xml, which ships inside the Checkstyle jar. Any warning fails
// the build.
checkstyle {
    val version = libs.versions.checkstyle.get()
    toolVersion = version
    config = resources.text.fromArchiveEntry(
        configurations.checkstyle.get().filter { it.name == "checkstyle-$version.jar" },
        "google_checks.xml",
    )
    maxWarnings = 0
}

// google-java-format, checked by spotlessCheck (part of `check`). `./gradlew spotlessApply`
// fixes the formatting.
spotless {
    java {
        target("src/**/*.java")
        googleJavaFormat(libs.versions.google.java.format.get()).reflowLongStrings()
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
    }
}

// The Lambda package: the classes and resources, with the runtime dependencies in lib/. soba-cdk
// deploys it from lib/build/distributions/lib.zip, so the name stays fixed whatever the version.
val buildZip = tasks.register<Zip>("buildZip") {
    archiveFileName = "lib.zip"
    from(tasks.compileJava)
    from(tasks.processResources)
    into("lib") {
        from(configurations.runtimeClasspath)
    }
}

tasks.build {
    dependsOn(buildZip)
}
