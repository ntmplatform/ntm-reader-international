package com.ntmreader.international

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsKokoroModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.Request
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/** A downloaded model folder as listed in Settings › Downloaded voices. */
internal data class InstalledModel(val id: String, val name: String, val language: String, val bytes: Long)

/** espeak-ng (GPL-3.0-or-later), built from native/espeak; a basic robotic fallback for languages without a neural voice. */
internal object EspeakNative {
    val available by lazy { runCatching { System.loadLibrary("ntm_espeak") }.isSuccess }
    external fun init(dataPath: String): Int
    external fun synth(text: String, voice: String, rate: Int): ShortArray?
    external fun release()
}

/**
 * Offline voices from the voice catalog, run by sherpa-onnx (Piper, Coqui CV, Kokoro) or espeak-ng.
 * Models are downloaded on demand, pinned to a revision and verified by SHA-256; they live in filesDir/models.
 */
internal class OfflineVoices(private val app: KrasimiraApp) : SpeechEngine {
    override val id = "offline"
    override val offline = true
    override val maxChars = 550
    override val maxBytes = 2000
    private val lock = Mutex()
    private val download = Mutex()
    private val root = File(app.filesDir, "models")
    private val espeakRoot = File(app.filesDir, "espeak")
    private var current: Pair<String, OfflineTts>? = null
    private var espeakReady = false

    private fun catalog() = VoiceCatalog.all(app)

    fun voice(id: String) = catalog().firstOrNull { it.id == id }

    /** The folder holding a voice's model; all Kokoro voices share one archive. */
    private fun folder(voice: CatalogVoice): File = when (voice.engine) {
        "kokoro" -> File(root, voice.files.first().url.substringAfterLast('/').removeSuffix(".tar.bz2"))
        else -> File(root, voice.id)
    }

    fun installed(voice: CatalogVoice) = when (voice.engine) {
        "bgmtts", "espeak" -> true
        else -> File(folder(voice), READY).isFile
    }

    override suspend fun voices(language: String) = VoiceCatalog.forLanguage(catalog(), language)
        .filter { it.engine != "bgmtts" }.map { ReaderVoice(it.id, it.name, it.engine) }

