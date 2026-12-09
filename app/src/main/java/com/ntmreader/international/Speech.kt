package com.ntmreader.international

import android.content.Context
import android.media.MediaMetadataRetriever
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okio.ByteString
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

internal data class ReaderVoice(val id: String, val name: String, val detail: String = "")
/** One chunk to synthesize; [language] is the BCP-47 language of the book. */
internal data class SpeechInput(val text: String, val voice: String, val rate: Double, val before: String = "", val after: String = "",
                                val language: String = "bg")
internal data class SpeechResult(val bytes: ByteArray, val extension: String)
internal interface SpeechEngine {
    val id: String
    val requiresKey: Boolean get() = false
    val offline: Boolean get() = false
    val maxChars: Int get() = 2000
    val maxBytes: Int get() = 8000
    suspend fun voices(language: String): List<ReaderVoice>
    suspend fun synthesize(input: SpeechInput): SpeechResult
    suspend fun quota(): Long? = null
}

internal class SpeechFailure(message: String, val code: Int = 0, val waitSeconds: Long = 0) : IOException(message)

internal fun speechXml(text: String, voice: String, rate: Double, locale: String): String {
    fun xml(value: String) = value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;")
    val speed = "%+d%%".format(Locale.US, ((rate - 1) * 100).roundToInt())
    return """<speak version="1.0" xmlns="http://www.w3.org/2001/10/synthesis" xml:lang="$locale"><voice name="${xml(voice)}"><prosody pitch="+0Hz" rate="$speed" volume="+0%">${xml(text)}</prosody></voice></speak>"""
}

/** "de-DE-KatjaNeural" → "de-DE"; "cmn-CN-Chirp3-HD-Aoede" → "cmn-CN". */
internal fun voiceLocale(voice: String, fallback: String): String =
    Regex("^([a-z]{2,3}-[A-Z]{2})-").find(voice)?.groupValues?.get(1) ?: fallback

/** Whether a cloud/system locale tag serves a book language ("nb-NO" for "nb", "cmn-CN" for "zh"). */
internal fun localeServes(tag: String, language: String): Boolean {
    val base = BookLanguage.base(tag)
    val wanted = BookLanguage.base(language)
    return base == wanted || (wanted == "zh" && base == "cmn") || (wanted == "cnr" && base in setOf("sr", "bs", "hr")) ||
        (wanted == "bs" && base == "hr")
}

internal class SpeechEngines(private val app: KrasimiraApp) : AutoCloseable {
    private val models = Mutex()
    private val googleLock = Mutex()
    private var googleLast = 0L
    private var glas: GlasBgModel? = null
    /** Engine ids in the order the voice picker groups them. */
    val ids = listOf("bgmtts", "offline", "system", "azure", "google", "elevenlabs", "custom")
    private val system = SystemSpeech(app)
    val offline by lazy { OfflineVoices(app) }

    fun title(id: String): String = app.text(when (id) {
        "bgmtts" -> R.string.engine_glasbg
        "offline" -> R.string.engine_offline
        "system" -> R.string.engine_system
        "azure" -> R.string.engine_azure
        "google" -> R.string.engine_google
        "elevenlabs" -> R.string.engine_elevenlabs
        else -> R.string.voice_custom
    })

    fun engine(key: String, settings: Map<String, String>): SpeechEngine = when (key) {
        "system" -> system
        "offline" -> offline
        "azure", "google", "elevenlabs", "custom" -> cloud(key, settings)
        else -> object : SpeechEngine {
            override val id = "bgmtts"
            override val offline = true
            override val maxChars = 550
            override val maxBytes = 2000
            override suspend fun voices(language: String) = if (BookLanguage.base(language) != "bg") emptyList()
                else listOf(ReaderVoice("woman", app.text(R.string.voice_glasbg_woman)), ReaderVoice("man", app.text(R.string.voice_glasbg_man)))
            override suspend fun synthesize(input: SpeechInput) = withContext(Dispatchers.IO) {
                models.withLock {
                    val model = glas ?: GlasBgModel { app.assets.open("bgmtts/$it") }.also { glas = it }
                    SpeechResult(GlasBgModel.pcmWave(model.synthesize(input.text, input.voice, input.rate, 0.0)), "wav")
                }
            }
        }
    }

