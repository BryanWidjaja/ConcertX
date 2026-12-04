package com.example.concertx.ui.auth

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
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
import com.example.concertx.util.SmsSender
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var userDao: UserDao
    private lateinit var sessionManager: SessionManager
    private lateinit var otpManager: OtpManager

    private var pendingUser: User? = null
    private var isSubmitting = false

    private val smsPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                pendingUser?.let { proceedToSendOtp(it) }
            } else {
                if (!shouldShowRequestPermissionRationale(Manifest.permission.SEND_SMS)) {
                    // Permanently denied (D8)
                    showPermanentlyDeniedDialog()
                } else {
                    Toast.makeText(this, R.string.err_sms_permission, Toast.LENGTH_SHORT).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        dbHelper = DatabaseHelper(this)
        userDao = UserDao(dbHelper)
        sessionManager = SessionManager(this)
        otpManager = OtpManager(this)

        // Session check before setContentView (Decision D6)
        if (sessionManager.isValid(userDao)) {
            val intent = Intent(this, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
            super.onCreate(savedInstanceState)
            return
        }

        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupInsets()
        setupListeners()
    }

    private fun setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.layoutTopBand.setPadding(
                binding.layoutTopBand.paddingLeft,
                systemBars.top,
                binding.layoutTopBand.paddingRight,
                binding.layoutTopBand.paddingBottom
            )
            insets
        }
    }

    private fun setupListeners() {
        binding.btnLogin.setOnClickListener {
            handleLogin()
        }

        binding.layoutRegisterLink.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
    }

    private fun handleLogin() {
        if (isSubmitting) return

        val username = binding.etUsername.text?.toString()?.trim() ?: ""
        val password = binding.etPassword.text?.toString() ?: ""

        // Validation rule 1
        if (username.isEmpty()) {
            Toast.makeText(this, R.string.err_username_empty, Toast.LENGTH_SHORT).show()
            return
        }

        // Validation rule 2
        if (password.isEmpty()) {
            Toast.makeText(this, R.string.err_password_empty, Toast.LENGTH_SHORT).show()
            return
        }

        isSubmitting = true
        binding.btnLogin.isEnabled = false

        lifecycleScope.launch(Dispatchers.IO) {
            val user = userDao.findByUsername(username)
            val isValid = user != null && PasswordHasher.verify(password, user.passwordHash)

            withContext(Dispatchers.Main) {
                isSubmitting = false
                binding.btnLogin.isEnabled = true

                if (!isValid) {
                    Toast.makeText(this@LoginActivity, R.string.err_login_invalid, Toast.LENGTH_SHORT).show()
                } else {
                    pendingUser = user
                    if (SmsSender.hasPermission(this@LoginActivity)) {
                        proceedToSendOtp(user)
                    } else {
                        smsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
                    }
                }
            }
        }
    }

    private fun proceedToSendOtp(user: User) {
        val code = otpManager.issue(user.userId)
        val sent = SmsSender.sendOtp(this, user.phoneNumber, code)

        if (sent) {
            navigateToOtp()
        } else {
            if (BuildConfig.DEBUG) {
                // Debug fallback dialog (D8 / EXT-04)
                MaterialAlertDialogBuilder(this, com.google.android.material.R.style.ThemeOverlay_Material3_MaterialAlertDialog)
                    .setTitle(R.string.dialog_debug_code_title)
                    .setMessage(getString(R.string.dialog_debug_code_body, code))
                    .setPositiveButton(R.string.btn_continue) { _, _ ->
                        navigateToOtp()
                    }
                    .setCancelable(false)
                    .show()
            } else {
                otpManager.clear()
                Toast.makeText(this, R.string.err_sms_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun navigateToOtp() {
        val intent = Intent(this, OtpActivity::class.java)
        startActivity(intent)
    }

    private fun showPermanentlyDeniedDialog() {
        MaterialAlertDialogBuilder(this, com.google.android.material.R.style.ThemeOverlay_Material3_MaterialAlertDialog)
            .setTitle(R.string.dialog_sms_permission_title)
            .setMessage(R.string.dialog_sms_permission_body)
            .setPositiveButton(R.string.btn_open_settings) { _, _ ->
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", packageName, null)
                }
                startActivity(intent)
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }
}
