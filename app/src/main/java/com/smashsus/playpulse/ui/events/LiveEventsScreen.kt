@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.smashsus.playpulse.ui.events

import android.app.Activity
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.load
import coil3.request.crossfade
import com.smashsus.playpulse.data.liveevents.LiveCategory
import com.smashsus.playpulse.data.liveevents.LiveChannel
import com.smashsus.playpulse.data.liveevents.LiveEvent
import com.smashsus.playpulse.data.liveevents.LiveFeed
import com.smashsus.playpulse.ui.m3e.components.PlayPulseEmptyState
import com.smashsus.playpulse.ui.m3e.components.PlayPulseFilterChip
import com.smashsus.playpulse.ui.m3e.components.PlayPulseLoading
import com.smashsus.playpulse.ui.m3e.components.rememberShellBarPadding
import com.smashsus.playpulse.ui.m3e.components.shellBarScroll
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun LiveEventsScreen(
    ui: LiveEventsUi,
    onRefresh: () -> Unit,
    onSelectMode: (LiveMode) -> Unit,
    onSelectCategory: (LiveCategory) -> Unit,
    onQuery: (String) -> Unit,
    onOpenEvent: (LiveEvent) -> Unit,
    onOpenChannel: (LiveChannel) -> Unit,
    onCloseSheet: () -> Unit,
    onPlay: (List<LiveFeed>, Int) -> Unit,
    onAddPlaylist: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val tvListState = rememberLazyListState()
    val eventsListState = rememberLazyListState()
    val barPad = rememberShellBarPadding(gap = 16.dp)
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val inset = 20.dp
    val scrollMod = if (activity != null) Modifier.shellBarScroll(activity) else Modifier

    LaunchedEffect(ui.scrollTop) {
        if (ui.scrollTop > 0) {
            val ls = if (ui.mode == LiveMode.TV) tvListState else eventsListState
            if (ls.firstVisibleItemIndex > 4) ls.scrollToItem(4)
            ls.animateScrollToItem(0)
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        when (ui.mode) {
            LiveMode.TV -> LiveTvContent(
                ui = ui,
                statusTop = statusTop,
                inset = inset,
                barPad = barPad,
                listState = tvListState,
                scrollMod = scrollMod,
                onRefresh = onRefresh,
                onSelectMode = onSelectMode,
                onSelectCategory = onSelectCategory,
                onQuery = onQuery,
                onOpenChannel = onOpenChannel,
                onAddPlaylist = onAddPlaylist,
            )
            LiveMode.EVENTS -> EventsContent(
                ui = ui,
                statusTop = statusTop,
                inset = inset,
                barPad = barPad,
                listState = eventsListState,
                scrollMod = scrollMod,
                onRefresh = onRefresh,
                onSelectMode = onSelectMode,
                onOpenEvent = onOpenEvent,
                onAddPlaylist = onAddPlaylist,
            )
        }
    }

    val sheetTitle = ui.sheetTitle
    if (sheetTitle != null) {
        FeedSheet(
            title = sheetTitle,
            meta = ui.sheetMeta,
            ui = ui,
            onDismiss = onCloseSheet,
            onRetry = {
                ui.sheetTitle = null
                when (ui.mode) {
                    LiveMode.TV -> ui.selectedCategory?.let { cat ->
                        val ch = ui.channels.firstOrNull { it.title == sheetTitle }
                        if (ch != null) onOpenChannel(ch) else ui.channels.firstOrNull { it.slug.isNotBlank() }?.let(onOpenChannel)
                    }
                    LiveMode.EVENTS -> ui.events.firstOrNull { it.title == sheetTitle }?.let(onOpenEvent)
                }
            },
            onPlay = onPlay,
        )
    }
}

@Composable
private fun LiveTvContent(
    ui: LiveEventsUi,
    statusTop: androidx.compose.ui.unit.Dp,
    inset: androidx.compose.ui.unit.Dp,
    barPad: PaddingValues,
    listState: androidx.compose.foundation.lazy.LazyListState,
    scrollMod: Modifier,
    onRefresh: () -> Unit,
    onSelectMode: (LiveMode) -> Unit,
    onSelectCategory: (LiveCategory) -> Unit,
    onQuery: (String) -> Unit,
    onOpenChannel: (LiveChannel) -> Unit,
    onAddPlaylist: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    if (ui.tvLoading && ui.categories.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(top = statusTop + 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            PlayPulseLoading()
            Spacer(Modifier.height(18.dp))
            Text("Loading live TV…", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant)
        }
        return
    }
    if (ui.tvError != null && ui.categories.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(top = statusTop + 48.dp), contentAlignment = Alignment.Center) {
            PlayPulseEmptyState(
                icon = Icons.Rounded.ErrorOutline,
                title = "Live TV unavailable",
                body = ui.tvError,
                action = "Try again" to onRefresh,
            )
        }
        return
    }
    if (ui.categories.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(top = statusTop + 48.dp), contentAlignment = Alignment.Center) {
            PlayPulseEmptyState(
                icon = Icons.Rounded.LiveTv,
                title = "No live channels",
                body = "Tap refresh to load live TV categories.",
                action = "Refresh" to onRefresh,
            )
        }
        return
    }
    val channels = ui.channels
    val query = ui.query.trim()
    val shownChannels = remember(channels, query) {
        if (query.isBlank()) channels
        else channels.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.category.contains(query, ignoreCase = true) ||
                it.formats.any { f -> f.contains(query, ignoreCase = true) }
        }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().then(scrollMod),
        contentPadding = PaddingValues(
            start = inset,
            end = inset,
            top = statusTop + 72.dp,
            bottom = barPad.calculateBottomPadding() + 20.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "tv-header") {
            LiveHeader(
                subtitle = "Live TV channels, sports and entertainment — choose a category.",
                refreshing = ui.tvRefreshing,
                onRefresh = onRefresh,
                onAddPlaylist = onAddPlaylist,
            )
        }
        item(key = "tv-mode") {
            ModeSwitch(mode = ui.mode, onSelectMode = onSelectMode)
        }
        item(key = "tv-cats") {
            Column {
                Text(
                    "Categories",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    items(ui.categories, key = { it.id }) { cat ->
                        PlayPulseFilterChip(
                            selected = ui.selectedCategory?.id == cat.id,
                            onClick = { onSelectCategory(cat) },
                            label = cat.title,
                        )
                    }
                }
            }
        }
        item(key = "tv-search") {
            OutlinedTextField(
                value = ui.query,
                onValueChange = onQuery,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                placeholder = { Text("Search channels") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            )
        }
        item(key = "tv-section") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    ui.selectedCategory?.title ?: "Channels",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (ui.channelsLoading) "Loading…" else "${shownChannels.size} channels",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant,
                )
            }
        }
        when {
            ui.channelsLoading -> item(key = "tv-loading") {
                Box(Modifier.fillMaxWidth().padding(vertical = 42.dp), contentAlignment = Alignment.Center) {
                    PlayPulseLoading()
                }
            }
            ui.channelsError != null -> item(key = "tv-error") {
                Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                    PlayPulseEmptyState(
                        icon = Icons.Rounded.ErrorOutline,
                        title = "Channels unavailable",
                        body = ui.channelsError,
                        action = "Try again" to { ui.selectedCategory?.let(onSelectCategory) },
                    )
                }
            }
            shownChannels.isEmpty() -> item(key = "tv-empty") {
                Box(Modifier.fillMaxWidth().padding(vertical = 42.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (query.isBlank()) "No channels in this category." else "No channels match \"$query\".",
                        style = MaterialTheme.typography.bodyLarge,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
            else -> items(shownChannels, key = { it.id + ":" + it.slug }) { channel ->
                LiveChannelCard(channel = channel, onClick = { onOpenChannel(channel) })
            }
        }
        item(key = "tv-footer") {
            Text(
                "Tap a channel to pick a stream. Some channels need a player that supports ClearKey DASH.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun EventsContent(
    ui: LiveEventsUi,
    statusTop: androidx.compose.ui.unit.Dp,
    inset: androidx.compose.ui.unit.Dp,
    barPad: PaddingValues,
    listState: androidx.compose.foundation.lazy.LazyListState,
    scrollMod: Modifier,
    onRefresh: () -> Unit,
    onSelectMode: (LiveMode) -> Unit,
    onOpenEvent: (LiveEvent) -> Unit,
    onAddPlaylist: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    if (ui.eventsLoading && ui.events.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(top = statusTop + 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            PlayPulseLoading()
            Spacer(Modifier.height(18.dp))
            Text("Loading live events…", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant)
        }
        return
    }
    if (ui.eventsError != null && ui.events.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(top = statusTop + 48.dp), contentAlignment = Alignment.Center) {
            PlayPulseEmptyState(
                icon = Icons.Rounded.ErrorOutline,
                title = "Events unavailable",
                body = ui.eventsError,
                action = "Try again" to onRefresh,
            )
        }
        return
    }
    if (ui.events.isEmpty() && !ui.eventsLoading) {
        Box(Modifier.fillMaxSize().padding(top = statusTop + 48.dp), contentAlignment = Alignment.Center) {
            PlayPulseEmptyState(
                icon = Icons.Rounded.LiveTv,
                title = "Nothing scheduled right now",
                body = "Tap refresh to check for new events, or open Live TV for channels.",
                action = "Refresh" to onRefresh,
            )
        }
        return
    }
    val shown = remember(ui.events, ui.selectedEventCategory) {
        if (ui.selectedEventCategory == "All") ui.events
        else ui.events.filter { it.category.equals(ui.selectedEventCategory, ignoreCase = true) }
    }
    val cats = remember(ui.eventCategories) { listOf("All") + ui.eventCategories }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().then(scrollMod),
        contentPadding = PaddingValues(
            start = inset,
            end = inset,
            top = statusTop + 72.dp,
            bottom = barPad.calculateBottomPadding() + 20.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "ev-header") {
            LiveHeader(
                subtitle = "Upcoming sports and entertainment events — tap one to choose a source.",
                refreshing = ui.eventsRefreshing,
                onRefresh = onRefresh,
                onAddPlaylist = onAddPlaylist,
            )
        }
        item(key = "ev-mode") {
            ModeSwitch(mode = ui.mode, onSelectMode = onSelectMode)
        }
        item(key = "ev-cats") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                items(cats, key = { it }) { cat ->
                    PlayPulseFilterChip(
                        selected = ui.selectedEventCategory.equals(cat, ignoreCase = true),
                        onClick = { ui.selectedEventCategory = cat },
                        label = cat,
                    )
                }
            }
        }
        item(key = "ev-section") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (ui.selectedEventCategory == "All") "Upcoming & live" else ui.selectedEventCategory,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${shown.size} events",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant,
                )
            }
        }
        if (shown.isEmpty()) {
            item(key = "ev-empty-filter") {
                Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "No events in this category.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(shown, key = { it.id + ":" + it.slug }) { event ->
                LiveEventCard(event = event, onClick = { onOpenEvent(event) })
            }
        }
        item(key = "ev-footer") {
            Text(
                "More sports and events are added throughout the day. Tap an event to choose a source.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun LiveHeader(
    subtitle: String,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onAddPlaylist: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "LIVE",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.primary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Watch what's on",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                )
            }
            IconButton(onClick = onRefresh, enabled = !refreshing) {
                if (refreshing) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = cs.primary)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = cs.onSurface)
                }
            }
        }
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp, end = 16.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = cs.primaryContainer.copy(alpha = 0.55f),
                contentColor = cs.onPrimaryContainer,
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Whatshot, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Live now & upcoming", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.weight(1f))
            FilledTonalButton(onClick = onAddPlaylist, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Playlist")
            }
        }
    }
}

