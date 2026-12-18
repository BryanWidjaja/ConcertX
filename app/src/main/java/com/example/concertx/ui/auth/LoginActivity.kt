package com.example.concertx.ui.auth

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.text.bold
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.updatePadding

import com.example.concertx.BuildConfig
import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.UserDao
import com.example.concertx.data.local.preferences.OtpManager
import com.example.concertx.data.local.preferences.SessionManager
import com.example.concertx.data.model.User
import com.example.concertx.databinding.ActivityLoginBinding
import com.example.concertx.ui.home.HomeActivity
import com.example.concertx.util.SmsSender
import com.example.concertx.util.applyWindowInsets
import com.example.concertx.util.enableDarkEdgeToEdge

private const val TAG = "LoginActivity"

fun buildAuthLinkText(context: Context, question: String, action: String): CharSequence {
    val accentColor = ContextCompat.getColor(context, R.color.accent)
    return buildSpannedString {
        append("$question ")
        bold {
            color(accentColor) {
                append(action)
            }
        }
    }
}

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var userDao: UserDao
    private lateinit var sessionManager: SessionManager
    private lateinit var otpManager: OtpManager

    private val smsPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                handleLogin()
            } else {
                showToast("SMS permission is needed to send your code")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        userDao = UserDao(DatabaseHelper.getInstance(this))
        sessionManager = SessionManager(this)
        otpManager = OtpManager(this)

        if (hasValidSession()) {
            openHome()
            return
        }

        enableDarkEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupInsets()
        binding.btnLogin.setOnClickListener {
            handleLogin()
        }
        binding.tvRegisterLink.text = buildAuthLinkText(this, "Don't have an account?", "Register")
        binding.tvRegisterLink.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun setupInsets() {
        val sidePadding = resources.getDimensionPixelSize(R.dimen.space_16)
        binding.root.applyWindowInsets { bars, keyboard ->
            binding.layoutTopBand.updatePadding(
                left = sidePadding + bars.left,
                top = bars.top,
                right = sidePadding + bars.right,
            )
            binding.layoutForm.updatePadding(
                left = sidePadding + bars.left,
                right = sidePadding + bars.right,
            )
            binding.root.updatePadding(bottom = maxOf(bars.bottom, keyboard.bottom))
        }
    }

    private fun hasValidSession(): Boolean {
        val userId = sessionManager.getCurrentUserId()

        if (userId == -1L) {
            return false
        }
        if (userDao.findById(userId) != null) {
            return true
        }
        sessionManager.clear()
        return false
    }

    private fun handleLogin() {
        val username = binding.etUsername.text?.toString()?.trim() ?: ""
        val password = binding.etPassword.text?.toString() ?: ""

        if (username.isEmpty()) {
            showToast("Please enter your username")
            return
        }
        if (password.isEmpty()) {
            showToast("Please enter your password")
            return
        }

        val user = userDao.findByUsername(username)
        if (user == null || user.password != password) {
            showToast("Username or password is incorrect")
            return
        }

        if (SmsSender.hasPermission(this)) {
            issueAndSendOtp(user)
        } else {
            smsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
        }
    }

    private fun issueAndSendOtp(user: User) {
        val code = otpManager.issue(user.userId)
        val isSent = SmsSender.sendOtp(this, user.phoneNumber, code)

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "OTP code for ${user.username}: $code")
            Toast.makeText(this, "OTP sent (Debug: $code)", Toast.LENGTH_LONG).show()
        }

        if (isSent || BuildConfig.DEBUG) {
            startActivity(Intent(this, OtpActivity::class.java))
        } else {
            otpManager.clear()
            showToast("Failed to send OTP via SMS")
        }
    }

    private fun openHome() {
        val intent = Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
