package com.ntmreader.international

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.*
import java.io.File
import java.util.UUID

internal data class CatalogPage(
    val feed: Opds.Feed? = null,
    val trail: List<Pair<String, String>> = emptyList(),
    val loading: Boolean = false,
    val issue: String = "",
    val challenge: String = "",
    val search: String = "",
    val suggestions: String = "",
    val hints: List<String> = emptyList(),
    val catalogId: String = "",
    val charset: String? = null,
)

internal data class CatalogDownloadPrompt(val title: String, val browserUrl: String, val canRetry: Boolean)

internal class ReaderViewModel(application: Application) : AndroidViewModel(application) {
    val app = application as KrasimiraApp
    private val work = WorkManager.getInstance(app)
    val prefs = app.settings.values.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val books = app.library.books.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val playback = app.playback
    val selected = MutableStateFlow<String?>(null)
    val info = MutableStateFlow("")
    val duplicate = MutableStateFlow<Book?>(null)
    val importing = MutableStateFlow("")
    val error = MutableStateFlow("")
    val download = MutableStateFlow<UUID?>(null)
    val downloadState = MutableStateFlow<WorkInfo?>(null)
    val catalog = MutableStateFlow(CatalogPage())
    private var catalogJob: Job? = null
    private var searching: Job? = null
    private var catalogRetry: (() -> Unit)? = null
    val downloadPrompt = MutableStateFlow<CatalogDownloadPrompt?>(null)
    private var downloadRetry: (() -> Unit)? = null
    private var downloadJob: Job? = null
    private var preview: android.media.MediaPlayer? = null
    val offlineProgress = MutableStateFlow("")
    private var offlineJob: Job? = null

    fun insert(uris: List<Uri>) {
        if (uris.isEmpty() || importing.value.isNotBlank()) return
        if (uris.size > 10) { error.value = app.text(R.string.too_many_files, Incoming.LIMIT); return }
        viewModelScope.launch {
            importing.value = app.text(R.string.adding)
            try {
                for ((i, uri) in uris.withIndex()) {
                    try {
                        val item = app.library.fromUri(uri) { done, total ->
                            val percent = if (total > 0) " • ${done * 100 / total}%" else ""
                            importing.value = app.text(R.string.adding_progress, i + 1, uris.size, percent)
                        }
                        if (item.duplicate) duplicate.value = item.book
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) { error.value = app.describe(e, R.string.file_not_added) }
                }
            } finally { importing.value = "" }
        }
    }

    val watchedFiles = app.database.seen().offered().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val brokenFolders = MutableStateFlow<List<String>>(emptyList())
    private var scanJob: Job? = null
    private var lastScan = 0L

    fun scanFolders(force: Boolean = false) {
        if (scanJob?.isActive == true || !force && System.currentTimeMillis() - lastScan < 10_000) return
        lastScan = System.currentTimeMillis()
        scanJob = viewModelScope.launch {
            try { brokenFolders.value = app.watcher.scan().second }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { }
        }
    }

    fun chooseFolder(tree: Uri) = operation {
        withContext(Dispatchers.IO) { app.watcher.add(tree) }
        for (lost in brokenFolders.value - tree.toString()) app.watcher.remove(lost)
        brokenFolders.value = emptyList()
        info.value = app.text(R.string.folder_watched)
        scanFolders(true)
    }

    fun removeFolder(tree: String) = operation {
        app.watcher.remove(tree)
        brokenFolders.value = brokenFolders.value - tree
    }

    fun skipWatched(uris: Collection<String>) = operation {
        for (uri in uris) app.database.seen().decide(uri, "SKIPPED")
    }

