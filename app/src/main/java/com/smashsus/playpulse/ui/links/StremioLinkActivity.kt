package com.smashsus.playpulse.ui.links

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.smashsus.playpulse.ui.main.MainActivity

/**
 * stremio://…/manifest.json links (the "Install" buttons on addon sites). Only a hand-over: the
 * link goes to the MainActivity that is already open (onNewIntent), or opens one. Filtered on
 * MainActivity itself, the browser started a SECOND copy of the app on top of its own task.
 */
class StremioLinkActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intent?.data?.let { link ->
            // A TV's QR code, opened by the phone's camera: Settings asks before it pairs.
            if (link.scheme == com.smashsus.playpulse.data.sync.SyncInvite.SCHEME) {
                startActivity(com.smashsus.playpulse.ui.settings.SettingsActivity.pairIntent(this, link.toString()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } else startActivity(
                Intent(this, MainActivity::class.java)
                    .setAction(Intent.ACTION_VIEW)
                    .setData(link)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            )
        }
        // Theme.NoDisplay: gone before it is ever drawn.
        finish()
    }
}
