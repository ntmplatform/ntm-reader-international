package com.ntmreader.international

import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ntmreader.international.ui.AppLogo
import com.ntmreader.international.ui.LyraIcons
import com.ntmreader.international.ui.LyraSheet
import com.ntmreader.international.ui.PillChip
import com.ntmreader.international.ui.SectionLabel
import com.ntmreader.international.ui.folderName
import com.ntmreader.international.ui.speedLabel
import com.ntmreader.international.ui.theme.Lyra
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal const val DEVELOPER_WEBSITE_URL = "https://ntmplatform.com/"
internal const val PRIVACY_URL = "https://ntmplatform.com/en/ntm-reader-international/privacy-policy/"

internal const val SOURCE_URL = "https://github.com/ntmplatform/ntm-reader-international"
private const val BULGARIAN_READER_PLAY_URL = "https://play.google.com/store/apps/details?id=bg.krasimira.reader"

/** Grouped settings; each row opens a sheet or dialog. */
@Composable
internal fun SettingsScreen(model: ReaderViewModel, prefs: Map<String, String>, chooseFolder: () -> Unit, onVoice: () -> Unit,
                            onAbout: () -> Unit, onLicenses: () -> Unit, paidRequest: Boolean, onPaidShown: () -> Unit) {
    var open by remember { mutableStateOf("") }
    var provider by remember { mutableStateOf("") }
    var keys by remember { mutableIntStateOf(0) }
    var models by remember { mutableIntStateOf(0) }
    var ocr by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    LaunchedEffect(paidRequest) { if (paidRequest) { open = "paid"; onPaidShown() } }
    LaunchedEffect(open, provider) {
        keys = listOf("azure", "google", "elevenlabs", "custom").count { model.savedSecret(it).isNotBlank() }
        models = withContext(Dispatchers.IO) { model.app.speech.offline.installedModels().size }
        ocr = withContext(Dispatchers.IO) { AndroidExtraction(model.app).installedOcr().size }
    }
    val trees = model.app.watcher.trees(prefs)
    val catalogs = CatalogLibrary.visible(model.app, prefs)
    val language = AppLanguage.ALL.firstOrNull { it.tag == AppLanguage.current(context) }?.endonym.orEmpty()
    val off = stringResource(R.string.off)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.settings), Modifier.padding(start = 4.dp, top = 28.dp, bottom = 4.dp), style = MaterialTheme.typography.headlineLarge)
        SettingsGroup(stringResource(R.string.group_listening)) {
            SettingsRow(stringResource(R.string.default_voices), "", first = true, onClick = onVoice)
            SettingsRow(stringResource(R.string.downloaded_voices), if (models == 0) off else "$models") { open = "voices" }
            SettingsRow(stringResource(R.string.speed_and_pauses), "${speedLabel(prefs["speed"]?.toFloatOrNull() ?: 1f)} · ${prefs["pauseMs"] ?: "600"} ms") { open = "reading" }
            SettingsRow(stringResource(R.string.pronunciation_dictionary), "") { open = "dictionary" }
        }
        SettingsGroup(stringResource(R.string.library)) {
            SettingsRow(stringResource(R.string.watched_folders), trees.firstOrNull()?.let { folderName(context, it) } ?: off, first = true) { open = "folders" }
            SettingsRow(stringResource(R.string.offline_audio), "${prefs["cacheMb"] ?: "1024"} MB") { open = "cache" }
            SettingsRow(stringResource(R.string.scanned_books_ocr), if (ocr == 0) off else "$ocr") { open = "ocr" }
        }
        SettingsGroup(stringResource(R.string.group_online)) {
            SettingsRow(stringResource(R.string.catalogs), "${catalogs.size}", first = true) { open = "catalog" }
            SettingsRow(stringResource(R.string.paid_voices_keys), if (keys == 0) off else "$keys") { open = "paid" }
        }
        SettingsGroup(stringResource(R.string.group_general)) {
            SettingsRow(stringResource(R.string.app_language), language, first = true) { open = "language" }
            SettingsRow(stringResource(R.string.theme), stringResource(when (prefs["theme"]) {
                "light" -> R.string.theme_light; "dark" -> R.string.theme_dark; else -> R.string.theme_system })) { open = "theme" }
            SettingsRow(stringResource(R.string.about_and_privacy), "", onClick = onAbout)
            SettingsRow(stringResource(R.string.open_source_licenses), "", onClick = onLicenses)
            SettingsRow(stringResource(R.string.source_code), "AGPL-3.0") { open = "source" }
        }
    }

    when (open) {
        "language" -> LanguageSheet { open = "" }
        "voices" -> VoicesSheet(model, prefs) { open = "" }
        "reading" -> LyraSheet(stringResource(R.string.speed_and_pauses), { open = "" }) {
            SettingSlider(stringResource(R.string.default_speed), prefs["speed"]?.toFloatOrNull() ?: 1f, .75f..2f, 9,
                { speedLabel(it) }) { model.set("speed", it.toString()) }
            SettingSlider(stringResource(R.string.paragraph_pause), prefs["pauseMs"]?.toFloatOrNull() ?: 600f, 0f..2000f, 19,
                { "${it.roundToInt()} ms" }) { model.set("pauseMs", it.roundToInt().toString()) }
        }
        "cache" -> LyraSheet(stringResource(R.string.offline_audio), { open = "" }) {
            Hint(stringResource(R.string.offline_audio_hint))
            SettingSlider(stringResource(R.string.cache_size), prefs["cacheMb"]?.toFloatOrNull() ?: 1024f, 128f..4096f, 30,
                { "${it.roundToInt()} MB" }) { model.set("cacheMb", it.roundToInt().toString()) }
            SettingSlider(stringResource(R.string.prefetch_parts), prefs["prefetch"]?.toFloatOrNull() ?: 5f, 5f..15f, 9,
                { it.roundToInt().toString() }) { model.set("prefetch", it.roundToInt().toString()) }
        }
        "folders" -> LyraSheet(stringResource(R.string.watched_folders), { open = "" }) {
            Hint(stringResource(R.string.watched_folders_hint))
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R)
                Hint(stringResource(R.string.android11_folder_hint), Modifier.padding(top = 6.dp))
            for (tree in trees) Row(Modifier.heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(folderName(context, tree), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { model.removeFolder(tree) }) { Text(stringResource(R.string.remove)) }
            }
            if (trees.size < FolderWatch.MAX_FOLDERS) OutlinedButton(onClick = chooseFolder, modifier = Modifier.padding(top = 8.dp).heightIn(min = 48.dp)) {
                Text(stringResource(if (trees.isEmpty()) R.string.choose_folder else R.string.add_another_folder))
            }
            if (trees.isNotEmpty()) {
                SwitchRow(stringResource(R.string.scan_subfolders), prefs["watchSubfolders"] == "1") { model.set("watchSubfolders", if (it) "1" else "0") }
                SwitchRow(stringResource(R.string.notify_new_books), prefs["watchNotify"] != "0") { model.set("watchNotify", if (it) "1" else "0") }
                TextButton(onClick = { model.scanFolders(true) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.check_now)) }
            }
            SettingSlider(stringResource(R.string.max_file_size), prefs["maxImportMb"]?.toFloatOrNull() ?: 500f, 50f..2000f, 38,
                { "${it.roundToInt()} MB" }) { model.set("maxImportMb", it.roundToInt().toString()) }
        }
        "paid" -> LyraSheet(stringResource(R.string.paid_voices_keys), { open = "" }) {
            Hint(stringResource(R.string.paid_voices_hint))
            Column(Modifier.padding(top = 12.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.background)) {
                listOf("azure" to "Azure", "google" to "Google Cloud TTS", "elevenlabs" to "ElevenLabs", "custom" to stringResource(R.string.voice_custom))
                    .forEachIndexed { i, (id, name) -> SettingsRow(name, "", first = i == 0) { provider = id } }
                SettingsRow(stringResource(R.string.install_system_voice_data), "") {
                    runCatching { context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)) }
                        .onFailure { model.error.value = context.text(R.string.open_tts_settings) }
                }
            }
        }
        "dictionary" -> DictionaryDialog(model, prefs) { open = "" }
        "catalog" -> CatalogsSheet(model, prefs) { open = "" }
        "ocr" -> OcrSheet(model) { open = "" }
        "source" -> AlertDialog(onDismissRequest = { open = "" }, title = { Text(stringResource(R.string.source_code)) },
            text = { Text(stringResource(R.string.source_code_body, SOURCE_URL)) },
            confirmButton = { TextButton(onClick = {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_URL))) }; open = ""
            }) { Text(stringResource(R.string.open)) } },
            dismissButton = { TextButton(onClick = { open = "" }) { Text(stringResource(R.string.close)) } })
        "theme" -> AlertDialog(onDismissRequest = { open = "" }, title = { Text(stringResource(R.string.theme)) },
            text = { Column { for ((key, title) in listOf("system" to R.string.theme_system, "light" to R.string.theme_light, "dark" to R.string.theme_dark)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { model.set("theme", key); open = "" },
                    verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = (prefs["theme"] ?: "system") == key, onClick = null, modifier = Modifier.padding(end = 12.dp))
                    Text(stringResource(title))
                }
            } } }, confirmButton = { TextButton(onClick = { open = "" }) { Text(stringResource(R.string.close)) } })
    }
    if (provider.isNotBlank()) ApiDialog(model, prefs, provider) { provider = "" }
}