    fun importWatched(uris: Collection<String>) {
        if (uris.isEmpty() || importing.value.isNotBlank()) return
        if (uris.size > Incoming.LIMIT) { error.value = app.text(R.string.too_many_files, Incoming.LIMIT); return }
        viewModelScope.launch {
            val problems = mutableListOf<String>()
            try {
                for ((i, uri) in uris.withIndex()) {
                    val name = watchedFiles.value.firstOrNull { it.uri == uri }?.name ?: app.text(R.string.file_number, i + 1)
                    try {
                        val item = app.incoming.import(Uri.parse(uri)) { done, total ->
                            val percent = if (total > 0) " • ${done * 100 / total}%" else ""
                            importing.value = app.text(R.string.adding_progress, i + 1, uris.size, percent)
                        }
                        app.database.seen().decide(uri, "IMPORTED", item.book.hash)
                        if (item.duplicate && uris.size == 1) duplicate.value = item.book
                    } catch (e: CancellationException) { throw e }
                    catch (e: SecurityException) { problems += "$name: ${app.text(R.string.folder_revoked)}"; scanFolders(true) }
                    catch (e: Exception) {
                        app.database.seen().decide(uri, "FAILED")
                        problems += "$name: ${app.describe(e, R.string.file_not_added)}"
                    }
                }
            } finally { importing.value = "" }
            if (problems.isNotEmpty()) error.value = problems.joinToString("\n")
            else info.value = app.text(R.string.books_added_preparing)
        }
    }

    fun openId(id: String, play: Boolean) = operation {
        val book = app.library.dao.get(id) ?: return@operation
        selected.value = book.id
        if (!play) return@operation
        val ready = withTimeoutOrNull(120_000) { books.first { list -> list.any { it.id == id && it.extraction != "PENDING" } } }
        val current = ready?.firstOrNull { it.id == id }
        if (current?.extraction == "READY" && selected.value == id) player("open", id)
    }

    fun open(book: Book, play: Boolean = false) {
        selected.value = book.id
        if (play && book.extraction == "READY") player("open", book.id)
    }

    fun player(action: String, id: String = "", value: Long = 0, speed: Float = 1f) =
        PlaybackService.command(app, action, id, value, speed)

    fun resumeFromTimer(event: SleepResume, minutes: Long) {
        selected.value = event.bookId
        PlaybackService.resume(app, event, minutes)
    }

    fun remove(ids: Set<String>) = operation {
        if (playback.value.bookId in ids && playback.value.active) {
            player("stop")
            withTimeoutOrNull(4000) { playback.first { !it.active } }
        }
        for (id in ids) app.library.delete(id)
        if (selected.value in ids) selected.value = null
    }
    fun mark(book: Book, finished: Boolean) = operation {
        app.library.dao.status(book.id, if (finished) "FINISHED" else if (book.lastPlayedAt > 0) "LISTENING" else "NEW")
    }
    fun set(key: String, value: String) = operation { app.settings.set(key, value) }
    fun setFields(values: Map<String, String>) = operation { for ((key, value) in values) app.settings.set(key, value) }
    fun secret(key: String, value: String) = operation { withContext(Dispatchers.IO) { app.secrets.set(key, value) } }
    suspend fun savedSecret(key: String) = withContext(Dispatchers.IO) { runCatching { app.secrets.get(key) }.getOrDefault("") }

    suspend fun voices(id: String, language: String) = withContext(Dispatchers.IO) {
        app.speech.engine(id, app.settings.all()).voices(language)
    }
    fun test(id: String, key: String, values: Map<String, String>) = operation {
        withContext(Dispatchers.IO) { app.secrets.set(id, key) }
        for ((keyName, value) in values) app.settings.set(keyName, value)
        val engine = app.speech.engine(id, app.settings.all())
        val language = BookLanguage.forInterface(app)
        val voices = engine.voices(language)
        if (id == "custom") {
            val voice = voices.first().id
            app.cache.obtain("preview", engine, SpeechInput(SampleSentences.forLanguage(language), voice, 1.0, language = language), "custom-test")
        }
        val quota = engine.quota()
        info.value = if (quota != null) app.text(R.string.connection_works_quota, voices.size, quota.toString()) else app.text(R.string.connection_works, voices.size)
    }

    /** Speed chosen while the book is not playing; the service applies it on the next open. */
    fun setSpeed(book: Book, speed: Float) = operation { app.library.dao.voice(book.id, book.engine, book.voice, speed.coerceIn(.75f, 2f)) }

