package com.example.concertx.ui.auth

import java.util.Locale

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.CountDownTimer
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.updatePadding
import androidx.core.widget.TextViewCompat

import com.example.concertx.BuildConfig
import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.UserDao
import com.example.concertx.data.local.preferences.OtpManager
import com.example.concertx.data.local.preferences.SessionManager
import com.example.concertx.databinding.ActivityOtpBinding
import com.example.concertx.ui.home.HomeActivity
import com.example.concertx.util.SmsSender
import com.example.concertx.util.applyWindowInsets
import com.example.concertx.util.enableDarkEdgeToEdge

private const val TAG = "OtpActivity"
private const val TICK_INTERVAL_MILLIS = 1000L
private const val MILLIS_PER_SECOND = 1000L
private const val SECONDS_PER_MINUTE = 60
private const val DISABLED_ALPHA = 0.5f

class OtpActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOtpBinding
    private lateinit var userDao: UserDao
    private lateinit var otpManager: OtpManager
    private lateinit var sessionManager: SessionManager
    private var countdownTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        userDao = UserDao(DatabaseHelper.getInstance(this))
        otpManager = OtpManager(this)
        sessionManager = SessionManager(this)

        if (!otpManager.hasActiveState()) {
            finish()
            return
        }

        enableDarkEdgeToEdge()
        binding = ActivityOtpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupInsets()
        setupListeners()
        startExpiryAndCooldownTimer()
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

    override fun onDestroy() {
        countdownTimer?.cancel()
        super.onDestroy()
    }

    private fun setupInsets() {
        val dockBottomPadding = binding.layoutDockOtp.paddingBottom
        binding.root.applyWindowInsets { bars, keyboard ->
            binding.root.updatePadding(left = bars.left, right = bars.right)
            binding.appBarOtp.updatePadding(top = bars.top)
            binding.layoutDockOtp.updatePadding(
                bottom = maxOf(bars.bottom, keyboard.bottom, dockBottomPadding),
            )
        }
    }

    private fun handleVerify() {
        val enteredCode = binding.etOtpCode.text?.toString()?.trim() ?: ""

        if (enteredCode.isEmpty()) {
            showToast("Please enter the code")
            return
        }
        if (otpManager.isExpired()) {
            showToast("That code has expired. Tap Resend Code")
            return
        }
        if (enteredCode != otpManager.getCode()) {
            showToast("That code is incorrect")
            return
        }

        sessionManager.start(otpManager.getUserId())
        otpManager.clear()
        openHome()
    }

    private fun handleResend() {
        if (otpManager.getRemainingCooldownMillis() > 0L) {
            return
        }
        if (!otpManager.canResend()) {
            showToast("Resend limit reached. Log in again")
            return
        }
        if (!SmsSender.hasPermission(this)) {
            showToast("SMS permission is needed to send your code")
            return
        }

        val user = userDao.findById(otpManager.getUserId())
        if (user == null) {
            showToast("User not found")
            return
        }

        deliverResentOtp(user.phoneNumber)
    }

    private fun deliverResentOtp(phoneNumber: String) {
        val newCode = otpManager.generateCode()
        val isSent = SmsSender.sendOtp(this, phoneNumber, newCode)

        if (!isSent && !BuildConfig.DEBUG) {
            showToast("Failed to send OTP via SMS")
            return
        }

        otpManager.saveResend(newCode)
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Resent OTP code: $newCode")
            Toast.makeText(this, "New OTP sent (Debug: $newCode)", Toast.LENGTH_LONG).show()
        } else {
            showToast("New code sent")
        }
        startExpiryAndCooldownTimer()
    }

    private fun startExpiryAndCooldownTimer() {
        countdownTimer?.cancel()
        updateExpiryLabel()
        updateResendLabel()

        val remainingExpiryMillis = otpManager.getRemainingExpiryMillis()
        if (remainingExpiryMillis <= 0L) {
            return
        }

        countdownTimer = object : CountDownTimer(remainingExpiryMillis, TICK_INTERVAL_MILLIS) {
            override fun onTick(millisUntilFinished: Long) {
                updateExpiryLabel()
                updateResendLabel()
            }

            override fun onFinish() {
                updateExpiryLabel()
                updateResendLabel()
            }
        }.start()
    }

    private fun updateExpiryLabel() {
        val expirySeconds = toRoundedSeconds(otpManager.getRemainingExpiryMillis())

        if (expirySeconds > 0) {
            binding.tvOtpExpiry.text = "Code expires in ${formatClock(expirySeconds)}"
            val labelColor = ContextCompat.getColor(this, R.color.on_surface_variant)
            binding.tvOtpExpiry.setTextColor(labelColor)
        } else {
            binding.tvOtpExpiry.text = if (otpManager.canResend()) {
                "That code has expired. Tap Resend Code"
            } else {
                "Resend limit reached. Log in again"
            }
            val errorColor = ContextCompat.getColor(this, R.color.error)
            binding.tvOtpExpiry.setTextColor(errorColor)
        }
    }

    private fun updateResendLabel() {
        val cooldownSeconds = toRoundedSeconds(otpManager.getRemainingCooldownMillis())

        if (cooldownSeconds > 0) {
            binding.tvResendText.text = "Resend Code in ${formatClock(cooldownSeconds)}"
            applyResendState(false)
        } else {
            binding.tvResendText.text = "Resend Code"
            applyResendState(otpManager.canResend())
        }
    }

    private fun applyResendState(isActionEnabled: Boolean) {
        val colorId = if (isActionEnabled) R.color.accent else R.color.on_surface_variant
        val color = ContextCompat.getColor(this, colorId)
        binding.tvResendText.isEnabled = isActionEnabled
        binding.tvResendText.alpha = if (isActionEnabled) 1f else DISABLED_ALPHA
        binding.tvResendText.setTextColor(color)
        TextViewCompat.setCompoundDrawableTintList(
            binding.tvResendText,
            ColorStateList.valueOf(color),
        )
    }

    private fun toRoundedSeconds(millis: Long): Int {
        if (millis <= 0L) {
            return 0
        }
        return ((millis + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND).toInt()
    }

    private fun formatClock(totalSeconds: Int): String {
        val minutes = totalSeconds / SECONDS_PER_MINUTE
        val seconds = totalSeconds % SECONDS_PER_MINUTE
        return String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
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
