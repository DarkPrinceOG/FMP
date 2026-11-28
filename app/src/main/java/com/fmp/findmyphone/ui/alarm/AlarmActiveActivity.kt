package com.fmp.findmyphone.ui.alarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fmp.findmyphone.service.AlarmService
import com.fmp.findmyphone.ui.theme.AmoledBlack
import com.fmp.findmyphone.ui.theme.FindMyPhoneTheme
import com.fmp.findmyphone.ui.theme.OffBlack
import com.fmp.findmyphone.ui.theme.PureWhite

class AlarmActiveActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        setContent {
            FindMyPhoneTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = AmoledBlack
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "PHONE FOUND!",
                                color = PureWhite,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "Alarm is ringing at 100% volume",
                                color = Color(0xFF8A8A8A),
                                fontSize = 16.sp
                            )

                            Spacer(modifier = Modifier.height(64.dp))

                            Button(
                                onClick = {
                                    val intent = Intent(this@AlarmActiveActivity, AlarmService::class.java).apply {
                                        action = "ACTION_STOP_ALARM"
                                    }
                                    startService(intent)
                                    finish()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PureWhite,
                                    contentColor = AmoledBlack
                                ),
                                modifier = Modifier
                                    .fillMaxWidth(0.9f)
                                    .height(72.dp)
                            ) {
                                Text(
                                    text = "STOP ALARM",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
