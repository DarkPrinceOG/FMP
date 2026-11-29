package com.fmp.findmyphone.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.fmp.findmyphone.data.AppSettings
import com.fmp.findmyphone.ui.components.scrollFadeIn
import com.fmp.findmyphone.ui.theme.*
import com.google.android.gms.location.LocationServices
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperDashboardScreen(
    settings: AppSettings,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var devices by remember { mutableStateOf<List<FamilyDevice>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
    }

    LaunchedEffect(hasLocationPermission, settings.deviceNickname) {
        try {
            val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val batteryPct = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)

            var lat = 37.7749
            var lon = -122.4194

            if (hasLocationPermission) {
                try {
                    val fusedClient = LocationServices.getFusedLocationProviderClient(context)
                    val location = fusedClient.lastLocation.await()
                    if (location != null) {
                        lat = location.latitude
                        lon = location.longitude
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            if (FirebaseApp.getApps(context).isNotEmpty()) {
                val dbId = try { context.getString(com.fmp.findmyphone.R.string.firestore_database_id) } catch (e: Exception) { "(default)" }
                val db = FirebaseFirestore.getInstance(dbId)
                val deviceId = android.provider.Settings.Secure.getString(context.contentResolver, android.provider.Settings.Secure.ANDROID_ID) ?: "device_${System.currentTimeMillis()}"

                val telemetry = hashMapOf(
                    "deviceId" to deviceId,
                    "model" to settings.deviceNickname.ifBlank { Build.MODEL },
                    "batteryLevel" to batteryPct,
                    "latitude" to lat,
                    "longitude" to lon,
                    "lastSeen" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
                db.collection("family_devices").document(deviceId).set(telemetry).await()

                val snapshot = db.collection("family_devices").get().await()
                val list = snapshot.documents.map { doc ->
                    FamilyDevice(
                        deviceId = doc.getString("deviceId") ?: "Unknown",
                        model = doc.getString("model") ?: "Android Device",
                        batteryLevel = (doc.getLong("batteryLevel") ?: 0L).toInt(),
                        latitude = doc.getDouble("latitude") ?: 37.7749,
                        longitude = doc.getDouble("longitude") ?: -122.4194,
                        lastSeen = doc.getTimestamp("lastSeen")?.toDate() ?: Date()
                    )
                }
                devices = list
                isLoading = false
            } else {
                isLoading = false
                errorMessage = "Offline mode: Showing local device location."
                devices = listOf(
                    FamilyDevice(
                        deviceId = "local_device",
                        model = settings.deviceNickname.ifBlank { Build.MODEL },
                        batteryLevel = batteryPct,
                        latitude = lat,
                        longitude = lon,
                        lastSeen = Date()
                    )
                )
            }
        } catch (e: Exception) {
            isLoading = false
            errorMessage = "Cloud sync error: ${e.localizedMessage}. Showing local status."
            val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val batteryPct = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            devices = listOf(
                FamilyDevice(
                    deviceId = "local_device",
                    model = settings.deviceNickname.ifBlank { Build.MODEL },
                    batteryLevel = batteryPct,
                    latitude = 37.7749,
                    longitude = -122.4194,
                    lastSeen = Date()
                )
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("FAMILY HEAD DEVELOPER PORTAL", fontWeight = FontWeight.Bold, letterSpacing = 1.sp) },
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Live GPS Telemetry & Map Radar",
                        color = PureWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (!hasLocationPermission) {
                        TextButton(onClick = {
                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }) {
                            Text("Enable GPS", color = PureWhite)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Visualizing paired family devices, custom nicknames, and GPS coordinates.",
                    color = MutedGray,
                    fontSize = 13.sp
                )
            }

            item {
                // Interactive Radar & Map View Canvas Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = OffBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .scrollFadeIn()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AmoledBlack)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val centerX = size.width / 2f
                            val centerY = size.height / 2f
                            val maxRadius = minOf(centerX, centerY) * 0.8f

                            drawCircle(color = HairlineBorder, radius = maxRadius, center = Offset(centerX, centerY), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()))
                            drawCircle(color = HairlineBorder, radius = maxRadius * 0.66f, center = Offset(centerX, centerY), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()))
                            drawCircle(color = HairlineBorder, radius = maxRadius * 0.33f, center = Offset(centerX, centerY), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()))

                            drawLine(color = HairlineBorder, start = Offset(centerX, 0f), end = Offset(centerX, size.height), strokeWidth = 1.dp.toPx())
                            drawLine(color = HairlineBorder, start = Offset(0f, centerY), end = Offset(size.width, centerY), strokeWidth = 1.dp.toPx())

                            if (devices.isNotEmpty()) {
                                val baseLat = devices.first().latitude
                                val baseLon = devices.first().longitude

                                devices.forEach { device ->
                                    val dLat = (device.latitude - baseLat) * 111000f
                                    val dLon = (device.longitude - baseLon) * 111000f * kotlin.math.cos(Math.toRadians(baseLat))
                                    
                                    val scale = maxRadius / 5000f
                                    val x = centerX + (dLon * scale).toFloat().coerceIn(-maxRadius + 20f, maxRadius - 20f)
                                    val y = centerY - (dLat * scale).toFloat().coerceIn(-maxRadius + 20f, maxRadius - 20f)

                                    drawCircle(
                                        color = PureWhite,
                                        radius = 8.dp.toPx(),
                                        center = Offset(x, y)
                                    )
                                    drawCircle(
                                        color = SurfaceVariant,
                                        radius = 4.dp.toPx(),
                                        center = Offset(x, y)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .background(SurfaceVariant, RoundedCornerShape(4.dp))
                                .border(1.dp, HairlineBorder, RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "RADAR MAP (5km Range)",
                                color = MutedGray,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (errorMessage != null) {
                item {
                    Text(text = errorMessage!!, color = MutedGray, fontSize = 13.sp)
                }
            }

            if (isLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PureWhite)
                    }
                }
            } else {
                items(devices) { device ->
                    Card(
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhoneAndroid,
                                    contentDescription = "Device",
                                    tint = PureWhite,
                                    modifier = Modifier.size(36.dp)
                                )
                                Column {
                                    Text(
                                        text = device.model,
                                        color = PureWhite,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = "GPS",
                                            tint = MutedGray,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(
                                            text = String.format(Locale.getDefault(), "%.4f, %.4f", device.latitude, device.longitude),
                                            color = MutedGray,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Last Ping: ${SimpleDateFormat("HH:mm:ss dd/MM", Locale.getDefault()).format(device.lastSeen)}",
                                        color = MutedGray,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.BatteryChargingFull,
                                        contentDescription = "Battery",
                                        tint = if (device.batteryLevel > 20) PureWhite else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${device.batteryLevel}%",
                                        color = if (device.batteryLevel > 20) PureWhite else MaterialTheme.colorScheme.error,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class FamilyDevice(
    val deviceId: String,
    val model: String,
    val batteryLevel: Int,
    val latitude: Double,
    val longitude: Double,
    val lastSeen: Date
)