    private fun cloud(id: String, settings: Map<String, String>): SpeechEngine = object : SpeechEngine {
        override val id = id
        override val requiresKey = true
        override val maxChars = when (id) { "azure" -> 3000; "elevenlabs", "google" -> 4500; else -> 2000 }
        override val maxBytes = when (id) { "google" -> 4500; "azure" -> 12000; "elevenlabs" -> 18000; else -> 8000 }
        private val title get() = title(id)

        private val azureUrl: String get() {
            val region = settings["azureRegion"].orEmpty()
            ensure(region.matches(Regex("[a-z0-9]+")), R.string.azure_region_invalid)
            return "https://$region.tts.speech.microsoft.com/cognitiveservices"
        }
        private val googleUrl = "https://texttospeech.googleapis.com/v1"
        private val elevenUrl = "https://api.elevenlabs.io/v1"

        override suspend fun voices(language: String): List<ReaderVoice> = withContext(Dispatchers.IO) {
            when (id) {
                "azure" -> json(get("$azureUrl/voices/list")).jsonArray.filter { item ->
                    val o = item.jsonObject
                    localeServes(o["Locale"]?.jsonPrimitive?.content.orEmpty(), language) ||
                        (o["SecondaryLocaleList"] as? JsonArray).orEmpty().any { localeServes(it.jsonPrimitive.content, language) }
                }.map { ReaderVoice(field(it, "ShortName"), field(it, "LocalName").ifBlank { field(it, "ShortName") },
                    "${field(it, "Locale")} · ${gender(field(it, "Gender"))}") }
                "google" -> json(get("$googleUrl/voices")).jsonObject["voices"]?.jsonArray.orEmpty()
                    .filter { voice -> voice.jsonObject["languageCodes"]?.jsonArray.orEmpty().any { localeServes(it.jsonPrimitive.content, language) } }
                    .sortedBy { !field(it, "name").contains("Chirp3-HD") }
                    .map { ReaderVoice(field(it, "name"), field(it, "name"), gender(field(it, "ssmlGender"))) }
                "elevenlabs" -> {
                    val voices = mutableListOf<ReaderVoice>()
                    var token = ""
                    val seen = mutableSetOf<String>()
                    do {
                        val suffix = if (token.isBlank()) "" else "&next_page_token=" + java.net.URLEncoder.encode(token, "UTF-8")
                        val response = json(get("https://api.elevenlabs.io/v2/voices?page_size=100$suffix")).jsonObject
                        voices += response.getValue("voices").jsonArray.map { ReaderVoice(field(it, "voice_id"), field(it, "name"), "ElevenLabs") }
                        token = response["next_page_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    } while (token.isNotEmpty() && seen.add(token))
                    voices
                }
                else -> {
                    ensure(settings["customUrl"].orEmpty().startsWith("https://") && "{text}" in settings["customBody"].orEmpty(),
                        R.string.custom_api_not_configured)
                    listOf(ReaderVoice(settings["customVoice"].orEmpty().ifBlank { "default" }, app.text(R.string.custom_api_voice)))
                }
            }
        }

        override suspend fun quota(): Long? = if (id == "elevenlabs") withContext(Dispatchers.IO) {
            val subscription = json(get("$elevenUrl/user/subscription")).jsonObject
            subscription.getValue("character_limit").jsonPrimitive.long - subscription.getValue("character_count").jsonPrimitive.long
        } else null

        override suspend fun synthesize(input: SpeechInput): SpeechResult = withContext(Dispatchers.IO) {
            when (id) {
                "azure" -> SpeechResult(call("$azureUrl/v1", speechXml(input.text, input.voice, input.rate, voiceLocale(input.voice, input.language)),
                    "application/ssml+xml", mapOf("X-Microsoft-OutputFormat" to "riff-24khz-16bit-mono-pcm")), "wav")
                "google" -> googleLock.withLock {
                    delay((googleLast + 410L - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0))
                    googleLast = android.os.SystemClock.elapsedRealtime()
                    fun body(rate: Boolean) = buildJsonObject {
                        putJsonObject("input") { put("text", input.text) }
                        putJsonObject("voice") { put("languageCode", voiceLocale(input.voice, input.language)); put("name", input.voice) }
                        putJsonObject("audioConfig") {
                            put("audioEncoding", "LINEAR16")
                            put("sampleRateHertz", 24000)
                            if (rate) put("speakingRate", input.rate)
                        }
                    }.toString()
                    val url = "$googleUrl/text:synthesize"
                    val data = try { call(url, body(input.rate != 1.0)) }
                    catch (e: SpeechFailure) { if (e.code == 400 && input.rate != 1.0) call(url, body(false)) else throw e }
                    SpeechResult(decode64(field(json(data), "audioContent")), "wav")
                }
                "elevenlabs" -> {
                    ensure(input.voice.matches(Regex("[A-Za-z0-9_-]+")), R.string.elevenlabs_voice_invalid)
                    val model = settings["elevenModel"] ?: "eleven_multilingual_v2"
                    fun body(language: Boolean) = buildJsonObject {
                        put("text", input.text); put("model_id", model); put("seed", 1234)
                        if (language) put("language_code", BookLanguage.base(input.language))
                        if (model != "eleven_v3") {
                            put("previous_text", input.before.takeLast(500)); put("next_text", input.after.take(500))
                        }
                        putJsonObject("voice_settings") { put("stability", .5); put("similarity_boost", .75); put("speed", input.rate.coerceIn(.7, 1.2)) }
                    }.toString()
                    val url = "$elevenUrl/text-to-speech/${input.voice}?output_format=mp3_44100_128"
                    val bytes = try { call(url, body(true)) }
                    catch (e: SpeechFailure) { if (e.code in setOf(400, 422)) call(url, body(false)) else throw e }
                    SpeechResult(bytes, "mp3")
                }
                else -> {
                    val url = settings["customUrl"].orEmpty()
                    ensure(url.startsWith("https://"), R.string.custom_api_url_required)
                    val template = settings["customBody"].orEmpty()
                    ensure("{text}" in template, R.string.custom_api_text_required)
                    val body = template.replace(Regex("""\{(text|voice|language)}""")) {
                        val value = when (it.groupValues[1]) { "text" -> input.text; "voice" -> input.voice; else -> input.language }
                        JsonPrimitive(value).toString().drop(1).dropLast(1)
                    }
                    json(body.toByteArray())
                    val data = call(url, body)
                    val content = if (settings["customResponse"] == "base64")
                        decode64(field(json(data), settings["customField"].orEmpty().ifBlank { "audio" })) else data
                    SpeechResult(content, audioExtension(content))
                }
            }
        }

        private fun get(url: String) = call(url, null)
        private fun call(url: String, body: String?, contentType: String = "application/json",
                         extra: Map<String, String> = emptyMap()): ByteArray {
            val key = app.secrets.get(id)
            if (id != "custom") ensure(key.isNotBlank(), R.string.api_key_required, title)
            val request = Request.Builder().url(url).header("User-Agent", "NTMReaderInternational/" + BuildConfig.VERSION_NAME).apply {
                when (id) {
                    "azure" -> header("Ocp-Apim-Subscription-Key", key)
                    "google" -> header("x-goog-api-key", key)
                    "elevenlabs" -> header("xi-api-key", key)
                    "custom" -> settings["customHeader"]?.takeIf { it.isNotBlank() && key.isNotBlank() }?.let { header(it, key) }
                }
                extra.forEach { (k, v) -> header(k, v) }
                if (body != null) post(body.toRequestBody(contentType.toMediaType()))
            }.build()
            return app.http.newCall(request).execute().use {
                if (!it.isSuccessful) throw SpeechFailure(app.text(R.string.engine_http_error, title, it.code), it.code,
                    it.header("Retry-After")?.let { wait -> Opds.retryAfter(wait, 0) } ?: 0)
                val response = it.body ?: throw SpeechFailure(app.text(R.string.engine_no_audio))
                response.source().use { source ->
                    val data = ByteArrayOutputStream()
                    val buffer = ByteArray(16384)
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        if (data.size() + read > 24_000_000) throw SpeechFailure(app.text(R.string.engine_response_too_large))
                        data.write(buffer, 0, read)
                    }
                    data.toByteArray()
                }
            }
        }
    }

    suspend fun closeModels() = withContext(Dispatchers.IO) {
        models.withLock { glas?.close(); glas = null }
        offline.release()
    }
    override fun close() { system.close(); glas?.close(); glas = null }
    private fun field(json: JsonElement, name: String) = json.jsonObject[name]?.jsonPrimitive?.contentOrNull.orEmpty()
    private fun json(raw: ByteArray) = Json.parseToJsonElement(raw.decodeToString())
    private fun decode64(data: String) = java.util.Base64.getDecoder().decode(data)
    private fun gender(value: String) = app.text(when (value.lowercase()) { "female" -> R.string.gender_female; "male" -> R.string.gender_male; else -> R.string.gender_unknown })
    private fun audioExtension(data: ByteArray) = when (data.take(4).toByteArray().decodeToString()) { "RIFF" -> "wav"; "OggS" -> "ogg"; else -> "mp3" }
}

/** Android's own text-to-speech engine; voices are those the user's engine offers for the book locale. */
internal class SystemSpeech(private val app: Context) : SpeechEngine, AutoCloseable {
    override val id = "system"
    override val offline = true
    private var instance: TextToSpeech? = null
    private val lock = Mutex()