    /** New default voice for a language; a book in that language that is playing right now switches to it at once. */
    fun setDefaultVoice(engine: String, voice: String, language: String) = operation {
        app.settings.set(VoiceChoice.defaultKey(language), "$engine|$voice")
        val state = playback.value
        val current = if (state.active) app.library.dao.get(state.bookId) else null
        val sameLanguage = current != null && BookLanguage.base(current.language.ifBlank { BookLanguage.forInterface(app) }) == BookLanguage.base(language)
        if (current != null && sameLanguage && (current.engine != engine || current.voice != voice)) {
            app.library.dao.voice(current.id, engine, voice, current.speed)
            player("voice")
        }
    }

    fun updateVoice(book: Book, engine: String, voice: String) = operation {
        app.library.dao.voice(book.id, engine, voice, book.speed)
        if (playback.value.active && playback.value.bookId == book.id) player("voice")
    }

    /** Changes a book's language; its voice goes back to the automatic choice for the new language. */
    fun setBookLanguage(book: Book, language: String) = operation {
        app.library.dao.overrideLanguage(book.id, language)
        if (playback.value.active && playback.value.bookId == book.id) player("voice")
    }

    fun preview(engine: String, voice: String, language: String) = operation {
        importing.value = app.text(R.string.preparing_sample)
        try {
            val selected = app.speech.engine(engine, app.settings.all())
            val sample = app.cache.obtain("preview", selected, SpeechInput(SampleSentences.forLanguage(language), voice, 1.0, language = language),
                GlasBgModel.REVISION)
            preview?.release()
            preview = android.media.MediaPlayer().apply {
                setDataSource(sample.file.path)
                setOnPreparedListener { it.start() }
                setOnCompletionListener { it.release(); if (preview === it) preview = null }
                setOnErrorListener { media, _, _ -> media.release(); if (preview === media) preview = null; true }
                prepareAsync()
            }
        } finally { importing.value = "" }
    }

    /** Downloads a catalog voice, verified by SHA-256, with progress in the strip under the top bar. */
    fun installVoice(voiceId: String, done: () -> Unit = {}) = operation {
        val voice = app.speech.offline.voice(voiceId) ?: fail(R.string.voice_unavailable)
        importing.value = app.text(R.string.downloading_voice)
        try {
            app.speech.offline.download(voice) { bytes, total ->
                importing.value = app.text(R.string.downloading_voice_progress, voice.name,
                    if (total > 0) (bytes * 100 / total).toInt() else 0, megabytes(total))
            }
            info.value = app.text(R.string.voice_downloaded)
            done()
        } finally { importing.value = "" }
    }

    fun deleteModel(id: String, done: () -> Unit) = operation { app.speech.offline.delete(id); done() }

    suspend fun ocrSize(language: String) = withContext(Dispatchers.IO) { runCatching { AndroidExtraction(app).ocrSize(language) }.getOrDefault(0L) }

    fun installOcr(language: String, done: () -> Unit = {}) = operation {
        importing.value = app.text(R.string.downloading_ocr)
        try {
            withContext(Dispatchers.IO) { AndroidExtraction(app).downloadOcr(language) }
            done()
            books.value.filter { it.extraction == "OCR_REQUIRED" }.forEach { app.library.queueExtraction(it.id) }
            info.value = app.text(R.string.ocr_ready)
        } finally { importing.value = "" }
    }

    fun offline(book: Book) {
        offlineJob?.cancel()
        offlineJob = operation {
            val settings = app.settings.all()
            val language = book.language.ifBlank { BookLanguage.forInterface(app) }
            val (engineId, chosen) = VoiceChoice.resolve(app, book, settings)
            val engine = app.speech.engine(engineId, settings)
            val voice = chosen.ifBlank { engine.voices(language).first().id }
            val text = withContext(Dispatchers.IO) { app.library.textFile(book.id).readText() }
            val plan = BookSpeechPlan(text, engine, voice, settings, language)
            val parts = plan.spans
            val quota = engine.quota()
            ensure(quota == null || quota >= parts.sumOf { it.text.length }, R.string.quota_insufficient)
            var bytes = 0L
            try {
                for (index in parts.indices) {
                    offlineProgress.value = app.text(R.string.offline_progress, index + 1, parts.size, (bytes / 1_000_000).toInt())
                    val request = plan.request(index)
                    val audio = app.cache.obtain(book.id, engine, request.speech, plan.signature, request.pauseMs)
                    bytes += audio.file.length()
                }
                info.value = app.text(R.string.offline_done, (bytes / 1_000_000).toInt())
            } finally { offlineProgress.value = "" }
        }
    }
    fun cancelOffline() { offlineJob?.cancel() }

