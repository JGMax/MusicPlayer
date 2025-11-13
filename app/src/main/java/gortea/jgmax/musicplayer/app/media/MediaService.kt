package gortea.jgmax.musicplayer.app.media

import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.ResultReceiver
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaBrowserCompat.MediaItem.FLAG_PLAYABLE
import android.support.v4.media.MediaDescriptionCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.media.MediaBrowserServiceCompat
import com.google.android.exoplayer2.*
import com.google.android.exoplayer2.ext.mediasession.MediaSessionConnector
import com.google.android.exoplayer2.ext.mediasession.TimelineQueueNavigator
import com.google.android.exoplayer2.ui.PlayerNotificationManager
import com.google.android.exoplayer2.upstream.DefaultDataSourceFactory
import com.google.android.exoplayer2.util.Util
import dagger.hilt.android.AndroidEntryPoint
import gortea.jgmax.musicplayer.app.media.extensions.*
import gortea.jgmax.musicplayer.app.media.notification.NotificationManager
import gortea.jgmax.musicplayer.app.media.storage.PlaylistStorage
import gortea.jgmax.musicplayer.app.media.storage.RecentMediaStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject


@AndroidEntryPoint
class MediaService : MediaBrowserServiceCompat() {

    private lateinit var notificationManager: NotificationManager
    private lateinit var mediaSession: MediaSessionCompat
    private lateinit var mediaSessionConnector: MediaSessionConnector

    @Inject
    lateinit var playlistStorage: PlaylistStorage

    @Inject
    lateinit var recentMediaStorage: RecentMediaStorage

    @Inject
    lateinit var player: ExoPlayer

    private val playerListener = PlayerListener()

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    private var isForegroundService = false

    override fun onCreate() {
        super.onCreate()
        player.addListener(playerListener)
        player.setSeekParameters(SeekParameters.CLOSEST_SYNC)

        val sessionActivityPendingIntent =
            packageManager?.getLaunchIntentForPackage(packageName)?.let { sessionIntent ->
                sessionIntent.flags =
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP

                PendingIntent.getActivity(this, 0, sessionIntent, PendingIntent.FLAG_CANCEL_CURRENT)
            }

        mediaSession = MediaSessionCompat(this, "MediaService")
            .apply {
                isActive = true
                setSessionActivity(sessionActivityPendingIntent)
            }
        sessionToken = mediaSession.sessionToken

        notificationManager = NotificationManager(
            this,
            mediaSession.sessionToken,
            PlayerNotificationListener()
        )

        serviceScope.launch { playlistStorage.load() }

        mediaSessionConnector = MediaSessionConnector(mediaSession)
        mediaSessionConnector.setPlaybackPreparer(PlaybackPreparer())
        mediaSessionConnector.setQueueNavigator(QueueNavigator(mediaSession))
        mediaSessionConnector.setPlayer(player)
    }

    override fun onTaskRemoved(rootIntent: Intent) {
        saveRecentSongToStorage()
        super.onTaskRemoved(rootIntent)

        player.apply {
            playWhenReady = false
            stop()
            clearMediaItems()
        }
    }

    override fun onDestroy() {
        mediaSession.run {
            isActive = false
            release()
        }
        serviceJob.cancel()
        player.apply {
            playWhenReady = false
            stop()
            clearMediaItems()
            removeListener(playerListener)
            release()
        }
    }

    override fun onGetRoot(
        clientPackageName: String,
        clientUid: Int,
        rootHints: Bundle?
    ): BrowserRoot {
        val rootExtras = Bundle().apply {
            putBoolean(CONTENT_STYLE_SUPPORTED, true)
            putInt(CONTENT_STYLE_BROWSABLE_HINT, CONTENT_STYLE_GRID)
            putInt(CONTENT_STYLE_PLAYABLE_HINT, CONTENT_STYLE_LIST)
        }
        return BrowserRoot(RECENT_ROOT, rootExtras)
    }

