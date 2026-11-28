package com.fmp.findmyphone.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fmp.findmyphone.data.AppSettings
import com.fmp.findmyphone.ui.components.scrollFadeIn
import com.fmp.findmyphone.ui.theme.*
import kotlinx.coroutines.launch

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
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var smsKeywordInput by remember { mutableStateOf(settings.smsKeyword) }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { onUpdateRingtoneUri(it.toString()) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("SETTINGS & CUSTOMIZATION", fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = PureWhite)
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
                // Ringtone Picker Card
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
                            text = if (settings.ringtoneUri.isNotBlank()) "Custom ringtone selected" else "Using default high-volume alarm sound",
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
