package com.example.concertx.ui.auth

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.concertx.BuildConfig
import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.UserDao
import com.example.concertx.data.local.prefs.OtpManager
import com.example.concertx.data.local.prefs.SessionManager
import com.example.concertx.databinding.ActivityOtpBinding
import com.example.concertx.ui.home.HomeActivity
import com.example.concertx.util.SmsSender
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OtpActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOtpBinding
    private lateinit var otpManager: OtpManager
    private lateinit var sessionManager: SessionManager
    private lateinit var userDao: UserDao

    private val tickerHandler = Handler(Looper.getMainLooper())
    private var isTickerRunning = false
    private var isVerifying = false

    private val tickerRunnable = object : Runnable {
        override fun run() {
            updateCountdowns()
            tickerHandler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOtpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val dbHelper = DatabaseHelper(this)
        userDao = UserDao(dbHelper)
        otpManager = OtpManager(this)
        sessionManager = SessionManager(this)

        if (!otpManager.hasActiveState()) {
            finish()
            return
        }

        setupInsets()
        setupListeners()
        setupBackHandler()
    }

    override fun onStart() {
        super.onStart()
        startTicker()
    }

    override fun onStop() {
        super.onStop()
        stopTicker()
    }

    private fun setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.appBarOtp.setPadding(
                binding.appBarOtp.paddingLeft,
                systemBars.top,
                binding.appBarOtp.paddingRight,
                binding.appBarOtp.paddingBottom
            )
            binding.layoutDockOtp.setPadding(
                binding.layoutDockOtp.paddingLeft,
                binding.layoutDockOtp.paddingTop,
                binding.layoutDockOtp.paddingRight,
                systemBars.bottom.coerceAtLeast(binding.layoutDockOtp.paddingBottom)
            )
            insets
        }
    }

    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                otpManager.clear()
                finish()
            }
        })

        binding.btnBackOtp.setOnClickListener {
            otpManager.clear()
            finish()
        }
    }

    private fun setupListeners() {
        binding.btnVerifyCode.setOnClickListener {
            handleVerify()
        }

        binding.layoutResendControl.setOnClickListener {
            handleResend()
        }
    }

    private fun startTicker() {
        if (!isTickerRunning) {
            isTickerRunning = true
            tickerHandler.post(tickerRunnable)
        }
    }

    private fun stopTicker() {
        if (isTickerRunning) {
            isTickerRunning = false
            tickerHandler.removeCallbacks(tickerRunnable)
        }
    }

    private fun updateCountdowns() {
        // Expiry
        val remExpiry = otpManager.remainingExpirySeconds()
        if (remExpiry > 0) {
            val minutes = remExpiry / 60
            val seconds = remExpiry % 60
            binding.tvOtpExpiry.text = getString(R.string.otp_expires_prefix) + String.format("%d:%02d", minutes, seconds)
            binding.tvOtpExpiry.setTextColor(ContextCompat.getColor(this, R.color.cx_on_surface_variant))
        } else {
            binding.tvOtpExpiry.text = getString(R.string.err_otp_expired)
            binding.tvOtpExpiry.setTextColor(ContextCompat.getColor(this, R.color.cx_error))
        }

        // Cooldown
        val remCooldown = otpManager.remainingCooldownSeconds()
        val resendCount = otpManager.getResendCount()

        if (remCooldown > 0) {
            val minutes = remCooldown / 60
            val seconds = remCooldown % 60
            binding.tvResendText.text = getString(R.string.otp_resend_prefix) + String.format("%d:%02d", minutes, seconds)
            binding.tvResendText.setTextColor(ContextCompat.getColor(this, R.color.cx_on_surface_variant))
            binding.ivResendTimer.setColorFilter(ContextCompat.getColor(this, R.color.cx_on_surface_variant))
        } else {
            binding.tvResendText.text = getString(R.string.btn_resend_code)
            if (resendCount >= OtpManager.MAX_RESENDS) {
                binding.tvResendText.setTextColor(ContextCompat.getColor(this, R.color.cx_on_surface_variant))
                binding.ivResendTimer.setColorFilter(ContextCompat.getColor(this, R.color.cx_on_surface_variant))
            } else {
                binding.tvResendText.setTextColor(ContextCompat.getColor(this, R.color.cx_accent))
                binding.ivResendTimer.setColorFilter(ContextCompat.getColor(this, R.color.cx_accent))
            }
        }
    }

    private fun handleVerify() {
        if (isVerifying) return

        val enteredCode = binding.etOtpCode.text?.toString()?.trim() ?: ""
        val storedCode = otpManager.getCode() ?: ""

        // Rule 1: Code empty
        if (enteredCode.isEmpty()) {
            Toast.makeText(this, R.string.err_otp_empty, Toast.LENGTH_SHORT).show()
            return
        }

        // Rule 2: Code matches
        if (enteredCode != storedCode) {
            Toast.makeText(this, R.string.err_otp_wrong, Toast.LENGTH_SHORT).show()
            return
        }

        // Rule 3: Expiry
        if (otpManager.isExpired()) {
            Toast.makeText(this, R.string.err_otp_expired, Toast.LENGTH_SHORT).show()
            return
        }

        isVerifying = true
        val userId = otpManager.getUserId()
        sessionManager.start(userId)
        otpManager.clear()

        val intent = Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    private fun handleResend() {
        val remCooldown = otpManager.remainingCooldownSeconds()
        if (remCooldown > 0) {
            // Still in cooldown, ignore tap
            return
        }

        if (otpManager.getResendCount() >= OtpManager.MAX_RESENDS) {
            Toast.makeText(this, R.string.err_resend_limit, Toast.LENGTH_SHORT).show()
            return
        }

        val userId = otpManager.getUserId()
        lifecycleScope.launch(Dispatchers.IO) {
            val user = userDao.findById(userId)
            if (user == null) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@OtpActivity, R.string.err_generic, Toast.LENGTH_SHORT).show()
                }
                return@launch
            }

            val newCode = otpManager.resend(userId)
            if (newCode != null) {
                val sent = SmsSender.sendOtp(this@OtpActivity, user.phoneNumber, newCode)
                withContext(Dispatchers.Main) {
                    if (sent) {
                        Toast.makeText(this@OtpActivity, R.string.msg_otp_resent, Toast.LENGTH_SHORT).show()
                        updateCountdowns()
                    } else {
                        if (BuildConfig.DEBUG) {
                            MaterialAlertDialogBuilder(this@OtpActivity, com.google.android.material.R.style.ThemeOverlay_Material3_MaterialAlertDialog)
                                .setTitle(R.string.dialog_debug_code_title)
                                .setMessage(getString(R.string.dialog_debug_code_body, newCode))
                                .setPositiveButton(R.string.btn_continue, null)
                                .show()
                            Toast.makeText(this@OtpActivity, R.string.msg_otp_resent, Toast.LENGTH_SHORT).show()
                            updateCountdowns()
                        } else {
                            Toast.makeText(this@OtpActivity, R.string.err_sms_failed, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }
}
