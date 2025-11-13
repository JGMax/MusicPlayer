package gortea.jgmax.musicplayer.app.media.storage

import android.support.v4.media.MediaMetadataCompat

interface PlaylistStorage {
    fun updatePlaylist(playlist: List<MediaMetadataCompat>)
    suspend fun load()
    suspend fun load(action: (List<MediaMetadataCompat>) -> Unit)
    fun whenReady(action: (List<MediaMetadataCompat>) -> Unit): Boolean
    operator fun get(position: Int): MediaMetadataCompat
}