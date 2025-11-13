package gortea.jgmax.musicplayer.app.media.extensions

import android.net.Uri
import android.support.v4.media.MediaMetadataCompat
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.source.ConcatenatingMediaSource
import com.google.android.exoplayer2.source.ProgressiveMediaSource
import com.google.android.exoplayer2.upstream.DataSource
import gortea.jgmax.musicplayer.app.storage.model.MusicModel

inline val MediaMetadataCompat.id: String?
    get() = getString(MediaMetadataCompat.METADATA_KEY_MEDIA_ID)

inline val MediaMetadataCompat.title: String
    get() = getString(MediaMetadataCompat.METADATA_KEY_TITLE) ?: ""

inline val MediaMetadataCompat.artist: String
    get() = description.subtitle?.toString() ?: ""

inline val MediaMetadataCompat.duration
    get() = getLong(MediaMetadataCompat.METADATA_KEY_DURATION)

inline val MediaMetadataCompat.mediaUri: Uri
    get() = Uri.parse(this.getString(MediaMetadataCompat.METADATA_KEY_MEDIA_URI))


inline val MediaMetadataCompat.artUri: Uri?
    get() {
        val value = this.getString(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON_URI)
        return value?.let { Uri.parse(it) }
    }


fun MediaMetadataCompat.Builder.from(musicModel: MusicModel): MediaMetadataCompat.Builder {
    putString(MediaMetadataCompat.METADATA_KEY_MEDIA_ID, musicModel.id)
    putString(MediaMetadataCompat.METADATA_KEY_AUTHOR, musicModel.artist)
    putString(MediaMetadataCompat.METADATA_KEY_TITLE, musicModel.title)
    putLong(MediaMetadataCompat.METADATA_KEY_DURATION, musicModel.duration)
    putString(MediaMetadataCompat.METADATA_KEY_MEDIA_URI, musicModel.trackUri)
    putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON_URI, musicModel.bitmapUri)
    return this
}

fun List<MediaMetadataCompat>.toMediaSource(
    dataSourceFactory: DataSource.Factory
): ConcatenatingMediaSource {

    val concatenatingMediaSource = ConcatenatingMediaSource()
    forEach {
        concatenatingMediaSource.addMediaSource(it.toMediaSource(dataSourceFactory))
    }
    return concatenatingMediaSource
}

fun MediaMetadataCompat.toMediaSource(dataSourceFactory: DataSource.Factory) =
    ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(MediaItem.fromUri(mediaUri))