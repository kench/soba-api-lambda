# AGENTS.md

soba-api-lambda holds the Lambda function behind SOBA's HTTP API (Java 25, in `lib/`). The entry
point is `org.seattleoba.api.Handler`, which API Gateway invokes; it's a placeholder that answers
404 until routes exist. The data access will come from soba-dataformats (GitHub Packages).
soba-cdk deploys `lib/build/distributions/lib.zip` from its `assets/api-lambda` submodule.

## Check your work

```sh
./gradlew check buildZip     # needs JDK 25, and GITHUB_ACTOR and GITHUB_TOKEN (read:packages)
```

`check` runs Spotless (google-java-format), Checkstyle (`google_checks.xml`, no warnings
allowed), the tests and the JaCoCo gate of at least 90% line coverage of hand-written code.
`./gradlew spotlessApply` fixes the formatting. The build has no compiler warnings
(`-Xlint:all`); keep it that way.

## Rules

- Conventional Commits for commits and PR titles; squash merges.
- Java: Google Java Style, current stable Gradle, JUnit, JaCoCo and Mockito.
- Every dependency and plugin version is in `gradle/libs.versions.toml`.
- The package stays `lib/build/distributions/lib.zip`: soba-cdk deploys that path.
- The handler implements CRaC's `Resource` for SnapStart: anything that holds connections or
  state across a snapshot must be saved in `beforeCheckpoint` and restored in `afterRestore`.
- Releases: see `README.md`. The version is in `gradle.properties`; a release is the tag
  `v<version>` on `main`. Ask the owner before pushing tags or changing repository settings;
  an OK for a release covers that one tag. Tag the release PR's merge commit on `origin/main`
  only after checking that its version matches the tag, CI passed on it, and the tag doesn't
  exist yet. Then push only that tag and watch the workflow. Never move a tag.
- Deploying is soba-cdk's job: never deploy from this repository.