@Composable
private fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The 45 interface languages in their own names; the change applies at once. */
@Composable
private fun LanguageSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val current = AppLanguage.current(context)
    LyraSheet(stringResource(R.string.app_language), onDismiss) {
        LazyColumn(Modifier.heightIn(max = 520.dp)) {
            items(AppLanguage.ALL, key = { it.tag }) { language ->
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (language.tag == current) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                    .clickable { onDismiss(); AppLanguage.set(context, language.tag) }.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(language.tag == current, null, Modifier.padding(end = 12.dp))
                    Text(language.endonym, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

/** Downloaded offline voice models: size, delete and the Wi-Fi-only switch. */
@Composable
private fun VoicesSheet(model: ReaderViewModel, prefs: Map<String, String>, onDismiss: () -> Unit) {
    var installed by remember { mutableStateOf(emptyList<InstalledModel>()) }
    var version by remember { mutableIntStateOf(0) }
    LaunchedEffect(version) { installed = withContext(Dispatchers.IO) { model.app.speech.offline.installedModels() } }
    LyraSheet(stringResource(R.string.downloaded_voices), onDismiss) {
        Hint(stringResource(R.string.downloaded_voices_hint))
        SwitchRow(stringResource(R.string.wifi_only), prefs["wifiOnly"] != "0") { model.set("wifiOnly", if (it) "1" else "0") }
        if (installed.isEmpty()) Hint(stringResource(R.string.no_downloaded_voices), Modifier.padding(vertical = 12.dp))
        LazyColumn(Modifier.heightIn(max = 420.dp)) {
            items(installed, key = { it.id }) { item ->
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${BookLanguage.endonym(item.language)} · ${megabytes(item.bytes)}", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { model.deleteModel(item.id) { version++ } }) {
                        Icon(LyraIcons.Delete, stringResource(R.string.delete_voice, item.name), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

internal fun megabytes(bytes: Long) = if (bytes < 1_000_000) "${(bytes + 999) / 1000} KB" else "${(bytes + 500_000) / 1_000_000} MB"

/** OCR language data (Tesseract tessdata_fast, Apache-2.0) per book language, downloaded on demand. */
@Composable
private fun OcrSheet(model: ReaderViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var installed by remember { mutableStateOf(emptyList<String>()) }
    var version by remember { mutableIntStateOf(0) }
    var choose by remember { mutableStateOf(false) }
    LaunchedEffect(version) { installed = withContext(Dispatchers.IO) { AndroidExtraction(context).installedOcr() } }
    LyraSheet(stringResource(R.string.scanned_books_ocr), onDismiss) {
        Hint(stringResource(R.string.ocr_hint))
        if (installed.isEmpty()) Hint(stringResource(R.string.no_ocr_data), Modifier.padding(vertical = 12.dp))
        for (code in installed) Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(AndroidExtraction.tessName(code), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            IconButton(onClick = { AndroidExtraction(context).deleteOcr(code); version++ }) {
                Icon(LyraIcons.Delete, stringResource(R.string.remove), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        OutlinedButton(onClick = { choose = true }, modifier = Modifier.padding(top = 8.dp).heightIn(min = 48.dp)) {
            Text(stringResource(R.string.download_ocr_language))
        }
    }
    var pending by remember { mutableStateOf<String?>(null) }
    if (choose) BookLanguagePicker(stringResource(R.string.download_ocr_language), { choose = false }) { language ->
        choose = false
        pending = language
    }
    pending?.let { language ->
        OcrDownloadDialog(model, language, { pending = null }) { version++ }
    }
}

@Composable
internal fun OcrDownloadDialog(model: ReaderViewModel, language: String, onDismiss: () -> Unit, onInstalled: () -> Unit) {
    var size by remember(language) { mutableStateOf<Long?>(null) }
    LaunchedEffect(language) { size = model.ocrSize(language) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.download_ocr_language)) },
        text = {
            Text(size?.let { stringResource(R.string.ocr_download_body, BookLanguage.endonym(language), megabytes(it)) }
                ?: stringResource(R.string.checking_size))
        },
        confirmButton = {
            TextButton(onClick = { onDismiss(); model.installOcr(language, onInstalled) }, enabled = size != null) {
                Text(stringResource(R.string.download))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

/** A list of the 44 book languages by their own names. */
@Composable
internal fun BookLanguagePicker(title: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    LyraSheet(title, onDismiss) {
        LazyColumn(Modifier.heightIn(max = 520.dp)) {
            items(BookLanguage.ALL.sortedBy { BookLanguage.endonym(it) }) { code ->
                Text(BookLanguage.endonym(code), Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { onPick(code) }
                    .padding(horizontal = 12.dp, vertical = 14.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

/** Pronunciation replacements per book language ("word=replacement" per line). */
@Composable
private fun DictionaryDialog(model: ReaderViewModel, prefs: Map<String, String>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var language by remember { mutableStateOf(BookLanguage.base(AppLanguage.current(context)).let { if (it in BookLanguage.ALL) it else "en" }) }
    var value by remember(language) { mutableStateOf(prefs[BookLanguage.dictionaryKey(language)].orEmpty()) }
    var choose by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.pronunciation_dictionary)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { choose = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.book_language_value, BookLanguage.endonym(language)))
            }
            Text(stringResource(R.string.dictionary_hint))
            if (language == "bg") Text(stringResource(R.string.dictionary_hint_glasbg))
            OutlinedTextField(value, { value = it }, label = { Text(stringResource(R.string.replacements)) }, minLines = 4, maxLines = 8)
        } }, confirmButton = { TextButton(onClick = { model.set(BookLanguage.dictionaryKey(language), value); onDismiss() }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } })
    if (choose) BookLanguagePicker(stringResource(R.string.book_language), { choose = false }) { language = it; choose = false }
}

@Composable
private fun SettingsGroup(title: String, rows: @Composable ColumnScope.() -> Unit) {
    Column {
        SectionLabel(title, Modifier.padding(start = 4.dp, bottom = 6.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface), content = rows)
    }
}

@Composable
internal fun SettingsRow(label: String, value: String, first: Boolean = false, multiline: Boolean = false, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    if (!first) HorizontalDivider(color = if (scheme.surface == Lyra.NightSurface) Lyra.NightVariant else Lyra.Divider)
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(onClick = onClick)
        .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
            maxLines = if (multiline) Int.MAX_VALUE else 1, overflow = TextOverflow.Ellipsis)
        if (value.isNotBlank()) Text(value, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1)
        Icon(LyraIcons.ChevronRight, null, Modifier.size(18.dp), tint = Lyra.Read)
    }
}

@Composable
internal fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { onChange(!checked) }, verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked, null)
    }
}

@Composable
private fun SettingSlider(label: String, current: Float, range: ClosedFloatingPointRange<Float>, steps: Int,
                          display: @Composable (Float) -> String, onChange: (Float) -> Unit) {
    var value by remember(current) { mutableFloatStateOf(current.coerceIn(range.start, range.endInclusive)) }
    Row(Modifier.padding(top = 12.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(display(value), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Slider(value, { value = it }, onValueChangeFinished = { onChange(value) }, valueRange = range, steps = steps)
}

/** „About“: mark, version, description, voice notice, catalog notice and the privacy policy. */
@Composable
internal fun AboutScreen(onBack: () -> Unit, onLicenses: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().background(scheme.background).systemBarsPadding()) {
        IconButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp, top = 8.dp)) { Icon(LyraIcons.Back, stringResource(R.string.back)) }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppLogo(72.dp)
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(R.string.version_value, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            Text(stringResource(R.string.about_description), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.voice_impersonation_warning), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            Text(stringResource(R.string.catalog_copyright_generic), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(scheme.surface)) {
                SettingsRow(stringResource(R.string.privacy_policy), "", first = true) {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))) }
                }
                SettingsRow(stringResource(R.string.developer_website), "ntmplatform.com", multiline = true) {
                    runCatching { uriHandler.openUri(DEVELOPER_WEBSITE_URL) }
                }
                if (AppLanguage.current(context) != "bg") {
                    SettingsRow(stringResource(R.string.bulgarian_reader_link), "", multiline = true) {
                        runCatching { uriHandler.openUri(BULGARIAN_READER_PLAY_URL) }
                    }
                }
                SettingsRow(stringResource(R.string.open_source_licenses), "", onClick = onLicenses)
                SettingsRow(stringResource(R.string.source_code), "AGPL-3.0") {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_URL))) }
                }
            }
        }
    }
}

