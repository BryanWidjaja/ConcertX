package com.example.concertx.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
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

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var concertDao: ConcertDao
    private lateinit var concertApi: ConcertApi
    private lateinit var adapter: ConcertAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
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

        loadConcerts(forceNetwork = false)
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

    private fun loadConcerts(forceNetwork: Boolean) {
        val cached = concertDao.getAll()

        if (cached.isNotEmpty() && !forceNetwork) {
            displayConcerts(cached)
            // Silently refresh in background
            fetchFromNetwork(silent = true)
            return
        }

        binding.progressHome.visibility = View.VISIBLE
        binding.emptyStateHome.root.visibility = View.GONE
        binding.rvConcerts.visibility = View.GONE

        fetchFromNetwork(silent = false)
    }

    private fun fetchFromNetwork(silent: Boolean) {
        concertApi.fetchConcerts(
            onSuccess = { concerts ->
                if (_binding == null) return@fetchConcerts
                concertDao.upsertAll(concerts)
                val updated = concertDao.getAll()
                binding.progressHome.visibility = View.GONE
                displayConcerts(updated)
            },
            onError = {
                if (_binding == null) return@fetchConcerts
                val cached = concertDao.getAll()
                binding.progressHome.visibility = View.GONE
                if (cached.isNotEmpty()) {
                    displayConcerts(cached)
                } else if (!silent) {
                    showErrorState()
                }
            }
        )
    }

    private fun displayConcerts(concerts: List<Concert>) {
        if (concerts.isEmpty()) {
            binding.rvConcerts.visibility = View.GONE
            binding.emptyStateHome.root.visibility = View.VISIBLE
            binding.emptyStateHome.ivEmptyIcon.setImageResource(R.drawable.ic_cloud_off)
            binding.emptyStateHome.tvEmptyMessage.setText(R.string.empty_concerts_cache)
            binding.emptyStateHome.btnEmptyAction.visibility = View.VISIBLE
            binding.emptyStateHome.btnEmptyAction.setText(R.string.btn_retry)
            binding.emptyStateHome.btnEmptyAction.setOnClickListener {
                loadConcerts(forceNetwork = true)
            }
            return
        }

        binding.emptyStateHome.root.visibility = View.GONE
        binding.rvConcerts.visibility = View.VISIBLE

        val upcoming = concerts.filter { !Formatters.isPast(it.date) }.sortedBy { it.date }
        val past = concerts.filter { Formatters.isPast(it.date) }.sortedByDescending { it.date }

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

        adapter.submitList(items)
    }

    private fun showErrorState() {
        binding.rvConcerts.visibility = View.GONE
        binding.emptyStateHome.root.visibility = View.VISIBLE
        binding.emptyStateHome.ivEmptyIcon.setImageResource(R.drawable.ic_cloud_off)
        binding.emptyStateHome.tvEmptyMessage.setText(R.string.err_fetch_failed)
        binding.emptyStateHome.btnEmptyAction.visibility = View.VISIBLE
        binding.emptyStateHome.btnEmptyAction.setText(R.string.btn_retry)
        binding.emptyStateHome.btnEmptyAction.setOnClickListener {
            loadConcerts(forceNetwork = true)
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) {
            val cached = concertDao.getAll()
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
