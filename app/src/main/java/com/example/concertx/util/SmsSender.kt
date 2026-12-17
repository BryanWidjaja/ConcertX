package com.example.concertx.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.ContextCompat

private const val TAG = "SmsSender"

object SmsSender {

    fun hasPermission(context: Context): Boolean {
        val status = ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
        return status == PackageManager.PERMISSION_GRANTED
    }

    fun sendOtp(context: Context, phoneNumber: String, code: String): Boolean {
        val smsManager = context.getSystemService(SmsManager::class.java) ?: return false
        val message = "Your ConcertX OTP code is $code. It expires in 3 minutes."
        return try {
            smsManager.sendTextMessage(phoneNumber, null, message, null, null)
            true
        } catch (error: IllegalArgumentException) {
            Log.e(TAG, "Invalid phone number for SMS", error)
            false
        } catch (error: SecurityException) {
            Log.e(TAG, "Missing SMS permission", error)
            false
        } catch (error: UnsupportedOperationException) {
            Log.e(TAG, "Device does not support SMS", error)
            false
        }
    }
}
