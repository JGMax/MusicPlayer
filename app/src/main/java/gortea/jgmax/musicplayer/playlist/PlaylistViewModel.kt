package gortea.jgmax.musicplayer.playlist

import android.os.Bundle
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.Transformations
import gortea.jgmax.musicplayer.R
import gortea.jgmax.musicplayer.app.base.BaseFragmentViewModel
import gortea.jgmax.musicplayer.app.base.state.LoadingState
import gortea.jgmax.musicplayer.app.media.MediaService
import gortea.jgmax.musicplayer.app.media.connection.MediaServiceConnection
import gortea.jgmax.musicplayer.app.media.extensions.id
import gortea.jgmax.musicplayer.app.media.extensions.isPlaying
import gortea.jgmax.musicplayer.app.media.util.ConnectionState
import gortea.jgmax.musicplayer.app.util.observeOnce
import gortea.jgmax.musicplayer.navigation.controller.Coordinator
import gortea.jgmax.musicplayer.playlist.list.model.PlaylistItem
import gortea.jgmax.musicplayer.playlist.list.util.PlaylistItemState
import javax.inject.Inject

class PlaylistViewModel @Inject constructor(
    private val mediaServiceConnection: MediaServiceConnection,
    private val coordinator: Coordinator
) : BaseFragmentViewModel() {

    private var itemsList = mutableListOf<PlaylistItem>()

    private val _items = MutableLiveData<List<PlaylistItem>>(itemsList)
    val items: LiveData<List<PlaylistItem>>
        get() = _items

    private var playBackState: PlaybackStateCompat? = null
    private var currentMedia: MediaMetadataCompat? = null

    private val rootMediaId: LiveData<String> =
        Transformations.map(mediaServiceConnection.connection) { connection ->
            if (connection == ConnectionState.CONNECTED) {
                mediaServiceConnection.rootMediaId
            } else {
                null
            }
        }

    private var controls: MediaControllerCompat.TransportControls? = null

    private val currentMediaObserver = Observer<MediaMetadataCompat?> {
        it?.let { current ->
            currentMedia = current
            updateListState(current, playBackState)
        }
    }
    private val playbackStateObserver = Observer<PlaybackStateCompat?> {
        it?.let { state ->
            playBackState = state
            updateListState(currentMedia, state)
        }
    }

    private var firstInit = true

    fun init() {
        if (!firstInit) return
        firstInit = false
        setLoadingState(LoadingState.StateLoading)
        mediaServiceConnection.subscribe(
            MediaService.PLAYLIST_PARENT,
            object : MediaBrowserCompat.SubscriptionCallback() {
                override fun onChildrenLoaded(
                    parentId: String,
                    children: MutableList<MediaBrowserCompat.MediaItem>
                ) {
                    controls = mediaServiceConnection.transportControls
                    if (playBackState?.isPlaying != true) {
                        controls?.prepare()
                    }
                    updateList(children.map { PlaylistItem.fromMediaItem(it) })
                    setLoadingState(LoadingState.StateSuccess)
                }

                override fun onError(parentId: String, options: Bundle) {
                    super.onError(parentId, options)
                    setLoadingState(LoadingState.StateError(R.string.unknown_error))
                    Log.e("SubscriptionError", "Subscription from $parentId failed")
                }
            }
        )
        mediaServiceConnection.currentMedia.observeForever(currentMediaObserver)
        mediaServiceConnection.playbackState.observeForever(playbackStateObserver)
    }

    private fun updateListState(media: MediaMetadataCompat?, state: PlaybackStateCompat?) {
        val activeIdx = itemsList.indexOfFirst { it.state != PlaylistItemState.StateStopped }
        if (activeIdx != -1) {
            itemsList[activeIdx] = itemsList[activeIdx].copy(state = PlaylistItemState.StateStopped)
        }
        val indexToActivate = itemsList.indexOfFirst { it.id == media?.id }
        if (indexToActivate != -1) {
            val indicatorRes = if (state?.isPlaying == true) {
                R.drawable.exo_controls_pause
            } else {
                R.drawable.exo_controls_play
            }
            itemsList[indexToActivate] =
                itemsList[indexToActivate].copy(state = PlaylistItemState.StateActive(indicatorRes))
        }

        updateItems(itemsList.toList())
    }

    private fun updateList(list: List<PlaylistItem>) {
        itemsList = list.toMutableList()
        updateItems(itemsList.toList())
    }

    private fun updateItems(list: List<PlaylistItem>) {
        if (list != _items.value) {
            _items.value = list
        }
    }

    fun onItemClick(item: PlaylistItem) {
        if (currentMedia?.id != item.id) {
            if (playBackState?.isPlaying == true) {
                controls?.playFromMediaId(item.id, null)
            } else {
                controls?.prepareFromMediaId(item.id, null)
            }
        }
        coordinator.navigateToPlayer()
    }

    fun onItemImageClick() {
        if (playBackState?.isPlaying == true) {
            controls?.pause()
        } else {
            controls?.play()
        }
    }

    fun onTryAgainClick() {
        firstInit = true
        init()
    }

    override fun onCleared() {
        super.onCleared()
        mediaServiceConnection.currentMedia.removeObserver(currentMediaObserver)
        mediaServiceConnection.playbackState.removeObserver(playbackStateObserver)
        rootMediaId.observeOnce { mediaServiceConnection.unsubscribe(it) }
    }
}