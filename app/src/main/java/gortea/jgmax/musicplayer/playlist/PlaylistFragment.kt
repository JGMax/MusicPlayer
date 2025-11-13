package gortea.jgmax.musicplayer.playlist

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import gortea.jgmax.musicplayer.app.base.BaseFragment
import gortea.jgmax.musicplayer.core.ViewModelFactory
import gortea.jgmax.musicplayer.databinding.FragmentPlaylistBinding
import gortea.jgmax.musicplayer.playlist.list.adapters.PlaylistAdapter
import gortea.jgmax.musicplayer.playlist.list.model.PlaylistItem
import javax.inject.Inject

@AndroidEntryPoint
class PlaylistFragment : BaseFragment<FragmentPlaylistBinding, PlaylistViewModel>() {
    @Inject
    lateinit var viewModelFactory: ViewModelFactory<PlaylistViewModel>

    override val viewModel: PlaylistViewModel by viewModels { viewModelFactory }

    private val adapter = PlaylistAdapter(this::onItemClick, this::onItemImageClick)

    override fun provideViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentPlaylistBinding {
        return FragmentPlaylistBinding.inflate(inflater, container, false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.init()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeData()
    }

    private fun setupRecyclerView() {
        binding.playlistRv.apply {
            adapter = this@PlaylistFragment.adapter
            layoutManager = LinearLayoutManager(context)
        }
    }

    private fun onItemImageClick() {
        viewModel.onItemImageClick()
    }

    private fun onItemClick(item: PlaylistItem) {
        viewModel.onItemClick(item)
    }

    override fun onLoadingState() {
        binding.apply {
            loadingPb.visibility = View.VISIBLE
            playlistRv.visibility = View.GONE
            tryAgainBtn.visibility = View.GONE
        }
    }

    override fun onSuccessLoadingState() {
        binding.apply {
            loadingPb.visibility = View.GONE
            playlistRv.visibility = View.VISIBLE
            tryAgainBtn.visibility = View.GONE
        }
    }

    override fun onErrorLoadingState(message: Int) {
        binding.apply {
            loadingPb.visibility = View.GONE
            playlistRv.visibility = View.GONE
            tryAgainBtn.visibility = View.VISIBLE
            tryAgainBtn.setOnClickListener { onTryAgainClick() }
        }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    private fun onTryAgainClick() {
        viewModel.onTryAgainClick()
    }

    private fun observeData() {
        viewModel.items.observe(viewLifecycleOwner) {
            adapter.submitList(it)
        }
    }
}