/** Every bundled component, catalog source and voice with its license and source URL. */
@Composable
internal fun LicensesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val voices = remember { VoiceCatalog.all(context).sortedWith(compareBy({ BookLanguage.endonym(it.language) }, { it.rank })) }
    Column(Modifier.fillMaxSize().background(scheme.background).systemBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp, top = 8.dp)) { Icon(LyraIcons.Back, stringResource(R.string.back)) }
            Text(stringResource(R.string.open_source_licenses), style = MaterialTheme.typography.headlineSmall)
        }
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(stringResource(R.string.licenses_intro, SOURCE_URL), style = MaterialTheme.typography.bodyMedium)
                SectionLabel(stringResource(R.string.components), Modifier.padding(top = 16.dp))
            }
            items(OpenSource.COMPONENTS) { component ->
                LicenseItem(component.name, component.license, component.url, component.note)
            }
            item { SectionLabel(stringResource(R.string.voices), Modifier.padding(top = 16.dp)) }
            items(voices, key = { it.id }) { voice ->
                LicenseItem("${BookLanguage.endonym(voice.language)} — ${voice.name} (${voice.engine})", voice.license,
                    voice.licenseUrl ?: voice.files.firstOrNull()?.url.orEmpty(), voice.attribution)
            }
        }
    }
}

