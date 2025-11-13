package gortea.jgmax.musicplayer.app.storage.repository

import gortea.jgmax.musicplayer.app.storage.model.MusicModel

interface MusicRepository {
    suspend fun getPlaylist(): List<MusicModel>?
}