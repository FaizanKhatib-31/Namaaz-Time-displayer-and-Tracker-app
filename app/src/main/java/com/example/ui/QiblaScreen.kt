package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.qibla.CompassReading
import com.example.qibla.QiblaCalculator
import com.example.qibla.QiblaSensorController
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SolarGoldDarkInk
import com.example.ui.theme.SpaceGroteskFontFamily
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(
    qiblaLocation: QiblaLocationState,
    onGpsCoordinatesReceived: (Double, Double) -> Unit,
    onBack: () -> Unit,
    bottomBarInsetPadding: PaddingValues = PaddingValues(bottom = 112.dp)
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    BackHandler {
        onBack()
    }

    var compassReading by remember { mutableStateOf(CompassReading()) }
    var hasLocationPermission by remember { mutableStateOf(checkHasLocationPermission(context)) }
    var wasAligned by remember { mutableStateOf(false) }

    val sensorController = remember(context) {
        QiblaSensorController(context) { reading ->
            compassReading = reading
        }
    }

    // Keep geomagnetic declination updated with active location
    LaunchedEffect(qiblaLocation.latitude, qiblaLocation.longitude) {
        sensorController.updateCoordinates(qiblaLocation.latitude, qiblaLocation.longitude)
    }

    // Lifecycle-aware real sensor registration
    DisposableEffect(lifecycleOwner, sensorController) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> sensorController.start()
                Lifecycle.Event.ON_PAUSE -> sensorController.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        sensorController.start()

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorController.stop()
        }
    }

    val fetchCurrentGpsLocation = remember(context, onGpsCoordinatesReceived) {
        {
            fetchLiveGpsLocation(context, onGpsCoordinatesReceived)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            fetchCurrentGpsLocation()
        }
    }

    // Automatically request or fetch GPS when Qibla screen opens (fallback to selected city stays seamless)
    LaunchedEffect(Unit) {
        if (hasLocationPermission) {
            fetchCurrentGpsLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    val qiblaBearingFloat = qiblaLocation.qiblaBearing.toFloat()
    val isAligned = compassReading.hasSensor &&
        QiblaCalculator.isAlignedWithQibla(compassReading.headingDegrees, qiblaBearingFloat, toleranceDegrees = 5f)

    // Subtle one-shot haptic confirmation when locking onto Qibla
    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }

    val alignmentRingColor by animateColorAsState(
        targetValue = if (isAligned) SolarGold else ObsidianOutline,
        animationSpec = tween(250),
        label = "qiblaAlignmentRing"
    )

    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .statusBarsPadding()
                .verticalScroll(scrollState)
                .padding(
                    start = 18.dp,
                    end = 18.dp,
                    top = 12.dp,
                    bottom = bottomBarInsetPadding.calculateBottomPadding()
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Row + GPS Refresh Action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.qibla_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = stringResource(R.string.qibla_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }

                IconButton(
                    onClick = {
                        if (hasLocationPermission) {
                            fetchCurrentGpsLocation()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .background(ObsidianSurface, CircleShape)
                        .border(1.dp, ObsidianOutline, CircleShape)
                        .testTag("qibla_refresh_gps_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = stringResource(R.string.qibla_refresh_gps_cd),
                        tint = if (qiblaLocation.isUsingGps) SolarGold else InkPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Active Location Source Chip (Live GPS vs City Fallback)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qibla_location_source_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (qiblaLocation.isUsingGps) Icons.Rounded.GpsFixed else Icons.Rounded.LocationCity,
                            contentDescription = null,
                            tint = if (qiblaLocation.isUsingGps) SolarGold else InkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (qiblaLocation.isUsingGps) {
                                    stringResource(R.string.qibla_source_gps)
                                } else {
                                    "City Fallback • ${qiblaLocation.locationLabel}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%.4f° N, %.4f° E",
                                    qiblaLocation.latitude,
                                    qiblaLocation.longitude
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = SpaceGroteskFontFamily
                                ),
                                color = InkSecondary
                            )
                        }
                    }

                    if (!qiblaLocation.isUsingGps) {
                        Button(
                            onClick = {
                                if (hasLocationPermission) {
                                    fetchCurrentGpsLocation()
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                            Manifest.permission.ACCESS_FINE_LOCATION
                                        )
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SolarGold,
                                contentColor = SolarGoldDarkInk
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("qibla_enable_gps_button")
                        ) {
                            Text(
                                text = stringResource(R.string.qibla_enable_gps),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // Sensor Calibration Warning or Unavailable Notice
            if (!compassReading.hasSensor) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = AlertCoral
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.qibla_no_sensor_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = AlertCoral
                            )
                        }
                        Text(
                            text = stringResource(R.string.qibla_no_sensor_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            } else if (compassReading.needsCalibration) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = SolarGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.qibla_calibrate_tip),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary
                        )
                    }
                }
            }

            // --- MAIN QIBLA COMPASS CARD ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (isAligned) 2.dp else 1.dp,
                        color = alignmentRingColor,
                        shape = RoundedCornerShape(30.dp)
                    )
                    .testTag("qibla_compass_card"),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                shape = RoundedCornerShape(30.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Alignment Status Pill
                    Box(
                        modifier = Modifier
                            .background(
                                color = if (isAligned) SolarGold else ObsidianSurfaceVariant,
                                shape = RoundedCornerShape(50)
                            )
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                            .testTag("qibla_alignment_badge")
                    ) {
                        Text(
                            text = if (isAligned) {
                                stringResource(R.string.qibla_facing_badge)
                            } else {
                                stringResource(R.string.qibla_align_prompt)
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isAligned) SolarGoldDarkInk else InkSecondary
                        )
                    }

                    // Live Rotating Compass Canvas
                    QiblaCompassDial(
                        headingDegrees = compassReading.headingDegrees,
                        qiblaBearingDegrees = qiblaBearingFloat,
                        isAligned = isAligned,
                        modifier = Modifier
                            .size(270.dp)
                            .testTag("qibla_compass_dial")
                    )
                }
            }

            // --- METRIC TILES ROW (Qibla Bearing & Device Heading) ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                QiblaMetricTile(
                    label = stringResource(R.string.qibla_bearing_label),
                    value = "${qiblaLocation.qiblaBearing.roundToInt()}° ${QiblaCalculator.cardinalDirection(qiblaLocation.qiblaBearing)}",
                    accentGold = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("qibla_bearing_tile")
                )
                QiblaMetricTile(
                    label = stringResource(R.string.qibla_heading_label),
                    value = if (compassReading.hasSensor) {
                        "${compassReading.headingDegrees.roundToInt()}° ${QiblaCalculator.cardinalDirection(compassReading.headingDegrees.toDouble())}"
                    } else {
                        "--°"
                    },
                    accentGold = false,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("qibla_heading_tile")
                )
            }

            // --- DISTANCE TO MAKKAH TILE ---
            QiblaMetricTile(
                label = stringResource(R.string.qibla_distance_label),
                value = String.format(Locale.getDefault(), "%,d km", qiblaLocation.distanceKm.roundToInt()),
                accentGold = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qibla_distance_tile")
            )
        }
    }
}

