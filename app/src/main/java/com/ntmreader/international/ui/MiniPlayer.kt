package com.ntmreader.international.ui

import com.ntmreader.international.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ntmreader.international.Book
import com.ntmreader.international.ReaderState
import com.ntmreader.international.ui.theme.LocalDark
import com.ntmreader.international.ui.theme.Lyra

/** Compact player above the navigation bar while a book is loaded in the service. */
@Composable
internal fun MiniPlayer(book: Book, state: ReaderState, onOpen: () -> Unit, onToggle: () -> Unit) {
    val list = chapters(book)
    val chapter = list.getOrNull(chapterIndex(list, state.charOffset))?.title
    Row(Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
        .background(if (LocalDark.current) Lyra.NightSurface else Lyra.Ink).clickable(onClick = onOpen).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BookCover(book.title, book.author, book.cover, Modifier.size(40.dp, 48.dp))
        Column(Modifier.weight(1f)) {
            Text(book.title, color = Color.White, fontSize = 14.sp, style = MaterialTheme.typography.titleSmall,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listOfNotNull(chapter, voiceName(book.engine, book.voice)).joinToString(" · "), color = Lyra.NightMuted,
                style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onToggle), contentAlignment = Alignment.Center) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Icon(if (state.playing) LyraIcons.Pause else LyraIcons.Play, stringResource(if (state.playing) R.string.pause else R.string.resume),
                    tint = Lyra.Ink, modifier = Modifier.size(18.dp))
            }
        }
    }
}
