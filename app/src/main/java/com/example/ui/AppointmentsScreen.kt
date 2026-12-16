package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Appointment
import com.example.model.AppointmentStatus
import com.example.model.AppointmentType
import com.example.model.DressDesign
import com.example.model.LadiesDesignCatalog
import com.example.model.MeasurementProfile
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val SHOP_TIME_SLOTS = listOf(
    "10:00 AM",
    "11:30 AM",
    "2:00 PM",
    "4:00 PM",
    "5:30 PM"
)

data class DateOption(
    val isoDate: String,
    val dayShort: String,
    val dateShort: String
)

private fun buildUpcomingDateOptions(days: Int = 14): List<DateOption> {
    val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val dayFmt = SimpleDateFormat("EEE", Locale.US)
    val dateFmt = SimpleDateFormat("MMM d", Locale.US)
    val cal = Calendar.getInstance()
    return (1..days).map {
        cal.add(Calendar.DAY_OF_YEAR, 1)
        val d = cal.time
        DateOption(
            isoDate = isoFmt.format(d),
            dayShort = dayFmt.format(d),
            dateShort = dateFmt.format(d)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentsScreen(
    appointmentsState: UiState<List<Appointment>>,
    measurementsState: UiState<List<MeasurementProfile>>,
    bookingDraft: BookingDraft?,
    isSaving: Boolean,
    onConsumeDraft: () -> Unit,
    onBookAppointment: (
        AppointmentType, String?, String?, String?, String?, String?, String, String, String?, () -> Unit
    ) -> Unit,
    onRescheduleAppointment: (
        String, AppointmentType, String?, String?, String?, String?, String?, String, String, String?, () -> Unit
    ) -> Unit,
    onCancelAppointment: (String) -> Unit,
    onMarkCompleted: (String) -> Unit
) {
    var showUpcoming by remember { mutableStateOf(true) }
    var showBookingSheet by remember { mutableStateOf(false) }
    var editingAppointment by remember { mutableStateOf<Appointment?>(null) }
    var draftDesignForSheet by remember { mutableStateOf<DressDesign?>(null) }
    var draftCustomizationForSheet by remember { mutableStateOf<String?>(null) }
    var cancelTarget by remember { mutableStateOf<Appointment?>(null) }

    LaunchedEffect(bookingDraft) {
        if (bookingDraft != null) {
            editingAppointment = null
            draftDesignForSheet = bookingDraft.design
            draftCustomizationForSheet = bookingDraft.customizationSummary
            showBookingSheet = true
            onConsumeDraft()
        }
    }

    val measurementProfiles = (measurementsState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingAppointment = null
                    draftDesignForSheet = null
                    draftCustomizationForSheet = null
                    showBookingSheet = true
                },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Book Fitting") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("book_appointment_fab")
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (appointmentsState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = appointmentsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                is UiState.Success -> {
                    val allAppointments = appointmentsState.data
                    val activeList = allAppointments.filter { !it.statusEnum.isTerminal }
                    val pastList = allAppointments.filter { it.statusEnum.isTerminal }
                    val displayedList = if (showUpcoming) activeList else pastList
                    val nextAppointment = activeList.firstOrNull()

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
                        if (nextAppointment != null) {
                            item {
                                NextAppointmentHero(appointment = nextAppointment)
                            }
                        }

                        item {
                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SegmentedButton(
                                    selected = showUpcoming,
                                    onClick = { showUpcoming = true },
                                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                    modifier = Modifier.testTag("tab_upcoming_appointments")
                                ) {
                                    Text("Upcoming (${activeList.size})")
                                }
                                SegmentedButton(
                                    selected = !showUpcoming,
                                    onClick = { showUpcoming = false },
                                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                    modifier = Modifier.testTag("tab_past_appointments")
                                ) {
                                    Text("History (${pastList.size})")
                                }
                            }
                        }

                        if (displayedList.isEmpty()) {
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
                                            imageVector = Icons.Filled.CalendarMonth,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = if (showUpcoming) "No upcoming appointments" else "No past or cancelled bookings",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = if (showUpcoming) {
                                                "Book a studio slot for new dress stitching, body measurements, or a trial fitting."
                                            } else {
                                                "Completed fittings and cancelled appointments will appear here."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (showUpcoming) {
                                            Spacer(Modifier.height(16.dp))
                                            Button(
                                                onClick = {
                                                    editingAppointment = null
                                                    draftDesignForSheet = null
                                                    draftCustomizationForSheet = null
                                                    showBookingSheet = true
                                                },
                                                modifier = Modifier.testTag("empty_book_appointment_btn")
                                            ) {
                                                Text("Schedule First Fitting")
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            items(displayedList, key = { it.id }) { appt ->
                                AppointmentCard(
                                    appointment = appt,
                                    onReschedule = {
                                        editingAppointment = appt
                                        draftDesignForSheet = LadiesDesignCatalog.findById(appt.designId)
                                        draftCustomizationForSheet = appt.customizationSummary
                                        showBookingSheet = true
                                    },
                                    onCancel = { cancelTarget = appt },
                                    onMarkCompleted = { onMarkCompleted(appt.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBookingSheet) {
        BookOrEditAppointmentSheet(
            existingAppointment = editingAppointment,
            initialDesign = draftDesignForSheet,
            initialCustomization = draftCustomizationForSheet,
            measurementProfiles = measurementProfiles,
            isSaving = isSaving,
            onDismiss = { showBookingSheet = false },
            onSubmit = { type, designId, designTitle, customSummary, profId, profName, date, slot, notes ->
                val editing = editingAppointment
                if (editing == null) {
                    onBookAppointment(
                        type, designId, designTitle, customSummary, profId, profName, date, slot, notes
                    ) {
                        showBookingSheet = false
                    }
                } else {
                    onRescheduleAppointment(
                        editing.id, type, designId, designTitle, customSummary, profId, profName, date, slot, notes
                    ) {
                        showBookingSheet = false
                    }
                }
            }
        )
    }

    val toCancel = cancelTarget
    if (toCancel != null) {
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            title = { Text("Cancel Appointment?") },
            text = {
                Text("Cancel your ${toCancel.typeEnum.label} on ${toCancel.scheduledDate} at ${toCancel.timeSlot}?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelAppointment(toCancel.id)
                        cancelTarget = null
                    }
                ) {
                    Text("Cancel Booking")
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelTarget = null }) {
                    Text("Keep Slot")
                }
            }
        )
    }
}

@Composable
private fun NextAppointmentHero(appointment: Appointment) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "NEXT ATELIER VISIT",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                StatusPill(status = appointment.statusEnum)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${appointment.scheduledDate} • ${appointment.timeSlot}",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = buildString {
                    append(appointment.typeEnum.label)
                    if (!appointment.designTitle.isNullOrBlank()) {
                        append(" — ${appointment.designTitle}")
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun AppointmentCard(
    appointment: Appointment,
    onReschedule: () -> Unit,
    onCancel: () -> Unit,
    onMarkCompleted: () -> Unit
) {
    val status = appointment.statusEnum
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("appointment_card_${appointment.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appointment.typeEnum.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${appointment.scheduledDate} at ${appointment.timeSlot}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                StatusPill(status = status)
            }

            if (!appointment.designTitle.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Filled.Checkroom,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = appointment.designTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (!appointment.customizationSummary.isNullOrBlank()) {
                            Text(
                                text = appointment.customizationSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (!appointment.measurementProfileName.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Straighten,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Measurement Profile: ${appointment.measurementProfileName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!appointment.notes.isNullOrBlank()) {
                Text(
                    text = "Note: ${appointment.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!status.isTerminal) {
                HorizontalDivider()
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onReschedule,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EditCalendar,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Reschedule")
                    }
                    OutlinedButton(
                        onClick = onMarkCompleted,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Done")
                    }
                    TextButton(onClick = onCancel) {
                        Text("Cancel", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(status: AppointmentStatus) {
    val (bg, fg) = when (status) {
        AppointmentStatus.CONFIRMED -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        AppointmentStatus.IN_STITCHING -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        AppointmentStatus.READY_FOR_TRIAL, AppointmentStatus.COMPLETED ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        AppointmentStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(color = bg, shape = RoundedCornerShape(50)) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BookOrEditAppointmentSheet(
    existingAppointment: Appointment?,
    initialDesign: DressDesign?,
    initialCustomization: String?,
    measurementProfiles: List<MeasurementProfile>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        AppointmentType, String?, String?, String?, String?, String?, String, String, String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateOptions = remember { buildUpcomingDateOptions(14) }

    var selectedType by remember(existingAppointment) {
        mutableStateOf(existingAppointment?.typeEnum ?: AppointmentType.NEW_STITCHING)
    }
    var selectedDesignId by remember(existingAppointment, initialDesign) {
        mutableStateOf(existingAppointment?.designId ?: initialDesign?.id)
    }
    var selectedDesignTitle by remember(existingAppointment, initialDesign) {
        mutableStateOf(existingAppointment?.designTitle ?: initialDesign?.title)
    }
    var customSummary by remember(existingAppointment, initialCustomization) {
        mutableStateOf(existingAppointment?.customizationSummary ?: initialCustomization)
    }
    var selectedProfileId by remember(existingAppointment, measurementProfiles) {
        mutableStateOf(
            existingAppointment?.measurementProfileId ?: measurementProfiles.firstOrNull()?.id
        )
    }
    var selectedDate by remember(existingAppointment) {
        mutableStateOf(
            existingAppointment?.scheduledDate?.takeIf { it.isNotBlank() }
                ?: dateOptions.first().isoDate
        )
    }
    var selectedTimeSlot by remember(existingAppointment) {
        mutableStateOf(
            existingAppointment?.timeSlot?.takeIf { it.isNotBlank() } ?: SHOP_TIME_SLOTS[1]
        )
    }
    var notes by remember(existingAppointment) {
        mutableStateOf(existingAppointment?.notes ?: "")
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (existingAppointment == null) "Book Ladies Tailoring Appointment" else "Reschedule Appointment",
                style = MaterialTheme.typography.headlineSmall
            )

            Text("Appointment Purpose", style = MaterialTheme.typography.titleSmall)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppointmentType.entries.forEach { type ->
                    val isSelected = selectedType == type
                    Surface(
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedType = type }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = type.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Text("Dress Design (Optional)", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedDesignId == null,
                    onClick = {
                        selectedDesignId = null
                        selectedDesignTitle = null
                        customSummary = null
                    },
                    label = { Text("Own / Custom Reference") }
                )
                LadiesDesignCatalog.designs.forEach { design ->
                    FilterChip(
                        selected = selectedDesignId == design.id,
                        onClick = {
                            selectedDesignId = design.id
                            selectedDesignTitle = design.title
                            if (design.id != initialDesign?.id) {
                                customSummary = "${design.defaultFabric} • ${design.defaultNeckline}"
                            }
                        },
                        label = { Text(design.title) }
                    )
                }
            }

            if (measurementProfiles.isNotEmpty()) {
                Text("Link Measurement Profile", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedProfileId == null,
                        onClick = { selectedProfileId = null },
                        label = { Text("Measure at Shop") }
                    )
                    measurementProfiles.forEach { profile ->
                        FilterChip(
                            selected = selectedProfileId == profile.id,
                            onClick = { selectedProfileId = profile.id },
                            label = { Text("${profile.profileName} (${profile.bust}/${profile.waist})") }
                        )
                    }
                }
            }

            Text("Select Date", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                dateOptions.forEach { option ->
                    val isSelected = selectedDate == option.isoDate
                    Surface(
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedDate = option.isoDate }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = option.dayShort,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = option.dateShort,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Text("Preferred Time Slot", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SHOP_TIME_SLOTS.forEach { slot ->
                    FilterChip(
                        selected = selectedTimeSlot == slot,
                        onClick = { selectedTimeSlot = slot },
                        label = { Text(slot) }
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 400) notes = it },
                label = { Text("Special Instructions (optional)") },
                placeholder = { Text("e.g., Bringing silk saree fabric, urgent event date") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("appointment_notes_input")
            )

            Button(
                onClick = {
                    val chosenProfile = measurementProfiles.firstOrNull { it.id == selectedProfileId }
                    onSubmit(
                        selectedType,
                        selectedDesignId,
                        selectedDesignTitle,
                        customSummary,
                        chosenProfile?.id,
                        chosenProfile?.profileName,
                        selectedDate,
                        selectedTimeSlot,
                        notes.takeIf { it.isNotBlank() }
                    )
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_appointment_button")
            ) {
                Text(
                    text = if (existingAppointment == null) "Confirm Appointment" else "Save Updated Slot",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
