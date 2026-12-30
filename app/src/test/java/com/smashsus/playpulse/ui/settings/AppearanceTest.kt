package com.smashsus.playpulse.ui.settings

import android.content.Context
import androidx.compose.ui.text.font.FontFamily
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.smashsus.playpulse.data.ThemePrefs
import com.smashsus.playpulse.ui.cine.PlayPulseFonts
import com.smashsus.playpulse.ui.m3e.PlayPulseTypography
import com.smashsus.playpulse.ui.m3e.rowHeader
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = android.app.Application::class)
class AppearanceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = PreferenceManager.getDefaultSharedPreferences(context)

    @Test fun unknownModeKeepsDarkAndAllModesRoundTrip() {
        SettingsKeys.THEME.set(prefs, "old")
        assertEquals(ThemePrefs.Mode.DARK, ThemePrefs.get(context))
        ThemePrefs.Mode.entries.forEach {
            SettingsKeys.THEME.set(prefs, it.name)
            assertEquals(it, ThemePrefs.get(context))
        }
    }

    @Test fun fontSwitchChangesBodyAndHeadingsTogether() {
        PlayPulseFonts.select(context, PlayPulseFonts.DEFAULT)
        val original = PlayPulseTypography
        assertNotEquals(original.bodyLarge.fontFamily, original.rowHeader.fontFamily)
        try {
            PlayPulseFonts.select(context, PlayPulseFonts.SYSTEM)
            assertEquals(FontFamily.Default, PlayPulseTypography.bodyLarge.fontFamily)
            assertEquals(FontFamily.Default, PlayPulseTypography.rowHeader.fontFamily)
            PlayPulseFonts.select(context, PlayPulseFonts.GOOGLE)
            val google = PlayPulseTypography
            assertNotEquals(FontFamily.Default, google.bodyLarge.fontFamily)
            assertNotEquals(original.bodyLarge.fontFamily, google.bodyLarge.fontFamily)
            assertEquals(google.bodyLarge.fontFamily, google.rowHeader.fontFamily)
            assertEquals(google.bodyLarge.fontFamily, google.displayLarge.fontFamily)
        } finally {
            PlayPulseFonts.select(context, PlayPulseFonts.DEFAULT)
        }
        assertEquals(original, PlayPulseTypography)
    }
}
