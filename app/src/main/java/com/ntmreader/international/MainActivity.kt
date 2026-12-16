package com.ntmreader.international

import androidx.appcompat.app.AppCompatActivity
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.ntmreader.international.ui.*
import com.ntmreader.international.ui.theme.LyraTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class MainActivity : AppCompatActivity() {
    private val reader: ReaderViewModel by viewModels()
    private var firstLaunch = false

    override fun onCreate(savedInstanceState: Bundle?) {
        firstLaunch = AppLanguage.applyAtStart(this)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleOpen(intent)
        if (firstLaunch && AppLanguage.takeTip(this)) reader.info.value = text(R.string.language_tip)
        lifecycle.addObserver(androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) reader.scanFolders()
        })
        setContent {
            val prefs by reader.prefs.collectAsState()
            ReaderHome(reader, prefs) { dark ->
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleOpen(intent)
    }

    private fun handleOpen(intent: Intent?) {
        val id = intent?.getStringExtra(EXTRA_BOOK) ?: return
        reader.openId(id, intent.getBooleanExtra(EXTRA_PLAY, false))
    }

    companion object {
        const val EXTRA_BOOK = "com.ntmreader.international.BOOK"
        const val EXTRA_PLAY = "com.ntmreader.international.PLAY"
    }
}

