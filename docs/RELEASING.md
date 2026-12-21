# Releasing Tikk

## 1. Create the release keystore (once)

Run this command locally (outside the repo, or keep the `.jks` out of git):

```bash
keytool -genkeypair -v -keystore tikk-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias tikk
```

> **CRITICAL:** Back up `tikk-release.jks` and its passwords in 2–3 safe places (password manager, encrypted cloud drive, offline USB). If you lose this keystore, users will not be able to install future updates over existing installs.

Never commit `*.jks`, `*.keystore`, or `keystore.properties` to git.

## 2. Add GitHub Repository Secrets

Base64-encode your keystore:
- **Windows PowerShell**:
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("tikk-release.jks")) | Set-Clipboard
  ```
- **macOS / Linux**:
  ```bash
  base64 -w 0 tikk-release.jks
  ```

In GitHub (`Settings → Secrets and variables → Actions → New repository secret`), add:
- `KEYSTORE_BASE64`: the base64 string above
- `KEYSTORE_PASSWORD`: your keystore password
- `KEY_ALIAS`: `tikk` (or the alias you chose)
- `KEY_PASSWORD`: your key password

## 3. Publish a new release

1. Bump the version:
   ```bash
   ./gradlew bumpVersion -Ptype=patch   # or minor / major
   ```
2. Add release notes under `## <VERSION_NAME>` in `CHANGELOG.md`.
3. Commit, tag, and push:
   ```bash
   git add . && git commit -m "Release <VERSION_NAME>"
   git tag v<VERSION_NAME>
   git push && git push origin v<VERSION_NAME>
   ```
GitHub Actions will build, sign, compute the SHA-256, and publish the release with `Tikk-<VERSION_NAME>.apk`.

