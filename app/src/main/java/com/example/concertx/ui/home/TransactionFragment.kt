package com.example.concertx.ui.home

import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder

import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.TransactionDao
import com.example.concertx.data.local.preferences.SessionManager
import com.example.concertx.data.model.TransactionItem
import com.example.concertx.databinding.FragmentTransactionBinding

class TransactionFragment : Fragment() {

    private var _binding: FragmentTransactionBinding? = null
    private val binding get() = checkNotNull(_binding)

    private lateinit var transactionDao: TransactionDao
    private lateinit var sessionManager: SessionManager
    private lateinit var adapter: TransactionAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentTransactionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val context = requireContext()
        transactionDao = TransactionDao(DatabaseHelper.getInstance(context))
        sessionManager = SessionManager(context)
        adapter = TransactionAdapter(
            onUpdateClick = { item, newQuantity ->
                handleUpdateQuantity(item, newQuantity)
            },
            onDeleteClick = { item ->
                confirmDeleteTransaction(item)
            },
        )

        binding.rvTransactions.layoutManager = LinearLayoutManager(context)
        binding.rvTransactions.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        loadTransactions()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun loadTransactions() {
        val userId = sessionManager.getCurrentUserId()
        if (userId == -1L) {
            return
        }

        val items = transactionDao.getForUser(userId)
        adapter.updateItems(items)
        if (items.isEmpty()) {
            val emptyState = binding.emptyStateTransactions
            binding.rvTransactions.visibility = View.GONE
            emptyState.root.visibility = View.VISIBLE
            emptyState.ivEmptyIcon.setImageResource(R.drawable.ic_nav_tickets_outline)
            emptyState.tvEmptyMessage.text = "No tickets yet. Browse concerts on Home"
        } else {
            binding.emptyStateTransactions.root.visibility = View.GONE
            binding.rvTransactions.visibility = View.VISIBLE
        }
    }

    private fun handleUpdateQuantity(item: TransactionItem, newQuantity: Int) {
        val isUpdated = transactionDao.updateQuantity(item.transactionId, newQuantity)
        if (isUpdated) {
            showToast("Quantity updated")
            loadTransactions()
        } else {
            showToast("Something went wrong. Try again")
        }
    }

    private fun confirmDeleteTransaction(item: TransactionItem) {
        val ticketLabel = if (item.quantity == 1) "ticket" else "tickets"
        val message = "Delete ${item.quantity} $ticketLabel for ${item.title}?"
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete this transaction?")
            .setMessage(message)
            .setPositiveButton("Delete") { _, _ ->
                if (transactionDao.delete(item.transactionId)) {
                    showToast("Transaction deleted")
                    loadTransactions()
                } else {
                    showToast("Something went wrong. Try again")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()

        val errorColor = ContextCompat.getColor(requireContext(), R.color.error)
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(errorColor)
    }

    private fun showToast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
}
