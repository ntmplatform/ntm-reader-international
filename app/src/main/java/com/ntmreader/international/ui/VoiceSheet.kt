package com.ntmreader.international.ui

import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ntmreader.international.BookLanguage
import com.ntmreader.international.BookLanguagePicker
import com.ntmreader.international.R
import com.ntmreader.international.ReaderViewModel
import com.ntmreader.international.VoiceCatalog
import com.ntmreader.international.VoiceChoice
import com.ntmreader.international.megabytes
import com.ntmreader.international.text
import kotlinx.coroutines.CancellationException

private data class VoiceOption(val engine: String, val voice: String, val name: String, val detail: String,
                               val installed: Boolean = true, val size: Long = 0)

/**
 * Voice picker for one book or, with [forBook] false, the default voice of a language.
 * [onDone] receives the engine, the voice and whether it becomes the default for new books in this language.
 */
@Composable
internal fun VoiceSheet(model: ReaderViewModel, title: String, engine: String, voice: String, language: String, forBook: Boolean,
                        onPaid: () -> Unit, onDismiss: () -> Unit, onDone: (String, String, Boolean, String) -> Unit) {
    val context = LocalContext.current
    var bookLanguage by remember { mutableStateOf(BookLanguage.base(language)) }
    var selected by remember(bookLanguage) { mutableStateOf(engine to voice) }
    var makeDefault by remember { mutableStateOf(!forBook) }
    var local by remember { mutableStateOf<List<VoiceOption>?>(null) }
    var online by remember { mutableStateOf(emptyList<VoiceOption>()) }
    var systemMissing by remember { mutableStateOf(false) }
    var neural by remember { mutableStateOf(true) }
    var confirm by remember { mutableStateOf<VoiceOption?>(null) }
    var chooseLanguage by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(bookLanguage, refresh) {
        local = null
        suspend fun load(id: String) = try { model.voices(id, bookLanguage) } catch (e: CancellationException) { throw e } catch (_: Exception) { emptyList() }
        val offline = model.app.speech.offline
        val catalog = VoiceCatalog.forLanguage(VoiceCatalog.all(context), bookLanguage)
        neural = catalog.any { it.engine != "espeak" }
        local = catalog.map { entry ->
            val installed = offline.installed(entry)
            val state = when {
                entry.engine == "bgmtts" -> context.text(R.string.voice_built_in)
                entry.engine == "espeak" -> context.text(R.string.voice_robotic)
                installed -> context.text(R.string.voice_downloaded_state)
                else -> context.text(R.string.voice_download_size, megabytes(offline.downloadSize(entry)))
            }
            val closest = entry.closestLanguage?.let { context.text(R.string.voice_closest, BookLanguage.endonym(it)) }
            VoiceOption(VoiceChoice.engineOf(entry), VoiceChoice.voiceOf(entry), entry.name,
                listOfNotNull(entry.engine.replaceFirstChar { it.uppercase() }, state, closest).joinToString(" · "),
                installed, offline.downloadSize(entry))
        }
        val system = load("system")
        systemMissing = system.isEmpty()
        val paid = buildList {
            for (id in listOf("azure", "google", "elevenlabs", "custom")) {
                val keyed = model.savedSecret(id).isNotBlank() && (id != "custom" || model.prefs.value["customUrl"].orEmpty().isNotBlank())
                if (keyed) addAll(load(id).map { VoiceOption(id, it.id, it.name, listOf(model.app.speech.title(id), it.detail).filter(String::isNotBlank).joinToString(" · ")) })
            }
        }
        online = system.map { VoiceOption("system", it.id, it.name, it.detail) } + paid
        if (selected.second.isBlank()) VoiceChoice.best(model.app, bookLanguage).let { selected = it }
    }

    LyraSheet(title, onDismiss) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            if (!forBook) OutlinedButton(onClick = { chooseLanguage = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.book_language_value, BookLanguage.endonym(bookLanguage)))
            }
            Text(stringResource(R.string.voice_sample_hint), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            val options = local
            if (options != null && !neural)
                Notice(stringResource(R.string.voice_no_neural, BookLanguage.endonym(bookLanguage)))
            if (bookLanguage == "ar") Notice(stringResource(R.string.voice_arabic_hint))
            SectionLabel(stringResource(R.string.voices_offline), Modifier.padding(top = 16.dp, bottom = 4.dp))
            if (options == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            for (option in options.orEmpty()) VoiceRow(option, selected == option.engine to option.voice, { selected = option.engine to option.voice }) {
                if (option.installed) model.preview(option.engine, option.voice, bookLanguage) else confirm = option
            }
            SectionLabel(stringResource(R.string.voices_system_online), Modifier.padding(top = 14.dp, bottom = 4.dp))
            for (option in online) VoiceRow(option, selected == option.engine to option.voice, { selected = option.engine to option.voice }) {
                model.preview(option.engine, option.voice, bookLanguage)
            }
            if (systemMissing) Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable {
                runCatching { context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)) }
            }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.voice_system), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.system_voice_install_hint), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val dashed = MaterialTheme.colorScheme.outline
            Row(Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).drawBehind {
                drawRoundRect(dashed, cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))))
            }.clickable(onClick = onPaid).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.paid_voices_with_key), style = MaterialTheme.typography.bodyMedium)
                    Text("Azure · Google Cloud TTS · ElevenLabs · " + stringResource(R.string.voice_custom), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(LyraIcons.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
        if (forBook) Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { makeDefault = !makeDefault },
            verticalAlignment = Alignment.CenterVertically) {
            Checkbox(makeDefault, null)
            Text(stringResource(R.string.use_for_new_books_language, BookLanguage.endonym(bookLanguage)), Modifier.padding(start = 10.dp),
                style = MaterialTheme.typography.bodyMedium)
        }
        Button(onClick = {
            val option = (local.orEmpty() + online).firstOrNull { it.engine == selected.first && it.voice == selected.second }
            if (option != null && !option.installed) confirm = option
            else onDone(selected.first, selected.second, makeDefault, bookLanguage)
        }, enabled = selected.second.isNotBlank(), modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp)) {
            Text(stringResource(R.string.done), style = MaterialTheme.typography.titleMedium)
        }
    }
    confirm?.let { option ->
        AlertDialog(onDismissRequest = { confirm = null }, title = { Text(stringResource(R.string.download_voice_title)) },
            text = { Text(stringResource(R.string.download_voice_body, option.name, megabytes(option.size))) },
            confirmButton = { TextButton(onClick = {
                confirm = null
                model.installVoice(option.voice) { refresh++ }
                selected = option.engine to option.voice
            }) { Text(stringResource(R.string.download)) } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(stringResource(R.string.cancel)) } })
    }
    if (chooseLanguage) BookLanguagePicker(stringResource(R.string.book_language), { chooseLanguage = false }) {
        bookLanguage = it; selected = "" to ""; chooseLanguage = false
    }
}

@Composable
private fun Notice(text: String) {
    Text(text, Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
        .background(MaterialTheme.colorScheme.primaryContainer).padding(12.dp),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
}

@Composable
private fun VoiceRow(option: VoiceOption, selected: Boolean, onSelect: () -> Unit, onPreview: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).clip(RoundedCornerShape(14.dp))
        .background(if (selected) scheme.primaryContainer else Color.Transparent)
        .clickable(role = Role.RadioButton, onClick = onSelect).padding(start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected, null, Modifier.padding(horizontal = 8.dp))
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(option.name, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(option.detail, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onPreview) {
            if (option.installed) Icon(LyraIcons.Play, stringResource(R.string.listen_sample, option.name), tint = scheme.primary, modifier = Modifier.size(18.dp))
            else Icon(LyraIcons.Download, stringResource(R.string.download_voice_named, option.name), tint = scheme.primary, modifier = Modifier.size(18.dp))
        }
    }
}
