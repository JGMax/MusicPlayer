package gortea.jgmax.musicplayer.app.media.storage

import android.support.v4.media.MediaMetadataCompat
import androidx.annotation.MainThread
import androidx.lifecycle.MutableLiveData
import gortea.jgmax.musicplayer.app.storage.repository.MusicRepository
import gortea.jgmax.musicplayer.app.util.observeUntil
import gortea.jgmax.musicplayer.app.media.extensions.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlaylistStorageImpl(private val repository: MusicRepository): PlaylistStorage {
    private var currentPlaylist: List<MediaMetadataCompat> = emptyList()
    private val isReady = MutableLiveData(false)

    override fun updatePlaylist(playlist: List<MediaMetadataCompat>) {
        isReady.postValue(false)
        if (currentPlaylist != playlist) {
            currentPlaylist = playlist
        }
        isReady.postValue(true)
    }

    override suspend fun load() {
        isReady.postValue(false)
        withContext(Dispatchers.IO) {
            currentPlaylist = repository.getPlaylist()?.map {
                MediaMetadataCompat.Builder().from(it).build()
            } ?: emptyList()
            isReady.postValue(true)
        }
    }

    override suspend fun load(action: (List<MediaMetadataCompat>) -> Unit) {
        load()
        CoroutineScope(Dispatchers.Main).launch {
            whenReady(action)
        }
    }

    @MainThread
    override fun whenReady(action: (List<MediaMetadataCompat>) -> Unit): Boolean {
        isReady.observeUntil(true) {
            if (it) {
                action.invoke(currentPlaylist)
            }
        }
        return isReady.value == true
    }

    override operator fun get(position: Int): MediaMetadataCompat {
        return currentPlaylist[position]
    }
}