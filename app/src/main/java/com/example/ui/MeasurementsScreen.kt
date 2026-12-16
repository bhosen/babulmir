package com.example.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.FitPreference
import com.example.model.MeasurementProfile
import com.example.model.MeasurementUnit
import java.text.SimpleDateFormat
import java.util.Locale

private fun convertMeasurement(value: Double, from: MeasurementUnit, to: MeasurementUnit): Double {
    if (value <= 0.0 || from == to) return value
    return when {
        from == MeasurementUnit.INCHES && to == MeasurementUnit.CM -> value * 2.54
        from == MeasurementUnit.CM && to == MeasurementUnit.INCHES -> value / 2.54
        else -> value
    }
}

private fun formatMeasure(value: Double, from: MeasurementUnit, to: MeasurementUnit): String {
    if (value <= 0.0) return "—"
    val converted = convertMeasurement(value, from, to)
    return String.format(Locale.US, "%.1f %s", converted, to.shortLabel)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementsScreen(
    measurementsState: UiState<List<MeasurementProfile>>,
    isSaving: Boolean,
    onSaveProfile: (
        profileId: String?,
        profileName: String,
        unit: MeasurementUnit,
        bust: Double,
        underbust: Double,
        waist: Double,
        hip: Double,
        shoulder: Double,
        armhole: Double,
        sleeveLength: Double,
        bicep: Double,
        blouseLength: Double,
        dressLength: Double,
        frontNeckDepth: Double,
        backNeckDepth: Double,
        inseam: Double,
        fitPreference: FitPreference,
        notes: String?,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteProfile: (String, String) -> Unit
) {
    var displayUnit by remember { mutableStateOf(MeasurementUnit.INCHES) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<MeasurementProfile?>(null) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<MeasurementProfile?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingProfile = null
                    showEditorSheet = true
                },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add Fit Profile") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_measurement_fab")
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (measurementsState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = measurementsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                is UiState.Success -> {
                    val profiles = measurementsState.data
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                                    MeasurementUnit.entries.forEachIndexed { index, unit ->
                                        SegmentedButton(
                                            selected = displayUnit == unit,
                                            onClick = { displayUnit = unit },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = index,
                                                count = MeasurementUnit.entries.size
                                            ),
                                            modifier = Modifier.testTag("unit_toggle_${unit.name.lowercase()}")
                                        ) {
                                            Text(unit.label)
                                        }
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                IconButton(
                                    onClick = { showGuideDialog = true },
                                    modifier = Modifier.testTag("measuring_guide_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                        contentDescription = "How to measure guide",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        if (profiles.isEmpty()) {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ),
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Straighten,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = "No measurement profiles yet",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Save your bust, waist, hip, blouse & dress lengths so every bespoke outfit fits effortlessly.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(16.dp))
                                        Button(
                                            onClick = {
                                                editingProfile = null
                                                showEditorSheet = true
                                            },
                                            modifier = Modifier.testTag("empty_add_measurement_btn")
                                        ) {
                                            Text("Create Measurement Profile")
                                        }
                                    }
                                }
                            }
                        } else {
                            items(profiles, key = { it.id }) { profile ->
                                MeasurementProfileCard(
                                    profile = profile,
                                    displayUnit = displayUnit,
                                    onEdit = {
                                        editingProfile = profile
                                        showEditorSheet = true
                                    },
                                    onDelete = { deleteTarget = profile }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        MeasurementEditorSheet(
            existingProfile = editingProfile,
            defaultUnit = editingProfile?.unitEnum ?: displayUnit,
            isSaving = isSaving,
            onDismiss = { showEditorSheet = false },
            onSave = { name, unit, bust, underbust, waist, hip, shoulder, armhole, sleeve, bicep, blouseLen, dressLen, frontNeck, backNeck, inseam, fitPref, notes ->
                onSaveProfile(
                    editingProfile?.id,
                    name,
                    unit,
                    bust,
                    underbust,
                    waist,
                    hip,
                    shoulder,
                    armhole,
                    sleeve,
                    bicep,
                    blouseLen,
                    dressLen,
                    frontNeck,
                    backNeck,
                    inseam,
                    fitPref,
                    notes
                ) {
                    showEditorSheet = false
                }
            }
        )
    }

    if (showGuideDialog) {
        AlertDialog(
            onDismissRequest = { showGuideDialog = false },
            title = { Text("Ladies Measuring Guide") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    GuideRow("Bust", "Measure around the fullest part of your bust, keeping the tape parallel to the floor.")
                    GuideRow("Underbust", "Measure snugly right beneath the bust line for saree blouses & Anarkali yokes.")
                    GuideRow("Natural Waist", "Measure around the narrowest part of your torso above the navel.")
                    GuideRow("Full Hip", "Stand with feet together and measure around the widest part of the hips.")
                    GuideRow("Shoulder", "Measure across the upper back from one shoulder bone tip to the other.")
                    GuideRow("Armhole & Sleeve", "Measure around the shoulder joint; measure sleeve from shoulder tip to desired cuff.")
                    GuideRow("Front & Back Neck", "Measure diagonally from the shoulder seam down to desired neckline depth.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showGuideDialog = false }) {
                    Text("Got It")
                }
            }
        )
    }

    val toDelete = deleteTarget
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete Measurement Profile?") },
            text = { Text("Remove \"${toDelete.profileName}\" from your saved tailoring measurements?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProfile(toDelete.id, toDelete.profileName)
                        deleteTarget = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Keep")
                }
            }
        )
    }
}