    val checkingCatalog = MutableStateFlow(false)

    /** Checks that the address is an OPDS feed, then appends it to the existing catalogs. */
    fun addCatalog(input: String, done: () -> Unit) {
        val url = Opds.catalogUrl(input)
        if (url == null) { error.value = app.text(R.string.catalog_url_invalid); return }
        val known = CatalogLibrary.all(app, prefs.value)
        known.firstOrNull { it.root == url }?.let { existing ->
            if (existing.hidden) hideCatalog(existing.id, false)
            info.value = app.text(R.string.catalog_exists); done(); return
        }
        val custom = prefs.value["customCatalogs"].orEmpty().lines().filter(String::isNotBlank)
        if (checkingCatalog.value) return
        operation {
            checkingCatalog.value = true
            try {
                val title = withContext(Dispatchers.IO) {
                    try {
                        val feed = app.opds.feed(url)
                        require(feed.entries.isNotEmpty() || feed.title.isNotBlank()) { "not OPDS" }
                        feed.title
                    }
                    catch (e: OpdsFailure) {
                        when (e.kind) {
                            OpdsFailure.Kind.CHALLENGE -> ""
                            OpdsFailure.Kind.OFFLINE -> fail(R.string.site_unreachable)
                            else -> throw e
                        }
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) {
                        fail(R.string.no_opds_here)
                    }
                }
                if (title.isNotBlank()) app.settings.set("catalogTitle:$url", title.trim().take(80))
                app.settings.set("customCatalogs", (custom + url).joinToString("\n"))
                info.value = app.text(R.string.catalog_added, title.ifBlank { CatalogLibrary.hostOf(url) })
                done()
            } finally { checkingCatalog.value = false }
        }
    }

    /** Removes a catalog the user added; built-in ones are hidden instead. */
    fun removeCatalog(id: String) = operation {
        val info = CatalogLibrary.find(app, prefs.value, id) ?: return@operation
        if (!info.custom) { hideCatalog(id, true); return@operation }
        val left = prefs.value["customCatalogs"].orEmpty().lines().filter { it.isNotBlank() && it != info.root }
        app.settings.set("customCatalogs", left.joinToString("\n"))
        reopenIfCurrent(id)
    }

    fun hideCatalog(id: String, hidden: Boolean) = operation {
        val visible = CatalogLibrary.visible(app, prefs.value)
        if (hidden && visible.size <= 1 && visible.first().id == id) { error.value = app.text(R.string.catalog_keep_one); return@operation }
        app.settings.set("catalogHidden:$id", if (hidden) "1" else "0")
        if (hidden) reopenIfCurrent(id)
    }

    fun renameCatalog(id: String, name: String) = operation { app.settings.set("catalogName:$id", name.trim().take(80)) }

    private suspend fun reopenIfCurrent(id: String) {
        if (catalog.value.catalogId != id) return
        app.settings.set("catalogSelected", "")
        openCatalog(CatalogLibrary.selected(app, app.settings.all()).id)
    }

    /** Opens a catalog's root and remembers it as the selected one (the middle tab shows its name). */
    fun openCatalog(id: String) = operation {
        val all = app.settings.all()
        val info = CatalogLibrary.find(app, all, id) ?: CatalogLibrary.selected(app, all)
        app.settings.set("catalogSelected", info.id)
        val key = if (info.auth == "apikey") withContext(Dispatchers.IO) { app.secrets.get("catalogAuth:${info.id}") } else ""
        if (catalog.value.catalogId != info.id || info.id != "chitanka") {
            catalog.value = CatalogPage(catalogId = info.id, charset = info.charset, search = info.search?.takeIf { "{searchTerms}" in it }.orEmpty())
        }
        navigate(info.root.replace("{apiKey}", key), emptyList())
    }

