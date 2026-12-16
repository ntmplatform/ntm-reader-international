package com.ntmreader.international

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Seeds one new synthetic book only when explicitly requested on a dedicated test install.
 * Start MainActivity with com.ntmreader.international.BOOK and com.ntmreader.international.PLAY after this runner exits.
 * Keeping instrumentation outside playback avoids artificially raising process priority.
 */
@RunWith(AndroidJUnit4::class)
class PlaybackFixtureTest {
    @Test
    fun seed() = runBlocking<Unit> {
        val args = InstrumentationRegistry.getArguments()
        val id = args.getString("fixture").orEmpty()
        assumeTrue(id.matches(Regex("qa-[a-z0-9-]{1,48}")))
        val app = InstrumentationRegistry.getInstrumentation().targetContext.app
        val engine = args.getString("engine") ?: "bgmtts"
        val lang = args.getString("lang") ?: if (engine == "offline") "mk" else "bg"
        val voice = when (engine) {
            "bgmtts" -> "woman"
            "system" -> app.speech.engine("system", emptyMap()).voices(lang).first().id
            "offline" -> {
                val requested = args.getString("voice") ?: "espeak-mk"
                app.speech.offline.voice(requested)?.let { catalog ->
                    if (!app.speech.offline.installed(catalog)) app.speech.offline.download(catalog)
                }
                requested
            }
            else -> error("Unsupported test engine")
        }
        val text = buildString {
            for (part in 1..400) {
                if (part % 20 == 1) appendLine(if (lang == "en") "Chapter ${1 + part / 20}." else "Глава ${1 + part / 20}.")
                if (lang == "en") {
                    appendLine("Path number $part runs beside the river. Far above the treetops two birds are flying.")
                    appendLine("Where do they go? Today we will follow them to the old bridge and listen to the leaves.")
                    appendLine()
                    continue
                }
                if (engine == "offline") {
                    appendLine("На брегот на реката има стара куќа. Денес ќе одиме таму да ги видиме птиците.")
                    appendLine()
                    continue
                }
                appendLine("Пътека номер $part минава край реката. Далеч над върховете на дърветата прелитат две птици.")
                appendLine("Къде отлитат те? Днес ще ги последваме до стария мост и ще послушаме как шумят листата.")
                appendLine()
            }
        }
        val extracted = BookExtraction.fromPlain(text)
        val file = app.library.textFile(id)
        check(app.library.dao.get(id) == null && file.parentFile!!.mkdirs())
        file.writeText(extracted.text)
        val book = Book(id, "QA $id", "$id.txt", id, file.absolutePath, "txt",
            extraction = "READY", characters = extracted.text.length,
            chapters = LibraryRepository.encodeChapters(extracted.chapters),
            engine = engine, voice = voice, language = lang)
        app.library.dao.insert(book)
        check(app.library.dao.get(id) == book && file.readText() == extracted.text)
    }
}