    override fun onLoadChildren(
        parentId: String,
        result: Result<MutableList<MediaBrowserCompat.MediaItem>>
    ) {
        if (parentId == RECENT_ROOT) {
            var answer = recentMediaStorage.loadRecentSong()?.let { song -> mutableListOf(song) }
            if (answer != null) {
                result.sendResult(answer)
            } else {
                val isReady = playlistStorage.whenReady {
                    answer = it.map { item ->
                        MediaBrowserCompat.MediaItem(item.description, FLAG_PLAYABLE)
                    }.toMutableList()
                    result.sendResult(answer)
                }
                if (!isReady)
                    result.detach()
            }
        } else if (parentId == PLAYLIST_PARENT) {
            val isReady = playlistStorage.whenReady {
                val answer = it.map { item ->
                    val songDuration = Bundle()
                    songDuration.putLong(MediaMetadataCompat.METADATA_KEY_DURATION, item.duration)

                    val desc = MediaDescriptionCompat.Builder()
                        .setMediaId(item.id)
                        .setTitle(item.title)
                        .setSubtitle(item.artist)
                        .setDescription(item.description.description)
                        .setIconUri(item.artUri)
                        .setExtras(songDuration)
                        .build()
                    MediaBrowserCompat.MediaItem(desc, FLAG_PLAYABLE)
                }.toMutableList()
                result.sendResult(answer)
            }
            if (!isReady)
                result.detach()
        }
    }

    private inner class PlayerNotificationListener :
        PlayerNotificationManager.NotificationListener {
        override fun onNotificationPosted(
            notificationId: Int,
            notification: Notification,
            ongoing: Boolean
        ) {
            if (ongoing && !isForegroundService) {
                ContextCompat.startForegroundService(
                    applicationContext,
                    Intent(applicationContext, this@MediaService.javaClass)
                )

                startForeground(notificationId, notification)
                isForegroundService = true
            }
        }

        override fun onNotificationCancelled(notificationId: Int, dismissedByUser: Boolean) {
            notificationManager.hideNotification()
            stopForeground(true)
            isForegroundService = false
            stopSelf()
        }
    }

