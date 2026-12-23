# Releasing Tikk

## 1. Create the Android release keystore (once)

Run this command locally (outside the repo, or keep the `.jks` out of git):

```bash
keytool -genkeypair -v -keystore tikk-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias tikk
```

> **Critical:** Back up `tikk-release.jks` and its passwords in 2–3 safe places. If you lose this keystore, users will not be able to install future Android updates over existing installs.

Never commit `*.jks`, `*.keystore`, or `keystore.properties` to git.

In GitHub (`Settings → Secrets and variables → Actions`), configure the existing Android secrets:

- `KEYSTORE_BASE64`: the base64-encoded keystore
- `KEYSTORE_PASSWORD`: the keystore password
- `KEY_ALIAS`: the signing key alias
- `KEY_PASSWORD`: the signing key password

Encode the keystore as one line:

```bash
# macOS
base64 -i tikk-release.jks | tr -d '\n'

# Linux
base64 -w 0 tikk-release.jks
```

## 2. Configure iOS signing (once)

The iOS release uses App Store Connect distribution. It requires an active Apple Developer Program team, an Apple Distribution certificate with its private key exported as a `.p12`, and two App Store provisioning profiles:

- App ID `com.tikk.app`, with the `group.com.tikk.app` App Group capability enabled
- Widget App ID `com.tikk.app.widget`, with the same App Group capability enabled

The workflow expects the following GitHub Actions secrets:

- `IOS_CERTIFICATE_BASE64`: base64-encoded Apple Distribution `.p12`
- `IOS_CERTIFICATE_PASSWORD`: password used when exporting the `.p12`
- `IOS_APP_PROFILE_BASE64`: base64-encoded App Store profile for `com.tikk.app`
- `IOS_WIDGET_PROFILE_BASE64`: base64-encoded App Store profile for `com.tikk.app.widget`
- `IOS_TEAM_ID`: Apple Developer Team ID

On macOS, base64-encode each file without adding line breaks:

```bash
base64 -i apple-distribution.p12 | tr -d '\n'
base64 -i Tikk-AppStore.mobileprovision | tr -d '\n'
base64 -i Tikk-Widget-AppStore.mobileprovision | tr -d '\n'
```

Add the encoded values and Team ID as repository secrets. Keep the certificate, private key, profile files, and their passwords out of git.

The exported IPA is signed for App Store Connect; it can be uploaded with Transporter or submitted through App Store Connect for TestFlight/App Store distribution. It is not a direct-install IPA for arbitrary devices.

## 3. Publish a new release

1. Bump the Android version (the same version is used for iOS):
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

The tag-triggered GitHub Actions workflow runs Android tests, builds the signed APK and the signed iOS IPA on macOS, then publishes both versioned files plus the stable `Tikk.apk` and `Tikk.ipa` names to one GitHub Release. The release notes include the APK SHA-256.
