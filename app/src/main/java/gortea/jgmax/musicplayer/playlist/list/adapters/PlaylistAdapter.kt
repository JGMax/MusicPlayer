package gortea.jgmax.musicplayer.playlist.list.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import gortea.jgmax.musicplayer.databinding.ItemPlaylistBinding
import gortea.jgmax.musicplayer.playlist.list.holders.PlaylistItemViewHolder
import gortea.jgmax.musicplayer.playlist.list.model.PlaylistItem

class PlaylistAdapter(
    private val onItemClick: (PlaylistItem) -> Unit,
    private val onItemImageClick: () -> Unit
): ListAdapter<PlaylistItem, PlaylistItemViewHolder>(callback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlaylistItemViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val binding = ItemPlaylistBinding.inflate(inflater, parent, false)
        return PlaylistItemViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: PlaylistItemViewHolder,
        position: Int,
        payloads: MutableList<Any>
    ) {
        if (payloads.isNotEmpty()) {
            holder.bind(getItem(position), payloads)
        } else {
            super.onBindViewHolder(holder, position, payloads)
        }
    }

    override fun onBindViewHolder(holder: PlaylistItemViewHolder, position: Int) {
        holder.bind(getItem(position), onItemClick, onItemImageClick)
    }

    private companion object {
        private val callback = object : DiffUtil.ItemCallback<PlaylistItem>() {
            override fun areItemsTheSame(
                oldItem: PlaylistItem,
                newItem: PlaylistItem
            ): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(
                oldItem: PlaylistItem,
                newItem: PlaylistItem
            ): Boolean {
                return oldItem == newItem
            }

            override fun getChangePayload(oldItem: PlaylistItem, newItem: PlaylistItem): Any {
                return oldItem.state != newItem.state
            }
        }
    }
}