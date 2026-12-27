# Releasing

Every push to `main` that touches code builds the module and publishes two releases:

- `vX.Y.0`, the next minor version after the highest `vX.Y.Z` tag (`v2.0.1` becomes `v2.1.0`).
- `latest`, a rolling prerelease that always matches `main`.

Both carry the signed `app-release.apk` and `NoPairIP-Module-<version>.zip`. The version is also written into `module.prop`, so the version the module manager shows matches the release. `versionCode` is the workflow run number.

Rules:

- Docs-only pushes (`*.md`, `docs/`, issue templates) do not build or release.
- Add `[skip release]` to a commit message to build without releasing.
- Pushing a `v*` tag by hand still works: that tag becomes the release version.

Signing needs four repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Without them the APK is unsigned and cannot be installed.
