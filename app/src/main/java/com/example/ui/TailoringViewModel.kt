package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.TailoringRepository
import com.example.model.Appointment
import com.example.model.AppointmentStatus
import com.example.model.AppointmentType
import com.example.model.DressDesign
import com.example.model.FitPreference
import com.example.model.MeasurementProfile
import com.example.model.MeasurementUnit
import com.example.model.SavedDesign
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class BookingDraft(
    val design: DressDesign? = null,
    val customizationSummary: String? = null
)

class TailoringViewModel(
    private val repository: TailoringRepository,
    private val currentUserId: String
) : ViewModel() {

    val savedDesignsState: StateFlow<UiState<List<SavedDesign>>> =
        repository.observeSavedDesigns(currentUserId)
            .map<List<SavedDesign>, UiState<List<SavedDesign>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing saved designs", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load saved designs"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val appointmentsState: StateFlow<UiState<List<Appointment>>> =
        repository.observeAppointments(currentUserId)
            .map<List<Appointment>, UiState<List<Appointment>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing appointments", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load appointments"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val measurementsState: StateFlow<UiState<List<MeasurementProfile>>> =
        repository.observeMeasurementProfiles(currentUserId)
            .map<List<MeasurementProfile>, UiState<List<MeasurementProfile>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing measurement profiles", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load measurements"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _bookingDraft = MutableStateFlow<BookingDraft?>(null)
    val bookingDraft: StateFlow<BookingDraft?> = _bookingDraft.asStateFlow()

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val feedback: SharedFlow<String> = _feedback.asSharedFlow()

    fun startBookingForDesign(design: DressDesign, customizationSummary: String?) {
        _bookingDraft.value = BookingDraft(
            design = design,
            customizationSummary = customizationSummary
        )
    }

    fun clearBookingDraft() {
        _bookingDraft.value = null
    }

    fun toggleQuickSaveDesign(design: DressDesign, existingSaved: SavedDesign?) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (existingSaved != null) {
                repository.removeSavedDesign(design.id)
            } else {
                repository.saveOrUpdateDesign(
                    designId = design.id,
                    designTitle = design.title,
                    category = design.category,
                    fabricChoice = design.defaultFabric,
                    neckline = design.defaultNeckline,
                    sleeveStyle = design.defaultSleeve,
                    notes = null
                )
            }
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    val msg = if (existingSaved != null) {
                        "Removed ${design.title} from saved designs"
                    } else {
                        "Saved ${design.title} to your atelier board"
                    }
                    _feedback.tryEmit(msg)
                },
                onFailure = { err ->
                    _feedback.tryEmit(err.localizedMessage ?: "Could not update saved design")
                }
            )
        }
    }

    fun saveCustomizedDesign(
        design: DressDesign,
        fabricChoice: String,
        neckline: String,
        sleeveStyle: String,
        notes: String?,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveOrUpdateDesign(
                designId = design.id,
                designTitle = design.title,
                category = design.category,
                fabricChoice = fabricChoice,
                neckline = neckline,
                sleeveStyle = sleeveStyle,
                notes = notes
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _feedback.tryEmit("Customization saved for ${design.title}")
                    onSaved()
                },
                onFailure = { err ->
                    _feedback.tryEmit(err.localizedMessage ?: "Could not save design customization")
                }
            )
        }
    }

    fun bookAppointment(
        appointmentType: AppointmentType,
        designId: String?,
        designTitle: String?,
        customizationSummary: String?,
        measurementProfileId: String?,
        measurementProfileName: String?,
        scheduledDate: String,
        timeSlot: String,
        notes: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.bookAppointment(
                appointmentType = appointmentType,
                designId = designId,
                designTitle = designTitle,
                customizationSummary = customizationSummary,
                measurementProfileId = measurementProfileId,
                measurementProfileName = measurementProfileName,
                scheduledDate = scheduledDate,
                timeSlot = timeSlot,
                notes = notes
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _feedback.tryEmit("Appointment confirmed for $scheduledDate at $timeSlot")
                    onSuccess()
                },
                onFailure = { err ->
                    _feedback.tryEmit(err.localizedMessage ?: "Could not book appointment")
                }
            )
        }
    }

    fun rescheduleAppointment(
        appointmentId: String,
        appointmentType: AppointmentType,
        designId: String?,
        designTitle: String?,
        customizationSummary: String?,
        measurementProfileId: String?,
        measurementProfileName: String?,
        scheduledDate: String,
        timeSlot: String,
        notes: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.rescheduleAppointment(
                appointmentId = appointmentId,
                appointmentType = appointmentType,
                designId = designId,
                designTitle = designTitle,
                customizationSummary = customizationSummary,
                measurementProfileId = measurementProfileId,
                measurementProfileName = measurementProfileName,
                scheduledDate = scheduledDate,
                timeSlot = timeSlot,
                notes = notes
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _feedback.tryEmit("Appointment updated to $scheduledDate at $timeSlot")
                    onSuccess()
                },
                onFailure = { err ->
                    _feedback.tryEmit(err.localizedMessage ?: "Could not update appointment")
                }
            )
        }
    }

    fun cancelAppointment(appointmentId: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateAppointmentStatus(appointmentId, AppointmentStatus.CANCELLED)
            _isSaving.value = false
            result.fold(
                onSuccess = { _feedback.tryEmit("Appointment cancelled") },
                onFailure = { err -> _feedback.tryEmit(err.localizedMessage ?: "Could not cancel appointment") }
            )
        }
    }

    fun markAppointmentCompleted(appointmentId: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateAppointmentStatus(appointmentId, AppointmentStatus.COMPLETED)
            _isSaving.value = false
            result.fold(
                onSuccess = { _feedback.tryEmit("Marked fitting as completed") },
                onFailure = { err -> _feedback.tryEmit(err.localizedMessage ?: "Could not complete appointment") }
            )
        }
    }

    fun saveMeasurementProfile(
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
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveMeasurementProfile(
                profileId = profileId,
                profileName = profileName,
                unit = unit,
                bust = bust,
                underbust = underbust,
                waist = waist,
                hip = hip,
                shoulder = shoulder,
                armhole = armhole,
                sleeveLength = sleeveLength,
                bicep = bicep,
                blouseLength = blouseLength,
                dressLength = dressLength,
                frontNeckDepth = frontNeckDepth,
                backNeckDepth = backNeckDepth,
                inseam = inseam,
                fitPreference = fitPreference,
                notes = notes
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    val action = if (profileId.isNullOrBlank()) "saved" else "updated"
                    _feedback.tryEmit("Measurements $action for $profileName")
                    onSuccess()
                },
                onFailure = { err ->
                    _feedback.tryEmit(err.localizedMessage ?: "Could not save measurements")
                }
            )
        }
    }

    fun deleteMeasurementProfile(profileId: String, profileName: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteMeasurementProfile(profileId)
            _isSaving.value = false
            result.fold(
                onSuccess = { _feedback.tryEmit("Deleted measurement profile $profileName") },
                onFailure = { err -> _feedback.tryEmit(err.localizedMessage ?: "Could not delete profile") }
            )
        }
    }

    private companion object {
        const val TAG = "TailoringVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
