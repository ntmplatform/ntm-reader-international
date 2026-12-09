package com.ntmreader.international

import org.junit.Assert.*
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import java.nio.charset.Charset
import javax.xml.parsers.DocumentBuilderFactory

/** Part G of the specification: interface languages, book languages, encodings, voices and catalogs. */
class InternationalTest {
    private val res = File("src/main/res")
    private fun resource(name: String) = requireNotNull(javaClass.classLoader?.getResourceAsStream(name)) { name }
    private fun bytes(name: String) = resource(name).use { it.readBytes() }

    /** Resource folder of an interface language tag (AppLanguage.ALL). */
    private fun folder(tag: String) = when {
        tag == "en" -> "values"
        tag == "id" -> "values-in"
        '-' in tag || tag.length == 3 || tag == "la" -> "values-b+" + tag.replace('-', '+')
        else -> "values-$tag"
    }

    private val placeholder = Regex("""%(\d+\$)?[sdf]|\{[a-z]+\}""")

    private data class Strings(val strings: Map<String, String>, val plurals: Map<String, Map<String, String>>)

    private fun read(file: File): Strings {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val strings = mutableMapOf<String, String>()
        val plurals = mutableMapOf<String, Map<String, String>>()
        val nodes = document.documentElement.childNodes
        for (i in 0 until nodes.length) {
            val node = nodes.item(i) as? Element ?: continue
            if (node.getAttribute("translatable") == "false") continue
            when (node.tagName) {
                "string" -> strings[node.getAttribute("name")] = node.textContent
                "plurals" -> plurals[node.getAttribute("name")] = (0 until node.childNodes.length)
                    .mapNotNull { node.childNodes.item(it) as? Element }.associate { it.getAttribute("quantity") to it.textContent }
            }
        }
        return Strings(strings, plurals)
    }

    private fun placeholders(text: String) = placeholder.findAll(text.replace("%%", "")).map { it.value }.sorted().toList()

