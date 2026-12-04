package com.example.concertx.ui.auth

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.TextViewCompat
import androidx.lifecycle.lifecycleScope
import com.example.concertx.BuildConfig
import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.UserDao
import com.example.concertx.data.local.prefs.OtpManager
import com.example.concertx.data.local.prefs.SessionManager
import com.example.concertx.databinding.ActivityOtpBinding
import com.example.concertx.ui.home.HomeActivity
import com.example.concertx.util.SmsResult
import com.example.concertx.util.SmsSender
import com.google.android.material.R as MaterialR
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TICKER_INTERVAL_MILLIS = 1000L
private const val SECONDS_PER_MINUTE = 60

class OtpActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOtpBinding
    private lateinit var otpManager: OtpManager
    private lateinit var sessionManager: SessionManager
    private lateinit var userDao: UserDao

    private val tickerHandler = Handler(Looper.getMainLooper())
    private var isTickerRunning = false
    private var isVerifying = false
    private var isResending = false

    private val tickerRunnable = object : Runnable {
        override fun run() {
            updateCountdowns()
            tickerHandler.postDelayed(this, TICKER_INTERVAL_MILLIS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOtpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        userDao = UserDao(DatabaseHelper.getInstance(this))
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
                binding.appBarOtp.paddingBottom,
            )
            binding.layoutDockOtp.setPadding(
                binding.layoutDockOtp.paddingLeft,
                binding.layoutDockOtp.paddingTop,
                binding.layoutDockOtp.paddingRight,
                systemBars.bottom.coerceAtLeast(binding.layoutDockOtp.paddingBottom),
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

        binding.tvResendText.setOnClickListener {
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

    private fun showToast(messageId: Int) {
        Toast.makeText(this, messageId, Toast.LENGTH_SHORT).show()
    }

    private fun formatCountdown(totalSeconds: Int): String {
        val minutes = totalSeconds / SECONDS_PER_MINUTE
        val seconds = totalSeconds % SECONDS_PER_MINUTE
        return String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }

    private fun updateCountdowns() {
        updateExpiryCountdown()
        updateResendCountdown()
    }

    private fun updateExpiryCountdown() {
        val remainingExpirySeconds = otpManager.remainingExpirySeconds()

        if (remainingExpirySeconds > 0) {
            val countdown = formatCountdown(remainingExpirySeconds)
            binding.tvOtpExpiry.text = getString(R.string.otp_expires_prefix) + countdown
            binding.tvOtpExpiry.setTextColor(
                ContextCompat.getColor(this, R.color.cx_on_surface_variant),
            )
        } else {
            binding.tvOtpExpiry.text = getString(R.string.err_otp_expired)
            binding.tvOtpExpiry.setTextColor(ContextCompat.getColor(this, R.color.cx_error))
        }
    }

    private fun updateResendCountdown() {
        val remainingCooldownSeconds = otpManager.remainingCooldownSeconds()
        val resendCount = otpManager.getResendCount()

        if (remainingCooldownSeconds > 0) {
            val countdown = formatCountdown(remainingCooldownSeconds)
            binding.tvResendText.text = getString(R.string.otp_resend_prefix) + countdown
            applyResendColor(R.color.cx_on_surface_variant)
            return
        }

        binding.tvResendText.text = getString(R.string.btn_resend_code)
        if (resendCount >= OtpManager.MAX_RESENDS) {
            applyResendColor(R.color.cx_on_surface_variant)
        } else {
            applyResendColor(R.color.cx_accent)
        }
    }

    private fun applyResendColor(colorId: Int) {
        val color = ContextCompat.getColor(this, colorId)
        binding.tvResendText.setTextColor(color)
        TextViewCompat.setCompoundDrawableTintList(
            binding.tvResendText,
            ColorStateList.valueOf(color),
        )
    }

    private fun handleVerify() {
        if (isVerifying) {
            return
        }

        val enteredCode = binding.etOtpCode.text?.toString()?.trim() ?: ""
        val storedCode = otpManager.getCode() ?: ""

        if (enteredCode.isEmpty()) {
            showToast(R.string.err_otp_empty)
            return
        }

        if (enteredCode != storedCode) {
            showToast(R.string.err_otp_wrong)
            return
        }

        if (otpManager.isExpired()) {
            showToast(R.string.err_otp_expired)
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
        if (isResending) {
            return
        }

        if (otpManager.remainingCooldownSeconds() > 0) {
            return
        }

        if (otpManager.getResendCount() >= OtpManager.MAX_RESENDS) {
            showToast(R.string.err_resend_limit)
            return
        }

        isResending = true
        val userId = otpManager.getUserId()
        lifecycleScope.launch(Dispatchers.IO) {
            val user = userDao.findById(userId)
            if (user == null) {
                withContext(Dispatchers.Main) {
                    isResending = false
                    showToast(R.string.err_generic)
                }
                return@launch
            }

            val newCode = otpManager.resend(userId)
            withContext(Dispatchers.Main) {
                if (newCode == null) {
                    isResending = false
                } else {
                    sendResendCode(user.phoneNumber, newCode)
                }
            }
        }
    }

    private fun sendResendCode(phoneNumber: String, newCode: String) {
        SmsSender.sendOtp(this, phoneNumber, newCode) { result ->
            isResending = false
            if (!isDestroyed) {
                showResendResult(result, newCode)
            }
        }
    }

    private fun showResendResult(result: SmsResult, newCode: String) {
        if (result == SmsResult.SENT) {
            showResent()
            return
        }

        if (result == SmsResult.NO_PERMISSION) {
            showToast(R.string.err_sms_permission)
            return
        }

        if (!BuildConfig.DEBUG) {
            showToast(R.string.err_sms_failed)
            return
        }

        MaterialAlertDialogBuilder(this, MaterialR.style.ThemeOverlay_Material3_MaterialAlertDialog)
            .setTitle(R.string.dialog_debug_code_title)
            .setMessage(getString(R.string.dialog_debug_code_body, newCode))
            .setPositiveButton(R.string.btn_continue, null)
            .show()
        showResent()
    }

    private fun showResent() {
        showToast(R.string.msg_otp_resent)
        updateCountdowns()
    }
}
