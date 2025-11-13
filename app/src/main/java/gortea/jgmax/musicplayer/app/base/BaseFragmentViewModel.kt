package gortea.jgmax.musicplayer.app.base

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import gortea.jgmax.musicplayer.app.base.state.LoadingState

abstract class BaseFragmentViewModel : ViewModel() {
    private val _loadingState = MutableLiveData<LoadingState>(LoadingState.StateLoading)
    val loadingState: LiveData<LoadingState>
        get() = _loadingState

    protected fun setLoadingState(state: LoadingState) {
        if (_loadingState.value != state) {
            _loadingState.postValue(state)
        }
    }
}