@Composable
private fun LicenseItem(name: String, license: String, url: String, note: String) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface)
        .clickable(enabled = url.isNotBlank()) { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }
        .padding(12.dp)) {
        Text(name, style = MaterialTheme.typography.titleSmall)
        Text(license, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        if (note.isNotBlank()) Text(note, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (url.isNotBlank()) Text(url, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Online catalogs: built-in ones can be hidden, own ones renamed or removed; "Add catalog" checks the address first. */
@Composable
private fun CatalogsSheet(model: ReaderViewModel, prefs: Map<String, String>, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val catalogs = CatalogLibrary.all(context, prefs)
    val checking by model.checkingCatalog.collectAsState()
    var adding by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<CatalogInfo?>(null) }
    var login by remember { mutableStateOf<CatalogInfo?>(null) }
    LyraSheet(stringResource(R.string.online_catalogs), onDismiss) {
        Hint(stringResource(R.string.online_catalogs_hint))
        LazyColumn(Modifier.padding(top = 8.dp).heightIn(max = 420.dp)) {
            items(catalogs, key = { it.id }) { catalog ->
                Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                        Text(catalog.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (catalog.hidden) scheme.onSurfaceVariant else scheme.onSurface)
                        Text(catalog.languages.joinToString(" · ") { BookLanguage.endonym(it) }.ifBlank { catalog.root.removePrefix("https://") },
                            style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (catalog.custom) {
                        TextButton(onClick = { renaming = catalog }) { Text(stringResource(R.string.rename)) }
                        IconButton(onClick = { model.removeCatalog(catalog.id) }) {
                            Icon(LyraIcons.Delete, stringResource(R.string.remove_catalog, catalog.name), tint = scheme.onSurfaceVariant)
                        }
                    } else Switch(!catalog.hidden, { enable ->
                        if (enable && catalog.auth != null) login = catalog else model.hideCatalog(catalog.id, !enable)
                    })
                }
            }
        }
        Button(onClick = { address = ""; adding = true }, modifier = Modifier.padding(top = 12.dp).heightIn(min = 48.dp)) {
            Icon(LyraIcons.Plus, null, Modifier.size(20.dp))
            Text(stringResource(R.string.add_catalog), Modifier.padding(start = 8.dp))
        }
        Text(stringResource(R.string.preferred_format), Modifier.padding(top = 20.dp), style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (format in listOf("EPUB", "FB2", "TXT")) PillChip(format, (prefs["format"] ?: "EPUB") == format) { model.set("format", format) }
        }
    }
    if (adding) AlertDialog(onDismissRequest = { if (!checking) adding = false }, title = { Text(stringResource(R.string.new_catalog)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(address, { address = it }, singleLine = true, enabled = !checking,
                label = { Text(stringResource(R.string.catalog_address)) }, placeholder = { Text("https://…") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { model.addCatalog(address) { adding = false } }))
            Hint(stringResource(R.string.catalog_address_hint))
            if (checking) Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(stringResource(R.string.checking_catalog), Modifier.padding(start = 10.dp), style = MaterialTheme.typography.bodySmall)
            }
        } },
        confirmButton = { TextButton(onClick = { model.addCatalog(address) { adding = false } }, enabled = address.isNotBlank() && !checking) { Text(stringResource(R.string.add)) } },
        dismissButton = { TextButton(onClick = { adding = false }, enabled = !checking) { Text(stringResource(R.string.cancel)) } })
    login?.let { catalog ->
        var value by remember(catalog.id) { mutableStateOf("") }
        AlertDialog(onDismissRequest = { login = null }, title = { Text(stringResource(R.string.catalog_login_title, catalog.name)) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Hint(stringResource(if (catalog.auth == "basic") R.string.catalog_login_hint else R.string.catalog_key_hint))
                OutlinedTextField(value, { value = it }, singleLine = true,
                    label = { Text(stringResource(if (catalog.auth == "basic") R.string.email else R.string.api_key)) })
            } },
            confirmButton = { TextButton(onClick = { model.setCatalogCredential(catalog.id, value); login = null }, enabled = value.isNotBlank()) {
                Text(stringResource(R.string.save)) } },
            dismissButton = { TextButton(onClick = { login = null }) { Text(stringResource(R.string.cancel)) } })
    }
    renaming?.let { catalog ->
        var name by remember(catalog.id) { mutableStateOf(catalog.name) }
        AlertDialog(onDismissRequest = { renaming = null }, title = { Text(stringResource(R.string.rename)) },
            text = { OutlinedTextField(name, { name = it }, singleLine = true, label = { Text(stringResource(R.string.catalog_name)) }) },
            confirmButton = { TextButton(onClick = { model.renameCatalog(catalog.id, name); renaming = null }, enabled = name.isNotBlank()) { Text(stringResource(R.string.save)) } },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text(stringResource(R.string.cancel)) } })
    }
}

