package com.example.data

import android.content.Context
import com.example.R
import com.example.model.Appointment
import com.example.model.AppointmentStatus
import com.example.model.AppointmentType
import com.example.model.DesignCategory
import com.example.model.FitPreference
import com.example.model.MeasurementProfile
import com.example.model.MeasurementUnit
import com.example.model.SavedDesign
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TailoringRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google before accessing your tailoring records.")
        }
        return uid
    }

    fun observeSavedDesigns(userId: String): Flow<List<SavedDesign>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in account changed." }
        val path = "users/$uid/savedDesigns"
        emitAll(
            db.collection("users").document(uid).collection("savedDesigns")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedDesign::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAppointments(userId: String): Flow<List<Appointment>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in account changed." }
        val path = "users/$uid/appointments"
        emitAll(
            db.collection("users").document(uid).collection("appointments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Appointment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<Appointment> { it.scheduledDate }.thenBy { it.timeSlot })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMeasurementProfiles(userId: String): Flow<List<MeasurementProfile>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in account changed." }
        val path = "users/$uid/measurementProfiles"
        emitAll(
            db.collection("users").document(uid).collection("measurementProfiles")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MeasurementProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveOrUpdateDesign(
        designId: String,
        designTitle: String,
        category: DesignCategory,
        fabricChoice: String,
        neckline: String,
        sleeveStyle: String,
        notes: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savedDesigns/$designId"
        return try {
            val uid = requireUserId()
            require(designId.isNotBlank() && designId.length <= 64) { "Invalid design ID" }
            require(designTitle.isNotBlank() && designTitle.length <= 100) { "Invalid design title" }
            require(fabricChoice.isNotBlank() && fabricChoice.length <= 60) { "Fabric choice required" }
            require(neckline.isNotBlank() && neckline.length <= 60) { "Neckline required" }
            require(sleeveStyle.isNotBlank() && sleeveStyle.length <= 60) { "Sleeve style required" }
            val trimmedNotes = notes?.trim()?.take(300)?.takeIf { it.isNotEmpty() }

            val docRef = db.collection("users").document(uid)
                .collection("savedDesigns").document(designId)
            docPath = docRef.path

            val exists = docRef.get().await().exists()
            if (exists) {
                val updatePayload = mutableMapOf<String, Any>(
                    "designTitle" to designTitle.trim().take(100),
                    "category" to category.name,
                    "fabricChoice" to fabricChoice.trim().take(60),
                    "neckline" to neckline.trim().take(60),
                    "sleeveStyle" to sleeveStyle.trim().take(60),
                    "notes" to (trimmedNotes ?: FieldValue.delete()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf<String, Any?>(
                    "userId" to uid,
                    "designId" to designId.trim().take(64),
                    "designTitle" to designTitle.trim().take(100),
                    "category" to category.name,
                    "fabricChoice" to fabricChoice.trim().take(60),
                    "neckline" to neckline.trim().take(60),
                    "sleeveStyle" to sleeveStyle.trim().take(60),
                    "notes" to trimmedNotes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeSavedDesign(designId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savedDesigns/$designId"
        return try {
            val uid = requireUserId()
            require(designId.isNotBlank()) { "Invalid design ID" }
            val docRef = db.collection("users").document(uid)
                .collection("savedDesigns").document(designId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun bookAppointment(
        appointmentType: AppointmentType,
        designId: String?,
        designTitle: String?,
        customizationSummary: String?,
        measurementProfileId: String?,
        measurementProfileName: String?,
        scheduledDate: String,
        timeSlot: String,
        notes: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments"
        return try {
            val uid = requireUserId()
            require(scheduledDate.trim().length in 8..20) { "Please select an appointment date" }
            require(timeSlot.trim().length in 3..30) { "Please select a time slot" }

            val docRef = db.collection("users").document(uid)
                .collection("appointments").document()
            docPath = docRef.path

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "appointmentType" to appointmentType.name,
                "designId" to designId?.trim()?.take(64)?.takeIf { it.isNotEmpty() },
                "designTitle" to designTitle?.trim()?.take(100)?.takeIf { it.isNotEmpty() },
                "customizationSummary" to customizationSummary?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
                "measurementProfileId" to measurementProfileId?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
                "measurementProfileName" to measurementProfileName?.trim()?.take(80)?.takeIf { it.isNotEmpty() },
                "scheduledDate" to scheduledDate.trim().take(20),
                "timeSlot" to timeSlot.trim().take(30),
                "status" to AppointmentStatus.CONFIRMED.name,
                "notes" to notes?.trim()?.take(400)?.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun rescheduleAppointment(
        appointmentId: String,
        appointmentType: AppointmentType,
        designId: String?,
        designTitle: String?,
        customizationSummary: String?,
        measurementProfileId: String?,
        measurementProfileName: String?,
        scheduledDate: String,
        timeSlot: String,
        notes: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments/$appointmentId"
        return try {
            val uid = requireUserId()
            require(appointmentId.isNotBlank()) { "Invalid appointment ID" }
            require(scheduledDate.trim().length in 8..20) { "Please select an appointment date" }
            require(timeSlot.trim().length in 3..30) { "Please select a time slot" }

            val docRef = db.collection("users").document(uid)
                .collection("appointments").document(appointmentId)
            docPath = docRef.path

            val payload = mapOf<String, Any>(
                "appointmentType" to appointmentType.name,
                "designId" to (designId?.trim()?.take(64)?.takeIf { it.isNotEmpty() } ?: FieldValue.delete()),
                "designTitle" to (designTitle?.trim()?.take(100)?.takeIf { it.isNotEmpty() } ?: FieldValue.delete()),
                "customizationSummary" to (customizationSummary?.trim()?.take(200)?.takeIf { it.isNotEmpty() } ?: FieldValue.delete()),
                "measurementProfileId" to (measurementProfileId?.trim()?.take(128)?.takeIf { it.isNotEmpty() } ?: FieldValue.delete()),
                "measurementProfileName" to (measurementProfileName?.trim()?.take(80)?.takeIf { it.isNotEmpty() } ?: FieldValue.delete()),
                "scheduledDate" to scheduledDate.trim().take(20),
                "timeSlot" to timeSlot.trim().take(30),
                "notes" to (notes?.trim()?.take(400)?.takeIf { it.isNotEmpty() } ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAppointmentStatus(
        appointmentId: String,
        newStatus: AppointmentStatus
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments/$appointmentId"
        return try {
            val uid = requireUserId()
            require(appointmentId.isNotBlank()) { "Invalid appointment ID" }
            require(newStatus == AppointmentStatus.CANCELLED || newStatus == AppointmentStatus.COMPLETED) {
                "Unsupported status transition"
            }

            val docRef = db.collection("users").document(uid)
                .collection("appointments").document(appointmentId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveMeasurementProfile(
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
        notes: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/measurementProfiles"
        return try {
            val uid = requireUserId()
            val cleanName = profileName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Please enter a profile name (e.g., My Regular Fit)" }
            require(bust in 0.0..300.0 && underbust in 0.0..300.0 && waist in 0.0..300.0 && hip in 0.0..300.0) {
                "Body measurements must be between 0 and 300"
            }
            require(shoulder in 0.0..200.0 && armhole in 0.0..150.0 && sleeveLength in 0.0..200.0 && bicep in 0.0..150.0) {
                "Sleeve and shoulder measurements are out of valid range"
            }
            require(blouseLength in 0.0..200.0 && dressLength in 0.0..300.0 && frontNeckDepth in 0.0..100.0 && backNeckDepth in 0.0..100.0 && inseam in 0.0..250.0) {
                "Length and neckline measurements are out of valid range"
            }

            val trimmedNotes = notes?.trim()?.take(400)?.takeIf { it.isNotEmpty() }
            val colRef = db.collection("users").document(uid).collection("measurementProfiles")

            if (profileId.isNullOrBlank()) {
                val docRef = colRef.document()
                docPath = docRef.path
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "profileName" to cleanName,
                    "unit" to unit.name,
                    "bust" to bust,
                    "underbust" to underbust,
                    "waist" to waist,
                    "hip" to hip,
                    "shoulder" to shoulder,
                    "armhole" to armhole,
                    "sleeveLength" to sleeveLength,
                    "bicep" to bicep,
                    "blouseLength" to blouseLength,
                    "dressLength" to dressLength,
                    "frontNeckDepth" to frontNeckDepth,
                    "backNeckDepth" to backNeckDepth,
                    "inseam" to inseam,
                    "fitPreference" to fitPreference.name,
                    "notes" to trimmedNotes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val docRef = colRef.document(profileId)
                docPath = docRef.path
                val payload = mapOf<String, Any>(
                    "profileName" to cleanName,
                    "unit" to unit.name,
                    "bust" to bust,
                    "underbust" to underbust,
                    "waist" to waist,
                    "hip" to hip,
                    "shoulder" to shoulder,
                    "armhole" to armhole,
                    "sleeveLength" to sleeveLength,
                    "bicep" to bicep,
                    "blouseLength" to blouseLength,
                    "dressLength" to dressLength,
                    "frontNeckDepth" to frontNeckDepth,
                    "backNeckDepth" to backNeckDepth,
                    "inseam" to inseam,
                    "fitPreference" to fitPreference.name,
                    "notes" to (trimmedNotes ?: FieldValue.delete()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (profileId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMeasurementProfile(profileId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/measurementProfiles/$profileId"
        return try {
            val uid = requireUserId()
            require(profileId.isNotBlank()) { "Invalid profile ID" }
            val docRef = db.collection("users").document(uid)
                .collection("measurementProfiles").document(profileId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
