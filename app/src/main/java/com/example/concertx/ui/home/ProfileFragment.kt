package com.example.concertx.ui.home

import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.UserDao
import com.example.concertx.data.local.prefs.OtpManager
import com.example.concertx.data.local.prefs.SessionManager
import com.example.concertx.databinding.FragmentProfileBinding
import com.example.concertx.ui.auth.LoginActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = checkNotNull(_binding)

    private lateinit var sessionManager: SessionManager
    private lateinit var userDao: UserDao
    private lateinit var otpManager: OtpManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val context = requireContext()
        sessionManager = SessionManager(context)
        userDao = UserDao(DatabaseHelper.getInstance(context))
        otpManager = OtpManager(context)

        populateUserProfile()
        setupListeners()
    }

    private fun populateUserProfile() {
        val userId = sessionManager.current()

        viewLifecycleOwner.lifecycleScope.launch {
            val user = withContext(Dispatchers.IO) {
                if (userId != -1L) userDao.findById(userId) else null
            }

            if (user == null) {
                sessionManager.clear()
                openLogin()
                return@launch
            }

            binding.tvAvatarInitial.text = user.username.trim().take(1).uppercase()
            binding.tvProfileUsername.text = user.username
            binding.tvProfileEmail.text = user.email
            binding.tvProfilePhone.text = user.phoneNumber
        }
    }

    private fun openLogin() {
        val intent = Intent(requireContext(), LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        activity?.finish()
    }

    private fun setupListeners() {
        binding.btnLogout.setOnClickListener {
            showLogoutDialog()
        }
    }

    private fun showLogoutDialog() {
        val dialog = MaterialAlertDialogBuilder(requireContext(), R.style.Theme_ConcertX_Dialog)
            .setTitle(R.string.dialog_logout_title)
            .setMessage(R.string.dialog_logout_body)
            .setPositiveButton(R.string.btn_logout) { _, _ ->
                sessionManager.clear()
                otpManager.clear()
                openLogin()
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()

        val errorColor = ContextCompat.getColor(requireContext(), R.color.cx_error)
        val accentColor = ContextCompat.getColor(requireContext(), R.color.cx_accent)
        dialog.getButton(DialogInterface.BUTTON_POSITIVE)?.setTextColor(errorColor)
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE)?.setTextColor(accentColor)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
