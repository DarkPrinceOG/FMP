package com.fmp.findmyphone.ui.screens

import android.os.Build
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fmp.findmyphone.data.AppSettings
import com.fmp.findmyphone.data.FirestoreRepository
import com.fmp.findmyphone.ui.components.scrollFadeIn
import com.fmp.findmyphone.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairingScreen(
    settings: AppSettings,
    onSavePairing: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var generatedCode by remember { mutableStateOf(settings.pairingCode) }
    var inputCode by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TWO-PHONE PAIRING", fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp) },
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
                Card(
                    colors = CardDefaults.cardColors(containerColor = OffBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth().scrollFadeIn()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "YOUR PAIRING CODE",
                            color = MutedGray,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (generatedCode.isNotBlank()) generatedCode else "------",
                            color = PureWhite,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 4.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                val newCode = (100000..999999).random().toString()
                                generatedCode = newCode
                                scope.launch {
                                    val repo = FirestoreRepository(context)
                                    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
                                    repo.createPairingLink(newCode, uid)
                                    onSavePairing(newCode, settings.pairedUserId)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PureWhite,
                                contentColor = AmoledBlack
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("GENERATE NEW CODE", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = OffBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth().scrollFadeIn()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Text(
                            text = "JOIN PAIRED DEVICE",
                            color = PureWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Enter the 6-digit code displayed on your other device",
                            color = MutedGray,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = inputCode,
                            onValueChange = { if (it.length <= 6) inputCode = it },
                            label = { Text("6-Digit Code", color = MutedGray) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PureWhite,
                                unfocusedBorderColor = HairlineBorder,
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                if (inputCode.length != 6) {
                                    statusMessage = "Please enter a valid 6-digit code"
                                    return@Button
                                }
                                isLoading = true
                                scope.launch {
                                    val repo = FirestoreRepository(context)
                                    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
                                    val deviceName = Build.MODEL ?: "Android Device"
                                    val res = repo.joinPairingLink(inputCode, uid, deviceName)
                                    isLoading = false
                                    if (res.isSuccess) {
                                        val pairedUid = res.getOrNull() ?: ""
                                        onSavePairing(settings.pairingCode, pairedUid)
                                        statusMessage = "Successfully paired with connected phone!"
                                    } else {
                                        statusMessage = res.exceptionOrNull()?.localizedMessage ?: "Pairing failed"
                                    }
                                }
                            },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PureWhite,
                                contentColor = AmoledBlack
                            ),
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = AmoledBlack, modifier = Modifier.size(24.dp))
                            } else {
                                Text("PAIR DEVICES", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (statusMessage != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = statusMessage!!,
                                color = if (statusMessage!!.contains("Success")) PureWhite else MaterialTheme.colorScheme.error,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
