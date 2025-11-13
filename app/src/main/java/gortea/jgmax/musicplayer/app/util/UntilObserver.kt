package gortea.jgmax.musicplayer.app.util

import androidx.lifecycle.*

class UntilObserver<T>(
    private val until: T,
    private val handler: (T) -> Unit
) : Observer<T>, LifecycleOwner {
    private val lifecycle = LifecycleRegistry(this)

    init {
        lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun getLifecycle(): Lifecycle = lifecycle

    override fun onChanged(t: T) {
        handler(t)
        if (t == until) {
            lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
    }
}


fun <T> LiveData<T>.observeUntil(until: T, onChangeHandler: (T) -> Unit) {
    val observer = UntilObserver(until = until, handler = onChangeHandler)
    observe(observer, observer)
}