package gortea.jgmax.musicplayer.app.storage.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MusicModel(
    @field:Json(name = "title") val title: String,
    @field:Json(name = "artist") val artist: String,
    @field:Json(name = "bitmapUri") val bitmapUri: String,
    @field:Json(name = "trackUri") val trackUri: String,
    @field:Json(name = "duration") val duration: Long
) {
    val id: String by lazy {
        generateId()
    }

    private fun generateId(): String {
        return hashCode().toString()
    }
}
