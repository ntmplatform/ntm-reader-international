package com.ntmreader.international

/** Book languages (BCP-47). Independent of the interface language. */
internal object BookLanguage {
    /** The 44 supported book languages; "nb" is Norwegian Bokmål, "cnr" Montenegrin (Latin script). */
    val ALL = listOf("en", "zh", "hi", "es", "ar", "fr", "bn", "pt", "id", "ur", "bg", "el", "da", "et", "ga", "it", "lv",
        "lt", "mt", "de", "nl", "pl", "ro", "sk", "sl", "hu", "fi", "hr", "cs", "sv", "sq", "be", "bs", "is", "ca", "lb", "mk",
        "nb", "ru", "sr", "tr", "uk", "cnr", "la")

    /** The language name in that language ("Deutsch", "Български"); "" (multilingual) stays empty. */
    fun endonym(code: String): String {
        if (code.isBlank()) return ""
        val base = base(code)
        val ui = AppLanguage.ALL.firstOrNull { BookLanguage.base(it.tag) == base && (base != "sr" || it.tag == "sr-Cyrl") }
        return when (base) {
            "sr" -> "Српски / Srpski"
            "zh" -> "中文"
            else -> ui?.endonym ?: java.util.Locale.forLanguageTag(base).let { it.getDisplayLanguage(it) }.ifBlank { base }
        }
    }

    /** The book language that matches the interface language, used before a book's own language is known. */
    fun forInterface(context: android.content.Context): String =
        base(AppLanguage.current(context)).let { if (it in ALL) it else "en" }

    /** Settings key of the pronunciation dictionary; Bulgarian keeps the key used by NTM Reader. */
    fun dictionaryKey(language: String) = if (base(language) == "bg") "dictionary" else "dictionary:${base(language)}"

    /** "pt-BR" → "pt", "sr-Latn" → "sr", "no"/"nn" → "nb", "in" → "id", "zh-Hans" → "zh". */
    fun base(tag: String): String {
        val language = tag.replace('_', '-').substringBefore('-').lowercase()
        return when (language) {
            "no", "nn" -> "nb"
            "in" -> "id"
            "iw" -> "he"
            else -> language
        }
    }
}
