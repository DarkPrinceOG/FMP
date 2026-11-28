package com.fmp.findmyphone.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import android.util.Log
import com.fmp.findmyphone.data.SettingsRepository
import com.fmp.findmyphone.service.AlarmService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SmsTriggerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
                    val settingsRepo = SettingsRepository(context)
                    val settings = settingsRepo.settingsFlow.first()
                    val targetKeyword = settings.smsKeyword.ifBlank { "FMP RING" }

                    for (msg in messages) {
                        val body = msg.messageBody ?: continue
                        if (body.contains(targetKeyword, ignoreCase = true)) {
                            Log.d("SmsReceiver", "Secret SMS trigger keyword matched: $targetKeyword")
                            val alarmIntent = Intent(context, AlarmService::class.java).apply {
                                action = "ACTION_START_ALARM"
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                context.startForegroundService(alarmIntent)
                            } else {
                                context.startService(alarmIntent)
                            }
                            break
                        }
                    }
                } catch (e: Exception) {
                    Log.e("SmsReceiver", "Error processing incoming SMS", e)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
