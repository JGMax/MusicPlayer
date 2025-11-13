package gortea.jgmax.musicplayer.app.base

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.CallSuper
import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import androidx.viewbinding.ViewBinding
import gortea.jgmax.musicplayer.app.base.state.LoadingState

abstract class BaseFragment<VB : ViewBinding, VM : BaseFragmentViewModel> : Fragment() {
    private var _binding: VB? = null
    protected val binding: VB
        get() = requireNotNull(_binding)

    abstract val viewModel: VM

    abstract fun provideViewBinding(inflater: LayoutInflater, container: ViewGroup?): VB

    open fun onLoadingState() {}
    open fun onSuccessLoadingState() {}
    open fun onErrorLoadingState(@StringRes message: Int) {}

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = provideViewBinding(inflater, container)
        return binding.root
    }

    @CallSuper
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        observeLoadingState()
    }

    private fun observeLoadingState() {
        viewModel.loadingState.observe(viewLifecycleOwner) {
            when(it) {
                is LoadingState.StateLoading -> onLoadingState()
                is LoadingState.StateError -> onErrorLoadingState(it.message)
                is LoadingState.StateSuccess -> onSuccessLoadingState()
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}