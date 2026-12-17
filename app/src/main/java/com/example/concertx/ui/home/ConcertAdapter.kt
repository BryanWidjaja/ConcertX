package com.example.concertx.ui.home

import android.annotation.SuppressLint
import android.text.SpannableStringBuilder
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView

import com.example.concertx.R
import com.example.concertx.data.model.Concert
import com.example.concertx.databinding.ItemConcertBinding
import com.example.concertx.databinding.ItemConcertFeaturedBinding
import com.example.concertx.ui.components.SignalPlateDrawable
import com.example.concertx.util.Formatters
import com.example.concertx.util.TextHighlighter
import com.example.concertx.util.setPoster

private const val TYPE_FEATURED = 1
private const val TYPE_STANDARD = 2

sealed class ConcertListItem {
    data class Featured(val concert: Concert) : ConcertListItem()

    data class Standard(val concert: Concert, val highlightQuery: String = "") : ConcertListItem()
}

class ConcertAdapter(
    private val onItemClick: (Concert) -> Unit,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var items: List<ConcertListItem> = emptyList()

    @SuppressLint("NotifyDataSetChanged")
    fun updateItems(newItems: List<ConcertListItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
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
        when (val item = items[position]) {
            is ConcertListItem.Featured -> (holder as FeaturedViewHolder).bind(item)
            is ConcertListItem.Standard -> (holder as StandardViewHolder).bind(item)
        }
    }

    override fun getItemCount(): Int {
        return items.size
    }

    class FeaturedViewHolder(
        private val binding: ItemConcertFeaturedBinding,
        private val onItemClick: (Concert) -> Unit,
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            val context = binding.root.context
            val bottomRadius = context.resources.getDimension(R.dimen.corner_large)
            binding.layoutFeaturedPlate.background = SignalPlateDrawable.create(
                context,
                topStartRadius = 0f,
                bottomRadius = bottomRadius,
            )
        }

        fun bind(item: ConcertListItem.Featured) {
            val concert = item.concert
            val (dayMonth, year) = Formatters.formatDateParts(concert.date)

            binding.tvFeaturedTitle.text = concert.title
            binding.tvFeaturedLocation.text = Formatters.formatLocation(concert.venue, concert.city)
            binding.tvFeaturedDayMonth.text = dayMonth
            binding.tvFeaturedYear.text = year
            binding.ivFeaturedPoster.setPoster(concert.image)
            binding.root.setOnClickListener {
                onItemClick(concert)
            }
        }
    }

    class StandardViewHolder(
        private val binding: ItemConcertBinding,
        private val onItemClick: (Concert) -> Unit,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ConcertListItem.Standard) {
            val concert = item.concert

            bindTitleAndLocation(item)
            binding.tvConcertDate.text = Formatters.formatDate(concert.date)
            binding.ivConcertThumb.setPoster(concert.image)
            binding.root.setOnClickListener {
                onItemClick(concert)
            }
        }

        private fun bindTitleAndLocation(item: ConcertListItem.Standard) {
            val concert = item.concert
            val highlightQuery = item.highlightQuery

            if (highlightQuery.isEmpty()) {
                binding.tvConcertTitle.text = concert.title
                binding.tvConcertLocation.text = Formatters.formatLocation(
                    concert.venue,
                    concert.city,
                )
                return
            }

            val context = binding.root.context
            binding.tvConcertTitle.text = TextHighlighter.highlight(
                context,
                concert.title,
                highlightQuery,
            )
            val highlightedCity = TextHighlighter.highlight(context, concert.city, highlightQuery)
            binding.tvConcertLocation.text = SpannableStringBuilder()
                .append(concert.venue)
                .append(Formatters.LOCATION_SEPARATOR)
                .append(highlightedCity)
        }
    }
}
