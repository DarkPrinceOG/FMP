package com.fmp.findmyphone.ui.screens

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fmp.findmyphone.data.AppSettings
import com.fmp.findmyphone.data.FirestoreRepository
import com.fmp.findmyphone.service.ClapListenerService
import com.fmp.findmyphone.ui.components.scrollFadeIn
import com.fmp.findmyphone.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    settings: AppSettings,
    onUpdateListening: (Boolean) -> Unit,
    onUpdateSensitivity: (Int) -> Unit,
    onNavigatePairing: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateChecklist: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isRingingRemote by remember { mutableStateOf(false) }
    var remoteStatusMessage = remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("FIND MY PHONE", fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp) },
                actions = {
                    IconButton(onClick = onNavigateSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = PureWhite)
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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                // Master Toggle Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = OffBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .scrollFadeIn()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (settings.isListening) "LISTENING ACTIVE" else "LISTENING PAUSED",
                                    color = PureWhite,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (settings.isListening) "Double clap will trigger alarm" else "Clap detection is turned off",
                                    color = MutedGray,
                                    fontSize = 14.sp
                                )
                            }
                            Switch(
                                checked = settings.isListening,
                                onCheckedChange = { checked ->
                                    onUpdateListening(checked)
                                    val serviceIntent = Intent(context, ClapListenerService::class.java)
                                    if (checked) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            context.startForegroundService(serviceIntent)
                                        } else {
                                            context.startService(serviceIntent)
                                        }
                                    } else {
                                        context.stopService(serviceIntent)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AmoledBlack,
                                    checkedTrackColor = PureWhite,
                                    uncheckedThumbColor = MutedGray,
                                    uncheckedTrackColor = SurfaceVariant
                                )
                            )
                        }
                    }
                }
            }

            item {
                // Sensitivity Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = OffBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .scrollFadeIn()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "CLAP SENSITIVITY",
                            color = PureWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val levels = listOf(1 to "Low", 2 to "Medium", 3 to "High")
                            levels.forEach { (valInt, label) ->
                                val selected = settings.clapSensitivity == valInt
                                Button(
                                    onClick = { onUpdateSensitivity(valInt) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selected) PureWhite else SurfaceVariant,
                                        contentColor = if (selected) AmoledBlack else PureWhite
                                    ),
                                    border = if (!selected) BorderStroke(1.dp, HairlineBorder) else null,
                                    modifier = Modifier.weight(1.5f).height(48.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(label, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            item {
                // Remote Ring Connected Phone Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = OffBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .scrollFadeIn()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "REMOTE ACTIVATION",
                            color = PureWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (settings.pairedUserId.isNotBlank()) "Paired with connected device" else "No paired device linked yet",
                            color = MutedGray,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        if (settings.pairedUserId.isBlank()) {
                            Button(
                                onClick = onNavigatePairing,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PureWhite,
                                    contentColor = AmoledBlack
                                ),
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("PAIR SECOND PHONE", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = {
                                    isRingingRemote = true
                                    scope.launch {
                                        val repo = FirestoreRepository(context)
                                        val myUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
                                        val res = repo.sendRemoteRingCommand(settings.pairedUserId, myUid)
                                        isRingingRemote = false
                                        remoteStatusMessage.value = if (res.isSuccess) "Remote ring signal sent!" else "Failed to ring connected phone"
                                    }
                                },
                                enabled = !isRingingRemote,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PureWhite,
                                    contentColor = AmoledBlack
                                ),
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                if (isRingingRemote) {
                                    CircularProgressIndicator(color = AmoledBlack, modifier = Modifier.size(24.dp))
                                } else {
                                    Text("RING CONNECTED PHONE", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                            }

                            if (remoteStatusMessage.value != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = remoteStatusMessage.value!!,
                                    color = PureWhite,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            item {
                // Permissions & Checklist Banner
                Card(
                    onClick = onNavigateChecklist,
                    colors = CardDefaults.cardColors(containerColor = OffBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .scrollFadeIn()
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
                                text = "PERMISSIONS & BATTERY",
                                color = PureWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Microphone, DND, SMS & Battery optimizations",
                                color = MutedGray,
                                fontSize = 13.sp
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = "Open", tint = PureWhite)
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
