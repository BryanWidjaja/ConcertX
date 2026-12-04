package com.example.concertx.ui.search

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.ConcertDao
import com.example.concertx.databinding.ActivitySearchBinding
import com.example.concertx.ui.detail.ConcertDetailActivity
import com.example.concertx.ui.home.ConcertAdapter
import com.example.concertx.ui.home.ConcertListItem
import com.example.concertx.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SEARCH_DEBOUNCE_MILLIS = 250L

class SearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySearchBinding
    private lateinit var concertDao: ConcertDao
    private lateinit var adapter: ConcertAdapter
    private var searchJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        concertDao = ConcertDao(DatabaseHelper.getInstance(this))

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.root.setPadding(0, systemBars.top, 0, systemBars.bottom)
            insets
        }

        setupRecyclerView()
        setupListeners()

        searchNow("")

        binding.etSearch.requestFocus()
        binding.etSearch.post {
            val inputMethodManager = getSystemService(InputMethodManager::class.java)
            inputMethodManager?.showSoftInput(binding.etSearch, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    private fun setupRecyclerView() {
        adapter = ConcertAdapter { concert ->
            val intent = Intent(this, ConcertDetailActivity::class.java).apply {
                putExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, concert.concertId)
            }
            startActivity(intent)
        }
        binding.rvSearchResults.layoutManager = LinearLayoutManager(this)
        binding.rvSearchResults.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnBackSearch.setOnClickListener {
            finish()
        }

        binding.tilSearch.setEndIconOnClickListener {
            binding.etSearch.text?.clear()
        }

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(
                text: CharSequence?,
                start: Int,
                count: Int,
                after: Int,
            ) = Unit

            override fun onTextChanged(
                text: CharSequence?,
                start: Int,
                before: Int,
                count: Int,
            ) = Unit

            override fun afterTextChanged(editable: Editable?) {
                val query = editable?.toString() ?: ""
                searchJob?.cancel()
                searchJob = lifecycleScope.launch {
                    delay(SEARCH_DEBOUNCE_MILLIS)
                    performSearch(query)
                }
            }
        })
    }

    private fun searchNow(query: String) {
        searchJob?.cancel()
        searchJob = lifecycleScope.launch {
            performSearch(query)
        }
    }

    private suspend fun performSearch(query: String) {
        val trimmed = query.trim()
        val results = withContext(Dispatchers.IO) { concertDao.search(trimmed) }

        if (results.isEmpty()) {
            showEmptyState(trimmed)
            return
        }

        binding.emptyStateSearch.root.visibility = View.GONE
        binding.rvSearchResults.visibility = View.VISIBLE

        showResultCount(trimmed, results.size)

        val highlightQuery = trimmed.ifEmpty { null }
        val items = results.map { concert ->
            ConcertListItem.Standard(
                concert = concert,
                isPast = Formatters.isPast(concert.date),
                highlightQuery = highlightQuery,
            )
        }
        adapter.submitList(items)
    }

    private fun showEmptyState(trimmedQuery: String) {
        val isQueryEmpty = trimmedQuery.isEmpty()
        val iconId = if (isQueryEmpty) R.drawable.ic_cloud_off else R.drawable.ic_search_off
        val messageId = if (isQueryEmpty) R.string.empty_concerts_cache else R.string.empty_search

        binding.rvSearchResults.visibility = View.GONE
        binding.tvSearchCount.visibility = View.GONE
        binding.emptyStateSearch.root.visibility = View.VISIBLE
        binding.emptyStateSearch.ivEmptyIcon.setImageResource(iconId)
        binding.emptyStateSearch.tvEmptyMessage.setText(messageId)
        binding.emptyStateSearch.btnEmptyAction.visibility = View.GONE
        adapter.submitList(emptyList())
    }

    private fun showResultCount(trimmedQuery: String, resultCount: Int) {
        if (trimmedQuery.isEmpty()) {
            binding.tvSearchCount.visibility = View.GONE
            return
        }

        binding.tvSearchCount.visibility = View.VISIBLE
        binding.tvSearchCount.text = if (resultCount == 1) {
            getString(R.string.search_result_count_single, trimmedQuery)
        } else {
            getString(R.string.search_result_count, resultCount, trimmedQuery)
        }
    }

    override fun onResume() {
        super.onResume()
        val currentQuery = binding.etSearch.text?.toString() ?: ""
        searchNow(currentQuery)
    }
}
