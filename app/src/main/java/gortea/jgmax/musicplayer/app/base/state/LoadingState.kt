package gortea.jgmax.musicplayer.app.base.state

import androidx.annotation.StringRes

sealed class LoadingState {
    object StateLoading : LoadingState()
    class StateError(@StringRes val message: Int) : LoadingState()
    object StateSuccess : LoadingState()
}
