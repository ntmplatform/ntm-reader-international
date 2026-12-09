package com.ntmreader.international

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One downloadable file of a voice, pinned to a revision and verified by SHA-256. */
@Serializable
internal data class VoiceFile(val role: String, val url: String, val sha256: String? = null, val size: Long? = null)

/** A license-cleared voice from assets/voices/catalog.json (see LICENSES.md and docs/VOICES_LICENSES.md). */
@Serializable
internal data class CatalogVoice(
    val id: String,
    val language: String,
    val locale: String = language,
    val engine: String,
    val name: String,
    val gender: String = "unknown",
    val quality: String = "medium",
    val rank: Int,
    val offline: Boolean = true,
    val size: Long = 0,
    val speakerId: Int = 0,
    val sampleRate: Int = 22050,
    val files: List<VoiceFile> = emptyList(),
    val license: String,
    val licenseUrl: String? = null,
    val attribution: String = "",
    val closestLanguage: String? = null,
    val note: String? = null,
)

@Serializable
internal data class SharedFile(val url: String, val sha256: String? = null, val size: Long? = null)

@Serializable
internal data class VoiceCatalogData(
    val version: Int,
    val generated: String = "",
    val sources: Map<String, String> = emptyMap(),
    val shared: Map<String, SharedFile> = emptyMap(),
    val voices: List<CatalogVoice> = emptyList(),
)

/** The bundled voice catalog: which voices exist for which book language, best first. */
internal object VoiceCatalog {
    /** Licenses a voice may have to be bundled or offered in the paid app (Part A2 of the specification). */
    val ALLOWED_LICENSES = setOf("CC0-1.0", "public-domain", "Unlicense", "CC-BY-4.0", "CC-BY-SA-4.0", "MIT", "Apache-2.0",
        "BSD-2-Clause", "BSD-3-Clause", "GPL-3.0-or-later")

    private val json = Json { ignoreUnknownKeys = true }
    @Volatile private var data: VoiceCatalogData? = null

    fun parse(text: String): VoiceCatalogData = json.decodeFromString(VoiceCatalogData.serializer(), text)

    fun data(context: Context): VoiceCatalogData = data ?: synchronized(this) {
        data ?: runCatching { context.assets.open("voices/catalog.json").bufferedReader().use { parse(it.readText()) } }
            .getOrElse { VoiceCatalogData(1) }.also { data = it }
    }

    fun all(context: Context) = data(context).voices

    fun find(context: Context, id: String) = all(context).firstOrNull { it.id == id }

    /** Voices for a book language ordered by rank; [language] may carry a region ("pt-BR") or script ("sr-Latn"). */
    fun forLanguage(voices: List<CatalogVoice>, language: String): List<CatalogVoice> {
        val base = BookLanguage.base(language)
        return voices.filter { it.language == base }.sortedBy { it.rank }
    }

    /** The best voice for the language among those that are usable now ([usable] decides, e.g. downloaded or bundled). */
    fun best(voices: List<CatalogVoice>, language: String, usable: (CatalogVoice) -> Boolean = { true }): CatalogVoice? =
        forLanguage(voices, language).firstOrNull(usable)
}

/**
 * Which engine and voice read a book: the book's own choice, then the default saved for its language
 * ("voice:<lang>" = "engine|voice"), then the best usable catalog voice by rank. Arabic prefers the system voice,
 * which handles text without diacritics better (specification D3).
 */
internal object VoiceChoice {
    fun engineOf(voice: CatalogVoice) = if (voice.engine == "bgmtts") "bgmtts" else "offline"

    /** The voice id the engine understands: Glas BG speaks "woman"/"man", catalog voices use their catalog id. */
    fun voiceOf(voice: CatalogVoice) = if (voice.engine == "bgmtts") voice.id.removePrefix("bgmtts-") else voice.id

    fun defaultKey(language: String) = "voice:${BookLanguage.base(language)}"

    fun saved(settings: Map<String, String>, language: String): Pair<String, String>? =
        settings[defaultKey(language)]?.split('|', limit = 2)?.takeIf { it.size == 2 && it[0].isNotBlank() }?.let { it[0] to it[1] }

    suspend fun resolve(app: KrasimiraApp, book: Book, settings: Map<String, String>): Pair<String, String> {
        if (book.engine.isNotBlank() && book.engine in app.speech.ids && book.voice.isNotBlank()) return book.engine to book.voice
        val language = book.language.ifBlank { BookLanguage.forInterface(app) }
        return saved(settings, language) ?: best(app, language)
    }

