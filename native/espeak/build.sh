#!/bin/bash
# Builds espeak-ng (GPL-3.0-or-later) as app/src/main/jniLibs/<abi>/libntm_espeak.so
# and the trimmed data archive native/espeak/espeak-ng-data.tar.bz2
# (voices: be mk la id ur sq ca lb tr sr bs).
# Temporary files go to .scratch/espeak/.
set -euo pipefail

cd "$(dirname "$0")/../.."
root="$PWD"
version=1.52.0
ndk="${ESPEAK_NDK:-$root/.scratch/djvu/android-ndk-r28c}"
if [[ -z "${ESPEAK_NDK:-}" && ! -d "$ndk" ]]; then
    ndk="$root/../KRASIMIRA/.scratch/djvu/android-ndk-r28c"
fi
scratch="$root/.scratch/espeak"
source="${ESPEAK_SOURCE:-$scratch/espeak-ng-$version}"
tools="$ndk/toolchains/llvm/prebuilt/darwin-x86_64/bin"
languages=(be mk la id ur sq ca lb tr sr bs)
lang_files=(lang/zle/be lang/zls/mk lang/itc/la lang/poz/id lang/inc/ur lang/ine/sq lang/roa/ca
    lang/gmw/lb lang/trk/tr lang/zls/sr lang/zls/bs)
archive="$root/native/espeak/espeak-ng-data.tar.bz2"

if [[ ! -f "$source/src/libespeak-ng/speech.c" && -z "${ESPEAK_SOURCE:-}" ]]; then
    mkdir -p "$scratch"
    tar -xzf "native/espeak/espeak-ng-$version.tar.gz" -C "$scratch"
fi
test -x "$tools/aarch64-linux-android26-clang"
test -f "$source/src/libespeak-ng/speech.c"

# config.h (equivalent of CMake configure_file: no async, klatt, pcaudio, sonic, mbrola, speechPlayer)
config="$scratch/config"
mkdir -p "$config"
cat > "$config/config.h" <<EOF
#define HAVE_MKSTEMP 1
#define USE_ASYNC 0
#define USE_KLATT 0
#define USE_LIBPCAUDIO 0
#define USE_LIBSONIC 0
#define USE_MBROLA 0
#define USE_SPEECHPLAYER 0
#define PACKAGE_VERSION "$version"
EOF

lib_sources=(common mnemonics error ieee80 compiledata compiledict dictionary encoding
    intonation langopts numbers phoneme phonemelist readclause setlengths soundicon spect
    ssml synthdata synthesize tr_languages translate translateword voices wavegen speech
    espeak_api)
ucd_sources=(case categories ctype proplist scripts tostring)
includes=(-I"$config" -I"$source/src/include" -I"$source/src/include/compat"
    -I"$source/src/ucd-tools/src/include" -I"$source/src/libespeak-ng")
cflags=(-std=gnu11 -O2 -fPIC -fvisibility=hidden -fno-exceptions -fwrapv -DNDEBUG '-DPATH_ESPEAK_DATA="espeak-ng-data"'
    -Wno-unused-parameter -Wno-unused-but-set-variable)