@Composable
private fun GuideRow(title: String, detail: String) {
    Column {
        Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(text = detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MeasurementProfileCard(
    profile: MeasurementProfile,
    displayUnit: MeasurementUnit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val fromUnit = profile.unitEnum
    val updatedText = remember(profile.updatedAt) {
        val date = profile.updatedAt?.toDate()
        if (date != null) {
            "Updated " + SimpleDateFormat("MMM d, yyyy", Locale.US).format(date)
        } else {
            "Synced just now"
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("measurement_card_${profile.id}")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.profileName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = profile.fitPreferenceEnum.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = updatedText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit measurements",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete measurement profile",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Key Silhouette Strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                KeyStatBox(
                    label = "Bust",
                    value = formatMeasure(profile.bust, fromUnit, displayUnit),
                    modifier = Modifier.weight(1f)
                )
                KeyStatBox(
                    label = "Waist",
                    value = formatMeasure(profile.waist, fromUnit, displayUnit),
                    modifier = Modifier.weight(1f)
                )
                KeyStatBox(
                    label = "Hip",
                    value = formatMeasure(profile.hip, fromUnit, displayUnit),
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider()

            Text(
                text = "Bodice & Sleeves",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            MeasurementGrid(
                items = listOf(
                    "Underbust" to formatMeasure(profile.underbust, fromUnit, displayUnit),
                    "Shoulder" to formatMeasure(profile.shoulder, fromUnit, displayUnit),
                    "Armhole" to formatMeasure(profile.armhole, fromUnit, displayUnit),
                    "Sleeve Len" to formatMeasure(profile.sleeveLength, fromUnit, displayUnit),
                    "Bicep" to formatMeasure(profile.bicep, fromUnit, displayUnit),
                    "Front Neck" to formatMeasure(profile.frontNeckDepth, fromUnit, displayUnit)
                )
            )

            Text(
                text = "Lengths & Back",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            MeasurementGrid(
                items = listOf(
                    "Back Neck" to formatMeasure(profile.backNeckDepth, fromUnit, displayUnit),
                    "Blouse Len" to formatMeasure(profile.blouseLength, fromUnit, displayUnit),
                    "Dress / Kurti" to formatMeasure(profile.dressLength, fromUnit, displayUnit),
                    "Inseam" to formatMeasure(profile.inseam, fromUnit, displayUnit)
                )
            )

            if (!profile.notes.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Tailor Note: ${profile.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun MeasurementGrid(items: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.chunked(2).forEach { pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                pair.forEach { (label, valStr) ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = valStr,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MeasurementEditorSheet(
    existingProfile: MeasurementProfile?,
    defaultUnit: MeasurementUnit,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        profileName: String,
        unit: MeasurementUnit,
        bust: Double,
        underbust: Double,
        waist: Double,
        hip: Double,
        shoulder: Double,
        armhole: Double,
        sleeveLength: Double,
        bicep: Double,
        blouseLength: Double,
        dressLength: Double,
        frontNeckDepth: Double,
        backNeckDepth: Double,
        inseam: Double,
        fitPreference: FitPreference,
        notes: String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun initialVal(v: Double?): String = if (v != null && v > 0.0) {
        if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)
    } else ""

    var profileName by remember(existingProfile) {
        mutableStateOf(existingProfile?.profileName ?: "My Regular Fit")
    }
    var unit by remember(existingProfile) { mutableStateOf(existingProfile?.unitEnum ?: defaultUnit) }
    var fitPref by remember(existingProfile) { mutableStateOf(existingProfile?.fitPreferenceEnum ?: FitPreference.REGULAR) }

    var bust by remember(existingProfile) { mutableStateOf(initialVal(existingProfile?.bust)) }
    var underbust by remember(existingProfile) { mutableStateOf(initialVal(existingProfile?.underbust)) }
    var waist by remember(existingProfile) { mutableStateOf(initialVal(existingProfile?.waist)) }
    var hip by remember(existingProfile) { mutableStateOf(initialVal(existingProfile?.hip)) }
    var shoulder by remember(existingProfile) { mutableStateOf(initialVal(existingProfile?.shoulder)) }
    var armhole by remember(existingProfile) { mutableStateOf(initialVal(existingProfile?.armhole)) }
    var sleeveLength by remember(existingProfile) { mutableStateOf(initialVal(existingProfile?.sleeveLength)) }
    var bicep by remember(existingProfile) { mutableStateOf(initialVal(existingProfile?.bicep)) }
    var blouseLength by remember(existingProfile) { mutableStateOf(initialVal(existingProfile?.blouseLength)) }
    var dressLength by remember(existingProfile) { mutableStateOf(initialVal(existingProfile?.dressLength)) }
    var frontNeckDepth by remember(existingProfile) { mutableStateOf(initialVal(existingProfile?.frontNeckDepth)) }
    var backNeckDepth by remember(existingProfile) { mutableStateOf(initialVal(existingProfile?.backNeckDepth)) }
    var inseam by remember(existingProfile) { mutableStateOf(initialVal(existingProfile?.inseam)) }
    var notes by remember(existingProfile) { mutableStateOf(existingProfile?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    fun parseMeasure(raw: String, maxVal: Double, label: String): Double? {
        if (raw.isBlank()) return 0.0
        val parsed = raw.trim().toDoubleOrNull()
        if (parsed == null || parsed < 0.0 || parsed > maxVal) {
            validationError = "$label must be between 0 and ${maxVal.toInt()}"
            return null
        }
        return parsed
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingProfile == null) "New Ladies Measurement Profile" else "Update Measurements",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = profileName,
                onValueChange = { if (it.length <= 80) profileName = it },
                label = { Text("Profile Name") },
                placeholder = { Text("e.g., My Regular Fit, Saree Blouse") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_name_input")
            )

            Text("Measurement Unit", style = MaterialTheme.typography.titleSmall)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                MeasurementUnit.entries.forEachIndexed { index, item ->
                    SegmentedButton(
                        selected = unit == item,
                        onClick = { unit = item },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 2)
                    ) {
                        Text(item.label)
                    }
                }
            }

            Text("Fit Preference", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FitPreference.entries.forEach { pref ->
                    FilterChip(
                        selected = fitPref == pref,
                        onClick = { fitPref = pref },
                        label = { Text(pref.label.split(" ").last()) }
                    )
                }
            }

            Text("Upper Body & Silhouette (${unit.shortLabel})", style = MaterialTheme.typography.titleSmall)
            MeasureInputRow("Bust", bust, { bust = it }, "Underbust", underbust, { underbust = it })
            MeasureInputRow("Waist", waist, { waist = it }, "Hip", hip, { hip = it })
            MeasureInputRow("Shoulder", shoulder, { shoulder = it }, "Armhole", armhole, { armhole = it })

            Text("Sleeves & Neckline (${unit.shortLabel})", style = MaterialTheme.typography.titleSmall)
            MeasureInputRow("Sleeve Len", sleeveLength, { sleeveLength = it }, "Bicep", bicep, { bicep = it })
            MeasureInputRow("Front Neck", frontNeckDepth, { frontNeckDepth = it }, "Back Neck", backNeckDepth, { backNeckDepth = it })

            Text("Garment Lengths (${unit.shortLabel})", style = MaterialTheme.typography.titleSmall)
            MeasureInputRow("Blouse Len", blouseLength, { blouseLength = it }, "Dress / Kurti", dressLength, { dressLength = it })
            MeasureInputRow("Inseam", inseam, { inseam = it }, null, "", {})

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 400) notes = it },
                label = { Text("Tailoring Fit Notes (optional)") },
                placeholder = { Text("e.g., Leave 1 in inner seam margin, narrow shoulder") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        validationError = null
                        if (profileName.trim().isEmpty()) {
                            validationError = "Please enter a profile name"
                            return@Button
                        }
                        val vBust = parseMeasure(bust, 300.0, "Bust") ?: return@Button
                        val vUnderbust = parseMeasure(underbust, 300.0, "Underbust") ?: return@Button
                        val vWaist = parseMeasure(waist, 300.0, "Waist") ?: return@Button
                        val vHip = parseMeasure(hip, 300.0, "Hip") ?: return@Button
                        val vShoulder = parseMeasure(shoulder, 200.0, "Shoulder") ?: return@Button
                        val vArmhole = parseMeasure(armhole, 150.0, "Armhole") ?: return@Button
                        val vSleeve = parseMeasure(sleeveLength, 200.0, "Sleeve length") ?: return@Button
                        val vBicep = parseMeasure(bicep, 150.0, "Bicep") ?: return@Button
                        val vBlouse = parseMeasure(blouseLength, 200.0, "Blouse length") ?: return@Button
                        val vDress = parseMeasure(dressLength, 300.0, "Dress length") ?: return@Button
                        val vFrontNeck = parseMeasure(frontNeckDepth, 100.0, "Front neck") ?: return@Button
                        val vBackNeck = parseMeasure(backNeckDepth, 100.0, "Back neck") ?: return@Button
                        val vInseam = parseMeasure(inseam, 250.0, "Inseam") ?: return@Button

                        onSave(
                            profileName.trim(),
                            unit,
                            vBust,
                            vUnderbust,
                            vWaist,
                            vHip,
                            vShoulder,
                            vArmhole,
                            vSleeve,
                            vBicep,
                            vBlouse,
                            vDress,
                            vFrontNeck,
                            vBackNeck,
                            vInseam,
                            fitPref,
                            notes.takeIf { it.isNotBlank() }
                        )
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("save_measurement_profile_button")
                ) {
                    Text(if (existingProfile == null) "Save Measurements" else "Update Profile", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun MeasureInputRow(
    label1: String,
    value1: String,
    onChange1: (String) -> Unit,
    label2: String?,
    value2: String,
    onChange2: (String) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = value1,
            onValueChange = { if (it.length <= 6) onChange1(it) },
            label = { Text(label1) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f)
        )
        if (label2 != null) {
            OutlinedTextField(
                value = value2,
                onValueChange = { if (it.length <= 6) onChange2(it) },
                label = { Text(label2) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
    }
}
