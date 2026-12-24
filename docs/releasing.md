# Releasing

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Add a `## <versionName>` section at the top of `CHANGELOG.md`. It becomes the release notes.
3. Commit, push, and wait for CI to pass.
4. Tag and push: `git tag v<versionName> && git push origin v<versionName>`.

The `Release` workflow tests, builds, signs and publishes the APK with its checksum. A version with a hyphen, such as `0.1.0-beta1`, is published as a pre-release. Run the workflow by hand to build the signed APK without publishing it.

## Signing key

The workflow reads two repository secrets:

- `KEYSTORE_BASE64`: the keystore file, encoded with `base64 -w0`. The key alias is `homiboard`.
- `KEYSTORE_PASSWORD`: the password of the keystore and the key.

Keep a copy of the keystore and its password outside the computer that made them. If they are lost, new versions cannot be installed over the old ones.

To sign a local build, set `HOMIBOARD_KEYSTORE` (path of the file) and `HOMIBOARD_KEYSTORE_PASSWORD`, then run `./gradlew :app:assembleRelease`.
