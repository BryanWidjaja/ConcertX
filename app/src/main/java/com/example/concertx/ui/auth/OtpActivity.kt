package com.example.concertx.ui.auth

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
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
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TICKER_INTERVAL_MILLIS = 1000L
private const val SECONDS_PER_MINUTE = 60
private const val DISABLED_ALPHA = 0.5f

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
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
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
    }

    override fun onStart() {
        super.onStart()
        startTicker()
    }

    override fun onStop() {
        super.onStop()
        stopTicker()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing && !isVerifying) {
            otpManager.clear()
        }
    }

    private fun setupInsets() {
        val dockBottomPadding = binding.layoutDockOtp.paddingBottom
        val barTypes = WindowInsetsCompat.Type.systemBars() or
            WindowInsetsCompat.Type.displayCutout()

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { root, insets ->
            val bars = insets.getInsets(barTypes)
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
            root.updatePadding(left = bars.left, right = bars.right)
            binding.appBarOtp.updatePadding(top = bars.top)
            binding.layoutDockOtp.updatePadding(
                bottom = maxOf(bars.bottom, keyboard.bottom, dockBottomPadding),
            )
            insets
        }
    }

    private fun setupListeners() {
        binding.btnBackOtp.setOnClickListener {
            finish()
        }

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

    private fun expiredMessageId(): Int {
        if (otpManager.hasResendsLeft()) {
            return R.string.err_otp_expired
        }
        return R.string.err_resend_limit
    }

    private fun attemptsMessageId(): Int {
        if (otpManager.hasResendsLeft()) {
            return R.string.err_otp_attempts
        }
        return R.string.err_resend_limit
    }

    private fun updateCountdowns() {
        updateExpiryCountdown()
        updateResendCountdown()
    }

    private fun updateExpiryCountdown() {
        val remainingExpirySeconds = otpManager.remainingExpirySeconds()

        if (remainingExpirySeconds > 0) {
            val countdownText = formatCountdown(remainingExpirySeconds)
            binding.tvOtpExpiry.text = getString(R.string.otp_expires_in, countdownText)
            binding.tvOtpExpiry.setTextColor(
                ContextCompat.getColor(this, R.color.cx_on_surface_variant),
            )
        } else {
            binding.tvOtpExpiry.text = getString(expiredMessageId())
            binding.tvOtpExpiry.setTextColor(ContextCompat.getColor(this, R.color.cx_error))
        }
    }

    private fun updateResendCountdown() {
        val remainingCooldownSeconds = otpManager.remainingCooldownSeconds()

        if (remainingCooldownSeconds > 0) {
            val countdownText = formatCountdown(remainingCooldownSeconds)
            binding.tvResendText.text = getString(R.string.otp_resend_in, countdownText)
            applyResendState(false)
            return
        }

        binding.tvResendText.text = getString(R.string.btn_resend_code)
        applyResendState(otpManager.hasResendsLeft())
    }

    private fun applyResendState(isActionEnabled: Boolean) {
        val colorId = if (isActionEnabled) R.color.cx_accent else R.color.cx_on_surface_variant
        val color = ContextCompat.getColor(this, colorId)
        binding.tvResendText.isEnabled = isActionEnabled
        binding.tvResendText.alpha = if (isActionEnabled) 1f else DISABLED_ALPHA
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

        if (!otpManager.hasAttemptsLeft()) {
            showToast(attemptsMessageId())
            return
        }

        val enteredCode = binding.etOtpCode.text?.toString()?.trim() ?: ""
        if (enteredCode.isEmpty()) {
            showToast(R.string.err_otp_empty)
            return
        }

        if (enteredCode != otpManager.getCode()) {
            otpManager.recordWrongAttempt()
            val messageId = if (otpManager.hasAttemptsLeft()) {
                R.string.err_otp_wrong
            } else {
                attemptsMessageId()
            }
            showToast(messageId)
            return
        }

        if (otpManager.isExpired()) {
            showToast(expiredMessageId())
            return
        }

        completeVerification()
    }

    private fun completeVerification() {
        isVerifying = true
        sessionManager.start(otpManager.getUserId())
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

        if (!otpManager.hasResendsLeft()) {
            showToast(R.string.err_resend_limit)
            return
        }

        isResending = true
        val userId = otpManager.getUserId()
        lifecycleScope.launch(Dispatchers.IO) {
            val user = userDao.findById(userId)

            withContext(Dispatchers.Main) {
                if (user == null) {
                    isResending = false
                    showToast(R.string.err_generic)
                } else {
                    sendResendCode(user.phoneNumber)
                }
            }
        }
    }

    private fun sendResendCode(phoneNumber: String) {
        val newCode = otpManager.generateCode()

        SmsSender.sendOtp(this, phoneNumber, newCode) { result ->
            isResending = false
            val isCommitted = shouldCommitResend(result)
            if (isCommitted) {
                otpManager.commitResend(newCode)
            }

            if (!isDestroyed) {
                showResendResult(result, newCode, isCommitted)
            }
        }
    }

    private fun shouldCommitResend(result: SmsResult): Boolean {
        if (result == SmsResult.NO_PERMISSION) {
            return false
        }
        return result == SmsResult.SENT || BuildConfig.DEBUG
    }

    private fun showResendResult(result: SmsResult, newCode: String, isCommitted: Boolean) {
        if (result == SmsResult.NO_PERMISSION) {
            showToast(R.string.err_sms_permission)
            return
        }

        if (!isCommitted) {
            showToast(R.string.err_sms_failed)
            return
        }

        if (BuildConfig.DEBUG) {
            showDebugCodeDialog(result, newCode)
        }

        showToast(R.string.msg_otp_resent)
        updateCountdowns()
    }

    private fun showDebugCodeDialog(result: SmsResult, code: String) {
        val bodyId = if (result == SmsResult.SENT) {
            R.string.dialog_debug_code_sent_body
        } else {
            R.string.dialog_debug_code_body
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_debug_code_title)
            .setMessage(getString(bodyId, code))
            .setPositiveButton(R.string.btn_continue, null)
            .show()
    }
}
