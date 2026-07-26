# Releasing

## Current state

The release pipeline is fully built, following the same shape as
[haisi/null-markeder](https://github.com/haisi/null-markeder):

- The parent POM carries the metadata Maven Central publishing requires (`<licenses>`,
  `<developers>`, `<scm>`, `<issueManagement>`), and the `release` Maven profile attaches source and
  javadoc jars for both modules.
- [`jreleaser.yml`](jreleaser.yml) handles GPG signing, the GitHub release (with a
  conventional-commits changelog), and the Maven Central deploy from both modules' staged
  artifacts.
- [`.github/workflows/release.yml`](.github/workflows/release.yml) runs the whole thing on a `v*`
  tag push.
- [`bumpPomVersion.sh`](bumpPomVersion.sh) / [`release.sh`](release.sh) automate cutting a version
  locally.

**What's missing is secrets, not automation**: `release.yml` needs a GPG key pair and Central
Publishing Portal credentials configured as repository secrets
(`JRELEASER_GPG_PASSPHRASE`, `JRELEASER_GPG_PUBLIC_KEY`, `JRELEASER_GPG_SECRET_KEY`,
`JRELEASER_MAVENCENTRAL_SONATYPE_USERNAME`, `JRELEASER_MAVENCENTRAL_SONATYPE_PASSWORD`) before the
first real release can run. `JRELEASER_GITHUB_TOKEN` is already supplied by
`secrets.GITHUB_TOKEN` — nothing to add there. Until those five secrets exist, `release.yml` will
run and fail at the JReleaser step rather than silently publish something broken.

## Cutting a version

1. `./bumpPomVersion.sh` — interactively bumps major/minor/patch (or free text), updates every
   `pom.xml` in the reactor via `versions:set`, shows the diff, and offers to commit it as
   `build: prepare release X.Y.Z`.
2. `./release.sh` — pulls, checks the new `pom.xml` version is actually newer than the latest
   GitHub release (or that there isn't one yet), then tags and pushes `vX.Y.Z`.
3. The `vX.Y.Z` push triggers `release.yml`: it sets the tag version, builds and stages both
   modules' artifacts, runs JReleaser (`full-release`) to sign and publish to Maven Central and cut
   the GitHub release, uploads JReleaser's logs as a workflow artifact for debugging, and polls
   Central before pinging javadoc.io to index the new version for both artifacts.
4. Bump `pom.xml` back to the next `-SNAPSHOT` (`./setPomVersions.sh X.Y.(Z+1)-SNAPSHOT`) and push.

To exercise the sign/deploy path locally before trusting CI with it, use
[`dryrun-release.sh`](dryrun-release.sh) — reads a local GPG key pair (`public.asc`/`private.asc`)
and `.env` (Central credentials), all gitignored, and runs `jreleaser deploy --dry-run`.

## Versioning

[Semantic Versioning](https://semver.org/). Pre-1.0, expect breaking changes between minor
versions as the API settles; the public surface is intentionally small (`JSpecifyModule`,
`NullabilityInspector`, `JSpecifyNullabilityInspector`, `JacksonJSpecifyAutoConfiguration`) to keep
that surface manageable.
