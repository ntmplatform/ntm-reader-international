# Release build and signing — NTM Reader International

The repository contains **no keystore and no passwords**. The owner creates them once and keeps them outside the
project (and backs them up: a lost upload key must be reset through Play Console support).

## 1. Create the upload key (once)

```bash
keytool -genkeypair -v \
  -keystore ~/keys/ntm-reader-international-upload.jks \
  -alias upload -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=NTM PLATFORM, O=NTM PLATFORM, C=BG"
```

keytool asks for the store and key passwords. Use Play App Signing (default for new apps): Google keeps the app
signing key, this key only signs uploads.

## 2. Tell Gradle where the key is (outside the repository)

Add to `~/.gradle/gradle.properties` (your home folder, **not** the project's `gradle.properties`):

```properties
NTM_UPLOAD_STORE_FILE=/Users/you/keys/ntm-reader-international-upload.jks
NTM_UPLOAD_STORE_PASSWORD=...
NTM_UPLOAD_KEY_ALIAS=upload
NTM_UPLOAD_KEY_PASSWORD=...
```

## 3. Add the signing config to `app/build.gradle.kts`

Inside `android { … }`, before `buildTypes`:

```kotlin
signingConfigs {
    create("upload") {
        val path = providers.gradleProperty("NTM_UPLOAD_STORE_FILE").orNull
        if (path != null) {
            storeFile = file(path)
            storePassword = providers.gradleProperty("NTM_UPLOAD_STORE_PASSWORD").get()
            keyAlias = providers.gradleProperty("NTM_UPLOAD_KEY_ALIAS").get()
            keyPassword = providers.gradleProperty("NTM_UPLOAD_KEY_PASSWORD").get()
        }
    }
}
```

and in `buildTypes { release { … } }`:

```kotlin
if (providers.gradleProperty("NTM_UPLOAD_STORE_FILE").isPresent) signingConfig = signingConfigs.getByName("upload")
```

Without the properties the build still works and produces an **unsigned** AAB (that is how it was tested).

## 4. Build

```bash
./build-local.sh lint testDebugUnitTest bundleRelease
# → app/build/outputs/bundle/release/app-release.aab
```

The current build targets API 37. The published minimum for new mobile apps is API 36 as of December 2026. [Google Play target API requirements](https://support.google.com/googleplay/android-developer/answer/11926878)

The unsigned AAB built on 2026-12-08 is about 95 MiB and contains both ABIs. This is the size of the bundle file. Play calculates the device-specific download after splitting. Archive integrity and the absence of a signing certificate were verified locally.

Before each release: raise `versionCode` (and `versionName`) in `app/build.gradle.kts`.

Check a signed bundle locally with bundletool:

```bash
bundletool build-apks --bundle app/build/outputs/bundle/release/app-release.aab --output /tmp/ntm.apks \
  --ks ~/keys/ntm-reader-international-upload.jks --ks-key-alias upload --connected-device
bundletool install-apks --apks /tmp/ntm.apks
```

## 5. What is in the bundle

- R8 minification and resource shrinking are on; keep rules in `app/proguard-rules.pro` (sherpa-onnx, ONNX Runtime,
  MuPDF, Tesseract and the app's JNI bridges `EspeakNative`, `DjvuNative`, `MobiNative`).
- ABIs: arm64-v8a and x86_64. Language splits are off so that every interface language is available to the in-app
  language switch.
- Glas BG models (~30 MB) stay in the base module, so Bulgarian works offline right after install. All other voices
  (Piper, Kokoro, Coqui) and OCR data are downloaded on demand from their publishers, after the user confirms the size.
- Native debug symbols (symbol table) are packaged for Play crash reports.

## 6. Before uploading

- Push the exact source of the release to the public repository listed in `NOTICE`. The app and store listing direct readers to the [product page](https://ntmplatform.com/en/ntm-reader-international/), which links to the repository.
- Verify that the [English policy](https://ntmplatform.com/en/ntm-reader-international/privacy-policy/) and [Bulgarian policy](https://ntmplatform.com/bg/ntm-reader-international/poveritelnost/) are publicly accessible. Enter the app-specific policy URL in Play Console.
- Fill in the Data safety form from `PRIVACY.md` and the store listing from `play/STORE_LISTING.md`.
