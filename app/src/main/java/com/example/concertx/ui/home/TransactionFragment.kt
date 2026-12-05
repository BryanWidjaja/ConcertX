package com.example.concertx.ui.home

import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.TransactionDao
import com.example.concertx.data.local.prefs.SessionManager
import com.example.concertx.data.model.TransactionItem
import com.example.concertx.data.model.UpdateResult
import com.example.concertx.databinding.FragmentTransactionBinding
import com.example.concertx.util.QuantityCheck
import com.example.concertx.util.QuantityRules
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TransactionFragment : Fragment() {

    private var _binding: FragmentTransactionBinding? = null
    private val binding get() = checkNotNull(_binding)

    private lateinit var sessionManager: SessionManager
    private lateinit var transactionDao: TransactionDao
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
        sessionManager = SessionManager(context)
        transactionDao = TransactionDao(DatabaseHelper.getInstance(context))

        setupRecyclerView()
        adapter.restoreState(savedInstanceState)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::adapter.isInitialized) {
            adapter.saveState(outState)
        }
    }

    private fun setupRecyclerView() {
        adapter = TransactionAdapter(
            onUpdateClick = { item, draftText ->
                handleUpdateQuantity(item, draftText)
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
        if (userId == -1L) {
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val items = withContext(Dispatchers.IO) { transactionDao.getForUser(userId) }
            showTransactions(items)
        }
    }

    private fun showTransactions(items: List<TransactionItem>) {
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

    private fun showToast(messageId: Int) {
        Toast.makeText(requireContext(), messageId, Toast.LENGTH_SHORT).show()
    }

    private fun handleUpdateQuantity(item: TransactionItem, draftText: String) {
        val limit = item.stock + item.quantity

        when (val check = QuantityRules.check(draftText, limit)) {
            QuantityCheck.Empty -> {
                adapter.setRowError(item.transactionId, getString(R.string.err_qty_empty))
            }
            QuantityCheck.NotPositive -> {
                adapter.setRowError(item.transactionId, getString(R.string.err_qty_invalid))
            }
            is QuantityCheck.OverLimit -> {
                adapter.setRowError(item.transactionId, stockUpdateError(check.limit))
            }
            is QuantityCheck.Valid -> saveQuantity(item, check.quantity)
        }
    }

    private fun stockUpdateError(limit: Int): String {
        return resources.getQuantityString(R.plurals.err_qty_stock_update, limit, limit)
    }

    private fun saveQuantity(item: TransactionItem, newQuantity: Int) {
        viewLifecycleOwner.lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                transactionDao.updateQuantity(item.transactionId, newQuantity)
            }
            showUpdateResult(item, result)
        }
    }

    private fun showUpdateResult(item: TransactionItem, result: UpdateResult) {
        when (result) {
            is UpdateResult.Success -> {
                showToast(R.string.msg_update_success)
                adapter.clearRowDraft(item.transactionId)
                loadTransactions()
            }
            is UpdateResult.TooMany -> {
                adapter.setRowError(item.transactionId, stockUpdateError(result.maxAllowed))
            }
            is UpdateResult.Error -> {
                showToast(R.string.err_generic)
            }
        }
    }

    private fun deleteTransaction(item: TransactionItem) {
        viewLifecycleOwner.lifecycleScope.launch {
            val isDeleted = withContext(Dispatchers.IO) {
                transactionDao.delete(item.transactionId)
            }

            if (isDeleted) {
                showToast(R.string.msg_delete_success)
                adapter.clearRowDraft(item.transactionId)
                loadTransactions()
            } else {
                showToast(R.string.err_generic)
            }
        }
    }

    private fun handleDeleteTransaction(item: TransactionItem) {
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.dialog_delete_title)
            .setMessage(
                resources.getQuantityString(
                    R.plurals.dialog_delete_body,
                    item.quantity,
                    item.quantity,
                    item.title,
                ),
            )
            .setPositiveButton(R.string.btn_delete) { _, _ ->
                deleteTransaction(item)
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()

        val errorColor = ContextCompat.getColor(requireContext(), R.color.cx_error)
        val accentColor = ContextCompat.getColor(requireContext(), R.color.cx_accent)
        dialog.getButton(DialogInterface.BUTTON_POSITIVE)?.setTextColor(errorColor)
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE)?.setTextColor(accentColor)
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null && !isHidden) {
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
