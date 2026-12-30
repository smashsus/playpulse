package com.smashsus.playpulse.ui.lumen

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import com.smashsus.playpulse.PlayPulseApp

/**
 * Settings › Appearance › PlayPulse (docs/DESIGN_IDENTITY.md "As built" H), on app.settings.prefs (the
 * default SharedPreferences, where settings_appearance.xml persists them by itself: no
 * SettingsFragment code). Defaults match the XML.
 */
object PlayPulsePrefs {

    const val KEY_LIVING_ART = "playpulse_living_art"
    const val KEY_BREATHING = "playpulse_breathing"
    const val KEY_TRAILERS = "playpulse_trailers"
    const val KEY_COVER_HOME = "playpulse_cover_home"
    const val KEY_TONIGHT = "playpulse_tonight"
    const val KEY_TAB_ICONS = "playpulse_tab_icons"
    const val KEY_PROFILE_FOLLOWS = "playpulse_profile_follows"

    const val TRAILERS_WIFI = "wifi"
    const val TRAILERS_NEVER = "never"
    const val COVER_REMOTE = "remote"
    const val COVER_CLASSIC = "classic"
    const val TAB_ICONS_PLAYPULSE = "playpulse"
    const val TAB_ICONS_MATERIAL = "material"

    /** Per profile: "HH:mm", or absent for the default (G.5). */
    fun bedtimeKey(profileId: Long): String = "tonight_bedtime_$profileId"

    fun prefs(c: Context): SharedPreferences =
        (c.applicationContext as? PlayPulseApp)?.settings?.prefs ?: PreferenceManager.getDefaultSharedPreferences(c)

    /** Living art: colours come from what you're watching (off: the system palette, no field). */
    fun livingArt(c: Context): Boolean = prefs(c).getBoolean(KEY_LIVING_ART, true)

    private val glowOverride = androidx.compose.runtime.mutableStateOf<Boolean?>(null)
    fun glow(c: Context): Boolean = glowOverride.value ?: prefs(c).getBoolean("playpulse_glow", true)
    fun setGlow(c: Context, on: Boolean) {
        prefs(c).edit { putBoolean("playpulse_glow", on) }
        glowOverride.value = on
    }

    /** On the pages the profile's picture takes the page's colour, as the bar and the buttons do (off: always its own). */
    fun profileFollows(c: Context): Boolean = prefs(c).getBoolean(KEY_PROFILE_FOLLOWS, true)

    fun breathing(c: Context): Boolean = prefs(c).getBoolean(KEY_BREATHING, true)

    /** Trailers play by themselves: true for "On Wi-Fi" (the default), false for "Never". */
    fun trailers(c: Context): Boolean = prefs(c).getString(KEY_TRAILERS, TRAILERS_WIFI) != TRAILERS_NEVER

    /** Cover screen Home: true for "Remote" when selected, false for the default "Classic". */
    fun remoteHome(c: Context): Boolean = prefs(c).getString(KEY_COVER_HOME, COVER_CLASSIC) == COVER_REMOTE

    /** The navigation's tabs wear the Material icons instead of PlayPulse's own (the default). */
    fun materialTabIcons(c: Context): Boolean = prefs(c).getString(KEY_TAB_ICONS, TAB_ICONS_PLAYPULSE) == TAB_ICONS_MATERIAL

    /** Show Tonight (the card's "Hide Tonight" turns it off). */
    fun tonight(c: Context): Boolean = prefs(c).getBoolean(KEY_TONIGHT, true)

    fun setTonight(c: Context, on: Boolean) = prefs(c).edit { putBoolean(KEY_TONIGHT, on) }

    /** [profileId]'s bedtime, "HH:mm"; null: the default (23:30 / 00:30 on Friday and Saturday nights). */
    fun bedtime(c: Context, profileId: Long): String? =
        prefs(c).getString(bedtimeKey(profileId), null)?.takeIf { isHhMm(it) }

    /** Sets (or with null clears) [profileId]'s bedtime. A value that isn't "HH:mm" clears it. */
    fun setBedtime(c: Context, profileId: Long, hhmm: String?) = prefs(c).edit {
        if (hhmm != null && isHhMm(hhmm)) putString(bedtimeKey(profileId), hhmm) else remove(bedtimeKey(profileId))
    }

    internal fun isHhMm(s: String): Boolean {
        val m = Regex("""^(\d{2}):(\d{2})$""").matchEntire(s) ?: return false
        val h = m.groupValues[1].toInt()
        val min = m.groupValues[2].toInt()
        return h in 0..23 && min in 0..59
    }
}
