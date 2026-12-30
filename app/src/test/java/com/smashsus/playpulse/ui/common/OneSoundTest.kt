package com.smashsus.playpulse.ui.common

import android.os.Looper
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalSoundEffect
import androidx.compose.ui.platform.SoundEffect
import androidx.compose.ui.window.Dialog
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.smashsus.playpulse.R
import com.smashsus.playpulse.ui.m3e.PlayPulseTheme
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** A tap makes one sound: Android's click, or ours with Soft sounds on (the owner, 2026-12-26: "Double sounds come"). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = android.app.Application::class)
class OneSoundTest {
    private fun settle() = repeat(30) {
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16))
    }

    @Test fun androidsClickIsSilentWithSoftSoundsOnInDialogsToo() {
        com.smashsus.playpulse.screens.Screens.unstickCompose()
        var clicks = 0
        val android = object : SoundEffect { override fun playClickSound() { clicks++ } }
        var page: SoundEffect? = null
        var dialog: SoundEffect? = null
        val screen = Robolectric.buildActivity(AppCompatActivity::class.java)
        screen.get().setTheme(R.style.Theme_PlayPulse)
        screen.setup()
        SoftSounds.set(screen.get(), false)
        screen.get().setContent {
            CompositionLocalProvider(LocalSoundEffect provides android) {
                PlayPulseTheme {
                    page = LocalSoundEffect.current
                    Dialog({}) { dialog = LocalSoundEffect.current }
                }
            }
        }
        settle()
        page!!.playClickSound(); dialog!!.playClickSound()
        assertEquals("off: Android's own, as ever", 2, clicks)
        SoftSounds.set(screen.get(), true)
        settle()
        page!!.playClickSound(); dialog!!.playClickSound()
        assertEquals("on: not one more", 2, clicks)
        SoftSounds.set(screen.get(), false)
        screen.pause().stop().destroy()
    }
}
