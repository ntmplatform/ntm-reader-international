package com.ntmreader.international

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/** A failure whose text lives in string resources, so it is shown in the interface language. */
internal open class UserError(@StringRes val res: Int, vararg val args: Any) : IllegalArgumentException("string resource $res")

internal fun fail(@StringRes res: Int, vararg args: Any): Nothing = throw UserError(res, *args)

internal fun ensure(condition: Boolean, @StringRes res: Int, vararg args: Any) {
    if (!condition) throw UserError(res, *args)
}

/** One interface language: BCP-47 tag, the name in that language and whether it is written right to left. */
internal data class UiLanguage(val tag: String, val endonym: String, val rtl: Boolean = false)

/**
 * The interface language. English is the default on first launch whatever the phone language is.
 * On Android 13+ the system per-app setting is the source of truth; older versions use our own preference.
 */
internal object AppLanguage {
    private const val PREFS = "ui_language"
    private const val KEY = "tag"
    private const val TIP = "tip_shown"

    val ALL = listOf(
        UiLanguage("en", "English"), UiLanguage("zh-Hans", "中文（简体）"), UiLanguage("hi", "हिन्दी"),
        UiLanguage("es", "Español"), UiLanguage("ar", "العربية", rtl = true), UiLanguage("fr", "Français"),
        UiLanguage("bn", "বাংলা"), UiLanguage("pt", "Português"), UiLanguage("id", "Bahasa Indonesia"),
        UiLanguage("ur", "اردو", rtl = true), UiLanguage("bg", "Български"), UiLanguage("el", "Ελληνικά"),
        UiLanguage("da", "Dansk"), UiLanguage("et", "Eesti"), UiLanguage("ga", "Gaeilge"), UiLanguage("it", "Italiano"),
        UiLanguage("lv", "Latviešu"), UiLanguage("lt", "Lietuvių"), UiLanguage("mt", "Malti"), UiLanguage("de", "Deutsch"),
        UiLanguage("nl", "Nederlands"), UiLanguage("pl", "Polski"), UiLanguage("ro", "Română"), UiLanguage("sk", "Slovenčina"),
        UiLanguage("sl", "Slovenščina"), UiLanguage("hu", "Magyar"), UiLanguage("fi", "Suomi"), UiLanguage("hr", "Hrvatski"),
        UiLanguage("cs", "Čeština"), UiLanguage("sv", "Svenska"), UiLanguage("sq", "Shqip"), UiLanguage("be", "Беларуская"),
        UiLanguage("bs-Latn", "Bosanski"), UiLanguage("is", "Íslenska"), UiLanguage("ca", "Català"),
        UiLanguage("lb", "Lëtzebuergesch"), UiLanguage("mk", "Македонски"), UiLanguage("nb", "Norsk bokmål"),
        UiLanguage("ru", "Русский"), UiLanguage("sr-Cyrl", "Српски (ћирилица)"), UiLanguage("sr-Latn", "Srpski (latinica)"),
        UiLanguage("tr", "Türkçe"), UiLanguage("uk", "Українська"), UiLanguage("cnr", "Crnogorski"), UiLanguage("la", "Latina"),
    )

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun systemTags(context: Context): String =
        if (Build.VERSION.SDK_INT >= 33) context.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags()
        else AppCompatDelegate.getApplicationLocales().toLanguageTags()

    private fun apply(context: Context, tag: String) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
        // AppCompat has no active delegate when a service or a cold start sets the locale.
        if (Build.VERSION.SDK_INT >= 33 && systemTags(context) != tag) {
            context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(tag)
        }
    }

    /** The chosen tag, normalized to one of [ALL]. */
    fun current(context: Context): String {
        val system = systemTags(context)
        val stored = prefs(context).getString(KEY, null)
        return match(system.substringBefore(',').ifBlank { stored ?: "en" })
    }

    /** Maps any tag (e.g. "sr-Latn-RS", "in", "zh-CN") to the closest supported interface language. */
    fun match(tag: String): String {
        val normalized = tag.replace('_', '-').let { if (it.equals("in", true) || it.startsWith("in-", true)) "id" + it.drop(2) else it }
        ALL.firstOrNull { it.tag.equals(normalized, true) }?.let { return it.tag }
        val parts = normalized.split('-')
        val language = parts.first().lowercase()
        val script = parts.drop(1).firstOrNull { it.length == 4 }?.lowercase()
        return when (language) {
            "zh" -> "zh-Hans"
            "sr" -> if (script == "latn") "sr-Latn" else "sr-Cyrl"
            "bs" -> "bs-Latn"
            "no", "nn" -> "nb"
            else -> ALL.firstOrNull { it.tag.substringBefore('-') == language }?.tag ?: "en"
        }
    }

    /** Applies the stored language at start-up; on the very first launch chooses English. Returns true on first launch. */
    fun applyAtStart(context: Context): Boolean {
        val stored = prefs(context).getString(KEY, null)
        val system = systemTags(context)
        val tag = when {
            system.isNotBlank() -> match(system.substringBefore(','))
            stored != null -> stored
            else -> "en"
        }
        if (stored != tag) prefs(context).edit().putString(KEY, tag).apply()
        if (system.substringBefore(',') != tag) apply(context, tag)
        return stored == null
    }

    fun set(context: Context, tag: String) {
        val chosen = match(tag)
        prefs(context).edit().putString(KEY, chosen).apply()
        cached = null
        apply(context, chosen)
    }

    /** The one-time hint about the language setting. */
    fun takeTip(context: Context): Boolean {
        val prefs = prefs(context)
        if (prefs.getBoolean(TIP, false)) return false
        prefs.edit().putBoolean(TIP, true).apply()
        return true
    }

    @Volatile private var cached: Pair<String, Context>? = null

    /** A context whose resources use the interface language; also valid in services and workers. */
    fun context(context: Context): Context {
        val tag = current(context)
        cached?.takeIf { it.first == tag }?.let { return it.second }
        val base = context.applicationContext
        val configuration = Configuration(base.resources.configuration).apply { setLocales(LocaleList.forLanguageTags(tag)) }
        return base.createConfigurationContext(configuration).also { cached = tag to it }
    }
}

internal fun Context.text(@StringRes res: Int, vararg args: Any): String = AppLanguage.context(this).getString(res, *args)

internal fun Context.plural(@PluralsRes res: Int, count: Int, vararg args: Any): String =
    AppLanguage.context(this).resources.getQuantityString(res, count, *args)

/** User-facing text for an error: resource-backed errors are translated, others fall back to [fallback]. */
internal fun Context.describe(error: Throwable, @StringRes fallback: Int): String = when (error) {
    is UserError -> text(error.res, *error.args)
    else -> error.message?.takeIf { it.isNotBlank() && !it.startsWith("string resource") } ?: text(fallback)
}
