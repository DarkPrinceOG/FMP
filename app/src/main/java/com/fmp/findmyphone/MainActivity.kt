package com.fmp.findmyphone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.fmp.findmyphone.data.SettingsRepository
import com.fmp.findmyphone.ui.screens.*
import com.fmp.findmyphone.ui.theme.AmoledBlack
import com.fmp.findmyphone.ui.theme.FindMyPhoneTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Firebase & App Check safely without crashing if unconfigured
        try {
            if (FirebaseApp.getApps(this).isNotEmpty()) {
                Firebase.appCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        setContent {
            FindMyPhoneTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = AmoledBlack
                ) {
                    val context = applicationContext
                    val settingsRepo = remember { SettingsRepository(context) }
                    val settingsFlow = settingsRepo.settingsFlow.collectAsStateWithLifecycle(
                        initialValue = com.fmp.findmyphone.data.AppSettings(
                            clapThresholdFactor = 2.7f,
                            isListening = false,
                            ringtoneUri = "",
                            vibrationEnabled = true,
                            flashlightEnabled = true,
                            autoStopMinutes = 2,
                            scheduleStart = "07:00",
                            scheduleEnd = "23:00",
                            scheduleEnabled = false,
                            smsKeyword = "FMP RING",
                            pairingCode = "",
                            pairedUserId = "",
                            alarmVolume = 100,
                            hasCompletedAuth = false,
                            deviceNickname = android.os.Build.MODEL ?: "My Phone"
                        )
                    )

                    val settings = settingsFlow.value
                    val navController = rememberNavController()
                    val scope = rememberCoroutineScope()

                    val currentUser = try {
                        if (FirebaseApp.getApps(context).isNotEmpty()) {
                            FirebaseAuth.getInstance().currentUser
                        } else {
                            null
                        }
                    } catch (e: Exception) {
                        null
                    }

                    val startDestination = if (currentUser != null || settings.hasCompletedAuth) "home" else "auth"

                    NavHost(navController = navController, startDestination = startDestination) {
                        composable("auth") {
                            AuthScreen(
                                onSignedIn = {
                                    scope.launch { settingsRepo.setHasCompletedAuth(true) }
                                    navController.navigate("home") {
                                        popUpTo("auth") { inclusive = true }
                                    }
                                },
                                onSkipOffline = {
                                    scope.launch { settingsRepo.setHasCompletedAuth(true) }
                                    navController.navigate("home") {
                                        popUpTo("auth") { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable("home") {
                            HomeScreen(
                                settings = settings,
                                onUpdateListening = { enabled ->
                                    scope.launch { settingsRepo.setIsListening(enabled) }
                                },
                                onNavigatePairing = { navController.navigate("pairing") },
                                onNavigateSettings = { navController.navigate("settings") },
                                onNavigateChecklist = { navController.navigate("checklist") }
                            )
                        }
                        composable("pairing") {
                            PairingScreen(
                                settings = settings,
                                onSavePairing = { code, pairedUid ->
                                    scope.launch { settingsRepo.setPairingData(code, pairedUid) }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("settings") {
                            SettingsScreen(
                                settings = settings,
                                onUpdateVibration = { enabled ->
                                    scope.launch { settingsRepo.setVibrationEnabled(enabled) }
                                },
                                onUpdateFlashlight = { enabled ->
                                    scope.launch { settingsRepo.setFlashlightEnabled(enabled) }
                                },
                                onUpdateAutoStop = { mins ->
                                    scope.launch { settingsRepo.setAutoStopMinutes(mins) }
                                },
                                onUpdateRingtoneUri = { uri ->
                                    scope.launch { settingsRepo.setRingtoneUri(uri) }
                                },
                                onUpdateSchedule = { enabled, start, end ->
                                    scope.launch { settingsRepo.setSchedule(enabled, start, end) }
                                },
                                onUpdateSmsKeyword = { keyword ->
                                    scope.launch { settingsRepo.setSmsKeyword(keyword) }
                                },
                                onUpdateAlarmVolume = { volume ->
                                    scope.launch { settingsRepo.setAlarmVolume(volume) }
                                },
                                onUpdateClapThreshold = { factor ->
                                    scope.launch { settingsRepo.setClapThresholdFactor(factor) }
                                },
                                onUpdateNickname = { nickname ->
                                    scope.launch { settingsRepo.setDeviceNickname(nickname) }
                                },
                                onNavigateDeveloper = { navController.navigate("developer") },
                                onSignOut = {
                                    scope.launch { settingsRepo.setHasCompletedAuth(false) }
                                    try {
                                        if (FirebaseApp.getApps(context).isNotEmpty()) {
                                            FirebaseAuth.getInstance().signOut()
                                        }
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                    navController.navigate("auth") {
                                        popUpTo("home") { inclusive = true }
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("checklist") {
                            ChecklistScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("developer") {
                            DeveloperDashboardScreen(
                                settings = settings,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
