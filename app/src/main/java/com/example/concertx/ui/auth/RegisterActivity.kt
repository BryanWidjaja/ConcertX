package com.example.concertx.ui.auth

import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.updatePadding

import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.UserDao
import com.example.concertx.databinding.ActivityRegisterBinding
import com.example.concertx.util.applyWindowInsets
import com.example.concertx.util.enableDarkEdgeToEdge

private const val MIN_PASSWORD_LENGTH = 5
private val PHONE_NUMBER_REGEX = Regex("\\d{10,13}")

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var userDao: UserDao

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        userDao = UserDao(DatabaseHelper.getInstance(this))

        enableDarkEdgeToEdge()
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupInsets()
        binding.btnRegister.setOnClickListener {
            handleRegister()
        }
        binding.tvLoginLink.text = buildAuthLinkText(this, "Already have an account?", "Login")
        binding.tvLoginLink.setOnClickListener {
            finish()
        }
    }

    private fun setupInsets() {
        val sidePadding = resources.getDimensionPixelSize(R.dimen.space_16)
        binding.root.applyWindowInsets { bars, keyboard ->
            binding.layoutRegisterTopBand.updatePadding(
                left = sidePadding + bars.left,
                top = bars.top,
                right = sidePadding + bars.right,
            )
            binding.layoutRegisterForm.updatePadding(
                left = sidePadding + bars.left,
                right = sidePadding + bars.right,
            )
            binding.root.updatePadding(bottom = maxOf(bars.bottom, keyboard.bottom))
        }
    }

    private fun handleRegister() {
        val username = binding.etRegisterUsername.text?.toString()?.trim() ?: ""
        val password = binding.etRegisterPassword.text?.toString() ?: ""
        val email = binding.etRegisterEmail.text?.toString()?.trim() ?: ""
        val phoneNumber = binding.etRegisterPhone.text?.toString()?.trim() ?: ""

        val errorMessage = validateInput(username, password, email, phoneNumber)
        if (errorMessage != null) {
            showToast(errorMessage)
            return
        }

        val insertedId = userDao.insert(username, password, email, phoneNumber)
        if (insertedId == -1L) {
            showToast("That username is already taken")
            return
        }

        showToast("Account created. Please log in")
        finish()
    }

    private fun validateInput(
        username: String,
        password: String,
        email: String,
        phoneNumber: String,
    ): String? {
        val hasEmptyField = listOf(username, password, email, phoneNumber).any { it.isEmpty() }

        if (hasEmptyField) {
            return "Please fill in all fields"
        }
        if (userDao.findByUsername(username) != null) {
            return "That username is already taken"
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            return "Password must be at least 5 characters"
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return "Enter a valid email address"
        }
        if (!PHONE_NUMBER_REGEX.matches(phoneNumber)) {
            return "Phone number must be 10 to 13 digits"
        }
        return null
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
