package com.example.concertx.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.R
import com.example.concertx.data.model.Concert
import com.example.concertx.databinding.ItemConcertBinding
import com.example.concertx.databinding.ItemConcertFeaturedBinding
import com.example.concertx.databinding.ItemSectionHeaderBinding
import com.example.concertx.util.Formatters
import com.example.concertx.util.TextHighlighter

sealed class ConcertListItem {
    data class Header(val title: String) : ConcertListItem()
    data class Featured(val concert: Concert) : ConcertListItem()
    data class Standard(
        val concert: Concert,
        val isPast: Boolean,
        val highlightQuery: String? = null
    ) : ConcertListItem()
}

class ConcertAdapter(
    private val onItemClick: (Concert) -> Unit
) : ListAdapter<ConcertListItem, RecyclerView.ViewHolder>(DiffCallback) {

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_FEATURED = 1
        private const val TYPE_STANDARD = 2
    }

    object DiffCallback : DiffUtil.ItemCallback<ConcertListItem>() {
        override fun areItemsTheSame(oldItem: ConcertListItem, newItem: ConcertListItem): Boolean {
            return when {
                oldItem is ConcertListItem.Header && newItem is ConcertListItem.Header ->
                    oldItem.title == newItem.title
                oldItem is ConcertListItem.Featured && newItem is ConcertListItem.Featured ->
                    oldItem.concert.concertId == newItem.concert.concertId
                oldItem is ConcertListItem.Standard && newItem is ConcertListItem.Standard ->
                    oldItem.concert.concertId == newItem.concert.concertId
                else -> false
            }
        }

        override fun areContentsTheSame(oldItem: ConcertListItem, newItem: ConcertListItem): Boolean {
            return oldItem == newItem
        }
    }

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is ConcertListItem.Header -> TYPE_HEADER
            is ConcertListItem.Featured -> TYPE_FEATURED
            is ConcertListItem.Standard -> TYPE_STANDARD
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_HEADER -> {
                val binding = ItemSectionHeaderBinding.inflate(inflater, parent, false)
                HeaderViewHolder(binding)
            }
            TYPE_FEATURED -> {
                val binding = ItemConcertFeaturedBinding.inflate(inflater, parent, false)
                FeaturedViewHolder(binding, onItemClick)
            }
            else -> {
                val binding = ItemConcertBinding.inflate(inflater, parent, false)
                StandardViewHolder(binding, onItemClick)
            }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is ConcertListItem.Header -> (holder as HeaderViewHolder).bind(item)
            is ConcertListItem.Featured -> (holder as FeaturedViewHolder).bind(item)
            is ConcertListItem.Standard -> (holder as StandardViewHolder).bind(item)
        }
    }

    class HeaderViewHolder(private val binding: ItemSectionHeaderBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ConcertListItem.Header) {
            binding.tvSectionTitle.text = item.title
        }
    }

    class FeaturedViewHolder(
        private val binding: ItemConcertFeaturedBinding,
        private val onItemClick: (Concert) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ConcertListItem.Featured) {
            val concert = item.concert
            binding.tvFeaturedTitle.text = concert.title
            binding.tvFeaturedLocation.text = "${concert.venue} · ${concert.city}"

            val (dayMonth, year) = Formatters.dateParts(concert.date)
            binding.tvFeaturedDayMonth.text = dayMonth
            binding.tvFeaturedYear.text = year

            val resId = binding.root.context.resources.getIdentifier(
                concert.image,
                "drawable",
                binding.root.context.packageName
            )
            if (resId != 0) {
                binding.ivFeaturedPoster.setImageResource(resId)
            } else {
                binding.ivFeaturedPoster.setImageResource(R.drawable.ic_poster_placeholder)
            }

            binding.root.setOnClickListener { onItemClick(concert) }
        }
    }

    class StandardViewHolder(
        private val binding: ItemConcertBinding,
        private val onItemClick: (Concert) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ConcertListItem.Standard) {
            val concert = item.concert
            val context = binding.root.context

            if (!item.highlightQuery.isNullOrBlank()) {
                binding.tvConcertTitle.text = TextHighlighter.highlight(context, concert.title, item.highlightQuery)
                val highlightedCity = TextHighlighter.highlight(context, concert.city, item.highlightQuery)
                val locationSpannable = android.text.SpannableStringBuilder()
                    .append(concert.venue)
                    .append(" · ")
                    .append(highlightedCity)
                binding.tvConcertLocation.text = locationSpannable
            } else {
                binding.tvConcertTitle.text = concert.title
                binding.tvConcertLocation.text = "${concert.venue} · ${concert.city}"
            }

            binding.tvConcertDate.text = Formatters.dateList(concert.date)
            binding.tvChipPast.visibility = if (item.isPast) View.VISIBLE else View.GONE

            val resId = context.resources.getIdentifier(
                concert.image,
                "drawable",
                context.packageName
            )
            if (resId != 0) {
                binding.ivConcertThumb.setImageResource(resId)
            } else {
                binding.ivConcertThumb.setImageResource(R.drawable.ic_poster_placeholder)
            }

            binding.root.setOnClickListener { onItemClick(concert) }
        }
    }
}