@Composable
private fun QiblaCompassDial(
    headingDegrees: Float,
    qiblaBearingDegrees: Float,
    isAligned: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerRadius = (minOf(size.width, size.height) / 2f) - 10.dp.toPx()

        // Outer dial ring
        drawCircle(
            color = if (isAligned) SolarGold.copy(alpha = 0.2f) else ObsidianSurfaceVariant.copy(alpha = 0.7f),
            radius = outerRadius,
            center = center
        )
        drawCircle(
            color = if (isAligned) SolarGold else ObsidianOutline,
            radius = outerRadius,
            center = center,
            style = Stroke(width = if (isAligned) 3.dp.toPx() else 1.5.dp.toPx())
        )

        // Fixed top indicator triangle (shows where the top of the phone points)
        val topMarkerPath = Path().apply {
            moveTo(center.x, center.y - outerRadius - 8.dp.toPx())
            lineTo(center.x - 6.dp.toPx(), center.y - outerRadius + 2.dp.toPx())
            lineTo(center.x + 6.dp.toPx(), center.y - outerRadius + 2.dp.toPx())
            close()
        }
        drawPath(
            path = topMarkerPath,
            color = if (isAligned) SolarGold else InkPrimary
        )

        // Rotate the compass rose inversely to device heading so True North stays aligned with the real world
        rotate(degrees = -headingDegrees, pivot = center) {
            // 72 graduation ticks (every 5 degrees)
            for (deg in 0 until 360 step 5) {
                val isMajor = deg % 90 == 0
                val isMid = deg % 30 == 0
                val tickLength = when {
                    isMajor -> 14.dp.toPx()
                    isMid -> 9.dp.toPx()
                    else -> 5.dp.toPx()
                }
                val rad = Math.toRadians(deg.toDouble() - 90.0)
                val startR = outerRadius - 6.dp.toPx()
                val endR = startR - tickLength
                val sx = center.x + (startR * cos(rad)).toFloat()
                val sy = center.y + (startR * sin(rad)).toFloat()
                val ex = center.x + (endR * cos(rad)).toFloat()
                val ey = center.y + (endR * sin(rad)).toFloat()

                drawLine(
                    color = when {
                        deg == 0 -> AlertCoral
                        isMajor -> InkPrimary
                        isMid -> InkSecondary.copy(alpha = 0.75f)
                        else -> InkSecondary.copy(alpha = 0.35f)
                    },
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Cardinal labels (N, E, S, W)
            val cardinals = listOf(
                Triple("N", 0.0, android.graphics.Color.rgb(255, 107, 107)),
                Triple("E", 90.0, android.graphics.Color.rgb(246, 247, 251)),
                Triple("S", 180.0, android.graphics.Color.rgb(246, 247, 251)),
                Triple("W", 270.0, android.graphics.Color.rgb(246, 247, 251))
            )
            val labelRadius = outerRadius - 32.dp.toPx()
            val paint = android.graphics.Paint().apply {
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = 14.sp.toPx()
                isFakeBoldText = true
                isAntiAlias = true
            }
            cardinals.forEach { (label, deg, argb) ->
                paint.color = argb
                val rad = Math.toRadians(deg - 90.0)
                val lx = center.x + (labelRadius * cos(rad)).toFloat()
                val ly = center.y + (labelRadius * sin(rad)).toFloat() + 5.dp.toPx()
                drawContext.canvas.nativeCanvas.drawText(label, lx, ly, paint)
            }

            // Qibla Pointer Needle rotated to Qibla bearing relative to True North
            rotate(degrees = qiblaBearingDegrees, pivot = center) {
                val needleTipY = center.y - outerRadius + 16.dp.toPx()
                val needleTailY = center.y + 28.dp.toPx()

                // Golden needle shaft
                drawLine(
                    color = SolarGold,
                    start = Offset(center.x, needleTailY),
                    end = Offset(center.x, needleTipY + 14.dp.toPx()),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Golden arrowhead pointing directly to the Kaaba
                val arrowHead = Path().apply {
                    moveTo(center.x, needleTipY)
                    lineTo(center.x - 10.dp.toPx(), needleTipY + 18.dp.toPx())
                    lineTo(center.x, needleTipY + 13.dp.toPx())
                    lineTo(center.x + 10.dp.toPx(), needleTipY + 18.dp.toPx())
                    close()
                }
                drawPath(path = arrowHead, color = SolarGold)

                // Kaaba square emblem near the tip
                val kaabaSize = 14.dp.toPx()
                val kaabaTopLeft = Offset(
                    center.x - kaabaSize / 2f,
                    center.y - outerRadius * 0.52f - kaabaSize / 2f
                )
                drawRect(
                    color = Color(0xFF101116),
                    topLeft = kaabaTopLeft,
                    size = androidx.compose.ui.geometry.Size(kaabaSize, kaabaSize)
                )
                drawRect(
                    color = SolarGold,
                    topLeft = kaabaTopLeft,
                    size = androidx.compose.ui.geometry.Size(kaabaSize, kaabaSize),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                // Golden band across Kaaba emblem
                drawLine(
                    color = SolarGold,
                    start = Offset(kaabaTopLeft.x, kaabaTopLeft.y + kaabaSize * 0.3f),
                    end = Offset(kaabaTopLeft.x + kaabaSize, kaabaTopLeft.y + kaabaSize * 0.3f),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }

        // Center pivot hub
        drawCircle(
            color = ObsidianSurface,
            radius = 9.dp.toPx(),
            center = center
        )
        drawCircle(
            color = SolarGold,
            radius = 5.dp.toPx(),
            center = center
        )
    }
}

@Composable
private fun QiblaMetricTile(
    label: String,
    value: String,
    accentGold: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (accentGold) SolarGold else InkPrimary,
                textAlign = TextAlign.Start
            )
        }
    }
}

private fun checkHasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@SuppressLint("MissingPermission")
private fun fetchLiveGpsLocation(
    context: Context,
    onCoordinates: (Double, Double) -> Unit
) {
    if (!checkHasLocationPermission(context)) return

    val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    val cancellationToken = CancellationTokenSource()

    fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellationToken.token)
        .addOnSuccessListener { location ->
            if (location != null) {
                onCoordinates(location.latitude, location.longitude)
            } else {
                fusedClient.lastLocation.addOnSuccessListener { lastLoc ->
                    if (lastLoc != null) {
                        onCoordinates(lastLoc.latitude, lastLoc.longitude)
                    } else {
                        fallbackLocationManager(context, onCoordinates)
                    }
                }
            }
        }
        .addOnFailureListener {
            fallbackLocationManager(context, onCoordinates)
        }
}

@SuppressLint("MissingPermission")
private fun fallbackLocationManager(
    context: Context,
    onCoordinates: (Double, Double) -> Unit
) {
    if (!checkHasLocationPermission(context)) return
    try {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        for (provider in providers) {
            val loc = locationManager.getLastKnownLocation(provider)
            if (loc != null) {
                onCoordinates(loc.latitude, loc.longitude)
                return
            }
        }
    } catch (_: SecurityException) {
        // Gracefully remain on selected city fallback
    }
}