    @Test
    fun everyInterfaceLanguageHasCompleteTranslationsWithTheSamePlaceholders() {
        val source = read(File(res, "values/strings.xml"))
        assertTrue(source.strings.size > 300)
        assertEquals(45, AppLanguage.ALL.size)
        val problems = mutableListOf<String>()
        for (language in AppLanguage.ALL.filter { it.tag != "en" }) {
            val file = File(res, folder(language.tag) + "/strings.xml")
            if (!file.exists()) { problems += "${language.tag}: missing $file"; continue }
            val translated = read(file)
            (source.strings.keys - translated.strings.keys).takeIf { it.isNotEmpty() }?.let { problems += "${language.tag}: missing $it" }
            (translated.strings.keys - source.strings.keys).takeIf { it.isNotEmpty() }?.let { problems += "${language.tag}: extra $it" }
            for ((key, text) in translated.strings) {
                val english = source.strings[key] ?: continue
                if (placeholders(english) != placeholders(text)) problems += "${language.tag}/$key: ${placeholders(text)} ≠ ${placeholders(english)}"
                if (text.isBlank()) problems += "${language.tag}/$key: empty"
            }
            for ((key, forms) in source.plurals) {
                val other = translated.plurals[key]?.get("other")
                if (other == null) problems += "${language.tag}/$key: no 'other' plural"
                else if (placeholders(other) != placeholders(forms.getValue("other"))) problems += "${language.tag}/$key: plural placeholders"
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun localeConfigListsExactlyTheInterfaceLanguages() {
        val config = File(res, "xml/locales_config.xml").readText()
        val tags = Regex("""android:name="([^"]+)"""").findAll(config).map { it.groupValues[1] }.toList()
        assertEquals(AppLanguage.ALL.map { it.tag }.sorted(), tags.sorted())
        assertEquals(setOf("ar", "ur"), AppLanguage.ALL.filter { it.rtl }.map { it.tag }.toSet())
    }

    @Test
    fun bookLanguagesNormaliseAndHaveSamples() {
        assertEquals(44, BookLanguage.ALL.size)
        assertEquals("pt", BookLanguage.base("pt-BR"))
        assertEquals("sr", BookLanguage.base("sr-Latn"))
        assertEquals("nb", BookLanguage.base("no"))
        assertEquals("nb", BookLanguage.base("nn_NO"))
        assertEquals("id", BookLanguage.base("in"))
        assertEquals("zh", BookLanguage.base("zh-Hans"))
        assertEquals("dictionary", BookLanguage.dictionaryKey("bg"))
        assertEquals("dictionary:de", BookLanguage.dictionaryKey("de-AT"))
        assertEquals(BookLanguage.ALL.toSet(), SampleSentences.languages)
    }

    @Test
    fun detectsBookLanguageFromText() {
        val samples = mapOf(
            "en" to "It was the best of times, it was the worst of times, and the people of the town were not sure which of the two they had.",
            "de" to "Es war einmal ein König, der hatte eine Tochter, die war so schön, dass die Sonne sich wunderte, wenn sie ihr ins Gesicht schien.",
            "fr" to "Il était une fois une petite fille de village, la plus jolie qu'on eût su voir; sa mère en était folle, et sa mère-grand plus folle encore.",
            "es" to "En un lugar de la Mancha, de cuyo nombre no quiero acordarme, no ha mucho tiempo que vivía un hidalgo de los de lanza en astillero.",
            "it" to "Nel mezzo del cammin di nostra vita mi ritrovai per una selva oscura, che la diritta via era smarrita, e questo non è per me.",
            "pl" to "Litwo, ojczyzno moja! Ty jesteś jak zdrowie. Ile cię trzeba cenić, ten tylko się dowie, kto cię stracił, a to jest prawda.",
            "hu" to "Egy faluban élt egy szegény ember, és annak volt egy fia, aki nem akart semmit sem csinálni, csak ült a kemence mellett, de ez volt az élete.",
            "ru" to "Все счастливые семьи похожи друг на друга, каждая несчастливая семья несчастлива по-своему. Все смешалось в доме Облонских, и он не знал что делать.",
            "uk" to "Була собі колись бідна вдова, і мала вона сина, який дуже любив читати книжки. Він ходив до школи і там вчився, та все було добре.",
            "bg" to "Имало едно време един цар, който имал трима сина. Най-малкият от тях бил много умен и всички в царството го обичали, защото той бил добър.",
            "el" to "Μια φορά κι έναν καιρό ζούσε ένας βασιλιάς που είχε τρεις γιους. Ο μικρότερος ήταν πολύ έξυπνος και όλοι τον αγαπούσαν.",
            "ar" to "كان يا ما كان في قديم الزمان ملك له ثلاثة أبناء، وكان أصغرهم ذكيا جدا ويحبه الجميع في المملكة لأنه كان طيب القلب.",
            "ur" to "ایک دفعہ کا ذکر ہے کہ ایک بادشاہ کے تین بیٹے تھے۔ سب سے چھوٹا بیٹا بہت ہوشیار تھا اور سب لوگ اس سے محبت کرتے تھے۔",
            "zh" to "从前有一个国王，他有三个儿子。最小的儿子非常聪明，王国里的每个人都很喜欢他，因为他心地善良，总是帮助别人。",
            "hi" to "एक समय की बात है, एक राजा के तीन बेटे थे। सबसे छोटा बेटा बहुत होशियार था और राज्य में सभी लोग उससे प्यार करते थे।",
            "tr" to "Bir varmış bir yokmuş, çok eski zamanlarda bir padişah varmış. Bu padişahın üç oğlu varmış ve en küçüğü çok akıllı bir çocukmuş.",
        )
        for ((language, text) in samples) assertEquals(text, language, LanguageDetector.detect(text))
        assertNull(LanguageDetector.detect("OK"))
    }

    @Test
    fun decodesLegacyEncodingsPerScript() {
        val samples = listOf(
            "windows-1251" to "Имало едно време един цар, който имал трима сина и живеел в голям дворец край морето.",
            "windows-1253" to "Μια φορά κι έναν καιρό ζούσε ένας βασιλιάς που είχε τρεις γιους και ένα μεγάλο παλάτι.",
            "windows-1250" to "Dawno, dawno temu żył sobie król, który miał trzech synów. Najmłodszy był bardzo mądry i łaskawy.",
            "windows-1252" to "Il était une fois une petite fille de village, la plus jolie qu'on eût su voir; sa mère en était folle.",
            "windows-1256" to "كان يا ما كان في قديم الزمان ملك له ثلاثة أبناء، وكان أصغرهم ذكيا جدا ويحبه الجميع.",
            "GB18030" to "从前有一个国王，他有三个儿子。最小的儿子非常聪明，王国里的每个人都很喜欢他。",
        )
        for ((charset, text) in samples) {
            val decoded = TextDecoding.decode(text.toByteArray(Charset.forName(charset)))
            assertEquals(charset, text, decoded.value)
            assertEquals(charset, charset.lowercase(), decoded.encoding.lowercase())
        }
        val utf8 = "Ελληνικά, Русский, العربية — UTF-8"
        assertEquals(utf8, TextDecoding.decode(utf8.toByteArray()).value)
        assertEquals("UTF-8 BOM", TextDecoding.decode(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + utf8.toByteArray()).encoding)
    }

    @Test
    fun splitsSentencesWithoutBreakingAtAbbreviations() {
        val text = "Mr. Smith went to Washington. He arrived at 5 p.m. on Monday! Did he stay?"
        val sentences = TextSegmenter.sentences(text, "en").map { it.text.trim() }
        assertEquals(listOf("Mr. Smith went to Washington.", "He arrived at 5 p.m. on Monday!", "Did he stay?"), sentences)
        val long = "Das ist ein Satz. ".repeat(200)
        val chunks = TextSegmenter.chunks(long, "de", 300, 900)
        assertTrue(chunks.size > 1)
        assertTrue(chunks.all { it.text.length <= 300 && it.text.toByteArray().size <= 900 })
        assertEquals(long.trim(), chunks.joinToString(" ") { it.text.trim() })
    }

    @Test
    fun voiceCatalogIsLicenseCleanPinnedAndCoversEveryLanguage() {
        val catalog = VoiceCatalog.parse(resource("voices/catalog.json").bufferedReader().readText())
        val voices = catalog.voices
        assertEquals(voices.size, voices.map { it.id }.toSet().size)
        for (voice in voices) {
            assertTrue("${voice.id}: ${voice.license}", voice.license in VoiceCatalog.ALLOWED_LICENSES)
            assertTrue(voice.id, voice.language in BookLanguage.ALL)
            assertTrue(voice.id, voice.attribution.isNotBlank())
            if (voice.engine in setOf("piper", "kokoro", "coqui")) {
                assertTrue(voice.id, voice.files.isNotEmpty())
                for (file in voice.files) {
                    assertTrue(file.url, file.url.startsWith("https://"))
                    assertTrue(file.url, file.sha256.orEmpty().matches(Regex("[0-9a-f]{64}")))
                }
            }
        }
        for ((language, list) in voices.groupBy { it.language })
            assertEquals("ranks of $language", list.size, list.map { it.rank }.toSet().size)
        assertEquals(emptyList<String>(), BookLanguage.ALL.filter { VoiceCatalog.forLanguage(voices, it).isEmpty() })
        for (excluded in listOf("mms", "abair", "edge")) assertTrue(voices.none { excluded in it.id.lowercase() })
    }

    @Test
    fun bestVoiceFollowsRankAndUsability() {
        val catalog = VoiceCatalog.parse(resource("voices/catalog.json").bufferedReader().readText()).voices
        val portuguese = VoiceCatalog.forLanguage(catalog, "pt-BR")
        assertTrue(portuguese.size >= 2)
        assertEquals(portuguese.minBy { it.rank }, VoiceCatalog.best(catalog, "pt-BR"))
        val first = portuguese.first()
        assertEquals(portuguese[1], VoiceCatalog.best(catalog, "pt", usable = { it != first }))
        assertNull(VoiceCatalog.best(catalog, "pt") { false })
        assertEquals("bgmtts", VoiceChoice.engineOf(VoiceCatalog.best(catalog, "bg")!!))
        assertEquals("offline", VoiceChoice.engineOf(VoiceCatalog.best(catalog, "de")!!))
        assertEquals("offline" to "piper-de", VoiceChoice.saved(mapOf("voice:de" to "offline|piper-de"), "de-AT"))
        assertNull(VoiceChoice.saved(mapOf("voice:de" to "|x"), "de"))
        // Montenegrin and Bosnian are read by the closest Croatian voice when they have no own neural voice.
        for (language in listOf("cnr", "bs", "sr")) assertTrue(language, VoiceCatalog.forLanguage(catalog, language).isNotEmpty())
    }

    @Test
    fun opds2NavigationPublicationsAndSearchTemplate() {
        val feed = Opds.parse(bytes("opds/opds2_feed.json"), "https://opds-test.pglaf.org/opds/")
        assertEquals("Project Gutenberg", feed.title)
        assertTrue(feed.entries.any { it.title == "Browse Reading Lists" && it.navigation == "https://opds-test.pglaf.org/opds/bookshelves" })
        assertTrue(feed.entries.any { it.title == "Recently Added" })
        assertTrue(feed.search!!.url.contains("{searchTerms}"))
        val page = Opds.parse(bytes("opds/opds2_publications.json"), "https://opds-test.pglaf.org/opds/search")
        assertTrue(page.next!!.endsWith("page=2"))
        val books = page.entries.filter { it.acquisition.isNotEmpty() }
        assertEquals(3, books.size)
        assertTrue(books.all { it.title.isNotBlank() && it.acquisition.all { link -> link.url.startsWith("https://") } })
        assertTrue(books.any { Opds.preferred(it) != null })
    }

    @Test
    fun opds1CatalogsWithCharsetAndHttpsUpgrade() {
        val mek = Opds.parse(bytes("opds/mek_page.xml"), "https://bookserver.mek.oszk.hu/ujak/0", "UTF-8")
        val book = mek.entries.first()
        assertEquals("Sarokház", book.title)
        assertEquals("Friedrich Gerstäcker", book.authors.first().name)
        assertTrue(Opds.preferred(book)!!.url.endsWith(".epub"))
        val root = Opds.parse(bytes("opds/mek_root.xml"), "https://bookserver.mek.oszk.hu/index.atom", "UTF-8")
        assertEquals("Magyar Elektronikus Könyvtár", root.title)
        assertTrue(root.entries.mapNotNull { it.navigation }.all { it.startsWith("https://bookserver.mek.oszk.hu/") })
        val polish = Opds.parse(bytes("opds/wolnelektury.xml"), "https://wolnelektury.pl/opds/epoch/pozytywizm/")
        assertTrue(polish.entries.isNotEmpty())
        assertTrue(polish.entries.flatMap { it.acquisition }.all { it.url.startsWith("https://") })
    }

    @Test
    fun gutenbergLanguageFeedListsBooksWithPaging() {
        val feed = Opds.parse(bytes("opds/gutenberg_lang.xml"), "https://www.gutenberg.org/ebooks/search.opds/?query=l.de")
        assertEquals(3, feed.entries.size)
        assertEquals("Die Verwandlung (German)", feed.entries.first().title)
        // Search results lead to a per-book feed with the download links.
        assertEquals("https://www.gutenberg.org/ebooks/22367.opds", feed.entries.first().navigation)
        assertEquals("https://www.gutenberg.org/ebooks/search.opds/?query=l.de&start_index=26", feed.next)
        assertTrue(feed.entries.all { it.navigation?.startsWith("https://www.gutenberg.org/") == true || it.acquisition.isNotEmpty() })
    }

    @Test
    fun catalogSwitcherNamesTheMiddleTabAfterTheSelectedCatalog() {
        val file = CatalogLibrary.parse(resource("catalogs/catalogs.json").bufferedReader().readText())
        assertEquals(file.catalogs.size, file.catalogs.map { it.id }.toSet().size)
        assertTrue(file.catalogs.all { it.root.startsWith("https://") })
        assertTrue(file.catalogs.none { listOf("flibusta", "librusec", "z-lib", "coollib").any(it.root.lowercase()::contains) })
        val all = CatalogLibrary.combine(file.catalogs, emptyMap())
        assertEquals("chitanka", CatalogLibrary.selectedIn(all, emptyMap(), "bg").id)
        assertEquals("wolnelektury", CatalogLibrary.selectedIn(all, emptyMap(), "pl").id)
        assertEquals("gutenberg-de", CatalogLibrary.selectedIn(all, emptyMap(), "de").id)
        assertEquals("gutenberg", CatalogLibrary.selectedIn(all, emptyMap(), "en").id)
        // A language without its own catalog falls back to the multilingual Gutenberg catalog.
        assertEquals("gutenberg", CatalogLibrary.selectedIn(all, emptyMap(), "mt").id)
        val chosen = mapOf("catalogSelected" to "mek")
        assertEquals(file.catalogs.first { it.id == "mek" }.name,
            CatalogLibrary.selectedIn(CatalogLibrary.combine(file.catalogs, chosen), chosen, "en").name)
        val renamed = chosen + ("catalogName:mek" to "MEK")
        assertEquals("MEK", CatalogLibrary.selectedIn(CatalogLibrary.combine(file.catalogs, renamed), renamed, "en").name)
        // A hidden selection is ignored.
        val hidden = chosen + ("catalogHidden:mek" to "1")
        assertEquals("gutenberg", CatalogLibrary.selectedIn(CatalogLibrary.combine(file.catalogs, hidden), hidden, "en").id)
        val groups = CatalogLibrary.grouped(all.filterNot { it.hidden }, "pl")
        assertEquals("pl", groups.first().first)
    }
}