    private suspend fun initialized() = withContext(Dispatchers.Main.immediate) {
        instance ?: suspendCancellableCoroutine { continuation ->
            var ready: TextToSpeech? = null
            ready = TextToSpeech(app, { result ->
                val tts = ready
                if (continuation.isActive && tts != null) {
                    if (result == TextToSpeech.SUCCESS) continuation.resume(tts)
                    else { tts.shutdown(); continuation.resumeWithException(SpeechFailure(app.text(R.string.system_tts_unavailable))) }
                }
            })
            continuation.invokeOnCancellation { ready.shutdown() }
        }.also { instance = it }
    }

    private fun matching(tts: TextToSpeech, language: String) =
        tts.voices.orEmpty().filter { localeServes(it.locale.toLanguageTag(), language) }
            .sortedBy { it.isNetworkConnectionRequired }

    override suspend fun voices(language: String): List<ReaderVoice> = lock.withLock {
        val tts = withTimeout(10000) { initialized() }
        matching(tts, language).map {
            ReaderVoice(it.name, app.text(R.string.voice_system), app.text(if (it.isNetworkConnectionRequired) R.string.system_voice_online else R.string.system_voice_offline))
        }
    }

    override suspend fun synthesize(input: SpeechInput): SpeechResult = lock.withLock {
        val tts = withTimeout(10000) { initialized() }
        val voices = matching(tts, input.language)
        val selected = voices.firstOrNull { it.name == input.voice } ?: voices.firstOrNull()
            ?: throw UserError(R.string.system_voice_missing)
        val file = File.createTempFile("tts-", ".wav", app.cacheDir)
        try {
            withTimeout(45000) {
                withContext(Dispatchers.Main.immediate) {
                    suspendCancellableCoroutine<Unit> { continuation ->
                        val id = UUID.randomUUID().toString()
                        tts.voice = selected
                        tts.setSpeechRate(input.rate.toFloat())
                        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) = Unit
                            override fun onDone(utteranceId: String?) { if (utteranceId == id && continuation.isActive) continuation.resume(Unit) }
                            @Deprecated("Framework callback")
                            override fun onError(utteranceId: String?) { if (utteranceId == id && continuation.isActive) continuation.resumeWithException(SpeechFailure(app.text(R.string.system_voice_no_audio))) }
                        })
                        if (tts.synthesizeToFile(input.text, android.os.Bundle(), file, id) != TextToSpeech.SUCCESS && continuation.isActive)
                            continuation.resumeWithException(SpeechFailure(app.text(R.string.system_voice_no_audio)))
                        continuation.invokeOnCancellation { tts.stop() }
                    }
                }
            }
            SpeechResult(file.readBytes(), "wav")
        } finally { file.delete() }
    }

    override fun close() { instance?.shutdown(); instance = null }
}

