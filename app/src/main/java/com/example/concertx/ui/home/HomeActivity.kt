package com.example.concertx.ui.home

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.UserDao
import com.example.concertx.data.local.prefs.SessionManager
import com.example.concertx.databinding.ActivityHomeBinding
import com.example.concertx.ui.auth.LoginActivity

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var userDao: UserDao

    private lateinit var homeFragment: HomeFragment
    private lateinit var transactionFragment: TransactionFragment
    private lateinit var profileFragment: ProfileFragment
    private var activeFragment: Fragment? = null
    private lateinit var backCallback: OnBackPressedCallback

    companion object {
        private const val TAG_HOME = "tag_home"
        private const val TAG_TICKETS = "tag_tickets"
        private const val TAG_PROFILE = "tag_profile"
        private const val KEY_ACTIVE_TAG = "key_active_tag"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sessionManager = SessionManager(this)
        userDao = UserDao(DatabaseHelper.getInstance(this))

        if (!sessionManager.isValid(userDao)) {
            sessionManager.clear()
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
            return
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWindowInsets()
        setupFragments(savedInstanceState)
        setupNavigation()
        setupBackPress()
    }

    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.layoutHomeRoot) { _, insets ->
            val barTypes = WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout()
            val bars = insets.getInsets(barTypes)
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
            val isKeyboardVisible = keyboard.bottom > bars.bottom

            val hostBottomPadding = if (isKeyboardVisible) keyboard.bottom else 0

            ViewCompat.dispatchApplyWindowInsets(binding.fragmentHost, insets)
            binding.fragmentHost.setPadding(bars.left, bars.top, bars.right, hostBottomPadding)
            binding.bottomNav.setPadding(bars.left, 0, bars.right, bars.bottom)
            binding.bottomNav.isVisible = !isKeyboardVisible
            binding.bottomNavDivider.isVisible = !isKeyboardVisible
            insets
        }
    }

    private fun setupFragments(savedInstanceState: Bundle?) {
        if (savedInstanceState == null) {
            addFragments()
        } else {
            restoreFragments(savedInstanceState)
        }
    }

    private fun addFragments() {
        homeFragment = HomeFragment()
        transactionFragment = TransactionFragment()
        profileFragment = ProfileFragment()

        supportFragmentManager.beginTransaction()
            .add(R.id.fragment_host, homeFragment, TAG_HOME)
            .add(R.id.fragment_host, transactionFragment, TAG_TICKETS)
            .hide(transactionFragment)
            .add(R.id.fragment_host, profileFragment, TAG_PROFILE)
            .hide(profileFragment)
            .commit()

        activeFragment = homeFragment
    }

    private fun restoreFragments(savedInstanceState: Bundle) {
        val fragmentManager = supportFragmentManager
        homeFragment = fragmentManager.findFragmentByTag(TAG_HOME) as? HomeFragment
            ?: HomeFragment()
        transactionFragment =
            fragmentManager.findFragmentByTag(TAG_TICKETS) as? TransactionFragment
                ?: TransactionFragment()
        profileFragment =
            fragmentManager.findFragmentByTag(TAG_PROFILE) as? ProfileFragment ?: ProfileFragment()

        val activeTag = savedInstanceState.getString(KEY_ACTIVE_TAG, TAG_HOME)
        activeFragment = when (activeTag) {
            TAG_TICKETS -> transactionFragment
            TAG_PROFILE -> profileFragment
            else -> homeFragment
        }
    }

    private fun setupNavigation() {
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    switchFragment(homeFragment)
                    true
                }
                R.id.nav_tickets -> {
                    switchFragment(transactionFragment)
                    true
                }
                R.id.nav_profile -> {
                    switchFragment(profileFragment)
                    true
                }
                else -> false
            }
        }
    }

    private fun switchFragment(target: Fragment) {
        if (target === activeFragment) {
            return
        }

        val transaction = supportFragmentManager.beginTransaction()
        activeFragment?.let { transaction.hide(it) }
        transaction.show(target).commit()
        activeFragment = target
        backCallback.isEnabled = target !== homeFragment
    }

    private fun setupBackPress() {
        backCallback = object : OnBackPressedCallback(activeFragment !== homeFragment) {
            override fun handleOnBackPressed() {
                binding.bottomNav.selectedItemId = R.id.nav_home
            }
        }
        onBackPressedDispatcher.addCallback(this, backCallback)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val activeTag = when (activeFragment) {
            transactionFragment -> TAG_TICKETS
            profileFragment -> TAG_PROFILE
            else -> TAG_HOME
        }
        outState.putString(KEY_ACTIVE_TAG, activeTag)
    }
}
