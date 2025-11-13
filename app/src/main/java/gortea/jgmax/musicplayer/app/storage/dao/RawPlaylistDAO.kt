package gortea.jgmax.musicplayer.app.storage.dao

import android.content.res.Resources
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import gortea.jgmax.musicplayer.R
import gortea.jgmax.musicplayer.app.storage.model.MusicModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.io.IOUtils


class RawPlaylistDAO(
    private val moshi: Moshi,
    private val resources: Resources
) : PlaylistDAO {
    override suspend fun getPlaylist(): List<MusicModel>? {
        return withContext(Dispatchers.IO) {
            val json: String
            resources.openRawResource(R.raw.playlist).use {
                json = IOUtils.toString(it)
            }

            val listType = Types.newParameterizedType(List::class.java, MusicModel::class.java)
            val adapter: JsonAdapter<List<MusicModel>> = moshi.adapter(listType)

            adapter.fromJson(json)
        }
    }
}