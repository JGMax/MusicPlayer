package gortea.jgmax.musicplayer.player

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.triggertrap.seekarc.SeekArc
import dagger.hilt.android.AndroidEntryPoint
import gortea.jgmax.musicplayer.R
import gortea.jgmax.musicplayer.app.base.BaseFragment
import gortea.jgmax.musicplayer.app.media.MediaService
import gortea.jgmax.musicplayer.app.util.timestampToMSS
import gortea.jgmax.musicplayer.core.ViewModelFactory
import gortea.jgmax.musicplayer.databinding.FragmentPlayerBinding
import javax.inject.Inject

@AndroidEntryPoint
class PlayerFragment : BaseFragment<FragmentPlayerBinding, PlayerViewModel>() {

    @Inject
    lateinit var viewModelFactory: ViewModelFactory<PlayerViewModel>

    override val viewModel: PlayerViewModel by viewModels { viewModelFactory }

    override fun onErrorLoadingState(message: Int) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    override fun provideViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentPlayerBinding {
        return FragmentPlayerBinding.inflate(inflater, container, false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.init()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        observeUI()
        setUiListeners()
    }

    private fun observeUI() {
        viewModel.apply {
            title.observe(viewLifecycleOwner) {
                binding.songNameTv.text = it
            }
            artist.observe(viewLifecycleOwner) {
                binding.groupNameTv.text = it
            }
            artUri.observe(viewLifecycleOwner) {
                it?.let {
                    Glide.with(requireContext())
                        .load(it)
                        .placeholder(R.drawable.ic_poster_placeholder)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .fallback(R.drawable.ic_poster_placeholder)
                        .centerCrop()
                        .into(binding.poster)
                }
            }
            duration.observe(viewLifecycleOwner) {
                val str = timestampToMSS(requireContext(), it)
                binding.fullTimeTv.text = str
            }
            currentTime.observe(viewLifecycleOwner) {
                val str = timestampToMSS(requireContext(), it)
                binding.currentTimeTv.text = str
            }
            bufferedAngle.observe(viewLifecycleOwner) {
                binding.exoProgress.sweepAngle = it.toInt()
            }
            currentProgress.observe(viewLifecycleOwner) {
                binding.exoProgress.progress = it.toInt()
            }
            playPauseButtonRes.observe(viewLifecycleOwner) {
                binding.playPauseBtn.setBackgroundResource(it)
            }
            showNextButton.observe(viewLifecycleOwner) {
                binding.nextBtn.isVisible = it
            }
        }
    }

    private fun setUiListeners() {
        binding.apply {
            playPauseBtn.setOnClickListener {
                viewModel.onPlayPauseClick()
            }
            nextBtn.setOnClickListener {
                viewModel.onNextClick()
            }
            previousBtn.setOnClickListener {
                viewModel.onPreviousClick()
            }

            exoProgress.setOnSeekArcChangeListener(object : SeekArc.OnSeekArcChangeListener {
                override fun onProgressChanged(
                    seekArc: SeekArc?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    if (fromUser) {
                        viewModel.updateTimeDuringSeek(progress)
                    }
                }

                override fun onStartTrackingTouch(seekArc: SeekArc?) {}

                override fun onStopTrackingTouch(seekArc: SeekArc?) {
                    viewModel.seekToCurrentTime()
                }
            })
        }
    }
}
