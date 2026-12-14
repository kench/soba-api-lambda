# soba-api-lambda

The AWS Lambda function behind SOBA's HTTP API (API Gateway, `api.services.seattleoba.org`).
[soba-cdk](https://github.com/kench/soba-cdk) deploys it.

## Building

```sh
./gradlew check buildZip     # lib/build/distributions/lib.zip
```

Needs JDK 25 (Gradle downloads one if the machine doesn't have it). The build uses
[soba-dataformats](https://github.com/kench/soba-dataformats) from GitHub Packages: set
`GITHUB_ACTOR` and a `GITHUB_TOKEN` that can read packages.

`check` runs the tests, a gate of at least 90% line coverage (JaCoCo), google-java-format
(Spotless; `./gradlew spotlessApply` fixes it) and Checkstyle with Google's checks.
[`ci.yml`](.github/workflows/ci.yml) runs it on every pull request, with a Conventional Commits
check of the PR title and commits.

## Releases

1. Set `version` in `gradle.properties` in a PR and merge it.
2. Tag the merge commit `v<version>` and push the tag.

[`release.yml`](.github/workflows/release.yml) then:
- checks that the tag matches the version and is on `main`;
- runs `./gradlew check buildZip`;
- creates a GitHub release with the Lambda package (`soba-api-lambda-<version>.zip`),
  `SHA256SUMS` and generated notes.

To deploy a release, pin soba-cdk's `assets/api-lambda` submodule to the tag. A version can't
be republished with different contents. If a release fails, release the next version instead of
moving the tag.
