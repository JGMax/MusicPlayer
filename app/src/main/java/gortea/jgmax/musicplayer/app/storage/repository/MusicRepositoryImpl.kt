package gortea.jgmax.musicplayer.app.storage.repository

import gortea.jgmax.musicplayer.app.storage.dao.PlaylistDAO
import gortea.jgmax.musicplayer.app.storage.model.MusicModel
import gortea.jgmax.musicplayer.di.RawDAO
import javax.inject.Inject

class MusicRepositoryImpl @Inject constructor(
    @RawDAO private val playlistDAO: PlaylistDAO
) : MusicRepository {
    override suspend fun getPlaylist(): List<MusicModel>? = playlistDAO.getPlaylist()
}