# compile_static <cc> <ar> <output dir> [extra flags...] -> <output dir>/libespeak-ng.a
compile_static() {
    local cc="$1" ar="$2" output="$3"
    shift 3
    mkdir -p "$output"
    local objects=() jobs=() file object
    for file in "${lib_sources[@]/#/$source/src/libespeak-ng/}" "${ucd_sources[@]/#/$source/src/ucd-tools/src/}"; do
        object="$output/$(basename "$file").o"
        objects+=("$object")
        if [[ ! -f "$object" || "$file.c" -nt "$object" || "$root/native/espeak/build.sh" -nt "$object" ]]; then
            "$cc" "${cflags[@]}" "$@" "${includes[@]}" -c "$file.c" -o "$object" &
            jobs+=("$!")
            if (( ${#jobs[@]} >= 8 )); then
                for job in "${jobs[@]}"; do wait "$job"; done
                jobs=()
            fi
        fi
    done
    for job in "${jobs[@]+"${jobs[@]}"}"; do wait "$job"; done
    rm -f "$output/libespeak-ng.a"
    "$ar" rcs "$output/libespeak-ng.a" "${objects[@]}"
}

# 1. Host (macOS) build of the espeak-ng program, used to compile the phoneme data and dictionaries.
host="$scratch/host"
compile_static "${HOST_CC:-cc}" "${HOST_AR:-ar}" "$host"
"${HOST_CC:-cc}" "${cflags[@]}" "${includes[@]}" "$source/src/espeak-ng.c" "$host/libespeak-ng.a" -lm \
    -o "$host/espeak-ng"

# 2. Data: same steps as cmake/data.cmake, restricted to the be/mk/la dictionaries.
data="$scratch/data"
rm -rf "$data"
mkdir -p "$data/espeak-ng-data/voices" "$data/dictsource"
cp -R "$source/espeak-ng-data/lang" "$data/espeak-ng-data/"
cp -R "$source/espeak-ng-data/voices/!v" "$data/espeak-ng-data/voices/"
cp -R "$source/phsource" "$data/"
(cd "$data/phsource" && ESPEAK_DATA_PATH="$data" "$host/espeak-ng" --compile-intonations >/dev/null)
(cd "$data/phsource" && ESPEAK_DATA_PATH="$data" "$host/espeak-ng" --compile-phonemes >/dev/null)
for lang in "${languages[@]}"; do
    for suffix in rules list listx emoji; do
        if [[ -f "$source/dictsource/extra/${lang}_$suffix" ]]; then
            cp "$source/dictsource/extra/${lang}_$suffix" "$data/dictsource/"
        elif [[ -f "$source/dictsource/${lang}_$suffix" ]]; then
            cp "$source/dictsource/${lang}_$suffix" "$data/dictsource/"
        fi
    done
    (cd "$data/dictsource" && ESPEAK_DATA_PATH="$data" "$host/espeak-ng" --compile="$lang")
    test -s "$data/espeak-ng-data/${lang}_dict"
done

# 3. Trimmed, reproducible data archive (top-level folder "espeak-ng-data").
trimmed="$scratch/trimmed"
rm -rf "$trimmed"
members=(phontab phonindex phondata intonations "${languages[@]/%/_dict}" "${lang_files[@]}")
for member in "${members[@]}"; do
    mkdir -p "$trimmed/espeak-ng-data/$(dirname "$member")"
    cp "$data/espeak-ng-data/$member" "$trimmed/espeak-ng-data/$member"
done
find "$trimmed" -exec touch -h -t 202412121200 {} +
list=()
while IFS= read -r entry; do list+=("$entry"); done < <(cd "$trimmed" && find espeak-ng-data | LC_ALL=C sort)
(cd "$trimmed" && COPYFILE_DISABLE=1 tar --no-mac-metadata --uid 0 --gid 0 --uname "" --gname "" \
    -n -cf - "${list[@]}") | bzip2 -9 > "$archive"

# 4. Android libraries.
cat > "$scratch/exports.map" <<'EOF'
{
  global: Java_com_ntmreader_international_EspeakNative_*;
  local: *;
};
EOF
for abi in arm64-v8a x86_64; do
    case "$abi" in
        arm64-v8a) target=aarch64-linux-android26 ;;
        x86_64) target=x86_64-linux-android26 ;;
    esac
    output="$scratch/$abi"
    compile_static "$tools/$target-clang" "$tools/llvm-ar" "$output" -DANDROID
    "$tools/$target-clang++" -std=c++17 -O2 -fPIC -fvisibility=hidden -DNDEBUG -I"$source/src/include" \
        -c native/espeak/espeak_jni.cpp -o "$output/espeak_jni.o"
    mkdir -p "$root/app/src/main/jniLibs/$abi"
    "$tools/$target-clang++" -shared -static-libstdc++ -Wl,--no-undefined -Wl,-z,max-page-size=16384 \
        -Wl,--exclude-libs,ALL -Wl,--version-script="$scratch/exports.map" \
        "$output/espeak_jni.o" "$output/libespeak-ng.a" -lm -o "$output/libntm_espeak.so"
    "$tools/llvm-strip" --strip-unneeded "$output/libntm_espeak.so"
    cp "$output/libntm_espeak.so" "$root/app/src/main/jniLibs/$abi/"
done
