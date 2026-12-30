@file:OptIn(ExperimentalMaterial3Api::class)

package com.smashsus.playpulse.ui.m3e.settings

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import com.smashsus.playpulse.ui.m3e.components.PlayPulseTopAppBar

/**
 * The top app bar of a settings page (and Downloads): the kit's [PlayPulseTopAppBar], M3E large flexible
 * (medium flexible with [large] false) in the kit's default colours (clear over the page at rest,
 * the page light's top colour once collapsed: the same header as Settings and Playlists), collapsing
 * with exitUntilCollapsed. Kept for its callers; new pages call PlayPulseTopAppBar directly.
 */
@Composable
internal fun SettingsTopAppBar(
    title: String,
    subtitle: String?,
    large: Boolean,
    scrollBehavior: TopAppBarScrollBehavior,
    topInset: () -> Int,
    navigationIcon: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit
) = PlayPulseTopAppBar(
    title = title,
    scrollBehavior = scrollBehavior,
    subtitle = subtitle,
    large = large,
    navigationIcon = navigationIcon,
    actions = actions,
    topInset = topInset,
)