/** Entry point and navigation: the selected book shows the player, otherwise one of the three tabs. */
@Composable
private fun ReaderHome(model: ReaderViewModel, prefs: Map<String, String>, systemBars: (Boolean) -> Unit) {
    val books by model.books.collectAsState()
    val playing by model.playback.collectAsState()
    val activeId by model.selected.collectAsState()
    val info by model.info.collectAsState()
    val error by model.error.collectAsState()
    val duplicate by model.duplicate.collectAsState()
    val importing by model.importing.collectAsState()
    val offline by model.offlineProgress.collectAsState()
    val catalog by model.catalog.collectAsState()
    val book = books.firstOrNull { it.id == activeId }
    val context = LocalContext.current
    val catalogTab = CatalogLibrary.find(context, prefs, catalog.catalogId)?.name ?: CatalogLibrary.selected(context, prefs).name
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var about by rememberSaveable { mutableStateOf(false) }
    var licenses by rememberSaveable { mutableStateOf(false) }
    var readAlong by rememberSaveable { mutableStateOf(false) }
    var paidRequest by remember { mutableStateOf(false) }
    var voiceFor by remember { mutableStateOf<Book?>(null) }
    var defaultVoice by remember { mutableStateOf(false) }
    var remove by remember { mutableStateOf(emptySet<String>()) }
    var selection by remember { mutableStateOf(emptySet<String>()) }
    var sleepResume by remember { mutableStateOf<SleepResume?>(null) }
    var sleepTimerPrompt by remember { mutableStateOf(false) }
    val snacks = remember { SnackbarHostState() }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    var askedNotifications by rememberSaveable { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val intent = result.data
            val clip = intent?.clipData
            val files = if (clip == null) listOfNotNull(intent?.data)
                else (0 until clip.itemCount).map { clip.getItemAt(it).uri }
            model.insert(files)
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val tree = result.data?.data
        if (result.resultCode == android.app.Activity.RESULT_OK && tree != null) model.chooseFolder(tree)
    }
    fun chooseFolder() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            .putExtra(DocumentsContract.EXTRA_INITIAL_URI,
                Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload"))
        runCatching { folderPicker.launch(intent) }.onFailure { model.error.value = context.text(R.string.folder_picker_unavailable) }
    }
    fun notifications() {
        if (!askedNotifications && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            askedNotifications = true
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    fun add() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
            .addCategory(Intent.CATEGORY_OPENABLE)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            .putExtra(DocumentsContract.EXTRA_INITIAL_URI,
                Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload"))
        picker.launch(intent)
    }
    fun play(target: Book) { notifications(); model.open(target, play = true) }

    fun resumeFromTimer(event: SleepResume, minutes: Long) {
        sleepResume = null
        sleepTimerPrompt = false
        notifications()
        model.resumeFromTimer(event, minutes)
    }

    LaunchedEffect(info) {
        if (info.isNotBlank()) { snacks.showSnackbar(info); model.info.value = "" }
    }
    LaunchedEffect(tab) {
        if (tab == 0) model.scanFolders()
        if (tab == 1 && model.catalog.value.feed == null && !model.catalog.value.loading)
            model.openCatalog(CatalogLibrary.selected(context, model.app.settings.all()).id)
    }
    LaunchedEffect(activeId) { if (activeId == null) readAlong = false }
    LaunchedEffect(Unit) {
        val event = withContext(Dispatchers.IO) { model.app.sleepResume.load() } ?: return@LaunchedEffect
        val found = withTimeoutOrNull(10_000) { model.books.first { list -> list.any { it.id == event.bookId } } }
        if (found == null) withContext(Dispatchers.IO) { model.app.sleepResume.clear() }
        else if (!playing.active) sleepResume = event
    }
    BackHandler(book != null || about || licenses || selection.isNotEmpty() || tab != 0) {
        when {
            readAlong -> readAlong = false
            book != null -> model.selected.value = null
            licenses -> licenses = false
            about -> about = false
            selection.isNotEmpty() -> selection = emptySet()
            tab == 1 && catalog.trail.size > 1 -> model.backCatalog()
            else -> tab = 0
        }
    }

    // The player is always dark; every other screen, the read-along text included, follows the chosen theme.
    LyraTheme(prefs["theme"], forceDark = book != null && !readAlong) { dark ->
        SideEffect { systemBars(dark) }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when {
                book != null && readAlong -> Column {
                    ProgressStrip(importing, offline, model::cancelOffline)
                    ReadAlongScreen(model, book, playing, prefs["readSize"]?.toIntOrNull() ?: 19, { model.set("readSize", it.toString()) },
                        onBack = { readAlong = false }, onPlay = { play(book) })
                }
                book != null -> Box {
                    PlayerScreen(model, book, playing, onClose = { model.selected.value = null }, onPlay = { play(book) },
                        onRemove = { remove = setOf(book.id) }, onVoice = { voiceFor = book }, onText = { readAlong = true })
                    Box(Modifier.statusBarsPadding()) { ProgressStrip(importing, offline, model::cancelOffline) }
                }
                licenses -> LicensesScreen { licenses = false }
            about -> AboutScreen({ about = false }) { licenses = true }
                else -> Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snacks) },
                    bottomBar = {
                        Column {
                            val current = books.firstOrNull { it.id == playing.bookId }
                            if (current != null && playing.active) MiniPlayer(current, playing, onOpen = { model.open(current) }) {
                                model.player(if (playing.playing) "pause" else "play")
                            }
                            NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
                                listOf<Triple<String, ImageVector, Int>>(Triple(stringResource(R.string.library), LyraIcons.Library, 0),
                                    Triple(catalogTab, LyraIcons.Compass, 1), Triple(stringResource(R.string.settings), LyraIcons.Tune, 2)).forEach { (label, icon, index) ->
                                    NavigationBarItem(selected = tab == index, onClick = { tab = index; selection = emptySet() },
                                        icon = { Icon(icon, null, Modifier.size(22.dp)) }, label = { Text(label) },
                                        colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant))
                                }
                            }
                        }
                    },
                ) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding)) {
                        ProgressStrip(importing, offline, model::cancelOffline)
                        when (tab) {
                            0 -> if (books.isEmpty()) WelcomeScreen(::add) { tab = 1 }
                                else LibraryScreen(model, books, playing, selection, { selection = it }, ::add, { remove = it },
                                    { voiceFor = it }, ::play, ::chooseFolder)
                            1 -> CatalogScreen(model, catalog, prefs, ::notifications)
                            else -> SettingsScreen(model, prefs, ::chooseFolder, { defaultVoice = true }, { about = true }, { licenses = true },
                                paidRequest) { paidRequest = false }
                        }
                    }
                }
            }
        }

        if (error.isNotBlank()) AlertDialog(onDismissRequest = { model.error.value = "" },
            title = { Text(stringResource(R.string.error_title)) }, text = { Text(error) },
            confirmButton = { TextButton(onClick = { model.error.value = "" }) { Text(stringResource(R.string.ok_got_it)) } })
        duplicate?.let { existing ->
            AlertDialog(onDismissRequest = { model.duplicate.value = null }, title = { Text(stringResource(R.string.already_added)) },
                text = { Text(existing.title) }, confirmButton = {
                    TextButton(onClick = { model.open(existing); model.duplicate.value = null }) { Text(stringResource(R.string.open_it)) }
                }, dismissButton = { TextButton(onClick = { model.duplicate.value = null }) { Text(stringResource(R.string.close)) } })
        }
        if (remove.isNotEmpty()) AlertDialog(onDismissRequest = { remove = emptySet() },
            title = { Text(stringResource(R.string.delete_confirm_title)) }, text = { Text(stringResource(R.string.delete_confirm_body)) },
            confirmButton = { TextButton(onClick = { model.remove(remove); selection = selection - remove; remove = emptySet() }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { remove = emptySet() }) { Text(stringResource(R.string.cancel)) } })
        sleepResume?.let { event ->
            val resumeBook = books.firstOrNull { it.id == event.bookId }
            if (resumeBook != null && !sleepTimerPrompt) AlertDialog(onDismissRequest = { sleepResume = null },
                title = { Text(stringResource(R.string.sleep_resume_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.sleep_resume_body, resumeBook.title))
                        TextButton(onClick = { resumeFromTimer(event, 5) }) { Text(stringResource(R.string.sleep_resume_back_5)) }
                        TextButton(onClick = { resumeFromTimer(event, 10) }) { Text(stringResource(R.string.sleep_resume_back_10)) }
                        TextButton(onClick = { resumeFromTimer(event, 15) }) { Text(stringResource(R.string.sleep_resume_back_15)) }
                        TextButton(onClick = { sleepTimerPrompt = true; notifications(); model.resumeFromTimer(event, 0) }) { Text(stringResource(R.string.sleep_resume_new_timer)) }
                    }
                },
                confirmButton = { TextButton(onClick = { resumeFromTimer(event, 0) }) { Text(stringResource(R.string.sleep_resume_continue)) } },
                dismissButton = { TextButton(onClick = { sleepResume = null }) { Text(stringResource(R.string.close)) } })
        }
        if (sleepTimerPrompt) sleepResume?.let { event ->
            TimerSheet(playing.active && playing.bookId == event.bookId, playing.timerMs,
                onTimer = { minutes ->
                    model.player("timer", value = minutes)
                    if (minutes > 0) { sleepResume = null; sleepTimerPrompt = false }
                },
                onExtend = { model.player("extend") },
                onDismiss = { sleepTimerPrompt = false })
        }
        voiceFor?.let { current ->
            LyraTheme(prefs["theme"]) {
                VoiceSheet(model, stringResource(R.string.voice_for_book, current.title), current.engine, current.voice,
                    current.language.ifBlank { BookLanguage.forInterface(context) }, forBook = true,
                    onPaid = { voiceFor = null; model.selected.value = null; tab = 2; paidRequest = true },
                    onDismiss = { voiceFor = null }) { engine, voice, makeDefault, language ->
                    model.updateVoice(current, engine, voice)
                    if (makeDefault) model.set(VoiceChoice.defaultKey(language), "$engine|$voice")
                    voiceFor = null
                }
            }
        }
        if (defaultVoice) VoiceSheet(model, stringResource(R.string.default_voice), "", "", BookLanguage.forInterface(context), forBook = false,
            onPaid = { defaultVoice = false; paidRequest = true }, onDismiss = { defaultVoice = false }) { engine, voice, _, language ->
            model.setDefaultVoice(engine, voice, language)
            defaultVoice = false
        }
    }
}

/** Thin progress line with a caption for imports, previews and offline audio. */
@Composable
private fun ProgressStrip(importing: String, offline: String, cancelOffline: () -> Unit) {
    if (importing.isNotBlank()) Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
        LinearProgressIndicator(Modifier.fillMaxWidth().height(3.dp))
        Text(importing, Modifier.padding(horizontal = 16.dp, vertical = 6.dp), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (offline.isNotBlank()) Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(offline, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = cancelOffline, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.cancel)) }
    }
}

@StringRes
internal fun bookStatus(book: Book) = when (book.extraction) {
    "READY" -> R.string.status_ready
    "PENDING" -> R.string.status_preparing
    "OCR_REQUIRED" -> R.string.status_ocr_required
    else -> R.string.status_error
}

internal fun duration(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return if (seconds >= 3600) String.format(java.util.Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
    else String.format(java.util.Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60)
}
