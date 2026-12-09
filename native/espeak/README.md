# espeak-ng (robotic TTS fallback)

- Upstream: https://github.com/espeak-ng/espeak-ng, release **1.52.0**
  (source: `espeak-ng-1.52.0.tar.gz`, GitHub tag archive,
  sha256 `bb4338102ff3b49a81423da8a1a158b420124b055b60fa76cfb4b18677130a23`).
- License: **GPL-3.0-or-later** (see `COPYING`). `espeak_jni.cpp` is linked into the
  same library and is distributed under the same license.

## Outputs

- `app/src/main/jniLibs/{arm64-v8a,x86_64}/libntm_espeak.so` — libespeak-ng linked
  statically (synchronous mode only: no async, pcaudiolib, sonic, klatt, mbrola or
  speechPlayer) together with `espeak_jni.cpp`. Exports only:
  - `Java_com_ntmreader_international_EspeakNative_init(JNIEnv*, jobject, jstring) -> jint`
    (sample rate, or negative error; argument is the directory that contains `espeak-ng-data`)
  - `Java_com_ntmreader_international_EspeakNative_synth(JNIEnv*, jobject, jstring text, jstring voice, jint rate) -> jshortArray`
    (16-bit mono PCM at the sample rate returned by `init`, `null` on error; rate in wpm, `<= 0` means 175, clamped to 80..450)
  - `Java_com_ntmreader_international_EspeakNative_release(JNIEnv*, jobject)`
- `espeak-ng-data.tar.bz2` — trimmed data with top-level folder `espeak-ng-data`:
  `phontab`, `phonindex`, `phondata`, `intonations`, plus `<lang>_dict` and the `lang/`
  definition for exactly these 11 voices (selected by name):
  `be` (zle/be), `mk` (zls/mk), `la` (itc/la), `id` (poz/id), `ur` (inc/ur), `sq` (ine/sq),
  `ca` (roa/ca), `lb` (gmw/lb), `tr` (trk/tr), `sr` (zls/sr), `bs` (zls/bs).
  To add a voice, extend `languages` and `lang_files` in `build.sh`.

## Rebuild

```sh
native/espeak/build.sh
```

Requirements: macOS with Xcode command line tools (host `cc`/`ar`, used to build the
`espeak-ng` program that compiles the phoneme data and dictionaries) and Android NDK r28c
(`ESPEAK_NDK`, default `.scratch/djvu/android-ndk-r28c`, falling back to
`../KRASIMIRA/.scratch/djvu/android-ndk-r28c`). The script unpacks the source into
`.scratch/espeak/`, builds the host tool, compiles the data (same steps as upstream
`cmake/data.cmake`), writes the archive (fixed mtimes/owners, sorted entries) and builds
both ABIs with `-fPIC -fvisibility=hidden -Wl,-z,max-page-size=16384 -static-libstdc++`
plus a version script, stripped with `llvm-strip --strip-unneeded`.

Quick host check of the data:

```sh
mkdir -p /tmp/es && tar -xjf native/espeak/espeak-ng-data.tar.bz2 -C /tmp/es
.scratch/espeak/host/espeak-ng --path=/tmp/es -v be -w be.wav "Добры дзень"
```
