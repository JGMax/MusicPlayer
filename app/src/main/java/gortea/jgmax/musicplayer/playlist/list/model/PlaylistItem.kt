package gortea.jgmax.musicplayer.playlist.list.model

import android.net.Uri
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaMetadataCompat
import gortea.jgmax.musicplayer.playlist.list.util.PlaylistItemState

data class PlaylistItem(
    val id: String,
    val title: String,
    val artist: String,
    val bitmapUri: Uri?,
    val duration: Long,
    val state: PlaylistItemState
) {
    companion object {
        fun fromMediaItem(data: MediaBrowserCompat.MediaItem): PlaylistItem {
            val id = data.mediaId ?: throw IllegalArgumentException("Data must have mediaId")
            val duration =
                data.description.extras?.getLong(MediaMetadataCompat.METADATA_KEY_DURATION) ?: 0L
            return PlaylistItem(
                id = id,
                title = data.description.title.toString(),
                artist = data.description.subtitle.toString(),
                bitmapUri = data.description.iconUri,
                duration = duration,
                state = PlaylistItemState.StateStopped
            )
        }
    }
}
