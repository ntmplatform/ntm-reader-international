// JNI bridge for espeak-ng (GPL-3.0-or-later), used as a robotic TTS fallback.
// Kotlin side: object com.ntmreader.international.EspeakNative
//   external fun init(dataPath: String): Int
//   external fun synth(text: String, voice: String, rate: Int): ShortArray?
//   external fun release()

#include <jni.h>
#include <unistd.h>

#include <cstdint>
#include <mutex>
#include <string>
#include <vector>

#include <espeak-ng/espeak_ng.h>
#include <espeak-ng/speak_lib.h>

namespace {

std::mutex g_lock;
bool g_initialized = false;
int g_sample_rate = 0;
std::string g_data_path;

constexpr jint kErrorBadArgument = -1;
constexpr jint kErrorMissingData = -2;

struct Collector {
    std::vector<int16_t> samples;
    bool overflow = false;
};

// ~30 minutes of 22050 Hz audio; protects against runaway allocations.
constexpr size_t kMaxSamples = 22050u * 60u * 30u;

int SynthCallback(short *wav, int count, espeak_EVENT *events) {
    if (wav == nullptr || count <= 0 || events == nullptr) return 0;
    auto *collector = static_cast<Collector *>(events->user_data);
    if (collector == nullptr) return 0;
    if (collector->samples.size() + static_cast<size_t>(count) > kMaxSamples) {
        collector->overflow = true;
        return 1;  // abort synthesis
    }
    collector->samples.insert(collector->samples.end(), wav, wav + count);
    return 0;
}

jint StatusToError(espeak_ng_STATUS status) {
    jint value = static_cast<jint>(static_cast<uint32_t>(status) & 0x7fffffffu);
    return value == 0 ? -3 : -value;
}

// Converts a Java string to standard UTF-8 (GetStringUTFChars yields modified
// UTF-8, which encodes supplementary characters as surrogate pairs).
bool ToUtf8(JNIEnv *env, jstring value, std::string &out) {
    out.clear();
    if (value == nullptr) return false;
    const jsize length = env->GetStringLength(value);
    const jchar *chars = env->GetStringChars(value, nullptr);
    if (chars == nullptr) return false;
    out.reserve(static_cast<size_t>(length) * 2);
    for (jsize i = 0; i < length; ++i) {
        uint32_t c = chars[i];
        if (c >= 0xD800 && c <= 0xDBFF && i + 1 < length &&
            chars[i + 1] >= 0xDC00 && chars[i + 1] <= 0xDFFF) {
            c = 0x10000 + ((c - 0xD800) << 10) + (chars[i + 1] - 0xDC00);
            ++i;
        } else if (c >= 0xD800 && c <= 0xDFFF) {
            c = 0xFFFD;
        }
        if (c == 0) c = ' ';
        if (c < 0x80) {
            out.push_back(static_cast<char>(c));
        } else if (c < 0x800) {
            out.push_back(static_cast<char>(0xC0 | (c >> 6)));
            out.push_back(static_cast<char>(0x80 | (c & 0x3F)));
        } else if (c < 0x10000) {
            out.push_back(static_cast<char>(0xE0 | (c >> 12)));
            out.push_back(static_cast<char>(0x80 | ((c >> 6) & 0x3F)));
            out.push_back(static_cast<char>(0x80 | (c & 0x3F)));
        } else {
            out.push_back(static_cast<char>(0xF0 | (c >> 18)));
            out.push_back(static_cast<char>(0x80 | ((c >> 12) & 0x3F)));
            out.push_back(static_cast<char>(0x80 | ((c >> 6) & 0x3F)));
            out.push_back(static_cast<char>(0x80 | (c & 0x3F)));
        }
    }
    env->ReleaseStringChars(value, chars);
    return true;
}

void TerminateLocked() {
    if (g_initialized) {
        espeak_ng_Terminate();
        g_initialized = false;
    }
    g_sample_rate = 0;
    g_data_path.clear();
}

}  // namespace

extern "C" {

JNIEXPORT jint JNICALL
Java_com_ntmreader_international_EspeakNative_init(JNIEnv *env, jobject, jstring data_path) {
    std::string path;
    if (!ToUtf8(env, data_path, path) || path.empty()) return kErrorBadArgument;
    while (path.size() > 1 && path.back() == '/') path.pop_back();

    std::lock_guard<std::mutex> guard(g_lock);
    if (g_initialized && path == g_data_path) return g_sample_rate;
    TerminateLocked();

    const std::string phontab = path + "/espeak-ng-data/phontab";
    if (access(phontab.c_str(), R_OK) != 0) return kErrorMissingData;

    espeak_ng_InitializePath(path.c_str());
    espeak_ng_STATUS status = espeak_ng_Initialize(nullptr);
    if (status != ENS_OK) {
        espeak_ng_Terminate();
        return StatusToError(status);
    }
    status = espeak_ng_InitializeOutput(ENOUTPUT_MODE_SYNCHRONOUS, 0, nullptr);
    if (status != ENS_OK) {
        espeak_ng_Terminate();
        return StatusToError(status);
    }
    espeak_SetSynthCallback(SynthCallback);
    const int rate = espeak_ng_GetSampleRate();
    if (rate <= 0) {
        espeak_ng_Terminate();
        return kErrorMissingData;
    }
    g_initialized = true;
    g_sample_rate = rate;
    g_data_path = path;
    return rate;
}

JNIEXPORT jshortArray JNICALL
Java_com_ntmreader_international_EspeakNative_synth(JNIEnv *env, jobject, jstring text,
                                                    jstring voice, jint rate) {
    std::string utf8_text;
    std::string voice_name;
    if (!ToUtf8(env, text, utf8_text) || !ToUtf8(env, voice, voice_name) || voice_name.empty()) {
        return nullptr;
    }
    if (rate <= 0) rate = espeakRATE_NORMAL;
    if (rate < espeakRATE_MINIMUM) rate = espeakRATE_MINIMUM;
    if (rate > espeakRATE_MAXIMUM) rate = espeakRATE_MAXIMUM;

    Collector collector;
    {
        std::lock_guard<std::mutex> guard(g_lock);
        if (!g_initialized) return nullptr;
        if (espeak_ng_SetVoiceByName(voice_name.c_str()) != ENS_OK) return nullptr;
        if (espeak_ng_SetParameter(espeakRATE, rate, 0) != ENS_OK) return nullptr;
        if (!utf8_text.empty()) {
            espeak_ng_STATUS status = espeak_ng_Synthesize(
                utf8_text.c_str(), utf8_text.size() + 1, 0, POS_CHARACTER, 0,
                espeakCHARS_UTF8, nullptr, &collector);
            if (status != ENS_OK && !collector.overflow) return nullptr;
        }
    }

    const jsize count = static_cast<jsize>(collector.samples.size());
    jshortArray result = env->NewShortArray(count);
    if (result == nullptr) return nullptr;
    if (count > 0) {
        env->SetShortArrayRegion(result, 0, count,
                                 reinterpret_cast<const jshort *>(collector.samples.data()));
    }
    return result;
}

JNIEXPORT void JNICALL
Java_com_ntmreader_international_EspeakNative_release(JNIEnv *, jobject) {
    std::lock_guard<std::mutex> guard(g_lock);
    TerminateLocked();
}

}  // extern "C"
