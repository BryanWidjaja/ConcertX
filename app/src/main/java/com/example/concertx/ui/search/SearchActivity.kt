package com.example.concertx.ui.search

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager

import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.ConcertDao
import com.example.concertx.databinding.ActivitySearchBinding
import com.example.concertx.ui.detail.ConcertDetailActivity
import com.example.concertx.ui.home.ConcertAdapter
import com.example.concertx.ui.home.ConcertListItem
import com.example.concertx.util.applyWindowInsets
import com.example.concertx.util.enableDarkEdgeToEdge

class SearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySearchBinding
    private lateinit var concertDao: ConcertDao
    private lateinit var adapter: ConcertAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableDarkEdgeToEdge()
        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        concertDao = ConcertDao(DatabaseHelper.getInstance(this))
        adapter = ConcertAdapter { concert ->
            val intent = Intent(this, ConcertDetailActivity::class.java).apply {
                putExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, concert.concertId)
            }
            startActivity(intent)
        }

        setupInsets()
        setupSearchControls()
        performSearch("")
    }

    private fun setupSearchControls() {
        binding.rvSearchResults.layoutManager = LinearLayoutManager(this)
        binding.rvSearchResults.adapter = adapter
        binding.btnBackSearch.setOnClickListener {
            finish()
        }
        binding.tilSearch.setEndIconOnClickListener {
            binding.etSearch.text?.clear()
        }
        binding.etSearch.doAfterTextChanged { editable ->
            performSearch(editable?.toString() ?: "")
        }
    }

    private fun setupInsets() {
        val listBottomPadding = resources.getDimensionPixelSize(R.dimen.space_16)
        binding.root.applyWindowInsets { bars, keyboard ->
            binding.root.setPadding(bars.left, bars.top, bars.right, 0)
            binding.rvSearchResults.updatePadding(
                bottom = listBottomPadding + maxOf(bars.bottom, keyboard.bottom),
            )
        }
    }

    private fun performSearch(query: String) {
        val trimmedQuery = query.trim()
        val concerts = concertDao.search(trimmedQuery)
        if (concerts.isEmpty()) {
            showEmptyState(trimmedQuery)
            return
        }

        binding.emptyStateSearch.root.visibility = View.GONE
        binding.rvSearchResults.visibility = View.VISIBLE
        showResultCount(trimmedQuery, concerts.size)

        val items = concerts.map { concert ->
            ConcertListItem.Standard(concert = concert, highlightQuery = trimmedQuery)
        }
        adapter.updateItems(items)
    }

    private fun showEmptyState(trimmedQuery: String) {
        val isQueryEmpty = trimmedQuery.isEmpty()
        val iconId = if (isQueryEmpty) R.drawable.ic_cloud_off else R.drawable.ic_search_off
        val message = if (isQueryEmpty) {
            "No concerts yet. Open Home to load them"
        } else {
            "No concerts found"
        }

        binding.rvSearchResults.visibility = View.GONE
        binding.tvSearchCount.visibility = View.GONE
        binding.emptyStateSearch.root.visibility = View.VISIBLE
        binding.emptyStateSearch.ivEmptyIcon.setImageResource(iconId)
        binding.emptyStateSearch.tvEmptyMessage.text = message
        binding.emptyStateSearch.btnEmptyAction.visibility = View.GONE
        adapter.updateItems(emptyList())
    }

    private fun showResultCount(trimmedQuery: String, resultCount: Int) {
        if (trimmedQuery.isEmpty()) {
            binding.tvSearchCount.visibility = View.GONE
            return
        }

        val resultLabel = if (resultCount == 1) "result" else "results"
        binding.tvSearchCount.visibility = View.VISIBLE
        binding.tvSearchCount.text = "$resultCount $resultLabel for \"$trimmedQuery\""
    }
}
