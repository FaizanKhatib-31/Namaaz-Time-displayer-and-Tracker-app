package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.CurrentPrayerInfo
import com.example.ui.DayPhase
import com.example.ui.SunArcState
import com.example.ui.theme.DayPhasePalettes
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SunArcHeaderCard(
    currentPrayer: CurrentPrayerInfo?,
    sunArcState: SunArcState,
    modifier: Modifier = Modifier
) {
    val targetPalette = when (sunArcState.phase) {
        DayPhase.FAJR -> DayPhasePalettes.Fajr
        DayPhase.DUHA -> DayPhasePalettes.Duha
        DayPhase.DHUHR -> DayPhasePalettes.Dhuhr
        DayPhase.ASR -> DayPhasePalettes.Asr
        DayPhase.MAGHRIB -> DayPhasePalettes.Maghrib
        DayPhase.ISHA -> DayPhasePalettes.Isha
    }

    val arcStart by animateColorAsState(targetPalette.arcStart, tween(700), label = "arcStart")
    val arcMid by animateColorAsState(targetPalette.arcMid, tween(700), label = "arcMid")
    val arcEnd by animateColorAsState(targetPalette.arcEnd, tween(700), label = "arcEnd")
    val orbCore by animateColorAsState(targetPalette.orbCore, tween(700), label = "orbCore")
    val orbGlow by animateColorAsState(targetPalette.orbGlow, tween(700), label = "orbGlow")
    val skyGlowTop by animateColorAsState(targetPalette.skyGlowTop, tween(700), label = "skyGlowTop")
    val badgeTint by animateColorAsState(targetPalette.badgeTint, tween(700), label = "badgeTint")

    val animatedProgress by animateFloatAsState(
        targetValue = sunArcState.sunProgress.coerceIn(0.03f, 0.97f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "sunProgress"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline.copy(alpha = 0.65f), RoundedCornerShape(28.dp))
            .testTag("current_prayer_card"),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            skyGlowTop.copy(alpha = 0.55f),
                            ObsidianSurface,
                            ObsidianSurface
                        )
                    )
                )
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Pill Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .background(badgeTint.copy(alpha = 0.16f), RoundedCornerShape(50))
                            .border(1.dp, badgeTint.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (currentPrayer?.isBetweenPrayers == true) {
                                stringResource(R.string.between_prayers_badge)
                            } else {
                                stringResource(R.string.current_namaaz_badge)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeTint,
                            letterSpacing = 0.9.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Semi-Circle Sun Arc + Current Namaaz Name & 'Ends in' Countdown Centered Inside Arch
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(178.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 10.dp, start = 10.dp, end = 10.dp, bottom = 6.dp)
                            .testTag("sun_arc_canvas")
                    ) {
                        val strokePx = 7.dp.toPx()
                        val paddingH = 14.dp.toPx()
                        val availableWidth = size.width - paddingH * 2f
                        val maxRadiusByWidth = availableWidth / 2f
                        val maxRadiusByHeight = size.height - 14.dp.toPx()
                        val radius = minOf(maxRadiusByWidth, maxRadiusByHeight).coerceAtLeast(48f)

                        val centerX = size.width / 2f
                        val horizonY = size.height - 8.dp.toPx()
                        val arcTopLeft = Offset(centerX - radius, horizonY - radius)
                        val arcSize = Size(radius * 2f, radius * 2f)

                        // Subtle horizon baseline
                        drawLine(
                            color = Color.White.copy(alpha = 0.08f),
                            start = Offset(centerX - radius - 8.dp.toPx(), horizonY),
                            end = Offset(centerX + radius + 8.dp.toPx(), horizonY),
                            strokeWidth = 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        // Full semi-circle background track (tinted softly with the time of day)
                        drawArc(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    arcStart.copy(alpha = 0.25f),
                                    arcMid.copy(alpha = 0.28f),
                                    arcEnd.copy(alpha = 0.25f)
                                ),
                                startX = centerX - radius,
                                endX = centerX + radius
                            ),
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        // Active sun-traversed arc colored by time of day
                        val sweepAngle = 180f * animatedProgress
                        drawArc(
                            brush = Brush.horizontalGradient(
                                colors = listOf(arcStart, arcMid, arcEnd),
                                startX = centerX - radius,
                                endX = centerX + radius
                            ),
                            startAngle = 180f,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        // Small Namaaz transition indicators along the semi-circle
                        sunArcState.markers.forEach { marker ->
                            val angleRad = PI * (1.0 - marker.position.toDouble())
                            val mx = centerX + (radius * cos(angleRad)).toFloat()
                            val my = horizonY - (radius * sin(angleRad)).toFloat()

                            if (marker.isCurrent) {
                                drawCircle(
                                    color = badgeTint.copy(alpha = 0.35f),
                                    radius = 7.dp.toPx(),
                                    center = Offset(mx, my)
                                )
                            }
                            drawCircle(
                                color = ObsidianSurface,
                                radius = 4.2.dp.toPx(),
                                center = Offset(mx, my)
                            )
                            drawCircle(
                                color = when {
                                    marker.isCurrent -> badgeTint
                                    marker.isPassed -> InkPrimary.copy(alpha = 0.9f)
                                    else -> InkSecondary.copy(alpha = 0.55f)
                                },
                                radius = if (marker.isCurrent) 3.dp.toPx() else 2.4.dp.toPx(),
                                center = Offset(mx, my)
                            )
                        }

                        // Current Sun / Celestial Orb along the semi-circle
                        val sunAngleRad = PI * (1.0 - animatedProgress.toDouble())
                        val sunX = centerX + (radius * cos(sunAngleRad)).toFloat()
                        val sunY = horizonY - (radius * sin(sunAngleRad)).toFloat()
                        val sunCenter = Offset(sunX, sunY)

                        // Soft radial glow around the sun
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    orbGlow.copy(alpha = 0.65f),
                                    orbGlow.copy(alpha = 0.22f),
                                    Color.Transparent
                                ),
                                center = sunCenter,
                                radius = 22.dp.toPx()
                            ),
                            radius = 22.dp.toPx(),
                            center = sunCenter
                        )

                        // Crisp inner orb
                        drawCircle(
                            color = orbCore,
                            radius = 7.5.dp.toPx(),
                            center = sunCenter
                        )

                        // Subtle crescent cut during Isha night phase
                        if (sunArcState.phase == DayPhase.ISHA) {
                            drawCircle(
                                color = skyGlowTop,
                                radius = 5.5.dp.toPx(),
                                center = Offset(sunX + 3.dp.toPx(), sunY - 2.dp.toPx())
                            )
                        }
                    }

                    // Current Namaaz Name & 'Ends in <remaining>' Positioned Cleanly Inside the Semi-Circle Arch
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = currentPrayer?.name ?: "Loading...",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 34.sp
                            ),
                            color = InkPrimary,
                            modifier = Modifier.testTag("current_prayer_name")
                        )

                        if (currentPrayer != null) {
                            Text(
                                text = "Ends in ${currentPrayer.formattedRemaining}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp
                                ),
                                color = badgeTint,
                                modifier = Modifier.testTag("current_prayer_time_remaining")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Beginning Time & Ending Time Strip (Larger Bold Times in Same Box)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianSurfaceVariant, RoundedCornerShape(18.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.beginning_time_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                            letterSpacing = 0.9.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentPrayer?.startTimeStr ?: "--:--",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 26.sp,
                                letterSpacing = (-0.5).sp
                            ),
                            maxLines = 1,
                            color = InkPrimary,
                            modifier = Modifier.testTag("current_prayer_start_time")
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(42.dp)
                            .background(ObsidianOutline)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.ending_time_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                            letterSpacing = 0.9.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentPrayer?.endTimeStr ?: "--:--",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 26.sp,
                                letterSpacing = (-0.5).sp
                            ),
                            maxLines = 1,
                            color = badgeTint,
                            modifier = Modifier.testTag("current_prayer_end_time")
                        )
                    }
                }
            }
        }
    }
}
