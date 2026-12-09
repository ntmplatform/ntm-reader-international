package com.ntmreader.international

import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Interface language: Arabic lays out right-to-left, and the choice survives closing and reopening the app. */
@RunWith(AndroidJUnit4::class)
class LocaleDeviceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    private fun onMain(check: (MainActivity) -> Unit) = ActivityScenario.launch(MainActivity::class.java).use { scenario ->
        instrumentation.waitForIdleSync()
        scenario.onActivity(check)
    }

    @Test
    fun arabicIsRightToLeftAndPersistsAcrossRestart() {
        val previous = AppLanguage.current(context)
        try {
            instrumentation.runOnMainSync { AppLanguage.set(context, "ar") }
            val arabicSettings = AppLanguage.context(context).getString(R.string.settings)
            assertNotEquals("Settings", arabicSettings)
            onMain { activity ->
                val locales = "${activity.resources.configuration.locales} / ${androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()}"
                assertEquals(locales, View.LAYOUT_DIRECTION_RTL, activity.resources.configuration.layoutDirection)
                assertEquals(View.LAYOUT_DIRECTION_RTL, activity.window.decorView.layoutDirection)
                assertEquals(arabicSettings, activity.getString(R.string.settings))
            }
            // A new activity (as after a restart) reads the stored choice again.
            onMain { activity ->
                assertEquals("ar", AppLanguage.current(activity))
                assertEquals(View.LAYOUT_DIRECTION_RTL, activity.resources.configuration.layoutDirection)
            }
            assertEquals("ar", context.getSharedPreferences("ui_language", 0).getString("tag", null))
            instrumentation.runOnMainSync { AppLanguage.set(context, "ur") }
            onMain { activity ->
                assertEquals(View.LAYOUT_DIRECTION_RTL, activity.window.decorView.layoutDirection)
                assertEquals(AppLanguage.context(activity).getString(R.string.settings), activity.getString(R.string.settings))
            }
            instrumentation.runOnMainSync { AppLanguage.set(context, "de") }
            onMain { activity ->
                assertEquals(View.LAYOUT_DIRECTION_LTR, activity.resources.configuration.layoutDirection)
                assertEquals("Einstellungen", activity.getString(R.string.settings))
            }
        } finally {
            instrumentation.runOnMainSync { AppLanguage.set(context, previous) }
        }
    }
}