    suspend fun best(app: KrasimiraApp, language: String): Pair<String, String> {
        val voices = VoiceCatalog.forLanguage(VoiceCatalog.all(app), language)
        val offline = app.speech.offline
        val system = runCatching { app.speech.engine("system", emptyMap()).voices(language) }.getOrDefault(emptyList())
        if (BookLanguage.base(language) == "ar" && system.isNotEmpty()) return "system" to system.first().id
        voices.firstOrNull { it.engine != "espeak" && offline.installed(it) }?.let { return engineOf(it) to voiceOf(it) }
        system.firstOrNull()?.let { return "system" to it.id }
        voices.firstOrNull { it.engine == "espeak" }?.let { return "offline" to it.id }
        voices.firstOrNull()?.let { return engineOf(it) to voiceOf(it) }
        return "system" to ""
    }
}

/** A short sentence per book language for "Listen to a sample". */
internal object SampleSentences {
    private val text = mapOf(
        "en" to "Hello! This is how this voice reads your books.",
        "zh" to "你好！这就是这个声音为你朗读书籍的方式。",
        "hi" to "नमस्ते! यह आवाज़ आपकी किताबें इस तरह पढ़ती है।",
        "es" to "¡Hola! Así lee tus libros esta voz.",
        "ar" to "مرحبًا! هكذا يقرأ هذا الصوت كتبك.",
        "fr" to "Bonjour ! Voici comment cette voix lit vos livres.",
        "bn" to "নমস্কার! এই কণ্ঠস্বর এভাবেই আপনার বই পড়ে।",
        "pt" to "Olá! É assim que esta voz lê os seus livros.",
        "id" to "Halo! Beginilah suara ini membacakan buku Anda.",
        "ur" to "السلام علیکم! یہ آواز آپ کی کتابیں اس طرح پڑھتی ہے۔",
        "bg" to "Здравейте! Ето как този глас чете вашите книги.",
        "el" to "Γεια σας! Έτσι διαβάζει αυτή η φωνή τα βιβλία σας.",
        "da" to "Hej! Sådan læser denne stemme dine bøger.",
        "et" to "Tere! Nii loeb see hääl sinu raamatuid.",
        "ga" to "Dia duit! Seo mar a léann an guth seo do leabhair.",
        "it" to "Ciao! Ecco come questa voce legge i tuoi libri.",
        "lv" to "Sveiki! Šādi šī balss lasa jūsu grāmatas.",
        "lt" to "Sveiki! Štai kaip šis balsas skaito jūsų knygas.",
        "mt" to "Bonġu! Hekk dan il-leħen jaqra l-kotba tiegħek.",
        "de" to "Hallo! So liest diese Stimme Ihre Bücher vor.",
        "nl" to "Hallo! Zo leest deze stem je boeken voor.",
        "pl" to "Cześć! Tak ten głos czyta twoje książki.",
        "ro" to "Bună! Așa citește această voce cărțile tale.",
        "sk" to "Ahoj! Takto tento hlas číta vaše knihy.",
        "sl" to "Pozdravljeni! Tako ta glas bere vaše knjige.",
        "hu" to "Szia! Így olvassa fel ez a hang a könyveidet.",
        "fi" to "Hei! Näin tämä ääni lukee kirjojasi.",
        "hr" to "Bok! Ovako ovaj glas čita vaše knjige.",
        "cs" to "Ahoj! Takto tento hlas čte vaše knihy.",
        "sv" to "Hej! Så här läser den här rösten dina böcker.",
        "sq" to "Përshëndetje! Kështu i lexon ky zë librat tuaj.",
        "be" to "Прывітанне! Вось так гэты голас чытае вашыя кнігі.",
        "bs" to "Zdravo! Ovako ovaj glas čita vaše knjige.",
        "is" to "Halló! Svona les þessi rödd bækurnar þínar.",
        "ca" to "Hola! Així llegeix aquesta veu els teus llibres.",
        "lb" to "Moien! Esou liest dës Stëmm Är Bicher.",
        "mk" to "Здраво! Вака овој глас ги чита вашите книги.",
        "nb" to "Hei! Slik leser denne stemmen bøkene dine.",
        "ru" to "Здравствуйте! Вот так этот голос читает ваши книги.",
        "sr" to "Здраво! Овако овај глас чита ваше књиге.",
        "tr" to "Merhaba! Bu ses kitaplarınızı böyle okur.",
        "uk" to "Привіт! Ось так цей голос читає ваші книжки.",
        "cnr" to "Zdravo! Ovako ovaj glas čita vaše knjige.",
        "la" to "Salve! Sic haec vox libros tuos legit.",
    )

    fun forLanguage(language: String) = text[BookLanguage.base(language)] ?: text.getValue("en")

    val languages get() = text.keys
}
