package gortea.jgmax.musicplayer.app.media.storage

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaDescriptionCompat
import com.bumptech.glide.Glide
import gortea.jgmax.musicplayer.app.media.MediaService.Companion.PLAYBACK_START_POSITION_KEY
import gortea.jgmax.musicplayer.app.media.extensions.asImageCacheUri
import gortea.jgmax.musicplayer.app.media.notification.NotificationManager.Companion.NOTIFICATION_LARGE_ICON_SIZE
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


class RecentMediaStorageImpl(private val context: Context): RecentMediaStorage {
    private val preferences: SharedPreferences = context.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    override suspend fun saveRecentMedia(description: MediaDescriptionCompat, position: Long) {
        withContext(Dispatchers.IO) {
            val localIconUri = Glide.with(context)
                .asFile()
                .load(description.iconUri)
                .submit(NOTIFICATION_LARGE_ICON_SIZE, NOTIFICATION_LARGE_ICON_SIZE)
                .get().asImageCacheUri()
            preferences.edit()
                .putString(RECENT_SONG_MEDIA_ID_KEY, description.mediaId)
                .putString(RECENT_SONG_TITLE_KEY, description.title.toString())
                .putString(RECENT_SONG_SUBTITLE_KEY, description.subtitle.toString())
                .putString(RECENT_SONG_ICON_URI_KEY, localIconUri.toString())
                .putLong(RECENT_SONG_POSITION_KEY, position)
                .apply()
        }
    }

    override fun loadRecentSong(): MediaBrowserCompat.MediaItem? {
        val mediaId = preferences.getString(RECENT_SONG_MEDIA_ID_KEY, null)
        return if (mediaId == null) {
            null
        } else {
            val extras = Bundle().also {
                val position = preferences.getLong(RECENT_SONG_POSITION_KEY, 0L)
                it.putLong(PLAYBACK_START_POSITION_KEY, position)
            }

            MediaBrowserCompat.MediaItem(
                MediaDescriptionCompat.Builder()
                    .setMediaId(mediaId)
                    .setTitle(preferences.getString(RECENT_SONG_TITLE_KEY, ""))
                    .setSubtitle(preferences.getString(RECENT_SONG_SUBTITLE_KEY, ""))
                    .setIconUri(Uri.parse(preferences.getString(RECENT_SONG_ICON_URI_KEY, "")))
                    .setExtras(extras)
                    .build(), MediaBrowserCompat.MediaItem.FLAG_PLAYABLE
            )
        }
    }

    private companion object {
        private const val PREFERENCES_NAME = "media_storage"
        private const val RECENT_SONG_MEDIA_ID_KEY = "recent_song_media_id"
        private const val RECENT_SONG_TITLE_KEY = "recent_song_title"
        private const val RECENT_SONG_SUBTITLE_KEY = "recent_song_subtitle"
        private const val RECENT_SONG_ICON_URI_KEY = "recent_song_icon_uri"
        private const val RECENT_SONG_POSITION_KEY = "recent_song_position"
    }
}