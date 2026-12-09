package com.ntmreader.international

import org.mozilla.universalchardet.UniversalDetector
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/**
 * Encoding detection for plain-text books by script: UTF-8 (with or without BOM) and UTF-16 with BOM first, then the
 * legacy code pages that matter for the 44 book languages. Each candidate is scored by how much of the decoded text
 * consists of letters typical for that code page; mojibake is rejected.
 */
internal object TextDecoding {
    /** Code page → characters that are common in its languages and rare as mis-decodings. */
    private val candidates = listOf(
        "windows-1251" to "абвгдежзийклмнопрстуфхцчшщъьюяёіїєўґ",       // Cyrillic
        "windows-1250" to "áčďéěíňóřšťúůýžąćęłńśźżőűâăîşţ",            // Central Europe
        "windows-1252" to "áàâäãåçéèêëíìîïñóòôöõúùûüýÿßæøœ",             // Western
        "windows-1253" to "αβγδεζηθικλμνξοπρσςτυφχψωάέήίόύώϊϋΐΰ",              // Greek
        "windows-1256" to "ابتثجحخدذرزسشصضطظعغفقكلمنهوييءآأؤإئةپچژگکی",  // Arabic, Urdu
        "windows-1257" to "āčēģīķļņšūžąęėįųõäöü",                         // Baltic
    )

    fun decode(bytes: ByteArray): DecodedText {
        bom(bytes)?.let { return check(it) }
        strict(bytes, Charsets.UTF_8)?.let { return check(DecodedText(it, "UTF-8")) }
        val scored = candidates.mapNotNull { (name, letters) ->
            val text = strict(bytes, Charset.forName(name)) ?: return@mapNotNull null
            val language = if (name in LATIN) LanguageDetector.detect(text) else null
            val bonus = if (language != null && LANGUAGES[name]?.contains(language) == true) .2 else 0.0
            DecodedText(text, name.replaceFirstChar { it.uppercaseChar() }) to score(text, letters, name in LATIN) + bonus
        }.toMutableList()
        strict(bytes, Charset.forName("GB18030"))?.let { text -> scored += DecodedText(text, "GB18030") to hanScore(text) }
        val best = scored.maxByOrNull { it.second }
        if (best != null && best.second > .25) return check(best.first)
        val guess = UniversalDetector().apply { handleData(bytes); dataEnd() }.detectedCharset
            ?: fail(R.string.encoding_unknown)
        return check(DecodedText(strict(bytes, Charset.forName(guess)) ?: fail(R.string.encoding_unknown), guess))
    }

    private fun bom(bytes: ByteArray): DecodedText? = when {
        bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte() ->
            strict(bytes.copyOfRange(3, bytes.size), Charsets.UTF_8)?.let { DecodedText(it, "UTF-8 BOM") }
        bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ->
            strict(bytes.copyOfRange(2, bytes.size), Charsets.UTF_16LE)?.let { DecodedText(it, "UTF-16LE") }
        bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() ->
            strict(bytes.copyOfRange(2, bytes.size), Charsets.UTF_16BE)?.let { DecodedText(it, "UTF-16BE") }
        else -> null
    }

    private fun strict(bytes: ByteArray, charset: Charset): String? = try {
        charset.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes)).toString()
    } catch (_: CharacterCodingException) { null }

    /** Latin-script code pages: their languages write most letters in ASCII. */
    private val LATIN = setOf("windows-1250", "windows-1252", "windows-1257")

    /** Languages written with each Latin code page; breaks ties such as French "û" vs Hungarian "ű" for the same byte. */
    private val LANGUAGES = mapOf(
        "windows-1250" to setOf("pl", "cs", "sk", "sl", "hr", "bs", "sr", "cnr", "hu", "ro", "sq"),
        "windows-1252" to setOf("en", "fr", "es", "it", "pt", "de", "nl", "da", "nb", "sv", "is", "fi", "ca", "ga", "lb", "id", "la", "mt"),
        "windows-1257" to setOf("lt", "lv", "et"),
    )

    /**
     * Share of non-ASCII letters that are typical for the code page, weighted by how many non-ASCII letters exist.
     * Text that a Latin code page turns into mostly accented letters is another script read wrongly (Greek as "Ýíáí").
     */
    private fun score(text: String, typical: String, latin: Boolean): Double {
        val sample = text.take(200_000)
        val nonAscii = sample.filter { it.code > 127 && it.isLetter() }
        if (nonAscii.isEmpty()) return 0.0
        val good = nonAscii.count { it.lowercaseChar() in typical }
        val odd = sample.count { it.code in 0x80..0x9F || it == '�' } + sample.count { it in "ÐÑÃÂ" } / 3
        val accented = nonAscii.length.toDouble() / sample.count(Char::isLetter)
        // A Cyrillic, Greek or Arabic letter glued to ASCII letters ("krуl") is Latin text read with the wrong page.
        val mixed = sample.indices.count { i ->
            sample[i].code > 127 && sample[i].isLetter() &&
                (sample.getOrNull(i - 1)?.let { it in 'a'..'z' || it in 'A'..'Z' } == true ||
                    sample.getOrNull(i + 1)?.let { it in 'a'..'z' || it in 'A'..'Z' } == true)
        }.toDouble() / nonAscii.length
        val implausible = if (latin) (accented - .35).coerceAtLeast(0.0) * 2 else mixed * 2
        return good.toDouble() / nonAscii.length - odd.toDouble() / nonAscii.length - implausible
    }

    private fun hanScore(text: String): Double {
        val sample = text.take(100_000)
        val letters = sample.count(Char::isLetter).coerceAtLeast(1)
        return sample.count { it.code in 0x4E00..0x9FFF }.toDouble() / letters * 1.1
    }

    /** Rejects text that still looks like mis-decoded bytes (e.g. UTF-8 read as cp1251: "Р°Р±"). */
    private fun check(decoded: DecodedText): DecodedText {
        val text = decoded.value
        val invalid = text.count { it == '�' || it == '\u0000' }
        val letters = text.count(Char::isLetter)
        val mojibake = Regex("""[РС][^\sА-Яа-я\p{Punct}]|Ã[\u0080-¿]|Ð[\u0080-¿]""").allMatches(text.take(200_000)).size
        ensure(invalid == 0 && (letters < 20 || mojibake * 6 < letters), R.string.text_garbled)
        return decoded
    }
}
