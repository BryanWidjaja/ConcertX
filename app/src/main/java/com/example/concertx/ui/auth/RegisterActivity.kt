package com.example.concertx.ui.auth

import android.os.Bundle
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
private const val PHONE_MIN_DIGITS = 10
private const val PHONE_MAX_DIGITS = 13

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
        if (!isValidEmail(email)) {
            return "Enter a valid email address"
        }
        if (!isValidPhoneNumber(phoneNumber)) {
            return "Phone number must be 10 to 13 digits"
        }
        return null
    }

    private fun isValidEmail(email: String): Boolean {
        val localPart = email.substringBefore("@")
        val domain = email.substringAfter("@")
        val hasSingleAt = email.count { it == '@' } == 1
        val hasInnerDot = domain.contains('.') && !domain.startsWith('.') && !domain.endsWith('.')
        val hasNoSpaces = email.none { it.isWhitespace() }

        return hasSingleAt && localPart.isNotEmpty() && hasInnerDot && hasNoSpaces
    }

    private fun isValidPhoneNumber(phoneNumber: String): Boolean {
        val hasValidLength = phoneNumber.length in PHONE_MIN_DIGITS..PHONE_MAX_DIGITS
        return hasValidLength && phoneNumber.all { it in '0'..'9' }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
