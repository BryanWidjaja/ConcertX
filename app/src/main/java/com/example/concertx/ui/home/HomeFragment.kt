package com.example.concertx.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.ConcertDao
import com.example.concertx.data.model.Concert
import com.example.concertx.data.remote.ConcertApi
import com.example.concertx.databinding.FragmentHomeBinding
import com.example.concertx.ui.detail.ConcertDetailActivity
import com.example.concertx.ui.search.SearchActivity
import com.example.concertx.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = checkNotNull(_binding)

    private lateinit var concertDao: ConcertDao
    private lateinit var concertApi: ConcertApi
    private lateinit var adapter: ConcertAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val context = requireContext()
        concertDao = ConcertDao(DatabaseHelper.getInstance(context))
        concertApi = ConcertApi(context)

        setupRecyclerView()
        setupListeners()

        loadConcerts(forceNetwork = false, shouldRefreshCache = savedInstanceState == null)
    }

    private fun setupRecyclerView() {
        adapter = ConcertAdapter { concert ->
            val intent = Intent(requireContext(), ConcertDetailActivity::class.java).apply {
                putExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, concert.concertId)
            }
            startActivity(intent)
        }
        binding.rvConcerts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvConcerts.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnSearchHome.setOnClickListener {
            startActivity(Intent(requireContext(), SearchActivity::class.java))
        }
    }

    private fun loadConcerts(forceNetwork: Boolean, shouldRefreshCache: Boolean = true) {
        viewLifecycleOwner.lifecycleScope.launch {
            val cached = withContext(Dispatchers.IO) { concertDao.getAll() }

            if (cached.isNotEmpty() && !forceNetwork) {
                displayConcerts(cached)
                if (shouldRefreshCache) {
                    fetchFromNetwork(silent = true)
                }
                return@launch
            }

            binding.skeletonHome.visibility = View.VISIBLE
            binding.emptyStateHome.root.visibility = View.GONE
            binding.rvConcerts.visibility = View.GONE

            fetchFromNetwork(silent = false)
        }
    }

    private fun fetchFromNetwork(silent: Boolean) {
        concertApi.fetchConcerts(
            onSuccess = { concerts -> handleFetchSuccess(concerts) },
            onError = { handleFetchError(silent) },
        )
    }

    private fun handleFetchSuccess(concerts: List<Concert>) {
        if (_binding == null) {
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val updated = withContext(Dispatchers.IO) {
                concertDao.upsertAll(concerts)
                concertDao.getAll()
            }

            binding.skeletonHome.visibility = View.GONE
            displayConcerts(updated)
        }
    }

    private fun handleFetchError(silent: Boolean) {
        if (_binding == null) {
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val cached = withContext(Dispatchers.IO) { concertDao.getAll() }

            binding.skeletonHome.visibility = View.GONE
            if (cached.isNotEmpty()) {
                displayConcerts(cached)
            } else if (!silent) {
                showErrorState()
            }
        }
    }

    private fun displayConcerts(concerts: List<Concert>) {
        if (concerts.isEmpty()) {
            showEmptyState(R.string.empty_concerts_cache)
            return
        }

        binding.emptyStateHome.root.visibility = View.GONE
        binding.rvConcerts.visibility = View.VISIBLE

        adapter.submitList(buildListItems(concerts))
    }

    private fun buildListItems(concerts: List<Concert>): List<ConcertListItem> {
        val (pastConcerts, upcomingConcerts) = concerts.partition { Formatters.isPast(it.date) }
        val upcoming = upcomingConcerts.sortedBy { it.date }
        val past = pastConcerts.sortedByDescending { it.date }

        val items = mutableListOf<ConcertListItem>()

        if (upcoming.isNotEmpty()) {
            items.add(ConcertListItem.Header(getString(R.string.section_upcoming)))
            items.add(ConcertListItem.Featured(upcoming.first()))
            for (concert in upcoming.drop(1)) {
                items.add(ConcertListItem.Standard(concert, isPast = false))
            }
        }

        if (past.isNotEmpty()) {
            items.add(ConcertListItem.Header(getString(R.string.section_past)))
            for (concert in past) {
                items.add(ConcertListItem.Standard(concert, isPast = true))
            }
        }

        return items
    }

    private fun showErrorState() {
        showEmptyState(R.string.err_fetch_failed)
    }

    private fun showEmptyState(messageId: Int) {
        binding.rvConcerts.visibility = View.GONE
        binding.emptyStateHome.root.visibility = View.VISIBLE
        binding.emptyStateHome.ivEmptyIcon.setImageResource(R.drawable.ic_cloud_off)
        binding.emptyStateHome.tvEmptyMessage.setText(messageId)
        binding.emptyStateHome.btnEmptyAction.visibility = View.VISIBLE
        binding.emptyStateHome.btnEmptyAction.setText(R.string.btn_retry)
        binding.emptyStateHome.btnEmptyAction.setOnClickListener {
            loadConcerts(forceNetwork = true)
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding == null) {
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val cached = withContext(Dispatchers.IO) { concertDao.getAll() }
            if (cached.isNotEmpty()) {
                displayConcerts(cached)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        concertApi.cancelAll()
        _binding = null
    }
}
