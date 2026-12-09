package com.ntmreader.international

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URI

/** A pre-installed catalog from assets/catalogs/catalogs.json (verified live, see CATALOGS_STATUS.md). */
@Serializable
internal data class CatalogEntry(
    val id: String,
    val name: String,
    val languages: List<String> = emptyList(),
    val root: String,
    val type: String = "opds1",
    val search: String? = null,
    val auth: String? = null,
    val requiresBrowserCheck: Boolean = false,
    val charset: String? = null,
    val enabled: Boolean = true,
    val notes: String = "",
)

@Serializable
internal data class CatalogFile(val version: Int, val verified: String = "", val catalogs: List<CatalogEntry> = emptyList())

/** A catalog as shown in the app: built-in or added by the user, possibly renamed or hidden. */
internal data class CatalogInfo(
    val id: String,
    val name: String,
    val languages: List<String>,
    val root: String,
    val search: String?,
    val charset: String?,
    val auth: String?,
    val custom: Boolean,
    val hidden: Boolean,
)

/**
 * The catalog library. Settings keys: "customCatalogs" (one URL per line), "catalogTitle:<url>" (feed title saved when
 * added), "catalogName:<id>" (user rename), "catalogHidden:<id>" ("1"/"0", default = !enabled), "catalogSelected".
 */
internal object CatalogLibrary {
    private const val CUSTOM = "custom:"
    private val json = Json { ignoreUnknownKeys = true }
    @Volatile private var builtIn: List<CatalogEntry>? = null

    fun parse(text: String): CatalogFile = json.decodeFromString(CatalogFile.serializer(), text)

    fun builtIn(context: Context): List<CatalogEntry> = builtIn ?: synchronized(this) {
        builtIn ?: runCatching { context.assets.open("catalogs/catalogs.json").bufferedReader().use { parse(it.readText()).catalogs } }
            .getOrElse { emptyList() }.also { builtIn = it }
    }

    fun all(context: Context, prefs: Map<String, String>): List<CatalogInfo> = combine(builtIn(context), prefs)

    /** Pure merge of built-in and custom catalogs, testable without Android. */
    fun combine(entries: List<CatalogEntry>, prefs: Map<String, String>): List<CatalogInfo> {
        val builtIns = entries.map { entry ->
            CatalogInfo(entry.id, prefs["catalogName:${entry.id}"]?.takeIf(String::isNotBlank) ?: entry.name, entry.languages,
                entry.root, entry.search, entry.charset, entry.auth, custom = false,
                hidden = prefs["catalogHidden:${entry.id}"]?.let { it == "1" } ?: !entry.enabled)
        }
        val known = entries.map { it.root }.toSet()
        val customs = prefs["customCatalogs"].orEmpty().lineSequence().map(String::trim).filter(String::isNotBlank)
            .filter { it !in known }.distinct().map { url ->
                val id = CUSTOM + url
                CatalogInfo(id, prefs["catalogName:$id"]?.takeIf(String::isNotBlank) ?: prefs["catalogTitle:$url"]?.takeIf(String::isNotBlank)
                    ?: hostOf(url), emptyList(), url, null, null, null, custom = true, hidden = false)
            }.toList()
        return builtIns + customs
    }

    fun visible(context: Context, prefs: Map<String, String>) = all(context, prefs).filterNot { it.hidden }

    fun find(context: Context, prefs: Map<String, String>, id: String) = all(context, prefs).firstOrNull { it.id == id }

    fun customId(url: String) = CUSTOM + url

    /** Catalog chosen by default for an interface language (specification E2). */
    fun defaultFor(uiLanguage: String, available: List<CatalogInfo>): String {
        val language = BookLanguage.base(uiLanguage)
        val preferred = when (language) {
            "bg" -> "chitanka"; "pl" -> "wolnelektury"; "be" -> "knihi"; "es" -> "textos"; "fr" -> "ebooksgratuits"
            "hu" -> "mek"; "nb" -> "bokselskap"; "ru" -> "vsenauka"; "en" -> "gutenberg"
            else -> "gutenberg-$language"
        }
        val visible = available.filterNot { it.hidden }
        return visible.firstOrNull { it.id == preferred }?.id ?: visible.firstOrNull { it.id == "gutenberg" }?.id
            ?: visible.firstOrNull()?.id ?: available.first().id
    }

    /** The remembered selection, or the default for the interface language. */
    fun selected(context: Context, prefs: Map<String, String>): CatalogInfo =
        selectedIn(all(context, prefs), prefs, AppLanguage.current(context))

    /** Pure part of [selected]; its name is the title of the middle tab. */
    fun selectedIn(available: List<CatalogInfo>, prefs: Map<String, String>, uiLanguage: String): CatalogInfo {
        val chosen = prefs["catalogSelected"]?.let { id -> available.firstOrNull { it.id == id && !it.hidden } }
        return chosen ?: available.first { it.id == defaultFor(uiLanguage, available) }
    }

    /** Groups for the switcher: the interface language first, then multilingual catalogs, then the rest by endonym. */
    fun grouped(catalogs: List<CatalogInfo>, uiLanguage: String): List<Pair<String, List<CatalogInfo>>> {
        val ui = BookLanguage.base(uiLanguage)
        val groups = catalogs.groupBy { if (it.languages.size == 1) it.languages.first() else "" }
        return groups.entries.sortedWith(compareBy({ it.key != ui }, { it.key != "" }, { BookLanguage.endonym(it.key) }))
            .map { it.key to it.value }
    }

    fun hostOf(url: String) = runCatching { URI(url).host }.getOrNull() ?: url
}
