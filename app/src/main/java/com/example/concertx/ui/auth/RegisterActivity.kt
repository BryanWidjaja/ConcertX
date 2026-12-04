package com.example.concertx.ui.auth

import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.UserDao
import com.example.concertx.databinding.ActivityRegisterBinding
import com.example.concertx.util.PasswordHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var userDao: UserDao

    private var isSubmitting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = DatabaseHelper(this)
        userDao = UserDao(dbHelper)

        setupInsets()
        setupListeners()
    }

    private fun setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.layoutRegTopBand.setPadding(
                binding.layoutRegTopBand.paddingLeft,
                systemBars.top,
                binding.layoutRegTopBand.paddingRight,
                binding.layoutRegTopBand.paddingBottom
            )
            insets
        }
    }

    private fun setupListeners() {
        binding.btnRegister.setOnClickListener {
            handleRegister()
        }

        binding.layoutLoginLink.setOnClickListener {
            finish()
        }
    }

    private fun handleRegister() {
        if (isSubmitting) return

        val username = binding.etRegUsername.text?.toString()?.trim() ?: ""
        val password = binding.etRegPassword.text?.toString() ?: ""
        val email = binding.etRegEmail.text?.toString()?.trim() ?: ""
        val phone = binding.etRegPhone.text?.toString()?.trim() ?: ""

        // Rule 1: All fields filled
        if (username.isEmpty() || password.isEmpty() || email.isEmpty() || phone.isEmpty()) {
            Toast.makeText(this, R.string.err_fields_empty, Toast.LENGTH_SHORT).show()
            return
        }

        isSubmitting = true
        binding.btnRegister.isEnabled = false

        lifecycleScope.launch(Dispatchers.IO) {
            // Rule 2: Username unique
            if (userDao.existsByUsername(username)) {
                withContext(Dispatchers.Main) {
                    isSubmitting = false
                    binding.btnRegister.isEnabled = true
                    Toast.makeText(this@RegisterActivity, R.string.err_username_taken, Toast.LENGTH_SHORT).show()
                }
                return@launch
            }

            // Rule 3: Password length >= 5
            if (password.length < 5) {
                withContext(Dispatchers.Main) {
                    isSubmitting = false
                    binding.btnRegister.isEnabled = true
                    Toast.makeText(this@RegisterActivity, R.string.err_password_short, Toast.LENGTH_SHORT).show()
                }
                return@launch
            }

            // Rule 4: Email pattern
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                withContext(Dispatchers.Main) {
                    isSubmitting = false
                    binding.btnRegister.isEnabled = true
                    Toast.makeText(this@RegisterActivity, R.string.err_email_invalid, Toast.LENGTH_SHORT).show()
                }
                return@launch
            }

            // Rule 5: Phone digits only, 10 to 13 digits
            val phoneRegex = Regex("^\\d{10,13}$")
            if (!phoneRegex.matches(phone)) {
                withContext(Dispatchers.Main) {
                    isSubmitting = false
                    binding.btnRegister.isEnabled = true
                    Toast.makeText(this@RegisterActivity, R.string.err_phone_invalid, Toast.LENGTH_SHORT).show()
                }
                return@launch
            }

            // All rules passed: Hash password and insert
            val hash = PasswordHasher.hash(password)
            val insertId = userDao.insert(username, hash, email, phone)

            withContext(Dispatchers.Main) {
                isSubmitting = false
                binding.btnRegister.isEnabled = true

                if (insertId != -1L) {
                    Toast.makeText(this@RegisterActivity, R.string.msg_register_success, Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this@RegisterActivity, R.string.err_username_taken, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
