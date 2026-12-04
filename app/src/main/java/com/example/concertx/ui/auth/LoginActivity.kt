package com.example.concertx.ui.auth

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import com.example.concertx.BuildConfig
import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.UserDao
import com.example.concertx.data.local.prefs.OtpManager
import com.example.concertx.data.local.prefs.SessionManager
import com.example.concertx.data.model.User
import com.example.concertx.databinding.ActivityLoginBinding
import com.example.concertx.ui.home.HomeActivity
import com.example.concertx.util.PasswordHasher
import com.example.concertx.util.SmsResult
import com.example.concertx.util.SmsSender
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PACKAGE_URI_SCHEME = "package"
private const val STATE_PENDING_USERNAME = "pending_username"
private const val LOGIN_PREFS_NAME = "login_prefs"
private const val KEY_HAS_DENIED_SMS = "has_denied_sms"
private const val LINK_SEPARATOR = " "

fun buildLinkText(context: Context, promptId: Int, actionId: Int): CharSequence {
    val text = SpannableStringBuilder(context.getString(promptId))
    text.append(LINK_SEPARATOR)

    val actionStart = text.length
    text.append(context.getString(actionId))
    val accentColor = ContextCompat.getColor(context, R.color.cx_accent)
    text.setSpan(
        StyleSpan(Typeface.BOLD),
        actionStart,
        text.length,
        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
    )
    text.setSpan(
        ForegroundColorSpan(accentColor),
        actionStart,
        text.length,
        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
    )

    return text
}

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var userDao: UserDao
    private lateinit var sessionManager: SessionManager
    private lateinit var otpManager: OtpManager

    private var pendingUsername: String? = null
    private var isSubmitting = false

    private val smsPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            handleSmsPermissionResult(isGranted)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        dbHelper = DatabaseHelper.getInstance(this)
        userDao = UserDao(dbHelper)
        sessionManager = SessionManager(this)
        otpManager = OtpManager(this)

        if (sessionManager.isValid(userDao)) {
            openHome()
            super.onCreate(savedInstanceState)
            return
        }

        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        pendingUsername = savedInstanceState?.getString(STATE_PENDING_USERNAME)
        if (pendingUsername != null) {
            isSubmitting = true
            binding.btnLogin.isEnabled = false
        }

        setupInsets()
        setupListeners()
    }

    private fun openHome() {
        val intent = Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_PENDING_USERNAME, pendingUsername)
    }

    private fun handleSmsPermissionResult(isGranted: Boolean) {
        val username = pendingUsername
        pendingUsername = null
        val loginPrefs = getSharedPreferences(LOGIN_PREFS_NAME, Context.MODE_PRIVATE)

        if (isGranted) {
            loginPrefs.edit { remove(KEY_HAS_DENIED_SMS) }
            if (username == null) {
                finishSubmitting()
            } else {
                resumeLogin(username)
            }
            return
        }

        finishSubmitting()
        val isRationaleHidden = !shouldShowRequestPermissionRationale(Manifest.permission.SEND_SMS)
        val hasDeniedBefore = loginPrefs.getBoolean(KEY_HAS_DENIED_SMS, false)
        loginPrefs.edit { putBoolean(KEY_HAS_DENIED_SMS, true) }

        if (isRationaleHidden && hasDeniedBefore) {
            showPermanentlyDeniedDialog()
        } else {
            showToast(R.string.err_sms_permission)
        }
    }

    private fun resumeLogin(username: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            val user = userDao.findByUsername(username)

            withContext(Dispatchers.Main) {
                if (user == null) {
                    finishSubmitting()
                    showToast(R.string.err_generic)
                } else {
                    proceedToSendOtp(user)
                }
            }
        }
    }

    private fun showToast(messageId: Int) {
        Toast.makeText(this, messageId, Toast.LENGTH_SHORT).show()
    }

    private fun setupInsets() {
        val sidePadding = resources.getDimensionPixelSize(R.dimen.space_16)
        val barTypes = WindowInsetsCompat.Type.systemBars() or
            WindowInsetsCompat.Type.displayCutout()

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { root, insets ->
            val bars = insets.getInsets(barTypes)
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
            binding.layoutTopBand.updatePadding(
                left = sidePadding + bars.left,
                top = bars.top,
                right = sidePadding + bars.right,
            )
            binding.layoutForm.updatePadding(
                left = sidePadding + bars.left,
                right = sidePadding + bars.right,
            )
            root.updatePadding(bottom = max(bars.bottom, keyboard.bottom))
            insets
        }
    }

    private fun setupListeners() {
        binding.btnLogin.setOnClickListener {
            handleLogin()
        }

        binding.tvRegisterLink.text = buildLinkText(
            this,
            R.string.link_register_prompt,
            R.string.link_register_action,
        )
        binding.tvRegisterLink.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
    }

    private fun handleLogin() {
        if (isSubmitting) {
            return
        }

        val username = binding.etUsername.text?.toString()?.trim() ?: ""
        val password = binding.etPassword.text?.toString() ?: ""

        if (username.isEmpty()) {
            showToast(R.string.err_username_empty)
            return
        }

        if (password.isEmpty()) {
            showToast(R.string.err_password_empty)
            return
        }

        isSubmitting = true
        binding.btnLogin.isEnabled = false
        verifyCredentials(username, password)
    }

    private fun verifyCredentials(username: String, password: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            val user = userDao.findByUsername(username)
            val isValid = user != null && PasswordHasher.verify(password, user.passwordHash)

            withContext(Dispatchers.Main) {
                if (user == null || !isValid) {
                    finishSubmitting()
                    showToast(R.string.err_login_invalid)
                    return@withContext
                }

                requestOtpForUser(user)
            }
        }
    }

    private fun requestOtpForUser(user: User) {
        if (SmsSender.hasPermission(this)) {
            proceedToSendOtp(user)
        } else {
            pendingUsername = user.username
            smsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
        }
    }

    private fun finishSubmitting() {
        isSubmitting = false
        binding.btnLogin.isEnabled = true
    }

    private fun proceedToSendOtp(user: User) {
        val code = otpManager.issue(user.userId)

        SmsSender.sendOtp(this, user.phoneNumber, code) { result ->
            if (!isDestroyed) {
                handleSmsResult(result, code)
            }
        }
    }

    private fun handleSmsResult(result: SmsResult, code: String) {
        if (result == SmsResult.NO_PERMISSION) {
            otpManager.clear()
            finishSubmitting()
            showToast(R.string.err_sms_permission)
            return
        }

        if (BuildConfig.DEBUG) {
            showDebugCodeDialog(result, code)
            return
        }

        if (result == SmsResult.SENT) {
            finishSubmitting()
            navigateToOtp()
            return
        }

        otpManager.clear()
        finishSubmitting()
        showToast(R.string.err_sms_failed)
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
            .setPositiveButton(R.string.btn_continue) { _, _ ->
                finishSubmitting()
                navigateToOtp()
            }
            .setCancelable(false)
            .show()
    }

    private fun navigateToOtp() {
        val intent = Intent(this, OtpActivity::class.java)
        startActivity(intent)
    }

    private fun showPermanentlyDeniedDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_sms_permission_title)
            .setMessage(R.string.dialog_sms_permission_body)
            .setPositiveButton(R.string.btn_open_settings) { _, _ ->
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts(PACKAGE_URI_SCHEME, packageName, null)
                }
                startActivity(intent)
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }
}
