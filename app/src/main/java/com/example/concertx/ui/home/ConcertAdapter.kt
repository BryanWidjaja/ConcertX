package com.example.concertx.ui.home

import android.text.SpannableStringBuilder
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.R
import com.example.concertx.data.model.Concert
import com.example.concertx.databinding.ItemConcertBinding
import com.example.concertx.databinding.ItemConcertFeaturedBinding
import com.example.concertx.ui.components.SignalPlateDrawable
import com.example.concertx.util.Formatters
import com.example.concertx.util.LOCATION_SEPARATOR
import com.example.concertx.util.TextHighlighter

private val POSTER_DRAWABLES = mapOf(
    "lany" to R.drawable.lany,
    "niki" to R.drawable.niki,
    "tulus" to R.drawable.tulus,
)

internal fun ImageView.setPoster(imageName: String) {
    val drawableId = POSTER_DRAWABLES[imageName] ?: R.drawable.ic_poster_placeholder
    setImageResource(drawableId)
}

sealed class ConcertListItem {
    data class Featured(val concert: Concert) : ConcertListItem()
    data class Standard(
        val concert: Concert,
        val highlightQuery: String? = null,
    ) : ConcertListItem()
}

class ConcertAdapter(
    private val onItemClick: (Concert) -> Unit,
) : ListAdapter<ConcertListItem, RecyclerView.ViewHolder>(DiffCallback) {

    companion object {
        private const val TYPE_FEATURED = 1
        private const val TYPE_STANDARD = 2
    }

    object DiffCallback : DiffUtil.ItemCallback<ConcertListItem>() {
        override fun areItemsTheSame(oldItem: ConcertListItem, newItem: ConcertListItem): Boolean {
            return when {
                oldItem is ConcertListItem.Featured && newItem is ConcertListItem.Featured ->
                    oldItem.concert.concertId == newItem.concert.concertId
                oldItem is ConcertListItem.Standard && newItem is ConcertListItem.Standard ->
                    oldItem.concert.concertId == newItem.concert.concertId
                else -> false
            }
        }

        override fun areContentsTheSame(
            oldItem: ConcertListItem,
            newItem: ConcertListItem,
        ): Boolean {
            return oldItem == newItem
        }
    }

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is ConcertListItem.Featured -> TYPE_FEATURED
            is ConcertListItem.Standard -> TYPE_STANDARD
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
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
            is ConcertListItem.Featured -> (holder as FeaturedViewHolder).bind(item)
            is ConcertListItem.Standard -> (holder as StandardViewHolder).bind(item)
        }
    }

    class FeaturedViewHolder(
        private val binding: ItemConcertFeaturedBinding,
        private val onItemClick: (Concert) -> Unit,
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            val context = binding.root.context
            val bottomRadius = context.resources.getDimension(R.dimen.corner_large)
            binding.featuredPlate.background = SignalPlateDrawable.create(
                context,
                topStartRadius = 0f,
                bottomRadius = bottomRadius,
            )
        }

        fun bind(item: ConcertListItem.Featured) {
            val concert = item.concert
            binding.tvFeaturedTitle.text = concert.title
            binding.tvFeaturedLocation.text = Formatters.location(concert.venue, concert.city)

            val (dayMonth, year) = Formatters.dateParts(concert.date)
            binding.tvFeaturedDayMonth.text = dayMonth
            binding.tvFeaturedYear.text = year

            binding.ivFeaturedPoster.setPoster(concert.image)

            binding.root.setOnClickListener { onItemClick(concert) }
        }
    }

    class StandardViewHolder(
        private val binding: ItemConcertBinding,
        private val onItemClick: (Concert) -> Unit,
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ConcertListItem.Standard) {
            val concert = item.concert

            bindTitleAndLocation(item)

            binding.tvConcertDate.text = Formatters.dateList(concert.date)

            binding.ivConcertThumb.setPoster(concert.image)

            binding.root.setOnClickListener { onItemClick(concert) }
        }

        private fun bindTitleAndLocation(item: ConcertListItem.Standard) {
            val concert = item.concert
            val highlightQuery = item.highlightQuery

            if (highlightQuery.isNullOrBlank()) {
                binding.tvConcertTitle.text = concert.title
                binding.tvConcertLocation.text = Formatters.location(concert.venue, concert.city)
                return
            }

            val context = binding.root.context
            val highlightedTitle = TextHighlighter.highlight(context, concert.title, highlightQuery)
            binding.tvConcertTitle.text = highlightedTitle
            val highlightedCity = TextHighlighter.highlight(context, concert.city, highlightQuery)
            val locationSpannable = SpannableStringBuilder()
                .append(concert.venue)
                .append(LOCATION_SEPARATOR)
                .append(highlightedCity)
            binding.tvConcertLocation.text = locationSpannable
        }
    }
}