internal data class AudioChunk(val file: File, val duration: Long)
internal class SpeechCache(private val app: KrasimiraApp) {
    private val mutex = Mutex()

    suspend fun obtain(bookId: String, engine: SpeechEngine, input: SpeechInput, signature: String,
                       pauseMs: Int = 0): AudioChunk = withContext(Dispatchers.IO) {
        val hash = MessageDigest.getInstance("SHA-256").digest(
            listOf(engine.id, input.voice, input.rate.toString(), signature, input.text, pauseMs.toString(), input.language).joinToString("\u0000").toByteArray()
        ).joinToString("") { "%02x".format(it) }
        val folder = app.library.audioDir(bookId).apply { mkdirs() }
        mutex.withLock {
            for (ext in listOf("wav", "mp3", "ogg")) {
                val path = File(folder, "$hash.$ext")
                if (path.exists()) {
                    try {
                        val duration = mediaDuration(path)
                        path.setLastModified(System.currentTimeMillis())
                        return@withLock AudioChunk(path, duration)
                    } catch (_: Exception) { path.delete() }
                }
            }
            var last: Exception? = null
            val retries = if (engine.offline) 1 else 6
            repeat(retries + 1) { attempt ->
                try {
                    val result = engine.synthesize(input)
                    val extension = if (pauseMs > 0) "wav" else result.extension
                    val temporary = File.createTempFile(hash.take(10), ".${result.extension}", folder)
                    try {
                        val bytes = if (pauseMs > 0 && result.extension == "wav") appendSilence(result.bytes, pauseMs)
                            else result.bytes
                        temporary.writeBytes(bytes)
                        if (pauseMs > 0 && result.extension != "wav") {
                            val padded = CompressedAudio.waveWithPause(temporary, pauseMs)
                            temporary.writeBytes(padded)
                        }
                        val length = mediaDuration(temporary)
                        ensure(length in maxOf(25L, input.text.length * 5L)..maxOf(12000L, input.text.length * 450L), R.string.engine_bad_duration)
                        val output = File(folder, "$hash.$extension")
                        ensure(temporary.renameTo(output), R.string.cache_full)
                        return@withLock AudioChunk(output, length)
                    } finally { temporary.delete() }
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    last = SpeechFailure(app.text(R.string.synthesis_timeout))
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) {
                    if (e is SpeechFailure && e.code in 400..499 && e.code !in listOf(403, 429)) throw e
                    if ((e is IllegalArgumentException || e is UserError) && attempt > 0) throw e
                    last = e
                }
                if (attempt < retries) delay(maxOf(1000L shl attempt, ((last as? SpeechFailure)?.waitSeconds ?: 0) * 1000))
            }
            throw last ?: SpeechFailure(app.text(R.string.synthesis_failed))
        }
    }

