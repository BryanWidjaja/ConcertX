package com.example.concertx.util

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telephony.SmsManager
import androidx.core.content.ContextCompat

private const val ACTION_SMS_SENT = "com.example.concertx.SMS_SENT"
private const val SEND_TIMEOUT_MILLIS = 10_000L
private const val EXTRA_ATTEMPT_ID = "attempt_id"

enum class SmsResult {
    SENT,
    FAILED,
    NO_TELEPHONY,
    NO_PERMISSION,
}

object SmsSender {

    private var lastAttemptId = 0

    fun hasPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasTelephony(context: Context): Boolean {
        val feature = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PackageManager.FEATURE_TELEPHONY_MESSAGING
        } else {
            PackageManager.FEATURE_TELEPHONY
        }
        return context.packageManager.hasSystemFeature(feature)
    }

    fun sendOtp(
        context: Context,
        phoneNumber: String,
        code: String,
        onResult: (SmsResult) -> Unit,
    ) {
        if (!hasTelephony(context)) {
            onResult(SmsResult.NO_TELEPHONY)
            return
        }
        if (!hasPermission(context)) {
            onResult(SmsResult.NO_PERMISSION)
            return
        }

        val message = "Your ConcertX code is $code. It expires in 3 minutes."
        lastAttemptId += 1
        SendAttempt(context.applicationContext, lastAttemptId, onResult).start(phoneNumber, message)
    }

    private class SendAttempt(
        private val appContext: Context,
        private val attemptId: Int,
        private val onResult: (SmsResult) -> Unit,
    ) {
        private val handler = Handler(Looper.getMainLooper())
        private var isFinished = false

        private val sentReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.getIntExtra(EXTRA_ATTEMPT_ID, -1) != attemptId) {
                    return
                }

                val isSent = resultCode == Activity.RESULT_OK
                val result = if (isSent) SmsResult.SENT else SmsResult.FAILED
                finish(result)
            }
        }

        fun start(phoneNumber: String, message: String) {
            val smsManager = smsManager()
            if (smsManager == null) {
                onResult(SmsResult.FAILED)
                return
            }

            ContextCompat.registerReceiver(
                appContext,
                sentReceiver,
                IntentFilter(ACTION_SMS_SENT),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            handler.postDelayed({ finish(SmsResult.FAILED) }, SEND_TIMEOUT_MILLIS)

            try {
                smsManager.sendTextMessage(phoneNumber, null, message, sentIntent(), null)
            } catch (error: IllegalArgumentException) {
                finish(SmsResult.FAILED)
            } catch (error: SecurityException) {
                finish(SmsResult.FAILED)
            }
        }

        private fun sentIntent(): PendingIntent {
            val intent = Intent(ACTION_SMS_SENT)
                .setPackage(appContext.packageName)
                .putExtra(EXTRA_ATTEMPT_ID, attemptId)
            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            return PendingIntent.getBroadcast(appContext, attemptId, intent, flags)
        }

        private fun smsManager(): SmsManager? {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                return appContext.getSystemService(SmsManager::class.java)
            }

            @Suppress("DEPRECATION")
            return SmsManager.getDefault()
        }

        private fun finish(result: SmsResult) {
            if (isFinished) {
                return
            }

            isFinished = true
            handler.removeCallbacksAndMessages(null)
            appContext.unregisterReceiver(sentReceiver)
            onResult(result)
        }
    }
}
