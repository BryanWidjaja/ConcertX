package com.example.concertx.ui.home

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment

import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.UserDao
import com.example.concertx.data.local.preferences.SessionManager
import com.example.concertx.databinding.ActivityHomeBinding
import com.example.concertx.ui.auth.LoginActivity
import com.example.concertx.util.applyWindowInsets
import com.example.concertx.util.enableDarkEdgeToEdge

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sessionManager = SessionManager(this)
        val userDao = UserDao(DatabaseHelper.getInstance(this))
        val userId = sessionManager.getCurrentUserId()

        if (userId == -1L || userDao.findById(userId) == null) {
            sessionManager.clear()
            openLogin()
            return
        }

        enableDarkEdgeToEdge()
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupInsets()
        setupNavigation(savedInstanceState)
    }

    private fun setupNavigation(savedInstanceState: Bundle?) {
        if (savedInstanceState == null) {
            showFragment(HomeFragment())
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navHome -> showFragment(HomeFragment())
                R.id.navTransactions -> showFragment(TransactionFragment())
                R.id.navProfile -> showFragment(ProfileFragment())
                else -> return@setOnItemSelectedListener false
            }
            true
        }
        binding.bottomNav.setOnItemReselectedListener {}
    }

    private fun setupInsets() {
        binding.layoutHomeRoot.applyWindowInsets { bars, keyboard ->
            val isKeyboardVisible = keyboard.bottom > bars.bottom
            val hostBottomPadding = if (isKeyboardVisible) keyboard.bottom else 0

            binding.fragmentHost.setPadding(bars.left, bars.top, bars.right, hostBottomPadding)
            binding.bottomNav.setPadding(bars.left, 0, bars.right, bars.bottom)
            binding.bottomNav.isVisible = !isKeyboardVisible
            binding.bottomNavDivider.isVisible = !isKeyboardVisible
        }
    }

    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentHost, fragment)
            .commit()
    }

    private fun openLogin() {
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
