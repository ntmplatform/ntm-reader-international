package com.ntmreader.international

import androidx.compose.ui.res.stringResource
import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.lifecycle.AndroidViewModel
import com.ntmreader.international.ui.AppLogo
import com.ntmreader.international.ui.theme.LyraTheme
import androidx.work.WorkInfo
import androidx.work.WorkManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal data class ShareItem(val name: String, val bookId: String? = null, val duplicate: Boolean = false, val error: String = "")

internal sealed interface ShareState {
    data class Working(val text: String, val download: Boolean = false) : ShareState
    data class Done(val items: List<ShareItem>, val lowSpace: Boolean = false) : ShareState
    data class Message(val text: String, val chitankaBook: Int? = null) : ShareState
}

/** Keeps the copy running in the application scope so a rotation or a closed sheet does not lose a half-copied file. */
internal class ShareViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as KrasimiraApp
    val state = MutableStateFlow<ShareState>(ShareState.Working(application.text(R.string.preparing)))
    private var started = false

    fun start(incoming: Incoming) {
        if (started) return
        started = true
        when (incoming) {
            is Incoming.TooMany -> state.value = ShareState.Message(app.text(R.string.too_many_files, Incoming.LIMIT))
            is Incoming.Unsupported -> state.value = ShareState.Message(app.text(incoming.message))
            is Incoming.Link -> state.value = ShareState.Message(
                app.text(if (incoming.chitankaBook != null) R.string.chitanka_link else R.string.link_not_file), incoming.chitankaBook)
            is Incoming.Files -> app.scope.launch {
                val items = mutableListOf<ShareItem>()
                for ((index, uri) in incoming.uris.withIndex()) {
                    try {
                        val result = app.incoming.import(Uri.parse(uri)) { done, total ->
                            val percent = if (total > 0) " • ${done * 100 / total}%" else ""
                            state.value = ShareState.Working(app.text(R.string.copying_file, index + 1, incoming.uris.size, percent))
                        }
                        items += ShareItem(result.book.title, result.book.id, result.duplicate)
                    } catch (e: CancellationException) { throw e }
                    catch (e: SecurityException) { items += ShareItem(app.text(R.string.file_number, index + 1), error = app.text(R.string.no_read_permission)) }
                    catch (e: Exception) { items += ShareItem(app.text(R.string.file_number, index + 1), error = app.describe(e, R.string.file_not_added)) }
                }
                state.value = ShareState.Done(items, app.incoming.lowSpace())
            }
        }
    }

    fun chitanka(book: Int) = app.scope.launch {
        val urn = "urn:x-chitanka:book:$book"
        app.library.dao.byUrn(urn)?.let { state.value = ShareState.Done(listOf(ShareItem(it.title, it.id, true))); return@launch }
        state.value = ShareState.Working(app.text(R.string.downloading_from_chitanka), true)
        try {
            val format = app.settings.all()["format"].orEmpty()
            val id = CatalogQueue.add(app, CatalogQueue.Source(Incoming.chitankaFile(book, format), urn, "", "", ""))
            val work = WorkManager.getInstance(app)
            val done = work.getWorkInfoByIdFlow(id).filterNotNull().first { info ->
                if (info.progress.getString("reason") != null)
                    state.value = ShareState.Working(app.text(R.string.download_will_continue, info.progress.getString("reason").orEmpty()), true)
                info.state.isFinished || info.outputData.getString("challenge") != null
            }
            val bookId = done.outputData.getString("book")
            state.value = when {
                done.state == WorkInfo.State.SUCCEEDED && bookId != null -> {
                    val added = app.library.dao.get(bookId)
                    ShareState.Done(listOf(ShareItem(added?.title ?: app.text(R.string.book_default_title), bookId, done.outputData.getBoolean("duplicate", false))))
                }
                done.outputData.getString("challenge") != null ->
                    ShareState.Message(app.text(R.string.catalog_needs_check_share))
                done.state == WorkInfo.State.CANCELLED -> ShareState.Message(app.text(R.string.download_cancelled))
                else -> ShareState.Message(done.outputData.getString("reason") ?: app.text(R.string.book_download_failed))
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { state.value = ShareState.Message(app.describe(e, R.string.book_download_failed)) }
    }
}

/** Lightweight entry point for "Share with" and "Open with". */
class ImportActivity : AppCompatActivity() {
    private val share: ShareViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        AppLanguage.applyAtStart(this)
        super.onCreate(savedInstanceState)
        share.start(read(intent))
        setContent {
            val prefs by application.app.settings.values.collectAsState(emptyMap())
            LyraTheme(prefs["theme"]) { ShareSheet() }
        }
    }

    private fun read(intent: Intent?): Incoming {
        if (intent == null) return Incoming.Unsupported(R.string.nothing_to_add)
        val streams = buildList {
            if (intent.action == Intent.ACTION_SEND)
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let(::add)
            if (intent.action == Intent.ACTION_SEND_MULTIPLE)
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let(::addAll)
            if (isEmpty() && intent.action != Intent.ACTION_VIEW) intent.clipData?.let { clip ->
                for (i in 0 until clip.itemCount) clip.getItemAt(i).uri?.let(::add)
            }
        }.map(Uri::toString)
        return Incoming.parse(intent.action, streams, intent.data?.toString(), intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString())
    }

    private fun openMain(book: String?, play: Boolean) {
        val main = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (book != null) main.putExtra(MainActivity.EXTRA_BOOK, book).putExtra(MainActivity.EXTRA_PLAY, play)
        startActivity(main)
        finish()
    }

    @Composable
    private fun ShareSheet() {
        val state by share.state.collectAsState()
        val books by application.app.library.books.collectAsState(emptyList())
        when (val current = state) {
            is ShareState.Working -> AlertDialog(icon = { AppLogo(56.dp) }, onDismissRequest = {}, title = { Text(APP_TITLE) },
                text = { Column { LinearProgressIndicator(Modifier.fillMaxWidth()); Text(current.text, Modifier.padding(top = 12.dp)) } },
                confirmButton = { if (current.download) TextButton(onClick = ::finish) { Text(stringResource(R.string.hide)) } })
            is ShareState.Message -> AlertDialog(icon = { AppLogo(56.dp) }, onDismissRequest = ::finish, title = { Text(APP_TITLE) },
                text = { Text(current.text) },
                confirmButton = {
                    val book = current.chitankaBook
                    if (book != null) TextButton(onClick = { share.chitanka(book) }) { Text(stringResource(R.string.download_from_chitanka)) }
                    else TextButton(onClick = ::finish) { Text(stringResource(R.string.ok_got_it)) }
                },
                dismissButton = { if (current.chitankaBook != null) TextButton(onClick = ::finish) { Text(stringResource(R.string.cancel)) } })
            is ShareState.Done -> {
                val added = current.items.filter { it.bookId != null }
                val single = current.items.singleOrNull()
                val title = when {
                    single?.duplicate == true -> stringResource(R.string.already_in_library)
                    single?.bookId != null -> stringResource(R.string.added_title, single.name)
                    added.isEmpty() -> stringResource(R.string.nothing_added)
                    else -> stringResource(R.string.added_count, added.size, current.items.size)
                }
                AlertDialog(icon = { AppLogo(56.dp) }, onDismissRequest = ::finish, title = { Text(title) },
                    text = { Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (item in current.items) {
                            val book = books.firstOrNull { it.id == item.bookId }
                            when {
                                item.error.isNotBlank() -> Text("${item.name}: ${item.error}", color = MaterialTheme.colorScheme.error)
                                book != null -> {
                                    Text(if (item.duplicate) stringResource(R.string.title_already_in_library, book.title) else "${book.title} • ${book.format}")
                                    Text(stringResource(bookStatus(book)) + book.problem.takeIf(String::isNotBlank)?.let { ": $it" }.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (book.extraction == "ERROR") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                else -> Text(item.name)
                            }
                        }
                        if (current.lowSpace) Text(stringResource(R.string.low_space), color = MaterialTheme.colorScheme.error)
                    } },
                    confirmButton = {
                        val first = added.firstOrNull()
                        if (first != null) TextButton(onClick = { openMain(first.bookId, single?.duplicate != true) }) {
                            Text(stringResource(if (single?.duplicate == true) R.string.open else R.string.listen_now))
                        } else TextButton(onClick = ::finish) { Text(stringResource(R.string.ok_got_it)) }
                    },
                    dismissButton = { if (added.isNotEmpty()) TextButton(onClick = { openMain(null, false) }) { Text(stringResource(R.string.to_library)) } })
            }
        }
    }
}