    private fun mediaDuration(path: File): Long {
        ensure(path.length() > 44, R.string.engine_empty_audio)
        val media = MediaMetadataRetriever()
        try {
            media.setDataSource(path.absolutePath)
            return media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.takeIf { it > 0 }
                ?: throw SpeechFailure(app.text(R.string.audio_file_corrupt))
        } finally { media.release() }
    }

    private fun appendSilence(bytes: ByteArray, pauseMs: Int): ByteArray {
        if (bytes.size < 44 || bytes.copyOfRange(0, 4).decodeToString() != "RIFF") return bytes
        val src = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        var index = 12
        var byteRate = 0
        while (index + 8 <= bytes.size) {
            val kind = bytes.copyOfRange(index, index + 4).decodeToString()
            val length = src.getInt(index + 4)
            if (length < 0 || index.toLong() + 8 + length > bytes.size) return bytes
            if (kind == "fmt " && length >= 16) byteRate = src.getInt(index + 16)
            if (kind == "data") {
                if (byteRate !in 1000..768000 || index + 8 + length != bytes.size) return bytes
                val padding = ((byteRate.toLong() * pauseMs / 1000) / 2 * 2).toInt()
                return bytes.copyOf(bytes.size + padding).also {
                    java.nio.ByteBuffer.wrap(it).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                        .putInt(4, it.size - 8).putInt(index + 4, length + padding)
                }
            }
            index += 8 + length + (length and 1)
        }
        return bytes
    }

    fun trim(limitMb: Int, protected: Set<File>) {
        val files = File(app.cacheDir, "audio").walkTopDown().filter { it.isFile }.sortedBy(File::lastModified).toList()
        var bytes = files.sumOf(File::length)
        val maximum = limitMb.coerceAtLeast(10) * 1024L * 1024
        for (file in files) {
            if (bytes <= maximum) break
            if (file !in protected) {
                val length = file.length()
                if (file.delete()) bytes -= length
            }
        }
    }
}
