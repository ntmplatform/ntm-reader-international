package com.ntmreader.international

import com.ntmreader.international.ui.LyraSheet
import androidx.compose.ui.res.stringResource
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.ntmreader.international.ui.BookCover
import com.ntmreader.international.ui.LyraIcons
import com.ntmreader.international.ui.NoticeCard
import com.ntmreader.international.ui.SectionLabel
import com.ntmreader.international.ui.outlined
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.work.WorkInfo

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CatalogScreen(model: ReaderViewModel, page: CatalogPage, prefs: Map<String, String>, notification: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val download by model.downloadState.collectAsState()
    val downloadPrompt by model.downloadPrompt.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var choose by remember { mutableStateOf(false) }
    var showChallenge by rememberSaveable { mutableStateOf(false) }
    val current = CatalogLibrary.find(context, prefs, page.catalogId) ?: CatalogLibrary.selected(context, prefs)
    val catalogs = CatalogLibrary.visible(context, prefs)
    val copyright = prefs["seenCatalog:${current.id}"] != "yes"
    val list = rememberLazyListState()
    val switchLabel = stringResource(R.string.switch_catalog)
    val searchLabel = stringResource(R.string.search_catalog, current.name)
    val listenLabel = stringResource(R.string.download_and_listen)
    val next = page.feed?.next
    LaunchedEffect(next, page.loading, page.issue) {
        if (next != null && !page.loading && page.issue.isBlank()) {
            snapshotFlow {
                val visible = list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                val moved = list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 0
                moved && visible >= list.layoutInfo.totalItemsCount - 3
            }.distinctUntilChanged().collect { atBottom ->
                if (atBottom) model.next()
            }
        }
    }
    val entries = page.feed?.entries.orEmpty()
    val root = page.trail.size <= 1
    val sections = if (root) entries.filter { it.acquisition.isEmpty() && it.navigation != null } else emptyList()
    val rows = entries - sections.toSet()
    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
        item {
            Row(Modifier.padding(start = 4.dp, top = 28.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable { choose = true }
                    .semantics { contentDescription = switchLabel }, verticalAlignment = Alignment.CenterVertically) {
                    Text(current.name, style = MaterialTheme.typography.headlineLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false))
                    Icon(LyraIcons.ChevronDown, null, Modifier.padding(start = 6.dp).size(24.dp))
                }
            }
            Row(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(scheme.surface)
                .outlined(scheme.outlineVariant, 26.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(LyraIcons.Search, null, Modifier.size(20.dp), tint = scheme.onSurfaceVariant)
                BasicTextField(query, { query = it; model.hints(it) }, Modifier.weight(1f).semantics { contentDescription = searchLabel },
                    singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                    cursorBrush = SolidColor(scheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { model.search(query) }),
                    decorationBox = { field ->
                        if (query.isEmpty()) Text(stringResource(R.string.search_placeholder), style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
                        field()
                    })
            }
            // Chitanka suggests "Title – Author", but its book search matches the title only.
            page.hints.forEach { hint ->
                val title = hint.substringBefore(" – ").trim()
                TextButton(onClick = { query = title; model.search(title) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(hint) }
            }
            if (!root) Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = model::backCatalog) { Icon(LyraIcons.Back, stringResource(R.string.catalog_back)) }
                Text(page.trail.drop(1).joinToString(" / ") { it.second }, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
            if (page.issue.isNotBlank() && Opds.isChitanka(current.root) && page.challenge.isBlank()) {
                Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(scheme.surface).padding(12.dp)) {
                    Text(page.issue, style = MaterialTheme.typography.bodyMedium)
                    FlowRow {
                        TextButton(onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://chitanka.info/"))) }
                        }) { Text("chitanka.info") }
                        TextButton(onClick = model::retryCatalog) { Text(stringResource(R.string.try_again)) }
                    }
                }
            } else if (page.issue.isNotBlank()) Column(Modifier.padding(top = 12.dp)) {
                NoticeCard(page.issue, error = true, action = stringResource(if (page.challenge.isNotBlank()) R.string.open_check else R.string.try_again)) {
                    if (page.challenge.isNotBlank()) showChallenge = true else model.retryCatalog()
                }
            }
            if (page.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
            download?.takeIf { !it.state.isFinished }?.let {
                val done = it.progress.getLong("done", 0)
                val total = it.progress.getLong("total", 0)
                Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(scheme.surface).padding(start = 14.dp, end = 4.dp, top = 8.dp)) {
                    if (total > 0) LinearProgressIndicator(progress = { (done.toFloat() / total).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(end = 10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(it.progress.getString("reason") ?: stringResource(if (it.state == WorkInfo.State.RUNNING) R.string.downloading else R.string.book_queued),
                            Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = model::cancelDownload, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.cancel)) }
                    }
                }
            }
            if (sections.isNotEmpty()) FlowRow(Modifier.padding(top = 16.dp), maxItemsInEachRow = 2,
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                sections.forEachIndexed { index, entry ->
                    val first = index == 0
                    Box(Modifier.weight(1f).height(64.dp).clip(RoundedCornerShape(16.dp))
                        .background(if (first) scheme.primary else scheme.surface)
                        .clickable { model.navigate(requireNotNull(entry.navigation)) }.padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart) {
                        Text(entry.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            color = if (first) scheme.onPrimary else scheme.onSurface)
                    }
                }
            }
            if (rows.isNotEmpty() && page.feed != null) SectionLabel(page.feed.title, Modifier.padding(top = 20.dp, bottom = 4.dp))
            if (page.feed != null && entries.isEmpty() && !page.loading && page.issue.isBlank()) {
                val searched = page.trail.lastOrNull()?.first.orEmpty().contains("search")
                Text(stringResource(if (searched) R.string.no_books_found_search else R.string.no_books_here), Modifier.padding(top = 20.dp), style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant)
            }
        }
        items(rows, key = { it.id }) { entry ->
            if (entry.acquisition.isEmpty() && entry.navigation != null) {
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { model.navigate(requireNotNull(entry.navigation)) },
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(entry.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Icon(LyraIcons.ChevronRight, null, Modifier.size(18.dp), tint = scheme.onSurfaceVariant)
                }
            } else {
                val formats = entry.acquisition.mapNotNull(Opds::format).distinct()
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    BookCover(entry.title, entry.authors.firstOrNull()?.name.orEmpty(), entry.cover.orEmpty(), Modifier.size(48.dp, 66.dp),
                        titleSize = 9.sp, authorSize = 7.sp, padding = 5.dp)
                    Column(Modifier.weight(1f)) {
                        Text(entry.title, style = MaterialTheme.typography.titleSmall)
                        entry.authors.forEach { author ->
                            val url = author.url
                            Text(author.name, style = MaterialTheme.typography.bodySmall,
                                color = if (url != null) scheme.primary else scheme.onSurfaceVariant,
                                modifier = if (url != null) Modifier.clickable { model.navigate(url) }.padding(vertical = 2.dp) else Modifier)
                        }
                        Text((listOf(entry.year, entry.language) + formats).filter(String::isNotBlank).joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { notification(); model.enqueue(entry) }, enabled = formats.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 14.dp), modifier = Modifier.heightIn(min = 48.dp)
                            .semantics { contentDescription = listenLabel.format(entry.title) }) {
                        Icon(LyraIcons.Download, null, Modifier.size(16.dp))
                        Text(stringResource(R.string.listen), Modifier.padding(start = 6.dp), fontSize = 13.sp)
                    }
                }
            }
        }
        item {
            if (next != null) TextButton(model::next, enabled = !page.loading, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.load_more)) }
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.books_provided_by) + " ", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                Text(CatalogLibrary.hostOf(current.root), style = MaterialTheme.typography.labelMedium, color = scheme.primary,
                    modifier = Modifier.heightIn(min = 48.dp).clickable {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://" + CatalogLibrary.hostOf(current.root)))) }
                    }.padding(vertical = 14.dp))
            }
        }
    }
    if (choose) CatalogSwitcher(catalogs, current.id, { choose = false }) { id -> choose = false; model.openCatalog(id) }
    if (copyright) AlertDialog(onDismissRequest = { model.set("seenCatalog:${current.id}", "yes") },
        title = { Text(current.name) }, text = { Column {
            Text(stringResource(R.string.catalog_copyright, current.name))
            TextButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://" + CatalogLibrary.hostOf(current.root)))) } }) {
                Text(CatalogLibrary.hostOf(current.root))
            }
        } }, confirmButton = { TextButton(onClick = { model.set("seenCatalog:${current.id}", "yes") }) { Text(stringResource(R.string.ok_got_it)) } })
    downloadPrompt?.let { prompt ->
        AlertDialog(
            onDismissRequest = model::dismissCatalogDownloadPrompt,
            title = { Text(prompt.title) },
            text = {
                Column {
                    if (prompt.canRetry) Text(stringResource(R.string.catalog_needs_confirmation))
                    Text(stringResource(R.string.welcome_share_body))
                    TextButton(onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(prompt.browserUrl))) }
                            .onSuccess { model.dismissCatalogDownloadPrompt() }
                    }) { Text(stringResource(R.string.chitanka_open_book_in_browser)) }
                }
            },
            confirmButton = {
                if (prompt.canRetry) TextButton(onClick = model::retryCatalogDownload) {
                    Text(stringResource(R.string.chitanka_retry_download))
                }
            },
            dismissButton = { TextButton(onClick = model::dismissCatalogDownloadPrompt) { Text(stringResource(R.string.close)) } }
        )
    }
    if (showChallenge && page.challenge.isNotBlank()) ChallengeDialog(page.challenge, { showChallenge = false }) {
        showChallenge = false; model.retryCatalog()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ChallengeDialog(url: String, onDismiss: () -> Unit, retry: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.catalog_check_title)) },
        text = { AndroidView(modifier = Modifier.fillMaxWidth().height(360.dp), factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                CookieManager.getInstance().setAcceptCookie(true)
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                        request.url.scheme != "https"
                }
                loadUrl(url)
            }
        }, onRelease = { it.destroy() }) },
        confirmButton = { TextButton(onClick = retry) { Text(stringResource(R.string.continue_after_check)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } })
}

/** Switcher listing all visible catalogs grouped by language (endonyms); the choice is remembered. */
@Composable
private fun CatalogSwitcher(catalogs: List<CatalogInfo>, selected: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val context = LocalContext.current
    val groups = remember(catalogs) { CatalogLibrary.grouped(catalogs, AppLanguage.current(context)) }
    LyraSheet(stringResource(R.string.catalogs_title), onDismiss) {
        LazyColumn(Modifier.heightIn(max = 560.dp)) {
            for ((language, group) in groups) {
                item(key = "header-$language") {
                    SectionLabel(if (language.isBlank()) stringResource(R.string.multilingual) else BookLanguage.endonym(language),
                        Modifier.padding(top = 12.dp, bottom = 4.dp))
                }
                items(group, key = { "${language}-${it.id}" }) { catalog ->
                    val active = catalog.id == selected
                    Text(catalog.name, Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                        .clickable { onPick(catalog.id) }.padding(horizontal = 12.dp, vertical = 14.dp),
                        style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
