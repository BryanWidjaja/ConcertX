package com.example.concertx.ui.home

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager

import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.ConcertDao
import com.example.concertx.data.model.Concert
import com.example.concertx.data.remote.ConcertApi
import com.example.concertx.databinding.FragmentHomeBinding
import com.example.concertx.ui.detail.ConcertDetailActivity
import com.example.concertx.ui.search.SearchActivity

private const val TAG = "HomeFragment"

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
        adapter = ConcertAdapter { concert ->
            val intent = Intent(context, ConcertDetailActivity::class.java).apply {
                putExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, concert.concertId)
            }
            startActivity(intent)
        }

        binding.rvConcerts.layoutManager = LinearLayoutManager(context)
        binding.rvConcerts.adapter = adapter
        binding.btnSearchHome.setOnClickListener {
            startActivity(Intent(context, SearchActivity::class.java))
        }
        binding.emptyStateHome.btnEmptyAction.setOnClickListener {
            loadConcerts()
        }

        loadConcerts()
    }

    override fun onDestroyView() {
        concertApi.cancelAll()
        _binding = null
        super.onDestroyView()
    }

    private fun loadConcerts() {
        val cachedConcerts = concertDao.getAll()
        if (cachedConcerts.isNotEmpty()) {
            displayConcerts(cachedConcerts)
        } else {
            binding.skeletonHome.visibility = View.VISIBLE
            binding.emptyStateHome.root.visibility = View.GONE
            binding.rvConcerts.visibility = View.GONE
        }
        fetchFromNetwork()
    }

    private fun fetchFromNetwork() {
        concertApi.fetchConcerts(
            onSuccess = { fetchedConcerts ->
                concertDao.upsertAll(fetchedConcerts)
                binding.skeletonHome.visibility = View.GONE
                displayConcerts(concertDao.getAll())
            },
            onError = { error ->
                Log.w(TAG, "Failed to fetch concerts", error)
                binding.skeletonHome.visibility = View.GONE
                if (concertDao.getAll().isEmpty()) {
                    showEmptyState("Couldn't load concerts. Check your connection")
                }
            },
        )
    }

    private fun displayConcerts(concerts: List<Concert>) {
        if (concerts.isEmpty()) {
            showEmptyState("No concerts yet")
            return
        }

        binding.emptyStateHome.root.visibility = View.GONE
        binding.rvConcerts.visibility = View.VISIBLE

        val featuredItem = ConcertListItem.Featured(concerts.first())
        val remainingConcerts = concerts.drop(1)
        val standardItems = remainingConcerts.map { concert -> ConcertListItem.Standard(concert) }
        adapter.updateItems(listOf(featuredItem) + standardItems)
    }

    private fun showEmptyState(message: String) {
        binding.rvConcerts.visibility = View.GONE
        binding.emptyStateHome.root.visibility = View.VISIBLE
        binding.emptyStateHome.tvEmptyMessage.text = message
        binding.emptyStateHome.btnEmptyAction.visibility = View.VISIBLE
    }
}
