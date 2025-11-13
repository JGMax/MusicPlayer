package gortea.jgmax.musicplayer.app.media.storage

import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaDescriptionCompat

interface RecentMediaStorage {
    suspend fun saveRecentMedia(description: MediaDescriptionCompat, position: Long)
    fun loadRecentSong(): MediaBrowserCompat.MediaItem?
}