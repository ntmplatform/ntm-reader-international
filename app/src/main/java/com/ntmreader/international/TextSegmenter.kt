package com.ntmreader.international

import java.text.BreakIterator
import java.util.Locale

/**
 * Language module: sentence splitting and chunking per book language. Bulgarian keeps its own tuned module
 * ([BulgarianText]); every other language uses the ICU sentence BreakIterator for the book locale
 * (java.text.BreakIterator is ICU-backed on Android) plus abbreviation lists for the main languages.
 */
internal object TextSegmenter {
    private val abbreviations: Map<String, Set<String>> = mapOf(
        "en" to "mr mrs ms dr prof st jr sr vs etc e.g i.e no fig vol p pp ch ed inc ltd co mt gen col capt lt rev".split(' ').toSet(),
        "de" to "z.b d.h u.a usw bzw ca dr prof nr s vgl evtl ggf inkl str abs bd hr fr".split(' ').toSet(),
        "fr" to "m mm mme mlle dr p ex etc cf av apr st ste chap vol".split(' ').toSet(),
        "es" to "sr sra srta dr dra d da ud uds etc p ej pág cap vol núm av".split(' ').toSet(),
        "it" to "sig sig.ra dott prof ecc es pag cap vol n s".split(' ').toSet(),
        "pt" to "sr sra dr dra prof etc ex pág cap vol n av".split(' ').toSet(),
        "ru" to "г гг т.е т.д т.п др стр рис им ул д проф акад".split(' ').toSet(),
        "pl" to "np itd itp tzn dr prof ul str r w ok godz".split(' ').toSet(),
        "nl" to "dhr mevr dr prof bijv blz enz nr ca d.w.z".split(' ').toSet(),
    )

    private val PARAGRAPH = Regex("""\n[\p{Zs}\t]*\n""")

    fun isBulgarian(language: String) = BookLanguage.base(language) == "bg" || language.isBlank()

    fun sentences(text: String, language: String): List<SpeechSpan> {
        if (isBulgarian(language)) return BulgarianText.sentences(text)
        val base = BookLanguage.base(language)
        val iterator = BreakIterator.getSentenceInstance(Locale.forLanguageTag(if (base == "cnr") "sr-Latn" else base))
        val known = abbreviations[base].orEmpty()
        val result = mutableListOf<SpeechSpan>()
        // Paragraphs never share a sentence.
        var paragraphStart = 0
        for (match in PARAGRAPH.allMatches(text).map { it.first.first } + text.length) {
            val paragraph = text.substring(paragraphStart, match)
            iterator.setText(paragraph)
            var start = iterator.first()
            var pending = -1
            var end = iterator.next()
            while (end != BreakIterator.DONE) {
                val piece = paragraph.substring(start, end).trimEnd()
                val lastWord = piece.substringAfterLast(' ').trimEnd('.').lowercase().trimStart('(', '"', '«', '„', '“')
                val abbreviation = piece.endsWith('.') && (lastWord in known || (lastWord.length == 1 && lastWord[0].isLetter()))
                if (abbreviation && end < paragraph.length) { if (pending < 0) pending = start; start = end; end = iterator.next(); continue }
                val from = if (pending >= 0) pending else start
                add(result, text, paragraphStart + from, paragraphStart + end)
                pending = -1
                start = end
                end = iterator.next()
            }
            if (pending >= 0) add(result, text, paragraphStart + pending, paragraphStart + paragraph.length)
            paragraphStart = match
        }
        return result
    }

    private fun add(result: MutableList<SpeechSpan>, text: String, from: Int, to: Int) {
        val raw = text.substring(from, to)
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val offset = from + raw.indexOf(trimmed)
        result += SpeechSpan(offset, offset + trimmed.length, trimmed)
    }

    /** Groups sentences into chunks within the engine's character and UTF-8 byte limits. */
    fun chunks(text: String, language: String, characterLimit: Int, byteLimit: Int): List<SpeechSpan> {
        if (isBulgarian(language)) return BulgarianText.chunks(text, characterLimit, byteLimit)
        val result = mutableListOf<SpeechSpan>()
        var group: SpeechSpan? = null
        var members = 0
        fun fits(value: String) = value.length <= characterLimit && value.toByteArray().size <= byteLimit
        for (sentence in sentences(text, language)) {
            for (piece in split(text, sentence, characterLimit, byteLimit)) {
                val current = group
                val joined = current?.let { text.substring(it.start, piece.end) }
                if (current != null && joined != null && members < 3 && fits(joined) &&
                    !text.substring(current.end, piece.start).contains("\n\n")) {
                    group = SpeechSpan(current.start, piece.end, joined); members++
                } else {
                    current?.let(result::add)
                    group = piece; members = 1
                }
            }
        }
        group?.let(result::add)
        return result
    }

    /** Splits an over-long sentence at spaces (or anywhere, for scripts without spaces). */
    private fun split(text: String, sentence: SpeechSpan, characterLimit: Int, byteLimit: Int): List<SpeechSpan> {
        if (sentence.text.length <= characterLimit && sentence.text.toByteArray().size <= byteLimit) return listOf(sentence)
        val pieces = mutableListOf<SpeechSpan>()
        var start = sentence.start
        while (start < sentence.end) {
            var end = start
            var bytes = 0
            while (end < sentence.end) {
                val cp = text.codePointAt(end)
                val size = String(Character.toChars(cp)).toByteArray().size
                if (end + Character.charCount(cp) - start > characterLimit || bytes + size > byteLimit) break
                bytes += size
                end += Character.charCount(cp)
            }
            if (end < sentence.end) text.lastIndexOf(' ', end).takeIf { it > start + 10 }?.let { end = it }
            if (end <= start) end = minOf(sentence.end, start + 1)
            val piece = text.substring(start, end)
            val trimmed = piece.trim()
            if (trimmed.isNotEmpty()) {
                val offset = start + piece.indexOf(trimmed)
                pieces += SpeechSpan(offset, offset + trimmed.length, trimmed)
            }
            start = end
        }
        return pieces
    }

    fun locate(spans: List<SpeechSpan>, position: Int): Int = BulgarianText.locate(spans, position)
}
