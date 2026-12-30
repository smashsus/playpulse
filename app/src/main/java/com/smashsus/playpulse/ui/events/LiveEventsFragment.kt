package com.smashsus.playpulse.ui.events

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.smashsus.playpulse.data.liveevents.LiveCategory
import com.smashsus.playpulse.data.liveevents.LiveChannel
import com.smashsus.playpulse.data.liveevents.LiveEvent
import com.smashsus.playpulse.data.liveevents.LiveEventsClient
import com.smashsus.playpulse.data.liveevents.LiveEventsPayload
import com.smashsus.playpulse.data.liveevents.LiveFeed
import com.smashsus.playpulse.player.PlayerActivity
import com.smashsus.playpulse.ui.main.MainActivity
import com.smashsus.playpulse.ui.m3e.PlayPulseLightTheme
import com.smashsus.playpulse.ui.m3e.PlayPulseTheme
import com.smashsus.playpulse.ui.m3e.components.OwnHeaderPage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

enum class LiveMode { TV, EVENTS }

@Stable
class LiveEventsUi {
    var mode by mutableStateOf(LiveMode.TV)

    var tvLoading by mutableStateOf(true)
    var tvRefreshing by mutableStateOf(false)
    var tvError by mutableStateOf<String?>(null)
    var tvLoadedOnce by mutableStateOf(false)
    var categories by mutableStateOf<List<LiveCategory>>(emptyList())
    var selectedCategory by mutableStateOf<LiveCategory?>(null)

    var channelsLoading by mutableStateOf(false)
    var channelsError by mutableStateOf<String?>(null)
    var channels by mutableStateOf<List<LiveChannel>>(emptyList())
    var query by mutableStateOf("")

    var eventsLoading by mutableStateOf(false)
    var eventsRefreshing by mutableStateOf(false)
    var eventsError by mutableStateOf<String?>(null)
    var eventsLoadedOnce by mutableStateOf(false)
    var events by mutableStateOf<List<LiveEvent>>(emptyList())
    var eventCategories by mutableStateOf<List<String>>(emptyList())
    var selectedEventCategory by mutableStateOf("All")

    var sheetTitle by mutableStateOf<String?>(null)
    var sheetMeta by mutableStateOf("")
    var sheetLoading by mutableStateOf(false)
    var sheetError by mutableStateOf<String?>(null)
    var sheetFeeds by mutableStateOf<List<LiveFeed>>(emptyList())

    var scrollTop by mutableIntStateOf(0)
}

class LiveEventsFragment : Fragment(), MainActivity.Section, OwnHeaderPage {

