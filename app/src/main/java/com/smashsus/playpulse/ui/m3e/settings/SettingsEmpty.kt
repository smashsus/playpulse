package com.smashsus.playpulse.ui.m3e.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.smashsus.playpulse.ui.m3e.components.PlayPulseEmptyState

/**
 * A page with nothing to list (no playlists yet, no match for a search). Kept for the pages that
 * already call it; it is the kit's [PlayPulseEmptyState] (new pages call that directly).
 */
@Composable
fun EmptyState(icon: ImageVector, title: String, hint: String? = null, action: Pair<String, () -> Unit>? = null) =
    PlayPulseEmptyState(icon = icon, title = title, body = hint, action = action)