    private inner class PlayerListener : Player.Listener {

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                notificationManager.showNotificationForPlayer(player)
            }
        }

        override fun onPlayerStateChanged(playWhenReady: Boolean, playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING, Player.STATE_READY -> {
                    if (playbackState == Player.STATE_READY) {
                        saveRecentSongToStorage()
                        if (!playWhenReady) {
                            stopForeground(false)
                            isForegroundService = false
                        }
                    }
                }
                Player.STATE_IDLE -> {
                    if (!playWhenReady) {
                        notificationManager.hideNotification()
                    }
                }
                else -> notificationManager.hideNotification()
            }
        }
    }

    private inner class QueueNavigator(
        mediaSession: MediaSessionCompat
    ) : TimelineQueueNavigator(mediaSession) {
        override fun getMediaDescription(player: Player, windowIndex: Int): MediaDescriptionCompat {
            return playlistStorage[windowIndex].description
        }
    }

    private inner class PlaybackPreparer : MediaSessionConnector.PlaybackPreparer {

        override fun getSupportedPrepareActions(): Long =
            PlaybackStateCompat.ACTION_PREPARE_FROM_MEDIA_ID or
                    PlaybackStateCompat.ACTION_PLAY_FROM_MEDIA_ID or
                    PlaybackStateCompat.ACTION_PREPARE or
                    PlaybackStateCompat.ACTION_SEEK_TO or
                    PlaybackStateCompat.ACTION_PLAY_PAUSE or
                    PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                    PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS

        override fun onPrepare(playWhenReady: Boolean) {
            val recentSong = recentMediaStorage.loadRecentSong()
            if (recentSong?.mediaId != null) {
                onPrepareFromMediaId(
                    requireNotNull(recentSong.mediaId),
                    playWhenReady,
                    recentSong.description.extras
                )
            } else {
                playlistStorage.whenReady {
                    onPrepareFromMediaId(
                        requireNotNull(it[0].id),
                        playWhenReady,
                        null
                    )
                }
            }
        }

        override fun onPrepareFromMediaId(
            mediaId: String,
            playWhenReady: Boolean,
            extras: Bundle?
        ) {
            playlistStorage.whenReady { list ->
                val itemToPlay: MediaMetadataCompat? = list.find { item -> item.id == mediaId }

                if (itemToPlay == null) {
                    Log.w("MediaService", "Content not found: MediaID=$mediaId")
                } else {
                    val playbackStartPositionMs =
                        extras?.getLong(PLAYBACK_START_POSITION_KEY, C.TIME_UNSET)
                            ?: C.TIME_UNSET

                    preparePlaylist(
                        list,
                        itemToPlay,
                        playWhenReady,
                        playbackStartPositionMs
                    )
                }
            }
        }

        override fun onPrepareFromSearch(query: String, playWhenReady: Boolean, extras: Bundle?) =
            Unit

        override fun onPrepareFromUri(uri: Uri, playWhenReady: Boolean, extras: Bundle?) = Unit

        override fun onCommand(
            player: Player,
            controlDispatcher: ControlDispatcher,
            command: String,
            extras: Bundle?,
            cb: ResultReceiver?
        ): Boolean {
            return when (command) {
                GET_BUFFERED_AND_CURRENT_POSITION_COMMAND -> {
                    cb?.send(
                        GET_BUFFERED_AND_CURRENT_POSITION_RESULT_CODE,
                        getBufferedAndCurrentPositionCommand(player)
                    )
                    true
                }
                HAS_NEXT_COMMAND -> {
                    cb?.send(HAS_NEXT_RESULT_CODE, hasNextCommand(player))
                    true
                }
                else -> false
            }
        }
    }

    private fun hasNextCommand(player: Player): Bundle {
        return bundleOf(HAS_NEXT_KEY to player.hasNextWindow())
    }

    private fun getBufferedAndCurrentPositionCommand(player: Player): Bundle {
        return bundleOf(
            CURRENT_POSITION_KEY to player.contentPosition,
            BUFFERED_POSITION_KEY to player.bufferedPosition
        )
    }

    private fun preparePlaylist(
        metadataList: List<MediaMetadataCompat>,
        itemToPlay: MediaMetadataCompat?,
        playWhenReady: Boolean,
        playbackStartPositionMs: Long
    ) {
        val initialWindowIndex = if (itemToPlay == null) 0 else metadataList.indexOf(itemToPlay)
        playlistStorage.updatePlaylist(metadataList)

        player.playWhenReady = playWhenReady
        player.stop()
        player.clearMediaItems()

        val mediaSource = metadataList.toMediaSource(
            DefaultDataSourceFactory(
                this,
                Util.getUserAgent(this, USER_AGENT),
                null
            )
        )
        player.setMediaSource(mediaSource)
        player.prepare()
        player.seekTo(initialWindowIndex, playbackStartPositionMs)
    }


    private fun saveRecentSongToStorage() {
        playlistStorage.whenReady {
            val description = it[player.currentWindowIndex].description
            val position = player.currentPosition

            serviceScope.launch {
                recentMediaStorage.saveRecentMedia(description, position)
            }
        }
    }

    companion object {
        const val PLAYBACK_START_POSITION_KEY = "playback_start_position"

        /** Content styling constants */
        private const val CONTENT_STYLE_BROWSABLE_HINT =
            "android.media.browse.CONTENT_STYLE_BROWSABLE_HINT"
        private const val CONTENT_STYLE_PLAYABLE_HINT =
            "android.media.browse.CONTENT_STYLE_PLAYABLE_HINT"
        private const val CONTENT_STYLE_SUPPORTED = "android.media.browse.CONTENT_STYLE_SUPPORTED"
        private const val CONTENT_STYLE_LIST = 1
        private const val CONTENT_STYLE_GRID = 2
        const val RECENT_ROOT = "__RECENT__"
        const val PLAYLIST_PARENT = "__PLAYLIST__"
        const val GET_BUFFERED_AND_CURRENT_POSITION_COMMAND =
            "get_buffered_and_current_position_command"
        const val GET_BUFFERED_AND_CURRENT_POSITION_RESULT_CODE = 1
        const val BUFFERED_POSITION_KEY = "buffered_position_key"
        const val CURRENT_POSITION_KEY = "current_position_key"

        const val HAS_NEXT_COMMAND = "has_next_command"
        const val HAS_NEXT_RESULT_CODE = 2
        const val HAS_NEXT_KEY = "has_next_key"

        private const val USER_AGENT = "user.agent"
    }
}
