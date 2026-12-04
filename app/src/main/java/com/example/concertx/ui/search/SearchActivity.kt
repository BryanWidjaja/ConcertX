package com.example.concertx.ui.search

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.appcompat.app.AppCompatActivity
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            binding.root.setPadding(0, systemBars.top, 0, systemBars.bottom)
            insets
        }

        setupRecyclerView()
        setupListeners()

        // Initial search to display all concerts
        performSearch("")

        binding.etSearch.requestFocus()
        binding.etSearch.post {
            val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
            imm?.showSoftInput(binding.etSearch, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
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
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString() ?: ""
                searchJob?.cancel()
                searchJob = lifecycleScope.launch {
                    delay(250)
                    performSearch(query)
                }
            }
        })
    }

    private fun performSearch(query: String) {
        val trimmed = query.trim()
        val results = concertDao.search(trimmed)

        if (results.isEmpty()) {
            binding.rvSearchResults.visibility = View.GONE
            binding.tvSearchCount.visibility = View.GONE
            binding.emptyStateSearch.root.visibility = View.VISIBLE
            binding.emptyStateSearch.ivEmptyIcon.setImageResource(R.drawable.ic_search_off)
            binding.emptyStateSearch.tvEmptyMessage.setText(R.string.empty_search)
            binding.emptyStateSearch.btnEmptyAction.visibility = View.GONE
            adapter.submitList(emptyList())
            return
        }

        binding.emptyStateSearch.root.visibility = View.GONE
        binding.rvSearchResults.visibility = View.VISIBLE

        if (trimmed.isEmpty()) {
            binding.tvSearchCount.visibility = View.GONE
        } else {
            binding.tvSearchCount.visibility = View.VISIBLE
            binding.tvSearchCount.text = if (results.size == 1) {
                getString(R.string.search_result_count_single, trimmed)
            } else {
                getString(R.string.search_result_count, results.size, trimmed)
            }
        }

        val items = results.map { concert ->
            ConcertListItem.Standard(
                concert = concert,
                isPast = Formatters.isPast(concert.date),
                highlightQuery = if (trimmed.isEmpty()) null else trimmed
            )
        }
        adapter.submitList(items)
    }

    override fun onResume() {
        super.onResume()
        val currentQuery = binding.etSearch.text?.toString() ?: ""
        performSearch(currentQuery)
    }
}
