package com.example.concertx.ui.auth

import android.graphics.Color
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.UserDao
import com.example.concertx.databinding.ActivityRegisterBinding
import com.example.concertx.util.PasswordHasher
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MIN_PASSWORD_LENGTH = 5
private const val INSERT_FAILED_ID = -1L
private val PHONE_REGEX = Regex("^\\d{10,13}$")

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var userDao: UserDao

    private var isSubmitting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = DatabaseHelper.getInstance(this)
        userDao = UserDao(dbHelper)

        setupInsets()
        setupListeners()
    }

    private fun setupInsets() {
        val sidePadding = resources.getDimensionPixelSize(R.dimen.space_16)
        val barTypes = WindowInsetsCompat.Type.systemBars() or
            WindowInsetsCompat.Type.displayCutout()

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { root, insets ->
            val bars = insets.getInsets(barTypes)
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
            binding.layoutRegTopBand.updatePadding(
                left = sidePadding + bars.left,
                top = bars.top,
                right = sidePadding + bars.right,
            )
            binding.layoutRegForm.updatePadding(
                left = sidePadding + bars.left,
                right = sidePadding + bars.right,
            )
            root.updatePadding(bottom = max(bars.bottom, keyboard.bottom))
            insets
        }
    }

    private fun setupListeners() {
        binding.btnRegister.setOnClickListener {
            handleRegister()
        }

        binding.tvLoginLink.text = buildLinkText(
            this,
            R.string.link_login_prompt,
            R.string.link_login_action,
        )
        binding.tvLoginLink.setOnClickListener {
            finish()
        }
    }

    private fun handleRegister() {
        if (isSubmitting) {
            return
        }

        val username = binding.etRegUsername.text?.toString()?.trim() ?: ""
        val password = binding.etRegPassword.text?.toString() ?: ""
        val email = binding.etRegEmail.text?.toString()?.trim() ?: ""
        val phone = binding.etRegPhone.text?.toString()?.trim() ?: ""

        val hasEmptyCredentials = username.isEmpty() || password.isEmpty()
        val hasEmptyContact = email.isEmpty() || phone.isEmpty()
        if (hasEmptyCredentials || hasEmptyContact) {
            showToast(R.string.err_fields_empty)
            return
        }

        isSubmitting = true
        binding.btnRegister.isEnabled = false
        submitRegistration(username, password, email, phone)
    }

    private fun submitRegistration(
        username: String,
        password: String,
        email: String,
        phone: String,
    ) {
        lifecycleScope.launch(Dispatchers.IO) {
            val errorMessageId = findRegisterError(username, password, email, phone)
            if (errorMessageId != null) {
                showRegisterError(errorMessageId)
                return@launch
            }

            val hash = PasswordHasher.hash(password)
            val insertId = userDao.insert(username, hash, email, phone)
            showRegisterResult(insertId)
        }
    }

    private fun findRegisterError(
        username: String,
        password: String,
        email: String,
        phone: String,
    ): Int? {
        if (userDao.existsByUsername(username)) {
            return R.string.err_username_taken
        }

        if (password.length < MIN_PASSWORD_LENGTH) {
            return R.string.err_password_short
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return R.string.err_email_invalid
        }

        if (!PHONE_REGEX.matches(phone)) {
            return R.string.err_phone_invalid
        }

        return null
    }

    private suspend fun showRegisterError(messageId: Int) {
        withContext(Dispatchers.Main) {
            isSubmitting = false
            binding.btnRegister.isEnabled = true
            showToast(messageId)
        }
    }

    private suspend fun showRegisterResult(insertId: Long) {
        withContext(Dispatchers.Main) {
            isSubmitting = false
            binding.btnRegister.isEnabled = true

            if (insertId != INSERT_FAILED_ID) {
                showToast(R.string.msg_register_success)
                finish()
            } else {
                showToast(R.string.err_username_taken)
            }
        }
    }

    private fun showToast(messageId: Int) {
        Toast.makeText(this, messageId, Toast.LENGTH_SHORT).show()
    }
}