    /** Saves a login (Standard Ebooks: Patrons Circle e-mail) or API key (Bloom) for a catalog. */
    fun setCatalogCredential(id: String, value: String) = operation {
        withContext(Dispatchers.IO) { app.secrets.set("catalogAuth:$id", value.trim()) }
        hideCatalog(id, false)
    }
    fun navigate(url: String, trail: List<Pair<String, String>> = catalog.value.trail) {
        catalogJob?.cancel()
        catalogRetry = { navigate(url, trail) }
        catalogJob = operation {
            val old = catalog.value
            val chitanka = Opds.isChitanka(url)
            catalog.value = old.copy(loading = true, issue = "", challenge = "", hints = emptyList())
            try {
                val (feed, offline) = withContext(Dispatchers.IO) {
                    try { app.opds.feed(url, charset = old.charset) to false }
                    catch (e: OpdsFailure) {
                        if (!chitanka && e.kind != OpdsFailure.Kind.OFFLINE) throw e
                        try { app.opds.feed(url, true, old.charset) to true }
                        catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: Exception) { throw e }
                    }
                }
                val templates = withContext(Dispatchers.IO) {
                    val link = feed.search
                    if (link == null || offline) null to null
                    else if ("opds" in link.type && "{searchTerms}" in link.url) link.url to null
                    else runCatching { app.opds.get(link.url) { response ->
                        response.body?.byteStream()?.use { Opds.searchTemplates(it, response.request.url.toString()) }
                    } }.getOrNull() ?: (null to null)
                }
                catalog.value = CatalogPage(feed, trail + (url to feed.title), issue = if (offline) app.text(if (chitanka) R.string.catalog_saved_page else R.string.offline_cached_page) else "",
                    search = templates.first ?: old.search, suggestions = templates.second ?: feed.suggestion ?: old.suggestions,
                    catalogId = old.catalogId, charset = old.charset)
            } catch (failure: OpdsFailure) {
                catalog.value = old.copy(loading = false, issue = if (chitanka) chitankaUnavailable(old) else app.describe(failure, R.string.catalog_unreadable),
                    challenge = if (!chitanka && failure.kind == OpdsFailure.Kind.CHALLENGE) failure.url else "")
            } catch (failure: CancellationException) { throw failure }
            catch (_: Exception) {
                catalog.value = old.copy(loading = false, issue = if (chitanka) chitankaUnavailable(old) else app.text(R.string.catalog_unreadable))
            }
        }
    }

    fun next() {
        val page = catalog.value
        val link = page.feed?.next ?: return
        if (page.loading) return
        catalogJob = operation {
            catalog.value = page.copy(loading = true)
            try {
                val feed = withContext(Dispatchers.IO) { app.opds.feed(link, charset = page.charset) }
                catalog.value = page.copy(feed = feed.copy(title = page.feed.title,
                    entries = (page.feed.entries + feed.entries).distinctBy { it.id }), loading = false, issue = "")
            } catch (failure: CancellationException) { throw failure }
            catch (failure: Exception) {
                val chitanka = Opds.isChitanka(link)
                catalog.value = page.copy(loading = false,
                    issue = if (chitanka) chitankaUnavailable(page) else app.describe(failure, R.string.catalog_unreadable),
                    challenge = if (chitanka) "" else (failure as? OpdsFailure)
                        ?.takeIf { it.kind == OpdsFailure.Kind.CHALLENGE }?.url.orEmpty())
                catalogRetry = ::next
            }
        }
    }

    private fun chitankaUnavailable(page: CatalogPage) = app.text(
        if (page.feed == null) R.string.catalog_offline else R.string.catalog_saved_page
    )

    fun backCatalog() {
        val trail = catalog.value.trail.dropLast(1)
        if (trail.isNotEmpty()) navigate(trail.last().first, trail.dropLast(1))
    }

    fun search(query: String) {
        val template = catalog.value.search
        if (template.isBlank()) { info.value = app.text(R.string.no_search_here); return }
        if (query.isNotBlank()) navigate(Opds.query(template, query.trim()))
    }

    fun hints(query: String) {
        searching?.cancel()
        val template = catalog.value.suggestions
        if (query.length < 3 || template.isBlank()) { catalog.update { it.copy(hints = emptyList()) }; return }
        searching = viewModelScope.launch {
            delay(450)
            val url = if ("{searchTerms}" in template) Opds.query(template, query) else return@launch
            val items = withContext(Dispatchers.IO) {
                runCatching {
                    app.opds.get(url) { response ->
                        val data = Json.parseToJsonElement(response.body?.string().orEmpty())
                        val values = (data as? JsonArray)?.let { it.getOrNull(1) as? JsonArray ?: it }.orEmpty()
                        values.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.take(8)
                    }
                }.getOrDefault(emptyList())
            }
            catalog.update { it.copy(hints = items) }
        }
    }

    fun enqueue(entry: Opds.Entry) = operation {
        val existing = app.library.dao.byUrn(entry.id)
        if (existing != null) { duplicate.value = existing; return@operation }
        val link = Opds.preferred(entry, prefs.value["format"].orEmpty()) ?: fail(R.string.no_supported_format)
        val source = CatalogQueue.Source(link.url, entry.id, entry.title, entry.authors.joinToString { it.name }, entry.cover.orEmpty(),
            entry.language.ifBlank { CatalogLibrary.find(app, prefs.value, catalog.value.catalogId)?.languages?.singleOrNull().orEmpty() })
        enqueue(source, Opds.bookPage(entry, link.url), alreadyRetried = false)
    }

    private suspend fun enqueue(source: CatalogQueue.Source, browserUrl: String?, alreadyRetried: Boolean) {
        val id = CatalogQueue.add(app, source)
        dismissCatalogDownloadPrompt()
        download.value = id
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            work.getWorkInfoByIdFlow(id).filterNotNull().collect { state ->
                downloadState.value = state
                val challenge = state.outputData.getString("challenge")
                if (state.state == WorkInfo.State.SUCCEEDED) {
                    val bookId = state.outputData.getString("book") ?: return@collect
                    val book = app.library.dao.get(bookId) ?: return@collect
                    if (state.outputData.getBoolean("duplicate", false)) duplicate.value = book
                    else { selected.value = book.id; info.value = app.text(R.string.book_added_preparing) }
                } else if (challenge != null) {
                    if (Opds.isChitanka(source.url)) {
                        downloadPrompt.value = CatalogDownloadPrompt(source.title, browserUrl ?: "https://chitanka.info/", !alreadyRetried)
                        if (!alreadyRetried) downloadRetry = { operation { enqueue(source, browserUrl, alreadyRetried = true) } }
                    } else {
                        catalog.update { it.copy(challenge = challenge, issue = app.text(R.string.catalog_needs_confirmation)) }
                        catalogRetry = { operation { enqueue(source, browserUrl, alreadyRetried) } }
                    }
                } else if (state.state == WorkInfo.State.FAILED) {
                    error.value = state.outputData.getString("reason") ?: app.text(R.string.book_download_failed)
                }
                if (state.state.isFinished) cancel()
            }
        }
    }

    fun cancelDownload() { download.value?.let { work.cancelWorkById(it) } }
    fun retryCatalog() {
        android.webkit.CookieManager.getInstance().flush()
        catalog.update { it.copy(challenge = "") }
        catalogRetry?.invoke()
    }

    fun retryCatalogDownload() {
        val retry = downloadRetry ?: return
        dismissCatalogDownloadPrompt()
        retry()
    }

    fun dismissCatalogDownloadPrompt() {
        downloadRetry = null
        downloadPrompt.value = null
    }

    fun operation(action: suspend () -> Unit): Job = viewModelScope.launch {
        try { action() } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error.value = app.describe(e, R.string.operation_failed) }
    }

    override fun onCleared() {
        preview?.release()
        super.onCleared()
    }
}
