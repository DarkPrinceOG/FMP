package com.fmp.findmyphone.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.fmp.findmyphone.ui.components.scrollFadeIn
import com.fmp.findmyphone.ui.theme.*
import com.fmp.findmyphone.util.PermissionManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChecklistScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var micGranted by remember { mutableStateOf(PermissionManager.hasMicrophonePermission(context)) }
    var smsGranted by remember { mutableStateOf(PermissionManager.hasSmsPermissions(context)) }
    var cameraGranted by remember { mutableStateOf(PermissionManager.hasCameraPermission(context)) }
    var dndGranted by remember { mutableStateOf(PermissionManager.hasNotificationPolicyAccess(context)) }
    var batteryIgnored by remember { mutableStateOf(PermissionManager.isIgnoringBatteryOptimizations(context)) }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        micGranted = it
    }
    val smsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        smsGranted = it.values.all { granted -> granted }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        cameraGranted = it
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("PERMISSIONS & BATTERY", fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp) },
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
                Text(
                    text = "Ensure all permissions and optimizations are granted for reliable background listening and alarm triggering.",
                    color = MutedGray,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            item {
                ChecklistCard(
                    title = "Microphone Permission",
                    description = "Required for background clap detection",
                    isGranted = micGranted,
                    onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                )
            }

            item {
                ChecklistCard(
                    title = "Do Not Disturb Access",
                    description = "Required to bypass DND and ring at 100% volume",
                    isGranted = dndGranted,
                    onClick = { PermissionManager.requestNotificationPolicyAccess(context) }
                )
            }

            item {
                ChecklistCard(
                    title = "SMS Permissions",
                    description = "Required for offline keyword alarm trigger",
                    isGranted = smsGranted,
                    onClick = {
                        smsLauncher.launch(
                            arrayOf(
                                Manifest.permission.RECEIVE_SMS,
                                Manifest.permission.READ_SMS
                            )
                        )
                    }
                )
            }

            item {
                ChecklistCard(
                    title = "Camera Permission",
                    description = "Required for flashlight strobe effect during alarm",
                    isGranted = cameraGranted,
                    onClick = { cameraLauncher.launch(Manifest.permission.CAMERA) }
                )
            }

            item {
                ChecklistCard(
                    title = "Ignore Battery Optimizations",
                    description = "Required to prevent Android from killing background clap listener",
                    isGranted = batteryIgnored,
                    onClick = { PermissionManager.requestIgnoreBatteryOptimizations(context) }
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun ChecklistCard(
    title: String,
    description: String,
    isGranted: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = OffBlack),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth().scrollFadeIn()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = PureWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    color = MutedGray,
                    fontSize = 13.sp
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Icon(
                imageVector = if (isGranted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                tint = if (isGranted) PureWhite else MutedGray,
                contentDescription = if (isGranted) "Granted" else "Not Granted",
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
