package gortea.jgmax.musicplayer.player

import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Log
import androidx.lifecycle.*
import gortea.jgmax.musicplayer.R
import gortea.jgmax.musicplayer.app.base.BaseFragmentViewModel
import gortea.jgmax.musicplayer.app.base.state.LoadingState
import gortea.jgmax.musicplayer.app.util.observeOnce
import gortea.jgmax.musicplayer.app.media.MediaService
import gortea.jgmax.musicplayer.app.media.connection.MediaServiceConnection
import gortea.jgmax.musicplayer.app.media.extensions.*
import gortea.jgmax.musicplayer.app.media.util.ConnectionState
import javax.inject.Inject
import kotlin.math.roundToLong

class PlayerViewModel @Inject constructor(
    private val mediaServiceConnection: MediaServiceConnection
) : BaseFragmentViewModel() {
    private val handler = Handler(Looper.getMainLooper())
    private var observePosition = true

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
            checkHasNext()
            updateUI(current, playBackState)
        }
    }
    private val playbackStateObserver = Observer<PlaybackStateCompat?> {
        it?.let { state ->
            playBackState = state
            updateUI(currentMedia, state)
        }
    }

    private var playBackState: PlaybackStateCompat? = null
    private var currentMedia: MediaMetadataCompat? = null
    private var updateCurrentPosition = true

    private val _title = MutableLiveData("")
    val title: LiveData<String>
        get() = _title
    private val _artist = MutableLiveData("")
    val artist: LiveData<String>
        get() = _artist
    private val _artUri = MutableLiveData<Uri?>(null)
    val artUri: LiveData<Uri?>
        get() = _artUri
    private val _duration = MutableLiveData<Long>(-1)
    val duration: LiveData<Long>
        get() = _duration
    private val _currentTime = MutableLiveData<Long>(-1)
    val currentTime: LiveData<Long>
        get() = _currentTime
    private val _currentProgress = MutableLiveData<Long>(0)
    val currentProgress: LiveData<Long>
        get() = _currentProgress
    private val _bufferedAngle = MutableLiveData<Long>(0)
    val bufferedAngle: LiveData<Long>
        get() = _bufferedAngle
    private val _playPauseButtonRes = MutableLiveData(R.drawable.exo_controls_play)
    val playPauseButtonRes: LiveData<Int>
        get() = _playPauseButtonRes
    private val _showNextButton = MutableLiveData(false)
    val showNextButton: LiveData<Boolean>
        get() = _showNextButton

    private var bufferedPosition = 0L
    private var firstInit = true

    fun init() {
        if (!firstInit) return
        firstInit = false
        setLoadingState(LoadingState.StateLoading)
        mediaServiceConnection.subscribe(
            MediaService.RECENT_ROOT,
            object : MediaBrowserCompat.SubscriptionCallback() {
                override fun onChildrenLoaded(
                    parentId: String,
                    children: MutableList<MediaBrowserCompat.MediaItem>
                ) {
                    controls = mediaServiceConnection.transportControls
                    if (currentMedia == null) {
                        controls?.prepare()
                    }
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
        observePosition()
    }

    private fun checkHasNext() {
        mediaServiceConnection
            .sendCommand(MediaService.HAS_NEXT_COMMAND, null) { requestCode, result ->
                if (requestCode == MediaService.HAS_NEXT_RESULT_CODE) {
                    _showNextButton.value = result?.getBoolean(MediaService.HAS_NEXT_KEY) ?: true
                }
            }
    }

    private fun observePosition(): Boolean = handler.postDelayed({
        mediaServiceConnection.sendCommand(
            MediaService.GET_BUFFERED_AND_CURRENT_POSITION_COMMAND,
            null
        ) { resultCode, result ->
            when (resultCode) {
                MediaService.GET_BUFFERED_AND_CURRENT_POSITION_RESULT_CODE -> {
                    val currentPosition =
                        result?.getLong(MediaService.CURRENT_POSITION_KEY, -1) ?: -1
                    val bufferedPosition =
                        result?.getLong(MediaService.BUFFERED_POSITION_KEY, -1) ?: -1
                    updatePosition(currentPosition, bufferedPosition)
                }
            }
        }
        if (observePosition)
            observePosition()
    }, OBSERVE_POSITION_INTERVAL_MS)

    private fun updatePosition(currentPosition: Long, bufferedPosition: Long) {
        val duration = _duration.value ?: -1
        val bufferedAngle: Long
        val currentAngle: Long
        if (duration > 0 && duration >= bufferedPosition) {
            bufferedAngle = 360 * bufferedPosition / duration
            currentAngle = 360 * currentPosition / duration
        } else {
            bufferedAngle = 0
            currentAngle = 0
        }
        val currentProgress = if (bufferedAngle == 0L) {
            0
        } else {
            currentAngle * 100 / bufferedAngle
        }

        this._bufferedAngle.value = bufferedAngle
        this.bufferedPosition = bufferedPosition
        if (updateCurrentPosition) {
            this._currentTime.value = if (duration == -1L) -1 else currentPosition
            this._currentProgress.value = currentProgress
        }
    }

    private fun updateUI(media: MediaMetadataCompat?, state: PlaybackStateCompat?) {
        if (media == null) return
        _title.value = media.title
        _artist.value = media.artist
        _artUri.value = media.artUri
        _duration.value = media.duration

        if (state == null) return
        _playPauseButtonRes.postValue(
            when (state.isPlaying) {
                true -> R.drawable.exo_controls_pause
                else -> R.drawable.exo_controls_play
            }
        )
    }

    fun onPlayPauseClick() {
        playBackState?.let {
            if (it.isPlaying) {
                controls?.pause()
            } else {
                controls?.play()
            }
        }
    }

    fun onNextClick() {
        controls?.skipToNext()
    }

    fun onPreviousClick() {
        controls?.skipToPrevious()
    }

    fun updateTimeDuringSeek(progress: Int) {
        updateCurrentPosition = false
        _currentTime.value = (bufferedPosition * (progress.toDouble() / 100)).roundToLong()
    }

    fun seekToCurrentTime() {
        _currentTime.value?.let { controls?.seekTo(it) }
        updateCurrentPosition = true
    }

    override fun onCleared() {
        mediaServiceConnection.currentMedia.removeObserver(currentMediaObserver)
        mediaServiceConnection.playbackState.removeObserver(playbackStateObserver)
        rootMediaId.observeOnce { mediaServiceConnection.unsubscribe(it) }
        observePosition = false
    }

    private companion object {
        private const val OBSERVE_POSITION_INTERVAL_MS = 500L
    }
}