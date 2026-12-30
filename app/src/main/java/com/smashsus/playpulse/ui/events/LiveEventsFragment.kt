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
import com.smashsus.playpulse.data.liveevents.LiveEvent
import com.smashsus.playpulse.data.liveevents.LiveEventsClient
import com.smashsus.playpulse.data.liveevents.LiveFeed
import com.smashsus.playpulse.data.liveevents.LiveEventsPayload
import com.smashsus.playpulse.player.PlayerActivity
import com.smashsus.playpulse.ui.main.MainActivity
import com.smashsus.playpulse.ui.m3e.PlayPulseTheme
import com.smashsus.playpulse.ui.m3e.components.OwnHeaderPage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Stable
class LiveEventsUi {
    var loading by mutableStateOf(true)
    var refreshing by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var events by mutableStateOf<List<LiveEvent>>(emptyList())
    var categories by mutableStateOf<List<String>>(emptyList())
    var selectedCategory by mutableStateOf("All")
    var sheetEvent by mutableStateOf<LiveEvent?>(null)
    var feedsLoading by mutableStateOf(false)
    var feedsError by mutableStateOf<String?>(null)
    var feeds by mutableStateOf<List<LiveFeed>>(emptyList())
    var scrollTop by mutableIntStateOf(0)
    var loadedOnce by mutableStateOf(false)
}

class LiveEventsFragment : Fragment(), MainActivity.Section, OwnHeaderPage {

    private var ui: LiveEventsUi? = null
    private var compose: ComposeView? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val state = LiveEventsUi().also { ui = it }
        return ComposeView(requireContext()).apply {
            compose = this
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                PlayPulseTheme {
                    com.smashsus.playpulse.ui.m3e.PlayPulseLightTheme {
                        LiveEventsScreen(
                            ui = state,
                            onRefresh = { load(force = true) },
                            onOpenEvent = { event -> openFeeds(event) },
                            onCloseEvent = { state.sheetEvent = null },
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
        if (ui?.loadedOnce == false) load(force = false)
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && ui?.loadedOnce == false) load(force = false)
    }

    private fun load(force: Boolean) {
        val state = ui ?: return
        if (!force && state.loadedOnce) return
        if (state.refreshing) return
        state.loadedOnce = true
        if (force) state.refreshing = true else state.loading = state.events.isEmpty()
        state.error = null
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val payload: LiveEventsPayload = LiveEventsClient.loadEvents(force)
                state.events = payload.events
                state.categories = payload.categories
                if (state.selectedCategory != "All" && payload.categories.none { it.equals(state.selectedCategory, true) }) {
                    state.selectedCategory = "All"
                }
                state.error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (state.events.isEmpty()) {
                    state.error = e.message?.takeIf { it.isNotBlank() } ?: "Could not reach the live events service."
                }
            } finally {
                state.loading = false
                state.refreshing = false
            }
        }
    }

    private fun openFeeds(event: LiveEvent) {
        val state = ui ?: return
        state.sheetEvent = event
        state.feeds = emptyList()
        state.feedsError = null
        state.feedsLoading = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val list = LiveEventsClient.loadFeeds(event.slug)
                if (state.sheetEvent?.id == event.id) {
                    state.feeds = list
                    if (list.isEmpty()) state.feedsError = "No playable sources for this event."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (state.sheetEvent?.id == event.id) {
                    state.feedsError = e.message?.takeIf { it.isNotBlank() } ?: "Could not load sources."
                }
            } finally {
                if (state.sheetEvent?.id == event.id) state.feedsLoading = false
            }
        }
    }

    private fun play(feeds: List<LiveFeed>, index: Int) {
        if (feeds.isEmpty()) return
        val entries = feeds.map { it.entry }
        ui?.sheetEvent = null
        startActivity(PlayerActivity.linksIntent(requireContext(), entries, index.coerceIn(0, entries.lastIndex)))
    }

    private fun addPlaylist() {
        val act = activity as? MainActivity ?: return
        runCatching { act.dialogs.showAddChooser() }
    }

    override fun scrollToTop() {
        ui?.scrollTop = (ui?.scrollTop ?: 0) + 1
    }
}
