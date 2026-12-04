package com.example.concertx.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.TransactionDao
import com.example.concertx.data.local.prefs.SessionManager
import com.example.concertx.data.model.TransactionItem
import com.example.concertx.data.model.UpdateResult
import com.example.concertx.databinding.FragmentTransactionBinding
import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class TransactionFragment : Fragment() {

    private var _binding: FragmentTransactionBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: SessionManager
    private lateinit var transactionDao: TransactionDao
    private lateinit var adapter: TransactionAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val context = requireContext()
        sessionManager = SessionManager(context)
        transactionDao = TransactionDao(DatabaseHelper.getInstance(context))

        setupRecyclerView()
        loadTransactions()
    }

    private fun setupRecyclerView() {
        adapter = TransactionAdapter(
            onUpdateClick = { item, newQty ->
                handleUpdateQuantity(item, newQty)
            },
            onDeleteClick = { item ->
                handleDeleteTransaction(item)
            }
        )
        binding.rvTransactions.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTransactions.adapter = adapter
    }

    private fun loadTransactions() {
        val userId = sessionManager.current()
        if (userId == -1L) return

        val items = transactionDao.getForUser(userId)
        if (items.isEmpty()) {
            binding.rvTransactions.visibility = View.GONE
            binding.emptyStateTrx.root.visibility = View.VISIBLE
            binding.emptyStateTrx.ivEmptyIcon.setImageResource(R.drawable.ic_confirmation_number)
            binding.emptyStateTrx.tvEmptyMessage.setText(R.string.empty_transactions)
            binding.emptyStateTrx.btnEmptyAction.visibility = View.GONE
        } else {
            binding.emptyStateTrx.root.visibility = View.GONE
            binding.rvTransactions.visibility = View.VISIBLE
            adapter.submitList(items)
        }
    }

    private fun handleUpdateQuantity(item: TransactionItem, newQty: Int) {
        if (newQty <= 0) {
            adapter.setRowError(item.transactionId, getString(R.string.err_qty_invalid))
            return
        }

        when (val result = transactionDao.updateQuantity(item.transactionId, newQty)) {
            is UpdateResult.Success -> {
                Toast.makeText(requireContext(), R.string.msg_update_success, Toast.LENGTH_SHORT).show()
                adapter.clearRowDraft(item.transactionId)
                loadTransactions()
            }
            is UpdateResult.TooMany -> {
                adapter.setRowError(
                    item.transactionId,
                    getString(R.string.err_qty_stock_update, result.maxAllowed)
                )
            }
            is UpdateResult.Error -> {
                Toast.makeText(requireContext(), R.string.err_generic, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun handleDeleteTransaction(item: TransactionItem) {
        val dialog = MaterialAlertDialogBuilder(requireContext(), R.style.Theme_ConcertX_Dialog)
            .setTitle(R.string.dialog_delete_title)
            .setMessage(getString(R.string.dialog_delete_body, item.quantity, item.title))
            .setPositiveButton(R.string.btn_delete) { _, _ ->
                val success = transactionDao.delete(item.transactionId)
                if (success) {
                    Toast.makeText(requireContext(), R.string.msg_delete_success, Toast.LENGTH_SHORT).show()
                    adapter.clearRowDraft(item.transactionId)
                    loadTransactions()
                } else {
                    Toast.makeText(requireContext(), R.string.err_generic, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()

        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE)?.setTextColor(
            ContextCompat.getColor(requireContext(), R.color.cx_error)
        )
        dialog.getButton(android.content.DialogInterface.BUTTON_NEGATIVE)?.setTextColor(
            ContextCompat.getColor(requireContext(), R.color.cx_accent)
        )
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) {
            loadTransactions()
        }
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            loadTransactions()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