@Composable
private fun ModeSwitch(mode: LiveMode, onSelectMode: (LiveMode) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiveModeChip(
            selected = mode == LiveMode.TV,
            label = "Live TV",
            icon = Icons.Rounded.LiveTv,
            onClick = { onSelectMode(LiveMode.TV) },
        )
        LiveModeChip(
            selected = mode == LiveMode.EVENTS,
            label = "Events",
            icon = Icons.Rounded.Schedule,
            onClick = { onSelectMode(LiveMode.EVENTS) },
        )
    }
}

@Composable
private fun LiveModeChip(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    PlayPulseFilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        leadingIcon = icon,
        pill = true,
    )
}

@Composable
private fun LiveChannelCard(channel: LiveChannel, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow, contentColor = cs.onSurface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(cs.primaryContainer.copy(alpha = 0.85f), cs.surfaceContainerHighest)
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (channel.image.isNotBlank()) {
                    RemoteArt(url = channel.image, modifier = Modifier.fillMaxSize().padding(8.dp))
                } else {
                    Icon(
                        Icons.Rounded.LiveTv,
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = channel.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = buildList {
                    if (channel.category.isNotBlank()) add(channel.category)
                    if (channel.formats.isNotEmpty()) add(channel.formats.take(2).joinToString(" / "))
                }.joinToString(" · ")
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Text(
                    text = if (channel.direct != null) "Stream ready" else "Multiple sources",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(shape = CircleShape, color = cs.primary, contentColor = cs.onPrimary) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = "Play ${channel.title}",
                    modifier = Modifier.padding(8.dp).size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun LiveEventCard(event: LiveEvent, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow, contentColor = cs.onSurface),
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(cs.primaryContainer.copy(alpha = 0.85f), cs.surfaceContainerHighest)
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    val art = event.logo.ifBlank { event.teamAFlag }
                    if (art.isNotBlank()) {
                        RemoteArt(url = art, modifier = Modifier.fillMaxSize().padding(8.dp))
                    } else {
                        Icon(
                            Icons.Rounded.SportsSoccer,
                            contentDescription = null,
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (event.category.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = cs.secondaryContainer,
                                contentColor = cs.onSecondaryContainer,
                            ) {
                                Text(
                                    event.category.uppercase(Locale.getDefault()),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        if (event.isHot) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = cs.primary,
                                contentColor = cs.onPrimary,
                            ) {
                                Text(
                                    "HOT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    val teams = when {
                        event.teamA.isBlank() || event.teamB.isBlank() -> ""
                        event.teamA.equals(event.teamB, ignoreCase = true) -> event.teamA
                        else -> "${event.teamA} vs ${event.teamB}"
                    }
                    val sub = teams.ifBlank { event.eventName }
                    if (sub.isNotBlank()) {
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    if (event.startTime.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = formatEventTime(event.startTime),
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(shape = CircleShape, color = cs.primary, contentColor = cs.onPrimary) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = "Open event sources",
                        modifier = Modifier.padding(8.dp).size(24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedSheet(
    title: String,
    meta: String,
    ui: LiveEventsUi,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onPlay: (List<LiveFeed>, Int) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Text(
                "Choose a source",
                style = MaterialTheme.typography.labelLarge,
                color = cs.primary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                modifier = Modifier.padding(top = 4.dp),
            )
            if (meta.isNotBlank()) {
                Text(
                    meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            when {
                ui.sheetLoading -> Box(Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
                    PlayPulseLoading()
                }
                ui.sheetError != null -> Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        ui.sheetError ?: "Could not load sources.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = cs.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onRetry) { Text("Try again") }
                }
                else -> Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ui.sheetFeeds.forEachIndexed { index, feed ->
                        Card(
                            onClick = { onPlay(ui.sheetFeeds, index) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerHigh, contentColor = cs.onSurface),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(shape = CircleShape, color = cs.primary, contentColor = cs.onPrimary) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.padding(6.dp).size(20.dp))
                                }
                                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                    Text(
                                        feed.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val tag = if (feed.entry.drmType != null) "ClearKey DRM · DASH" else "Live stream"
                                    Text(tag, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoteArt(url: String, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
            }
        },
        update = { iv ->
            if (iv.tag != url) {
                iv.tag = url
                iv.load(url) { crossfade(true) }
            }
        },
    )
}

private val eventTimeIn = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss Z", Locale.US)
private val eventTimeOut = DateTimeFormatter.ofPattern("EEE, d MMM · HH:mm", Locale.getDefault())

private fun formatEventTime(raw: String): String = runCatching {
    ZonedDateTime.parse(raw.trim(), eventTimeIn)
        .withZoneSameInstant(ZoneId.systemDefault())
        .format(eventTimeOut)
}.getOrElse { raw }
