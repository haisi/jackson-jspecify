# Releasing

## Current state

The parent POM carries the metadata Maven Central publishing requires — `<licenses>`,
`<developers>`, `<scm>`, `<issueManagement>` — and the `release` Maven profile attaches source and
javadoc jars (`mvn -Prelease verify`). `<distributionManagement>` currently points at a local
staging directory (`target/staging-deploy`), not Central: actually publishing needs GPG signing and
Central Publishing Portal credentials this repository doesn't have configured yet.

This is a deliberate scope boundary, not an oversight: wiring real signing/publishing secrets isn't
something that can be done without access to them. What follows is the process to wire up when
those credentials exist.

## Cutting a version (once publishing is wired up)

1. Update the version: `mvn versions:set -DnewVersion=X.Y.Z -DgenerateBackupPoms=false` (run from
   the repo root; propagates to both modules via the parent POM).
2. Commit as `chore: release X.Y.Z`, tag `vX.Y.Z`, push both.
3. Build and stage: `mvn -Prelease clean verify`.
4. Publish the staged artifacts (jar, sources, javadoc, POM) to Maven Central, signed with a GPG key
   registered against the `li.selman.jackson-jspecify` namespace on the
   [Central Publishing Portal](https://central.sonatype.com/).
5. Bump to the next `-SNAPSHOT` and push.

[JReleaser](https://jreleaser.org/) is a reasonable choice for steps 3–4 as a GitHub Actions
workflow triggered on `v*` tags — see
[haisi/null-markeder](https://github.com/haisi/null-markeder)'s `release.yml` for a working
reference implementation of that flow (GPG-signed staging deploy, JReleaser publish, GitHub release
notes, javadoc.io reindex ping) to adapt here once secrets are available.

## Versioning

[Semantic Versioning](https://semver.org/). Pre-1.0, expect breaking changes between minor
versions as the API settles; the public surface is intentionally small (`JSpecifyModule`,
`NullabilityInspector`, `JSpecifyNullabilityInspector`, `JacksonJSpecifyAutoConfiguration`) to keep
that surface manageable.