@Composable
private fun ApiDialog(model: ReaderViewModel, prefs: Map<String, String>, id: String, dismiss: () -> Unit) {
    var secret by remember { mutableStateOf("") }
    var region by remember { mutableStateOf(prefs["azureRegion"].orEmpty()) }
    var url by remember { mutableStateOf(prefs["customUrl"].orEmpty()) }
    var header by remember { mutableStateOf(prefs["customHeader"] ?: "Authorization") }
    var body by remember { mutableStateOf(prefs["customBody"] ?: """{"text":"{text}","voice":"{voice}"}""") }
    var field by remember { mutableStateOf(prefs["customField"] ?: "audio") }
    var customVoice by remember { mutableStateOf(prefs["customVoice"].orEmpty()) }
    var base64 by remember { mutableStateOf(prefs["customResponse"] == "base64") }
    var eleven by remember { mutableStateOf(prefs["elevenModel"] == "eleven_v3") }
    var hydrated by remember { mutableStateOf(false) }
    LaunchedEffect(id) { secret = model.savedSecret(id); hydrated = true }
    fun settings() = when (id) {
        "azure" -> mapOf("azureRegion" to region.trim())
        "elevenlabs" -> mapOf("elevenModel" to if (eleven) "eleven_v3" else "eleven_multilingual_v2")
        "custom" -> mapOf("customUrl" to url.trim(), "customHeader" to header.trim(), "customBody" to body,
            "customVoice" to customVoice.trim(), "customResponse" to if (base64) "base64" else "raw", "customField" to field.trim())
        else -> emptyMap()
    }
    AlertDialog(onDismissRequest = dismiss, title = { Text(model.app.speech.title(id)) }, text = {
        Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (id == "azure") OutlinedTextField(region, { region = it }, label = { Text(stringResource(R.string.azure_region)) }, singleLine = true)
            if (id == "elevenlabs") Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(eleven, { eleven = it }); Text(if (eleven) "Eleven v3" else "Multilingual v2")
            }
            if (id == "custom") {
                OutlinedTextField(url, { url = it }, label = { Text(stringResource(R.string.https_address)) }, singleLine = true)
                OutlinedTextField(header, { header = it }, label = { Text(stringResource(R.string.auth_header_name)) }, singleLine = true)
                OutlinedTextField(customVoice, { customVoice = it }, label = { Text(stringResource(R.string.voice_identifier)) }, singleLine = true)
                OutlinedTextField(body, { body = it }, label = { Text(stringResource(R.string.json_template)) })
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(base64, { base64 = it }); Text(stringResource(R.string.audio_base64)) }
                if (base64) OutlinedTextField(field, { field = it }, label = { Text(stringResource(R.string.audio_field)) }, singleLine = true)
            }
            OutlinedTextField(secret, { secret = it }, label = { Text(stringResource(if (id == "custom") R.string.auth_header_value else R.string.api_key)) },
                visualTransformation = PasswordVisualTransformation(), singleLine = true)
            TextButton(onClick = { model.test(id, secret, settings()); dismiss() }, enabled = hydrated) { Text(stringResource(R.string.test_connection)) }
        }
    }, confirmButton = { TextButton(onClick = { model.setFields(settings()); model.secret(id, secret); dismiss() }, enabled = hydrated) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = dismiss) { Text(stringResource(R.string.cancel)) } })
}
