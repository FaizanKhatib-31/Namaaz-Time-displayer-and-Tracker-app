package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.MasjidPreset
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SolarGoldDarkInk
import com.example.ui.theme.SpaceGroteskFontFamily
import java.util.Locale
import java.util.UUID

/**
 * 6th rounded square on the Salat dashboard displaying the currently selected local masjid preset.
 * Clicking opens the preset selector & creator overlay.
 */
@Composable
fun LocalMasjidSquareCard(
    selectedPreset: MasjidPreset?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("local_masjid_preset_square"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mosque,
                    contentDescription = null,
                    tint = SolarGold,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.masjid_square_label),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.8.sp
                    ),
                    color = InkSecondary
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = selectedPreset?.name ?: stringResource(R.string.masjid_add_preset_short),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        lineHeight = 26.sp
                    ),
                    color = if (selectedPreset != null) InkPrimary else SolarGold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("local_masjid_preset_name")
                )
            }

            Text(
                text = if (selectedPreset != null) {
                    stringResource(R.string.masjid_tap_to_switch)
                } else {
                    stringResource(R.string.masjid_tap_to_add)
                },
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * In-place overlay showing saved local masjid presets, switching between them, editing/deleting,
 * and creating a new preset with strict time-picker Jama'at inputs for all 5 obligatory prayers.
 */
@Composable
fun MasjidPresetManagerOverlay(
    visible: Boolean,
    presets: List<MasjidPreset>,
    selectedPresetId: String?,
    onSelectPreset: (String?) -> Unit,
    onSavePreset: (MasjidPreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var editingPreset by remember(visible) { mutableStateOf<MasjidPreset?>(null) }
    var isCreatingNew by remember(visible) { mutableStateOf(false) }

    val inEditor = isCreatingNew || editingPreset != null

    if (visible) {
        BackHandler {
            if (inEditor) {
                isCreatingNew = false
                editingPreset = null
            } else {
                onDismiss()
            }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.74f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        isCreatingNew = false
                        editingPreset = null
                        onDismiss()
                    }
                )
                .padding(horizontal = 18.dp, vertical = 28.dp)
                .testTag("masjid_preset_overlay"),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn() + scaleIn(
                    initialScale = 0.92f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
                exit = fadeOut() + scaleOut(targetScale = 0.94f)
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .heightIn(max = 620.dp)
                        .border(1.dp, ObsidianOutline, RoundedCornerShape(30.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    shape = RoundedCornerShape(30.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 14.dp)
                ) {
                    if (inEditor) {
                        PresetEditorContent(
                            initialPreset = editingPreset,
                            onBack = {
                                isCreatingNew = false
                                editingPreset = null
                            },
                            onSave = { saved ->
                                onSavePreset(saved)
                                isCreatingNew = false
                                editingPreset = null
                                onDismiss()
                            }
                        )
                    } else {
                        PresetListContent(
                            presets = presets,
                            selectedPresetId = selectedPresetId,
                            onSelectPreset = { id ->
                                onSelectPreset(id)
                                onDismiss()
                            },
                            onCreateNew = { isCreatingNew = true },
                            onEditPreset = { preset -> editingPreset = preset },
                            onDeletePreset = onDeletePreset,
                            onDismiss = onDismiss
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetListContent(
    presets: List<MasjidPreset>,
    selectedPresetId: String?,
    onSelectPreset: (String?) -> Unit,
    onCreateNew: () -> Unit,
    onEditPreset: (MasjidPreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.masjid_presets_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
                Text(
                    text = stringResource(R.string.masjid_presets_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .background(ObsidianSurfaceVariant, CircleShape)
                    .testTag("masjid_overlay_close_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.masjid_close_cd),
                    tint = InkPrimary
                )
            }
        }

        // Scrollable preset rows
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (presets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianSurfaceVariant.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 20.dp, vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mosque,
                            contentDescription = null,
                            tint = SolarGold,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = stringResource(R.string.masjid_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Text(
                            text = stringResource(R.string.masjid_empty_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            } else {
                presets.forEach { preset ->
                    val isSelected = preset.id == selectedPresetId
                    val summary = listOfNotNull(
                        preset.fajrJamaat.takeIf { it.isNotBlank() }?.let { "F $it" },
                        preset.dhuhrJamaat.takeIf { it.isNotBlank() }?.let { "D $it" },
                        preset.asrJamaat.takeIf { it.isNotBlank() }?.let { "A $it" },
                        preset.maghribJamaat.takeIf { it.isNotBlank() }?.let { "M $it" },
                        preset.ishaJamaat.takeIf { it.isNotBlank() }?.let { "I $it" }
                    ).joinToString(" • ")

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (isSelected) Color(0xFF25241D) else ObsidianSurfaceVariant
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) SolarGold else ObsidianOutline.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable { onSelectPreset(preset.id) }
                            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp)
                            .testTag("masjid_preset_item_${preset.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Selected preset",
                                tint = SolarGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) SolarGold else InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (summary.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = SpaceGroteskFontFamily
                                    ),
                                    color = InkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = { onEditPreset(preset) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("edit_masjid_preset_${preset.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.masjid_edit_cd),
                                tint = InkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = { onDeletePreset(preset.id) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("delete_masjid_preset_${preset.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.masjid_delete_cd),
                                tint = AlertCoral.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (selectedPresetId != null) {
                    OutlinedButton(
                        onClick = { onSelectPreset(null) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ObsidianOutline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = InkSecondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("clear_selected_masjid_button")
                    ) {
                        Text(text = stringResource(R.string.masjid_hide_jamaat))
                    }
                }
            }
        }

        // Create New Preset CTA
        Button(
            onClick = onCreateNew,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SolarGold,
                contentColor = SolarGoldDarkInk
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("create_masjid_preset_button")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.masjid_create_new_preset),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private data class ActiveTimePickerTarget(
    val prayerName: String,
    val initialHour: Int,
    val initialMinute: Int,
    val onConfirm: (String) -> Unit
)

@Composable
private fun PresetEditorContent(
    initialPreset: MasjidPreset?,
    onBack: () -> Unit,
    onSave: (MasjidPreset) -> Unit
) {
    var name by remember(initialPreset) { mutableStateOf(initialPreset?.name ?: "") }
    var fajr by remember(initialPreset) { mutableStateOf(initialPreset?.fajrJamaat ?: "") }
    var dhuhr by remember(initialPreset) { mutableStateOf(initialPreset?.dhuhrJamaat ?: "") }
    var asr by remember(initialPreset) { mutableStateOf(initialPreset?.asrJamaat ?: "") }
    var maghrib by remember(initialPreset) { mutableStateOf(initialPreset?.maghribJamaat ?: "") }
    var isha by remember(initialPreset) { mutableStateOf(initialPreset?.ishaJamaat ?: "") }

    var activePickerTarget by remember { mutableStateOf<ActiveTimePickerTarget?>(null) }

    val canSave = name.isNotBlank()

    activePickerTarget?.let { target ->
        JamaatTimePickerDialog(
            prayerName = target.prayerName,
            initialHour = target.initialHour,
            initialMinute = target.initialMinute,
            onDismiss = { activePickerTarget = null },
            onConfirm = { formatted ->
                target.onConfirm(formatted)
                activePickerTarget = null
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editor Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .background(ObsidianSurfaceVariant, CircleShape)
                    .testTag("masjid_editor_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back_cd),
                    tint = InkPrimary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = if (initialPreset != null) {
                    stringResource(R.string.masjid_edit_preset_title)
                } else {
                    stringResource(R.string.masjid_new_preset_title)
                },
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.masjid_name_label)) },
                placeholder = { Text("e.g., Masjid Al-Noor", color = InkSecondary.copy(alpha = 0.6f)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SolarGold,
                    unfocusedBorderColor = ObsidianOutline,
                    focusedLabelColor = SolarGold,
                    unfocusedLabelColor = InkSecondary,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("masjid_name_input")
            )

            Text(
                text = stringResource(R.string.masjid_jamaat_section_title),
                style = MaterialTheme.typography.labelMedium,
                color = InkSecondary,
                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
            )

            JamaatTimePickerRow(
                prayerName = "Fajr",
                value = fajr,
                onPick = {
                    val (h, m) = parseTimeOrFallback(fajr, 5, 30)
                    activePickerTarget = ActiveTimePickerTarget("Fajr", h, m) { fajr = it }
                },
                onClear = { fajr = "" }
            )
            JamaatTimePickerRow(
                prayerName = "Dhuhr",
                value = dhuhr,
                onPick = {
                    val (h, m) = parseTimeOrFallback(dhuhr, 13, 15)
                    activePickerTarget = ActiveTimePickerTarget("Dhuhr", h, m) { dhuhr = it }
                },
                onClear = { dhuhr = "" }
            )
            JamaatTimePickerRow(
                prayerName = "Asr",
                value = asr,
                onPick = {
                    val (h, m) = parseTimeOrFallback(asr, 17, 0)
                    activePickerTarget = ActiveTimePickerTarget("Asr", h, m) { asr = it }
                },
                onClear = { asr = "" }
            )
            JamaatTimePickerRow(
                prayerName = "Maghrib",
                value = maghrib,
                onPick = {
                    val (h, m) = parseTimeOrFallback(maghrib, 18, 45)
                    activePickerTarget = ActiveTimePickerTarget("Maghrib", h, m) { maghrib = it }
                },
                onClear = { maghrib = "" }
            )
            JamaatTimePickerRow(
                prayerName = "Isha",
                value = isha,
                onPick = {
                    val (h, m) = parseTimeOrFallback(isha, 20, 30)
                    activePickerTarget = ActiveTimePickerTarget("Isha", h, m) { isha = it }
                },
                onClear = { isha = "" }
            )
        }

        Button(
            onClick = {
                onSave(
                    MasjidPreset(
                        id = initialPreset?.id ?: UUID.randomUUID().toString(),
                        name = name.trim(),
                        fajrJamaat = fajr.trim(),
                        dhuhrJamaat = dhuhr.trim(),
                        asrJamaat = asr.trim(),
                        maghribJamaat = maghrib.trim(),
                        ishaJamaat = isha.trim()
                    )
                )
            },
            enabled = canSave,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SolarGold,
                contentColor = SolarGoldDarkInk,
                disabledContainerColor = ObsidianSurfaceVariant,
                disabledContentColor = InkSecondary.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("save_masjid_preset_button")
        ) {
            Text(
                text = stringResource(R.string.masjid_save_preset),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Strictly interactive time-picker row (no free-text keyboard entry so letters can never be entered).
 */
@Composable
private fun JamaatTimePickerRow(
    prayerName: String,
    value: String,
    onPick: () -> Unit,
    onClear: () -> Unit
) {
    val hasValue = value.isNotBlank()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianSurfaceVariant)
            .border(
                width = 1.dp,
                color = if (hasValue) SolarGold.copy(alpha = 0.45f) else ObsidianOutline,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onPick)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
            .testTag("jamaat_picker_row_$prayerName"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$prayerName Jama'at",
                style = MaterialTheme.typography.labelMedium,
                color = InkSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (hasValue) value else stringResource(R.string.masjid_time_not_set),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = if (hasValue) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (hasValue) InkPrimary else InkSecondary.copy(alpha = 0.55f)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (hasValue) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("clear_jamaat_time_$prayerName")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.masjid_clear_time_cd),
                        tint = InkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(SolarGold.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccessTime,
                    contentDescription = "Set $prayerName jamaat time",
                    tint = SolarGold,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Material 3 dark-and-gold time picker dialog defaulting to numeric TimeInput,
 * with a toggle button to switch to the clock dial TimePicker as a secondary option.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JamaatTimePickerDialog(
    prayerName: String,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    // Default is numeric TimeInput; clock dial is secondary toggle
    var useClockDial by remember { mutableStateOf(false) }
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false
    )

    val pickerColors = TimePickerDefaults.colors(
        clockDialColor = ObsidianSurfaceVariant,
        clockDialSelectedContentColor = SolarGoldDarkInk,
        clockDialUnselectedContentColor = InkPrimary,
        selectorColor = SolarGold,
        containerColor = ObsidianSurface,
        periodSelectorBorderColor = ObsidianOutline,
        periodSelectorSelectedContainerColor = SolarGold,
        periodSelectorUnselectedContainerColor = ObsidianSurfaceVariant,
        periodSelectorSelectedContentColor = SolarGoldDarkInk,
        periodSelectorUnselectedContentColor = InkSecondary,
        timeSelectorSelectedContainerColor = SolarGold.copy(alpha = 0.22f),
        timeSelectorUnselectedContainerColor = ObsidianSurfaceVariant,
        timeSelectorSelectedContentColor = SolarGold,
        timeSelectorUnselectedContentColor = InkPrimary
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ObsidianOutline, RoundedCornerShape(28.dp))
                .testTag("jamaat_time_picker_dialog"),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Dialog Title & Numeric/Clock Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$prayerName Jama'at Time",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )

                    IconButton(
                        onClick = { useClockDial = !useClockDial },
                        modifier = Modifier
                            .size(48.dp)
                            .background(ObsidianSurfaceVariant, CircleShape)
                            .testTag("time_picker_mode_toggle")
                    ) {
                        Icon(
                            imageVector = if (useClockDial) Icons.Rounded.Keyboard else Icons.Rounded.Schedule,
                            contentDescription = if (useClockDial) {
                                stringResource(R.string.time_picker_switch_to_input_cd)
                            } else {
                                stringResource(R.string.time_picker_switch_to_clock_cd)
                            },
                            tint = SolarGold
                        )
                    }
                }

                if (useClockDial) {
                    TimePicker(
                        state = timePickerState,
                        colors = pickerColors
                    )
                } else {
                    TimeInput(
                        state = timePickerState,
                        colors = pickerColors
                    )
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("time_picker_cancel_button")
                    ) {
                        Text(
                            text = stringResource(R.string.time_picker_cancel),
                            color = InkSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onConfirm(formatTime12h(timePickerState.hour, timePickerState.minute))
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SolarGold,
                            contentColor = SolarGoldDarkInk
                        ),
                        modifier = Modifier.testTag("time_picker_confirm_button")
                    ) {
                        Text(
                            text = stringResource(R.string.time_picker_confirm),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private fun parseTimeOrFallback(raw: String, fallbackHour: Int, fallbackMinute: Int): Pair<Int, Int> {
    val regex = Regex("(\\d{1,2}):(\\d{2})\\s*([AP]M)?", RegexOption.IGNORE_CASE)
    val match = regex.find(raw.trim()) ?: return fallbackHour to fallbackMinute
    var h = match.groupValues[1].toIntOrNull() ?: return fallbackHour to fallbackMinute
    val m = match.groupValues[2].toIntOrNull() ?: return fallbackHour to fallbackMinute
    val ampm = match.groupValues[3].uppercase(Locale.US)
    if (ampm == "PM" && h < 12) h += 12
    if (ampm == "AM" && h == 12) h = 0
    return h.coerceIn(0, 23) to m.coerceIn(0, 59)
}

private fun formatTime12h(hour24: Int, minute: Int): String {
    val amPm = if (hour24 >= 12) "PM" else "AM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.getDefault(), "%d:%02d %s", hour12, minute, amPm)
}
