package gortea.jgmax.musicplayer.playlist.list.holders

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import gortea.jgmax.musicplayer.R
import gortea.jgmax.musicplayer.app.util.timestampToMSS
import gortea.jgmax.musicplayer.databinding.ItemPlaylistBinding
import gortea.jgmax.musicplayer.playlist.list.model.PlaylistItem
import gortea.jgmax.musicplayer.playlist.list.util.PlaylistItemState

class PlaylistItemViewHolder(private val binding: ItemPlaylistBinding) :
    RecyclerView.ViewHolder(binding.root) {
    fun bind(item: PlaylistItem, payloads: MutableList<Any>) {
        if (payloads.isNotEmpty()) {
            val lastPayload = payloads.last()
            if (lastPayload is Boolean && lastPayload) {
                updateState(item)
            }
        }
    }

    fun bind(
        item: PlaylistItem,
        onItemClick: (PlaylistItem) -> Unit,
        onItemImageClick: () -> Unit
    ) {
        binding.apply {
            durationTv.text = timestampToMSS(root.context, item.duration)
            songNameTv.text = item.title
            artistTv.text = item.artist
            Glide.with(root)
                .load(item.bitmapUri)
                .placeholder(R.drawable.ic_poster_placeholder)
                .centerCrop()
                .diskCacheStrategy(DiskCacheStrategy.DATA)
                .into(artIv)
            updateState(item)
            activeIndicatorIv.setOnClickListener { onItemImageClick.invoke() }
            root.setOnClickListener { onItemClick.invoke(item) }
        }
    }

    private fun updateState(item: PlaylistItem) {
        binding.apply {
            when (item.state) {
                is PlaylistItemState.StateStopped -> activeIndicatorIv.visibility = View.GONE
                is PlaylistItemState.StateActive -> {
                    activeIndicatorIv.visibility = View.VISIBLE
                    activeIndicatorIv.setImageResource(item.state.indicatorRes)
                }
            }
        }
    }
}