package com.fmp.findmyphone.ui.screens

import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fmp.findmyphone.data.AppSettings
import com.fmp.findmyphone.service.AlarmService
import com.fmp.findmyphone.ui.components.scrollFadeIn
import com.fmp.findmyphone.ui.theme.*
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdateVibration: (Boolean) -> Unit,
    onUpdateFlashlight: (Boolean) -> Unit,
    onUpdateAutoStop: (Int) -> Unit,
    onUpdateRingtoneUri: (String) -> Unit,
    onUpdateSchedule: (Boolean, String, String) -> Unit,
    onUpdateSmsKeyword: (String) -> Unit,
    onUpdateAlarmVolume: (Int) -> Unit,
    onUpdateClapThreshold: (Float) -> Unit,
    onUpdateNickname: (String) -> Unit,
    onNavigateDeveloper: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var smsKeywordInput by remember { mutableStateOf(settings.smsKeyword) }
    var nicknameInput by remember { mutableStateOf(settings.deviceNickname) }
    var sliderVolume by remember { mutableFloatStateOf(settings.alarmVolume.toFloat()) }
    var sliderThreshold by remember { mutableFloatStateOf(settings.clapThresholdFactor) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var passwordInput by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf(false) }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { onUpdateRingtoneUri(it.toString()) }
    }

    val defaultAlarmUriStr = remember {
        try {
            (RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))?.toString() ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    val isDefaultSound = settings.ringtoneUri.isBlank() || settings.ringtoneUri == defaultAlarmUriStr

    if (showPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("Developer Access", color = PureWhite) },
            text = {
                Column {
                    Text("Enter family head password to access developer portal:", color = MutedGray, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            passwordError = false
                        },
                        label = { Text("Password (family123)", color = MutedGray) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = passwordError,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PureWhite,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        )
                    )
                    if (passwordError) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Incorrect password", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (passwordInput == "family123" || passwordInput == "admin123") {
                            showPasswordDialog = false
                            passwordInput = ""
                            onNavigateDeveloper()
                        } else {
                            passwordError = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = AmoledBlack)
                ) {
                    Text("Access", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) {
                    Text("Cancel", color = MutedGray)
                }
            },
            containerColor = OffBlack
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("SETTINGS & CUSTOMIZATION", fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AmoledBlack)
            )
        },
        containerColor = AmoledBlack
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                // Device Nickname Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = OffBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth().scrollFadeIn()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "DEVICE NICKNAME",
                            color = PureWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Set a friendly name for this device (e.g., 'My Pixel', 'Mom's Phone')",
                            color = MutedGray,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = nicknameInput,
                            onValueChange = {
                                nicknameInput = it
                                onUpdateNickname(it)
                            },
                            label = { Text("Nickname", color = MutedGray) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PureWhite,
                                unfocusedBorderColor = HairlineBorder,
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                // Alarm Volume Slider Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = OffBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth().scrollFadeIn()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ALARM VOLUME",
                                color = PureWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${sliderVolume.roundToInt()}%",
                                color = PureWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Adjust alarm volume level (0% to 100% DND bypass)",
                            color = MutedGray,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Slider(
                            value = sliderVolume,
                            onValueChange = { sliderVolume = it },
                            onValueChangeFinished = {
                                onUpdateAlarmVolume(sliderVolume.roundToInt())
                            },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = PureWhite,
                                activeTrackColor = PureWhite,
                                inactiveTrackColor = SurfaceVariant
                            )
                        )
                    }
                }
            }

            item {
                // Clap Detection Threshold Slider Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = OffBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth().scrollFadeIn()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CLAP DETECTION THRESHOLD",
                                color = PureWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = String.format(Locale.getDefault(), "%.1fx", sliderThreshold),
                                color = PureWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Higher factor = less sensitive (prevents false positives in noisy rooms). Lower = more sensitive.",
                            color = MutedGray,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Slider(
                            value = sliderThreshold,
                            onValueChange = { sliderThreshold = it },
                            onValueChangeFinished = {
                                onUpdateClapThreshold(sliderThreshold)
                            },
                            valueRange = 1.0f..5.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = PureWhite,
                                activeTrackColor = PureWhite,
                                inactiveTrackColor = SurfaceVariant
                            )
                        )
                    }
                }
            }

            item {
                // Alarm Effects Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = OffBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth().scrollFadeIn()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "ALARM EFFECTS",
                            color = PureWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Continuous Vibration", color = PureWhite, fontSize = 15.sp)
                            Switch(
                                checked = settings.vibrationEnabled,
                                onCheckedChange = onUpdateVibration,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AmoledBlack,
                                    checkedTrackColor = PureWhite
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Camera Flashlight Strobe", color = PureWhite, fontSize = 15.sp)
                            Switch(
                                checked = settings.flashlightEnabled,
                                onCheckedChange = onUpdateFlashlight,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AmoledBlack,
                                    checkedTrackColor = PureWhite
                                )
                            )
                        }
                    }
                }
            }

            item {
                // Ringtone Picker Card & Test Alarm Button
                Card(
                    colors = CardDefaults.cardColors(containerColor = OffBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth().scrollFadeIn()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "ALARM SOUND & RINGTONE",
                            color = PureWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isDefaultSound) "Using built-in Default Alarm Sound (Active)" else "Custom audio file selected",
                            color = MutedGray,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = { ringtonePickerLauncher.launch("audio/*") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SurfaceVariant,
                                contentColor = PureWhite
                            ),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("CHOOSE CUSTOM AUDIO FILE", fontWeight = FontWeight.Bold)
                        }

                        if (!isDefaultSound) {
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                onClick = { onUpdateRingtoneUri(defaultAlarmUriStr) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Reset to Default Alarm Sound", color = MutedGray)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                val intent = Intent(context, AlarmService::class.java).apply {
                                    action = "ACTION_TEST_ALARM"
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    context.startForegroundService(intent)
                                } else {
                                    context.startService(intent)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PureWhite,
                                contentColor = AmoledBlack
                            ),
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("TEST ALARM (5 SECS)", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                    }
                }
            }

            item {
                // Auto-Stop Timer Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = OffBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth().scrollFadeIn()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "AUTO-STOP TIMER",
                            color = PureWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val options = listOf(1, 2, 5)
                            options.forEach { minutes ->
                                val selected = settings.autoStopMinutes == minutes
                                Button(
                                    onClick = { onUpdateAutoStop(minutes) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selected) PureWhite else SurfaceVariant,
                                        contentColor = if (selected) AmoledBlack else PureWhite
                                    ),
                                    border = if (!selected) BorderStroke(1.dp, HairlineBorder) else null,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("$minutes min", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            item {
                // Secret SMS Keyword Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = OffBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth().scrollFadeIn()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "OFFLINE SMS TRIGGER KEYWORD",
                            color = PureWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Send an SMS containing this keyword to trigger the alarm remotely when offline",
                            color = MutedGray,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = smsKeywordInput,
                            onValueChange = {
                                smsKeywordInput = it
                                onUpdateSmsKeyword(it)
                            },
                            label = { Text("Secret Keyword", color = MutedGray) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PureWhite,
                                unfocusedBorderColor = HairlineBorder,
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                // Developer Portal Card
                Button(
                    onClick = { showPasswordDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SurfaceVariant,
                        contentColor = PureWhite
                    ),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("FAMILY DEVELOPER PORTAL", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }

            item {
                // Sign Out Card
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SurfaceVariant,
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("SIGN OUT", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