    private var ui: LiveEventsUi? = null
    private val channelCache = HashMap<String, List<LiveChannel>>()
    private var sheetRequest = 0

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val state = LiveEventsUi().also { ui = it }
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                PlayPulseTheme {
                    PlayPulseLightTheme {
                        LiveEventsScreen(
                            ui = state,
                            onRefresh = { refresh() },
                            onSelectMode = { switchMode(it) },
                            onSelectCategory = { selectCategory(it) },
                            onQuery = { state.query = it },
                            onOpenEvent = { openEvent(it) },
                            onOpenChannel = { openChannel(it) },
                            onCloseSheet = { state.sheetTitle = null },
                            onPlay = { feeds, index -> play(feeds, index) },
                            onAddPlaylist = { addPlaylist() },
                        )
                    }
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (ui?.tvLoadedOnce == false) loadTv(force = false)
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) {
            val state = ui ?: return
            if (state.mode == LiveMode.TV && !state.tvLoadedOnce) loadTv(force = false)
            if (state.mode == LiveMode.EVENTS && !state.eventsLoadedOnce) loadEvents(force = false)
        }
    }

    private fun refresh() {
        when (ui?.mode) {
            LiveMode.EVENTS -> loadEvents(force = true)
            else -> loadTv(force = true)
        }
    }

    private fun switchMode(mode: LiveMode) {
        val state = ui ?: return
        if (state.mode == mode) return
        state.mode = mode
        if (mode == LiveMode.TV && !state.tvLoadedOnce) loadTv(force = false)
        if (mode == LiveMode.EVENTS && !state.eventsLoadedOnce) loadEvents(force = false)
    }

    private fun loadTv(force: Boolean) {
        val state = ui ?: return
        if (!force && state.tvLoadedOnce) return
        if (state.tvRefreshing) return
        state.tvLoadedOnce = true
        if (force) {
            state.tvRefreshing = true
            channelCache.clear()
        } else {
            state.tvLoading = state.categories.isEmpty()
        }
        state.tvError = null
        val scopeOwner = viewLifecycleOwner
        scopeOwner.lifecycleScope.launch {
            try {
                val cats = LiveEventsClient.loadTvCategories(force)
                state.categories = cats
                val keep = state.selectedCategory?.let { old -> cats.firstOrNull { it.id == old.id } }
                val chosen = keep ?: cats.firstOrNull()
                state.selectedCategory = chosen
                if (chosen == null) {
                    state.channels = emptyList()
                    state.channelsError = "No live TV categories available."
                } else {
                    state.tvLoading = false
                    loadChannels(chosen, force = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (state.categories.isEmpty()) {
                    state.tvError = e.message?.takeIf { it.isNotBlank() } ?: "Could not reach live TV."
                }
            } finally {
                state.tvLoading = false
                state.tvRefreshing = false
            }
        }
    }

    private fun selectCategory(cat: LiveCategory) {
        val state = ui ?: return
        if (state.selectedCategory?.id == cat.id && state.channels.isNotEmpty()) return
        state.selectedCategory = cat
        state.query = ""
        val cached = channelCache[cat.id]
        if (cached != null) {
            state.channels = cached
            state.channelsError = null
            state.channelsLoading = false
        } else {
            loadChannels(cat, force = false)
        }
    }

    private fun loadChannels(cat: LiveCategory, force: Boolean) {
        val state = ui ?: return
        val cached = if (force) null else channelCache[cat.id]
        if (cached != null) {
            state.channels = cached
            state.channelsError = null
            state.channelsLoading = false
            return
        }
        state.channels = emptyList()
        state.channelsError = null
        state.channelsLoading = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val list = LiveEventsClient.loadChannels(cat)
                channelCache[cat.id] = list
                if (state.selectedCategory?.id == cat.id) {
                    state.channels = list
                    state.channelsError = null
                    if (list.isEmpty()) state.channelsError = "No channels in ${cat.title}."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (state.selectedCategory?.id == cat.id) {
                    state.channelsError = e.message?.takeIf { it.isNotBlank() } ?: "Could not load channels."
                }
            } finally {
                if (state.selectedCategory?.id == cat.id) state.channelsLoading = false
            }
        }
    }

    private fun loadEvents(force: Boolean) {
        val state = ui ?: return
        if (!force && state.eventsLoadedOnce) return
        if (state.eventsRefreshing) return
        state.eventsLoadedOnce = true
        if (force) state.eventsRefreshing = true else state.eventsLoading = state.events.isEmpty()
        state.eventsError = null
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val payload: LiveEventsPayload = LiveEventsClient.loadEvents(force)
                state.events = payload.events
                state.eventCategories = payload.categories
                if (state.selectedEventCategory != "All" &&
                    payload.categories.none { it.equals(state.selectedEventCategory, true) }
                ) {
                    state.selectedEventCategory = "All"
                }
                state.eventsError = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (state.events.isEmpty()) {
                    state.eventsError = e.message?.takeIf { it.isNotBlank() } ?: "Could not reach the live events service."
                }
            } finally {
                state.eventsLoading = false
                state.eventsRefreshing = false
            }
        }
    }

    private fun openEvent(event: LiveEvent) {
        val meta = listOfNotNull(
            event.eventName.takeIf { it.isNotBlank() && !it.equals(event.title, true) },
            event.category.takeIf { it.isNotBlank() },
            event.startTime.takeIf { it.isNotBlank() }?.let { formatTimeForSheet(it) },
        ).joinToString(" · ")
        openSheetLoad(event.title, meta, event.slug)
    }

    private fun openChannel(channel: LiveChannel) {
        val direct = channel.direct
        if (direct != null) {
            val state = ui ?: return
            sheetRequest++
            state.sheetTitle = channel.title
            state.sheetMeta = channel.category
            state.sheetLoading = false
            state.sheetError = null
            state.sheetFeeds = listOf(LiveFeed(channel.title, direct))
            return
        }
        val meta = listOfNotNull(
            channel.category.takeIf { it.isNotBlank() },
            channel.formats.takeIf { it.isNotEmpty() }?.joinToString(" / "),
        ).joinToString(" · ")
        openSheetLoad(channel.title, meta, channel.slug)
    }

    private fun openSheetLoad(title: String, meta: String, slug: String) {
        val state = ui ?: return
        val request = ++sheetRequest
        state.sheetTitle = title
        state.sheetMeta = meta
        state.sheetFeeds = emptyList()
        state.sheetError = null
        state.sheetLoading = true
        if (slug.isBlank()) {
            state.sheetLoading = false
            state.sheetError = "No playable sources for this channel."
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val list = LiveEventsClient.loadFeeds(slug)
                if (request == sheetRequest) {
                    state.sheetFeeds = list
                    if (list.isEmpty()) state.sheetError = "No playable sources for this channel."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (request == sheetRequest) {
                    state.sheetError = e.message?.takeIf { it.isNotBlank() } ?: "Could not load sources."
                }
            } finally {
                if (request == sheetRequest) state.sheetLoading = false
            }
        }
    }

    private fun retrySheet() {
        val state = ui ?: return
        val title = state.sheetTitle ?: return
        val channel = state.channels.firstOrNull { it.title == title }
        val event = state.events.firstOrNull { it.title == title }
        when {
            channel != null -> openChannel(channel)
            event != null -> openEvent(event)
        }
    }

    private fun play(feeds: List<LiveFeed>, index: Int) {
        if (feeds.isEmpty()) return
        val entries = feeds.map { it.entry }
        ui?.sheetTitle = null
        startActivity(PlayerActivity.linksIntent(requireContext(), entries, index.coerceIn(0, entries.lastIndex)))
    }

    private fun addPlaylist() {
        val act = activity as? MainActivity ?: return
        runCatching { act.dialogs.showAddChooser() }
    }

    override fun scrollToTop() {
        ui?.scrollTop = (ui?.scrollTop ?: 0) + 1
    }

    private fun formatTimeForSheet(raw: String): String = raw
}
