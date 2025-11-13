package gortea.jgmax.musicplayer.playlist.list.util

import androidx.annotation.DrawableRes

sealed class PlaylistItemState {
    object StateStopped : PlaylistItemState()
    data class StateActive(@DrawableRes val indicatorRes: Int) : PlaylistItemState()
}
