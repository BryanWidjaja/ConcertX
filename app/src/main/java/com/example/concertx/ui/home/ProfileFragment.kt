package com.example.concertx.ui.home

import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder

import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.UserDao
import com.example.concertx.data.local.preferences.SessionManager
import com.example.concertx.databinding.FragmentProfileBinding
import com.example.concertx.ui.auth.LoginActivity

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = checkNotNull(_binding)

    private lateinit var sessionManager: SessionManager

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
        val userDao = UserDao(DatabaseHelper.getInstance(context))

        val user = userDao.findById(sessionManager.getCurrentUserId())
        if (user == null) {
            sessionManager.clear()
            openLogin()
            return
        }

        binding.tvAvatarInitial.text = user.username.take(1).uppercase()
        binding.tvProfileUsername.text = user.username
        binding.tvProfileEmail.text = user.email
        binding.tvProfilePhone.text = user.phoneNumber
        binding.btnLogout.setOnClickListener {
            confirmLogout()
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun confirmLogout() {
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Log out of ConcertX?")
            .setMessage("You will need your password and a new code to log in again.")
            .setPositiveButton("Log out") { _, _ ->
                sessionManager.clear()
                openLogin()
            }
            .setNegativeButton("Cancel", null)
            .show()
        val errorColor = ContextCompat.getColor(requireContext(), R.color.error)
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(errorColor)
    }

    private fun openLogin() {
        val intent = Intent(requireContext(), LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        activity?.finish()
    }
}
