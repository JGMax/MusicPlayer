package gortea.jgmax.musicplayer.app.storage.dao

import gortea.jgmax.musicplayer.app.storage.model.MusicModel

interface PlaylistDAO {
    suspend fun getPlaylist(): List<MusicModel>?
}