package com.ntmreader.international.ui

import com.ntmreader.international.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.ntmreader.international.DEVELOPER_WEBSITE_URL
import com.ntmreader.international.ui.theme.Literata

/** First launch: an empty library explains the three ways to add a book. */
@Composable
internal fun WelcomeScreen(onAdd: () -> Unit, onCatalog: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, bottom = 32.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 56.dp, bottom = 24.dp)) {
            AppLogo(72.dp)
            Text(stringResource(R.string.welcome_title), Modifier.padding(top = 28.dp), fontFamily = Literata, fontSize = 34.sp,
                lineHeight = 1.15.em, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp)
            Text(stringResource(R.string.welcome_body), Modifier.padding(top = 14.dp),
                style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
            Column(Modifier.padding(top = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Way(LyraIcons.File, stringResource(R.string.welcome_file_title), stringResource(R.string.welcome_file_body))
                Way(LyraIcons.Share, stringResource(R.string.welcome_share_title), stringResource(R.string.welcome_share_body))
                Way(LyraIcons.Compass, stringResource(R.string.welcome_catalog_title), stringResource(R.string.welcome_catalog_body))
            }
        }
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Icon(LyraIcons.Plus, null, Modifier.size(22.dp))
            Text(stringResource(R.string.welcome_choose), Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleMedium)
        }
        TextButton(onClick = onCatalog, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp)) {
            Text(stringResource(R.string.welcome_browse), style = MaterialTheme.typography.titleMedium)
        }
        TextButton(
            onClick = { runCatching { uriHandler.openUri(DEVELOPER_WEBSITE_URL) } },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(stringResource(R.string.welcome_developer_credit), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Way(icon: ImageVector, title: String, detail: String) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(scheme.surface).outlined(scheme.outlineVariant, 16.dp).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(scheme.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(detail, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
    }
}
