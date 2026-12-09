package com.ntmreader.international

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Synthesis per language. The bundled eSpeak voices always run (no network). Downloadable voices run only with
 * `-e voices <list>`: a comma-separated list of book languages, or "all" (downloads the best voice per available engine and language).
 */
@RunWith(AndroidJUnit4::class)
class VoiceDeviceTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext.app

    @Before
    fun clearPreviousTestAudio() {
        app.library.audioDir("voice-device-test").deleteRecursively()
    }

    private suspend fun speak(voice: CatalogVoice) {
        Log.i("NTMVoiceTest", "Synthesizing ${voice.language}/${voice.id}")
        val audio = app.cache.obtain("voice-device-test", app.speech.offline,
            SpeechInput(SampleSentences.forLanguage(voice.language), voice.id, 1.0, language = voice.language), "voice-test")
        assertTrue("${voice.id}: ${audio.duration} ms", audio.duration in 500L..30_000L)
        assertTrue("${voice.id}: empty audio", audio.file.length() > 44)
    }

    @Test
    fun bundledEspeakVoicesSpeakTheirLanguages() = runBlocking {
        val voices = VoiceCatalog.all(app).filter { it.engine == "espeak" }
        assertTrue(voices.isNotEmpty())
        try { voices.forEach { speak(it) } } finally { app.library.audioDir("voice-device-test").deleteRecursively() }
    }

    @Test
    fun downloadsAndSpeaksEachAvailableEngineForSelectedLanguages() = runBlocking {
        val argument = InstrumentationRegistry.getArguments().getString("voices").orEmpty()
        assumeTrue(argument.isNotBlank())
        val languages = if (argument == "all") BookLanguage.ALL else argument.split(',').map(String::trim)
        val catalog = VoiceCatalog.all(app)
        val offline = app.speech.offline
        val voices = languages.flatMap { language ->
            VoiceCatalog.forLanguage(catalog, language)
                .filter { it.engine in setOf("piper", "kokoro", "coqui") }
                .distinctBy { it.engine }
        }
        try {
            // Piper installs shared phonemizer data on its first download. Set it up before downloading distinct models in parallel.
            voices.firstOrNull { it.engine == "piper" }?.let { offline.download(it) }
            val downloads = voices.filterNot(offline::installed).distinctBy { voice ->
                if (voice.engine == "kokoro") voice.files.first().url else voice.id
            }
            for (batch in downloads.chunked(6)) {
                coroutineScope {
                    batch.map { voice -> async { OfflineVoices(app).download(voice) } }.awaitAll()
                }
            }
            for (voice in voices) {
                assertTrue(voice.id, offline.installed(voice))
                speak(voice)
            }
        } finally { app.library.audioDir("voice-device-test").deleteRecursively() }
    }
}
