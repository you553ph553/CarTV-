package com.example.car.auto

import android.content.Context
import com.example.car.CarKeys
import com.example.data.SnrtChannels
import com.example.player.PlayerHolder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * État de lecture partagé entre les écrans Android Auto (`CarAppService`),
 * le service média (`CartvMediaSessionService`) et la `MediaSession` existante (`CarKeys`).
 */
object CartvAutoPlaybackController {

    data class ChannelEntry(
        val id: String,
        val title: String,
        val group: String
    )

    data class PlaybackSnapshot(
        val channels: List<ChannelEntry> = emptyList(),
        val currentIndex: Int = 0,
        val isPlaying: Boolean = false
    ) {
        val currentChannel: ChannelEntry?
            get() = channels.getOrNull(currentIndex)
    }

    private val _state = MutableStateFlow(PlaybackSnapshot())
    val state: StateFlow<PlaybackSnapshot> = _state.asStateFlow()

    fun ensureLoaded(context: Context): List<ChannelEntry> {
        val current = _state.value.channels
        if (current.isNotEmpty()) return current

        val entries = runCatching {
            SnrtChannels.loadChannels(context.applicationContext, preferCachedRemote = true).first
                .map { ch ->
                    ChannelEntry(
                        id = ch.id,
                        title = ch.name,
                        group = ch.groupTitle
                    )
                }
        }.getOrDefault(emptyList())

        val safeEntries = if (entries.isNotEmpty()) {
            entries
        } else {
            listOf(ChannelEntry(id = "default", title = "CarTV+", group = "Direct"))
        }

        _state.value = PlaybackSnapshot(
            channels = safeEntries,
            currentIndex = 0,
            isPlaying = PlayerHolder.player?.isPlaying == true
        )
        return safeEntries
    }

    fun selectIndex(context: Context, index: Int, autoPlay: Boolean = true): ChannelEntry? {
        val list = ensureLoaded(context)
        if (list.isEmpty()) return null
        val bounded = ((index % list.size) + list.size) % list.size
        val selected = list[bounded]
        _state.value = _state.value.copy(
            channels = list,
            currentIndex = bounded,
            isPlaying = autoPlay
        )
        PlayerHolder.player?.let { exo ->
            if (autoPlay) exo.playWhenReady = true else exo.pause()
        }
        syncMetadata(list, bounded, autoPlay)
        return selected
    }

    fun selectById(context: Context, id: String, autoPlay: Boolean = true): ChannelEntry? {
        val list = ensureLoaded(context)
        val idx = list.indexOfFirst { it.id == id }
        return if (idx >= 0) selectIndex(context, idx, autoPlay) else null
    }

    fun setPlaying(context: Context, playing: Boolean) {
        val list = ensureLoaded(context)
        val idx = _state.value.currentIndex.coerceIn(0, (list.size - 1).coerceAtLeast(0))
        _state.value = _state.value.copy(isPlaying = playing)
        PlayerHolder.player?.let { exo ->
            if (playing) exo.play() else exo.pause()
        }
        syncMetadata(list, idx, playing)
    }

    fun togglePlayPause(context: Context) {
        setPlaying(context, !_state.value.isPlaying)
    }

    fun skipNext(context: Context): ChannelEntry? {
        return selectIndex(context, _state.value.currentIndex + 1, autoPlay = true)
    }

    fun skipPrevious(context: Context): ChannelEntry? {
        return selectIndex(context, _state.value.currentIndex - 1, autoPlay = true)
    }

    internal fun setChannelsForTest(entries: List<ChannelEntry>, currentIndex: Int = 0, isPlaying: Boolean = false) {
        _state.value = PlaybackSnapshot(
            channels = entries,
            currentIndex = currentIndex.coerceIn(0, (entries.size - 1).coerceAtLeast(0)),
            isPlaying = isPlaying
        )
    }

    private fun syncMetadata(list: List<ChannelEntry>, index: Int, isPlaying: Boolean) {
        val channel = list.getOrNull(index) ?: return
        CarKeys.updateNowPlaying(
            title = channel.title,
            group = channel.group,
            index = index,
            total = list.size,
            isPlaying = isPlaying,
            queueNames = list.map { it.title }
        )
    }
}