    fun installedModels(): List<InstalledModel> = root.listFiles().orEmpty().filter { File(it, READY).isFile }.map { dir ->
        val meta = runCatching { Json.parseToJsonElement(File(dir, META).readText()).jsonObject }.getOrNull()
        InstalledModel(dir.name, meta?.get("name")?.jsonPrimitive?.contentOrNull ?: dir.name,
            meta?.get("language")?.jsonPrimitive?.contentOrNull.orEmpty(), dir.walkTopDown().filter { it.isFile }.sumOf { it.length() })
    }.sortedBy { BookLanguage.endonym(it.language) }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        lock.withLock {
            current?.second?.release(); current = null
            File(root, id).takeIf { it.parentFile == root }?.deleteRecursively()
        }
    }

    /** Total download size, shown before the user confirms. */
    fun downloadSize(voice: CatalogVoice): Long = voice.files.sumOf { it.size ?: 0 } +
        if (voice.engine == "piper" && !File(root, ESPEAK).isDirectory) VoiceCatalog.data(app).shared["espeak-data"]?.size ?: 0 else 0

    suspend fun download(voice: CatalogVoice, progress: (Long, Long) -> Unit = { _, _ -> }) = withContext(Dispatchers.IO) {
        download.withLock {
            if (installed(voice)) return@withLock
            ensure(voice.license in VoiceCatalog.ALLOWED_LICENSES, R.string.voice_license_blocked)
            if (app.settings.all()["wifiOnly"] != "0") ensure(unmetered(), R.string.wifi_required)
            val total = downloadSize(voice)
            root.mkdirs()
            ensure(root.usableSpace > total * 3 + 50_000_000, R.string.not_enough_space)
            val target = folder(voice)
            val temp = File(root, ".${target.name}-download").apply { deleteRecursively(); mkdirs() }
            var done = 0L
            val report: (Long) -> Unit = { bytes -> done += bytes; progress(done, total) }
            try {
                when (voice.engine) {
                    "piper" -> {
                        if (!File(root, ESPEAK).isDirectory) installEspeakData(report)
                        val model = File(temp, "model.onnx")
                        val config = File(temp, "config.json")
                        fetch(voice.files.first { it.role == "model" }, model, report)
                        fetch(voice.files.first { it.role == "config" }, config, report)
                        preparePiper(voice, model, config, temp)
                    }
                    "coqui", "kokoro" -> {
                        val archive = File(temp, "archive.tar.bz2")
                        fetch(voice.files.first { it.role == "archive" }, archive, report)
                        unpack(archive.inputStream(), temp)
                        archive.delete()
                        // Archives contain one top-level folder; move its contents up.
                        temp.listFiles().orEmpty().singleOrNull { it.isDirectory }?.let { inner ->
                            inner.listFiles().orEmpty().forEach { check(it.renameTo(File(temp, it.name))) }
                            inner.delete()
                        }
                        ensure(temp.listFiles().orEmpty().any { it.name.endsWith(".onnx") } && File(temp, "tokens.txt").isFile, R.string.model_incomplete)
                    }
                    else -> fail(R.string.voice_unavailable)
                }
                File(temp, META).writeText(buildJsonObject {
                    put("name", if (voice.engine == "kokoro") "Kokoro" else voice.name)
                    put("language", if (voice.engine == "kokoro") "" else voice.language)
                    put("license", voice.license)
                }.toString())
                File(temp, READY).writeText(voice.id)
                target.takeIf { it.isDirectory }?.deleteRecursively()
                ensure(temp.renameTo(target), R.string.model_save_failed)
            } finally { temp.deleteRecursively() }
        }
    }

    private fun unmetered(): Boolean {
        val manager = app.getSystemService(ConnectivityManager::class.java) ?: return true
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    private suspend fun installEspeakData(report: (Long) -> Unit) {
        val shared = VoiceCatalog.data(app).shared["espeak-data"] ?: fail(R.string.voice_unavailable)
        val temp = File(root, ".espeak-download").apply { deleteRecursively(); mkdirs() }
        try {
            val archive = File(temp, "espeak.tar.bz2")
            fetch(VoiceFile("espeak-data", shared.url, shared.sha256, shared.size), archive, report)
            unpack(archive.inputStream(), temp)
            ensure(File(temp, ESPEAK).isDirectory, R.string.model_incomplete)
            File(root, ESPEAK).deleteRecursively()
            ensure(File(temp, ESPEAK).renameTo(File(root, ESPEAK)), R.string.model_save_failed)
        } finally { temp.deleteRecursively() }
    }

    /** sherpa-onnx needs tokens.txt and VITS metadata that Piper keeps in the .onnx.json config. */
    private fun preparePiper(voice: CatalogVoice, model: File, config: File, folder: File) {
        val graph = Json.parseToJsonElement(config.readText()).jsonObject
        val tokens = graph.getValue("phoneme_id_map").jsonObject.entries
            .map { (key, value) -> key to value.jsonArray.first().jsonPrimitive.int }
            .filter { (token, _) -> token.codePointCount(0, token.length) == 1 }
            .sortedBy { it.second }.distinctBy { it.second }
        File(folder, "tokens.txt").writeText(tokens.joinToString("\n") { "${it.first} ${it.second}" } + "\n")
        val rate = graph["audio"]?.jsonObject?.get("sample_rate")?.jsonPrimitive?.intOrNull ?: voice.sampleRate
        val espeakVoice = graph["espeak"]?.jsonObject?.get("voice")?.jsonPrimitive?.contentOrNull ?: voice.language
        val speakers = graph["num_speakers"]?.jsonPrimitive?.intOrNull ?: 1
        addMetadata(model, mapOf("model_type" to "vits", "comment" to "piper", "add_blank" to "1", "n_speakers" to "$speakers",
            "sample_rate" to "$rate", "language" to voice.language, "voice" to espeakVoice, "model_lang" to voice.language,
            "bos_id" to "1", "eos_id" to "2", "pad_id" to "0"))
    }

    private suspend fun fetch(file: VoiceFile, target: File, report: (Long) -> Unit) {
        val hash = MessageDigest.getInstance("SHA-256")
        val limit = ((file.size ?: 50_000_000) * 1.05).toLong() + 1_000_000
        app.http.newCall(Request.Builder().url(file.url).build()).execute().use { response ->
            ensure(response.isSuccessful, R.string.model_http_error, response.code)
            val stream = requireNotNull(response.body).byteStream()
            target.outputStream().buffered().use { output ->
                val buffer = ByteArray(128 * 1024)
                var total = 0L
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = stream.read(buffer)
                    if (count < 0) break
                    total += count
                    ensure(total <= limit, R.string.model_too_large)
                    hash.update(buffer, 0, count)
                    output.write(buffer, 0, count)
                    report(count.toLong())
                }
            }
        }
        val expected = file.sha256 ?: fail(R.string.model_checksum)
        ensure(hash.digest().joinToString("") { "%02x".format(it) } == expected, R.string.model_checksum)
    }

    private fun unpack(input: InputStream, directory: File) {
        var total = 0L
        TarArchiveInputStream(BZip2CompressorInputStream(input.buffered())).use { tar ->
            while (true) {
                val entry = tar.nextEntry ?: break
                val target = File(directory, entry.name).canonicalFile
                ensure(target.path.startsWith(directory.canonicalPath + File.separator), R.string.model_incomplete)
                if (entry.isDirectory) target.mkdirs()
                else if (entry.isFile) {
                    total += entry.size
                    ensure(total <= 1_500_000_000L, R.string.model_too_large)
                    target.parentFile?.mkdirs()
                    target.outputStream().buffered().use { tar.copyTo(it) }
                }
            }
        }
    }

    private fun addMetadata(model: File, properties: Map<String, String>) {
        fun ByteArrayOutputStream.varint(value: Int) {
            var n = value
            while (n >= 128) { write((n and 127) or 128); n = n ushr 7 }
            write(n)
        }
        fun ByteArrayOutputStream.field(number: Int, bytes: ByteArray) {
            varint(number * 8 + 2); varint(bytes.size); write(bytes)
        }
        val fields = ByteArrayOutputStream()
        for ((key, value) in properties) {
            val encoded = ByteArrayOutputStream()
            encoded.field(1, key.toByteArray())
            encoded.field(2, value.toByteArray())
            fields.field(14, encoded.toByteArray())
        }
        model.appendBytes(fields.toByteArray())
    }

    suspend fun release() = lock.withLock {
        current?.second?.release()
        current = null
    }

    override suspend fun synthesize(input: SpeechInput): SpeechResult = withContext(Dispatchers.IO) {
        val voice = voice(input.voice) ?: fail(R.string.voice_unavailable)
        ensure(installed(voice), R.string.voice_not_downloaded, voice.name)
        val text = if (voice.closestLanguage == "hr" && BookLanguage.base(input.language) in setOf("sr", "cnr", "bs"))
            Transliteration.serbianToLatin(input.text) else input.text
        lock.withLock {
            if (voice.engine == "espeak") {
                ensureEspeak()
                val rate = EspeakNative.init(espeakRoot.path)
                ensure(rate > 0, R.string.voice_unavailable)
                val samples = EspeakNative.synth(text, espeakName(voice), (175 * input.rate).toInt()) ?: fail(R.string.engine_no_audio)
                return@withLock SpeechResult(GlasBgModel.pcmWave(FloatArray(samples.size) { samples[it] / 32768f }, rate), "wav")
            }
            val modelKey = folder(voice).path + if (voice.engine == "kokoro") ":${kokoroLang(voice)}" else ""
            val model = current?.takeIf { it.first == modelKey }?.second ?: run {
                current?.second?.release()
                current = null
                OfflineTts(config = OfflineTtsConfig(model = config(voice))).also { current = modelKey to it }
            }
            val audio = model.generate(text, voice.speakerId, input.rate.toFloat())
            SpeechResult(GlasBgModel.pcmWave(audio.samples, audio.sampleRate), "wav")
        }
    }

    private fun config(voice: CatalogVoice): OfflineTtsModelConfig {
        val dir = folder(voice)
        return if (voice.engine == "kokoro") {
            val lexicons = listOf("lexicon-us-en.txt", "lexicon-zh.txt").map { File(dir, it) }.filter { it.isFile }.joinToString(",") { it.path }
            OfflineTtsModelConfig(kokoro = OfflineTtsKokoroModelConfig(
                model = dir.listFiles().orEmpty().first { it.name.endsWith(".onnx") }.path, voices = File(dir, "voices.bin").path,
                tokens = File(dir, "tokens.txt").path, dataDir = File(dir, ESPEAK).path, lexicon = lexicons,
                dictDir = File(dir, "dict").takeIf { it.isDirectory }?.path.orEmpty(), lang = kokoroLang(voice)), numThreads = 2)
        } else {
            val data = if (voice.engine == "piper") File(root, ESPEAK).path else ""
            OfflineTtsModelConfig(vits = OfflineTtsVitsModelConfig(model = File(dir, "model.onnx").path, tokens = File(dir, "tokens.txt").path,
                dataDir = data, noiseScale = .5f, noiseScaleW = .333f), numThreads = 2)
        }
    }

    private fun ensureEspeak() {
        ensure(EspeakNative.available, R.string.voice_unavailable)
        if (espeakReady && File(espeakRoot, "$ESPEAK/phontab").isFile) return
        val temp = File(app.filesDir, ".espeak-unpack").apply { deleteRecursively(); mkdirs() }
        try {
            app.assets.open("espeak/espeak-ng-data.tar.bz2").use { unpack(it, temp) }
            espeakRoot.deleteRecursively()
            ensure(temp.renameTo(espeakRoot), R.string.model_save_failed)
            espeakReady = true
        } finally { temp.deleteRecursively() }
    }

    companion object {
        private const val READY = "ready"
        private const val META = "meta.json"
        private const val ESPEAK = "espeak-ng-data"

        /** "espeak-sr-for-cnr" → "sr". */
        fun espeakName(voice: CatalogVoice) = voice.id.removePrefix("espeak-").substringBefore("-for-")

        /** Kokoro v1.0 speaker prefixes: a/b English, e Spanish, f French, h Hindi, i Italian, p Brazilian Portuguese, z Mandarin. */
        fun kokoroLang(voice: CatalogVoice) = when (voice.id.substringAfterLast('-').firstOrNull()) {
            'a' -> "en-us"; 'b' -> "en-gb"; 'e' -> "es"; 'f' -> "fr"; 'h' -> "hi"; 'i' -> "it"; 'p' -> "pt-BR"; else -> ""
        }
    }
}

/** Serbian Cyrillic to Latin (Gaj), used when a Croatian/Latin voice reads Serbian or Montenegrin text. */
internal object Transliteration {
    private val map = mapOf('а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'ђ' to "đ", 'е' to "e", 'ж' to "ž", 'з' to "z",
        'и' to "i", 'ј' to "j", 'к' to "k", 'л' to "l", 'љ' to "lj", 'м' to "m", 'н' to "n", 'њ' to "nj", 'о' to "o", 'п' to "p",
        'р' to "r", 'с' to "s", 'т' to "t", 'ћ' to "ć", 'у' to "u", 'ф' to "f", 'х' to "h", 'ц' to "c", 'ч' to "č", 'џ' to "dž", 'ш' to "š")

    fun serbianToLatin(text: String) = buildString(text.length) {
        for (char in text) {
            val lower = map[char.lowercaseChar()]
            when {
                lower == null -> append(char)
                char.isUpperCase() -> append(lower.replaceFirstChar { it.uppercaseChar() })
                else -> append(lower)
            }
        }
    }
}
