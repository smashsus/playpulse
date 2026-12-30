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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.load
import coil3.request.crossfade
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
    onOpenEvent: (LiveEvent) -> Unit,
    onCloseEvent: () -> Unit,
    onPlay: (List<LiveFeed>, Int) -> Unit,
    onAddPlaylist: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val listState = rememberLazyListState()
    val barPad = rememberShellBarPadding(gap = 16.dp)
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val inset = 20.dp
    val scrollMod = if (activity != null) Modifier.shellBarScroll(activity) else Modifier

    LaunchedEffect(ui.scrollTop) {
        if (ui.scrollTop > 0) {
            if (listState.firstVisibleItemIndex > 4) listState.scrollToItem(4)
            listState.animateScrollToItem(0)
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        if (ui.loading && ui.events.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(top = statusTop + 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                PlayPulseLoading()
                Spacer(Modifier.height(18.dp))
                Text("Loading live events…", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else if (ui.error != null && ui.events.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(top = statusTop + 48.dp), contentAlignment = Alignment.Center) {
                PlayPulseEmptyState(
                    icon = Icons.Rounded.ErrorOutline,
                    title = "Events unavailable",
                    body = ui.error,
                    action = "Try again" to onRefresh,
                )
            }
        } else if (ui.events.isEmpty() && !ui.loading) {
            Box(Modifier.fillMaxSize().padding(top = statusTop + 48.dp), contentAlignment = Alignment.Center) {
                PlayPulseEmptyState(
                    icon = Icons.Rounded.LiveTv,
                    title = "Nothing live right now",
                    body = "Pull down or tap refresh to check for new events.",
                    action = "Refresh" to onRefresh,
                )
            }
        } else {
            val shown = remember(ui.events, ui.selectedCategory) {
                if (ui.selectedCategory == "All") ui.events
                else ui.events.filter { it.category.equals(ui.selectedCategory, ignoreCase = true) }
            }
            val cats = remember(ui.categories) { listOf("All") + ui.categories }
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
                item(key = "header") {
                    LazyEventsHeader(
                        eventCount = ui.events.size,
                        refreshing = ui.refreshing,
                        onRefresh = onRefresh,
                        onAddPlaylist = onAddPlaylist,
                    )
                }
                item(key = "cats") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(cats, key = { it }) { cat ->
                            PlayPulseFilterChip(
                                selected = ui.selectedCategory.equals(cat, ignoreCase = true),
                                onClick = { ui.selectedCategory = cat },
                                label = cat,
                            )
                        }
                    }
                }
                item(key = "section") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (ui.selectedCategory == "All") "Upcoming & live" else ui.selectedCategory,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${shown.size} events",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (shown.isEmpty()) {
                    item(key = "empty-filter") {
                        Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "No events in this category.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(shown, key = { it.id + ":" + it.slug }) { event ->
                        LiveEventCard(event = event, onClick = { onOpenEvent(event) })
                    }
                }
                item(key = "footer") {
                    Text(
                        "More sports and events are added throughout the day. Tap an event to choose a source.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp, bottom = 8.dp),
                    )
                }
            }
        }
    }

    val sheetEvent = ui.sheetEvent
    if (sheetEvent != null) {
        FeedSheet(
            event = sheetEvent,
            ui = ui,
            onDismiss = onCloseEvent,
            onRetry = { onOpenEvent(sheetEvent) },
            onPlay = onPlay,
        )
    }
}

@Composable
private fun LazyEventsHeader(
    eventCount: Int,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onAddPlaylist: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "LIVE EVENTS",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.primary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "What's on now",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                )
            }
            IconButton(onClick = onRefresh, enabled = !refreshing) {
                if (refreshing) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = cs.primary)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh live events", tint = cs.onSurface)
                }
            }
        }
        Text(
            "Cricket, football, WWE, UFC and more — pick an event, then choose a source.",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp, end = 16.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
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
                    Text("$eventCount live & upcoming", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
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
    event: LiveEvent,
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
                event.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                modifier = Modifier.padding(top = 4.dp),
            )
            val meta = listOfNotNull(
                event.eventName.takeIf { it.isNotBlank() && !it.equals(event.title, true) },
                event.category.takeIf { it.isNotBlank() },
                event.startTime.takeIf { it.isNotBlank() }?.let { formatEventTime(it) },
            ).joinToString(" · ")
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
                ui.feedsLoading -> Box(Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
                    PlayPulseLoading()
                }
                ui.feedsError != null -> Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        ui.feedsError ?: "Could not load sources.",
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
                    ui.feeds.forEachIndexed { index, feed ->
                        Card(
                            onClick = { onPlay(ui.feeds, index) },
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
