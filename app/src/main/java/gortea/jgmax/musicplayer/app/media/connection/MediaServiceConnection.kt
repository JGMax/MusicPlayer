package gortea.jgmax.musicplayer.app.media.connection

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ResultReceiver
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.lifecycle.MutableLiveData
import gortea.jgmax.musicplayer.app.media.extensions.id
import gortea.jgmax.musicplayer.app.media.util.ConnectionState

class MediaServiceConnection(context: Context, serviceComponentName: ComponentName) {
    val connection = MutableLiveData(ConnectionState.DISCONNECTED)
    val playbackState = MutableLiveData<PlaybackStateCompat?>(null)
    val currentMedia = MutableLiveData<MediaMetadataCompat?>(null)

    val rootMediaId: String get() = mediaBrowser.root
    val transportControls: MediaControllerCompat.TransportControls
        get() = mediaController.transportControls

    private lateinit var mediaController: MediaControllerCompat

    private val mediaBrowserConnectionCallback = BrowserConnectionCallback(context)
    private val mediaBrowser = MediaBrowserCompat(
        context,
        serviceComponentName,
        mediaBrowserConnectionCallback, null
    ).apply { connect() }

    fun subscribe(parentId: String, callback: MediaBrowserCompat.SubscriptionCallback) {
        mediaBrowser.subscribe(parentId, callback)
    }

    fun unsubscribe(parentId: String, callback: MediaBrowserCompat.SubscriptionCallback? = null) {
        if (callback == null) {
            mediaBrowser.unsubscribe(parentId)
        } else {
            mediaBrowser.unsubscribe(parentId, callback)
        }
    }

    fun sendCommand(
        command: String,
        parameters: Bundle?,
        resultCallback: ((Int, Bundle?) -> Unit) = { _, _ -> }
    ): Boolean {
        return if (mediaBrowser.isConnected) {
            val resultReceiver = object : ResultReceiver(Handler(Looper.getMainLooper())) {
                override fun onReceiveResult(resultCode: Int, resultData: Bundle?) {
                    resultCallback(resultCode, resultData)
                }
            }
            mediaController.sendCommand(command, parameters, resultReceiver)
            true
        } else {
            false
        }
    }

    private inner class BrowserConnectionCallback(private val context: Context) :
        MediaBrowserCompat.ConnectionCallback() {

        override fun onConnected() {
            super.onConnected()
            mediaController = MediaControllerCompat(context, mediaBrowser.sessionToken).apply {
                registerCallback(MediaControllerCallback())
            }
            connection.postValue(ConnectionState.CONNECTED)
        }

        override fun onConnectionSuspended() {
            super.onConnectionSuspended()
            connection.postValue(ConnectionState.DISCONNECTED)
        }

        override fun onConnectionFailed() {
            super.onConnectionFailed()
            connection.postValue(ConnectionState.DISCONNECTED)
        }
    }

    private inner class MediaControllerCallback : MediaControllerCompat.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackStateCompat?) {
            playbackState.postValue(state)
        }

        override fun onMetadataChanged(metadata: MediaMetadataCompat?) {
            if (metadata?.id != null) {
                currentMedia.postValue(metadata)
            } else {
                currentMedia.postValue(null)
            }
        }

        override fun onSessionEvent(event: String?, extras: Bundle?) {
            super.onSessionEvent(event, extras)
            when (event) {
                NETWORK_FAILURE_EVENT -> connection.postValue(ConnectionState.NETWORK_FAILURE)
            }
        }

        override fun onSessionDestroyed() {
            mediaBrowserConnectionCallback.onConnectionSuspended()
        }
    }

    companion object {
        const val NETWORK_FAILURE_EVENT = "com.example.android.uamp.media.session.NETWORK_FAILURE"
    }
}