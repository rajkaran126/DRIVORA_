package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.BookingRecord
import com.example.model.ReminderRecord
import com.example.model.UserProfile
import com.example.model.WishlistRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class DrivoraRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    // --- User Profile ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user profile write." }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Driver" }.take(80)
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.trim().take(160).ifBlank { null },
                    "defaultCity" to "Bengaluru",
                    "preferredLanguage" to "English",
                    "verificationStatus" to "NOT_SUBMITTED",
                    "onboardingCompleted" to false,
                    "novaVoiceReplies" to true,
                    "novaAutoNavigate" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        userId: String,
        onboardingCompleted: Boolean? = null,
        defaultCity: String? = null,
        preferredLanguage: String? = null,
        novaVoiceReplies: Boolean? = null,
        novaAutoNavigate: Boolean? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            onboardingCompleted?.let { updates["onboardingCompleted"] = it }
            defaultCity?.trim()?.take(60)?.takeIf { it.isNotEmpty() }?.let { updates["defaultCity"] = it }
            preferredLanguage?.takeIf { it in listOf("English", "Hindi", "Kannada") }?.let {
                updates["preferredLanguage"] = it
            }
            novaVoiceReplies?.let { updates["novaVoiceReplies"] = it }
            novaAutoNavigate?.let { updates["novaAutoNavigate"] = it }

            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitDriverVerification(
        userId: String,
        licenseNumber: String,
        licenseExpiry: String,
        phone: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanLicense = licenseNumber.trim().uppercase().take(40)
            val cleanExpiry = licenseExpiry.trim().take(30)
            val cleanPhone = phone.trim().take(30)
            require(cleanLicense.length >= 6) { "Enter a valid Indian driving licence number." }
            require(cleanExpiry.length >= 4) { "Enter a valid licence expiry date." }

            val updates = mapOf<String, Any?>(
                "verificationStatus" to "PENDING",
                "licenseNumber" to cleanLicense,
                "licenseExpiry" to cleanExpiry,
                "phone" to cleanPhone.ifBlank { null },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Bookings ---

    fun observeBookings(userId: String): Flow<List<BookingRecord>> = flow {
        val path = "users/$userId/bookings"
        emitAll(
            db.collection("users").document(userId).collection("bookings")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BookingRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun createBooking(userId: String, booking: BookingRecord): Result<String> {
        val bookingId = "bk_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$userId/bookings/$bookingId"
        return try {
            val uid = requireUserId()
            check(uid == userId)

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "bookingRef" to booking.bookingRef.take(32),
                "vehicleId" to booking.vehicleId.take(64),
                "vehicleName" to booking.vehicleName.take(80),
                "vehicleBrand" to booking.vehicleBrand.take(40),
                "vehicleCategory" to booking.vehicleCategory.take(40),
                "bookingType" to booking.bookingType,
                "packageType" to booking.packageType,
                "tripMode" to booking.tripMode,
                "pickupLocation" to booking.pickupLocation.take(120),
                "returnLocation" to booking.returnLocation.take(120),
                "destinationCity" to booking.destinationCity.trim().take(80).ifBlank { null },
                "pickupDateLabel" to booking.pickupDateLabel.take(60),
                "returnDateLabel" to booking.returnDateLabel.take(60),
                "durationHours" to booking.durationHours.coerceIn(1L, 720L),
                "includedKm" to booking.includedKm.coerceIn(10L, 20000L),
                "baseFarePaise" to booking.baseFarePaise.coerceAtLeast(0L),
                "addonsPaise" to booking.addonsPaise.coerceAtLeast(0L),
                "taxPaise" to booking.taxPaise.coerceAtLeast(0L),
                "depositPaise" to booking.depositPaise.coerceAtLeast(0L),
                "totalPaise" to booking.totalPaise.coerceAtLeast(0L),
                "addonsSummary" to booking.addonsSummary.trim().take(300).ifBlank { null },
                "paymentMethod" to booking.paymentMethod.take(40),
                "paymentStatus" to "PAID_TEST",
                "status" to "CONFIRMED",
                "inspectionCompleted" to false,
                "odometerReading" to booking.odometerReading.coerceIn(0L, 1000000L),
                "fuelOrBatteryPct" to booking.fuelOrBatteryPct.coerceIn(0L, 100L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("users").document(uid)
                .collection("bookings").document(bookingId)
                .set(payload)
                .await()
            Result.success(bookingId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelBooking(userId: String, bookingId: String): Result<Unit> {
        val path = "users/$userId/bookings/$bookingId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(bookingId.isNotBlank())
            db.collection("users").document(uid)
                .collection("bookings").document(bookingId)
                .update(
                    mapOf(
                        "status" to "CANCELLED",
                        "paymentStatus" to "REFUNDED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun extendBookingByOneDay(
        userId: String,
        booking: BookingRecord,
        additionalBasePaise: Long
    ): Result<Unit> {
        val path = "users/$userId/bookings/${booking.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(booking.id.isNotBlank())
            val newDuration = (booking.durationHours + 24L).coerceAtMost(720L)
            val newIncludedKm = (booking.includedKm + 150L).coerceAtMost(20000L)
            val newBase = booking.baseFarePaise + additionalBasePaise
            val newTax = ((newBase + booking.addonsPaise) * 0.18).toLong()
            val newTotal = newBase + booking.addonsPaise + newTax + booking.depositPaise
            val newReturnLabel = "${booking.returnDateLabel} (+1d)"

            db.collection("users").document(uid)
                .collection("bookings").document(booking.id)
                .update(
                    mapOf(
                        "returnDateLabel" to newReturnLabel.take(60),
                        "durationHours" to newDuration,
                        "includedKm" to newIncludedKm,
                        "baseFarePaise" to newBase,
                        "taxPaise" to newTax,
                        "totalPaise" to newTotal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitVehicleInspection(
        userId: String,
        bookingId: String,
        odometer: Long,
        fuelOrBatteryPct: Long,
        notes: String,
        activateTrip: Boolean
    ): Result<Unit> {
        val path = "users/$userId/bookings/$bookingId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(bookingId.isNotBlank())
            val updates = mapOf<String, Any?>(
                "inspectionCompleted" to true,
                "inspectionNotes" to notes.trim().take(500).ifBlank { "No exterior scratches or dents observed." },
                "odometerReading" to odometer.coerceIn(0L, 1000000L),
                "fuelOrBatteryPct" to fuelOrBatteryPct.coerceIn(0L, 100L),
                "status" to if (activateTrip) "ACTIVE" else "CONFIRMED",
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("users").document(uid)
                .collection("bookings").document(bookingId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeActiveBooking(userId: String, bookingId: String): Result<Unit> {
        val path = "users/$userId/bookings/$bookingId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid)
                .collection("bookings").document(bookingId)
                .update(
                    mapOf(
                        "status" to "COMPLETED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Wishlist ---

    fun observeWishlist(userId: String): Flow<List<WishlistRecord>> = flow {
        val path = "users/$userId/wishlist"
        emitAll(
            db.collection("users").document(userId).collection("wishlist")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WishlistRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun toggleWishlist(
        userId: String,
        vehicleId: String,
        vehicleName: String,
        dailyRatePaise: Long,
        currentlySaved: Boolean
    ): Result<Boolean> {
        val path = "users/$userId/wishlist/$vehicleId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid)
                .collection("wishlist").document(vehicleId)
            if (currentlySaved) {
                docRef.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "vehicleId" to vehicleId.take(64),
                    "vehicleName" to vehicleName.take(80),
                    "dailyRatePaise" to dailyRatePaise.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (currentlySaved) OperationType.DELETE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Reminders ---

    fun observeReminders(userId: String): Flow<List<ReminderRecord>> = flow {
        val path = "users/$userId/reminders"
        emitAll(
            db.collection("users").document(userId).collection("reminders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReminderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addReminder(
        userId: String,
        title: String,
        scheduledLabel: String,
        relatedBookingId: String? = null
    ): Result<Unit> {
        val remId = "rem_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$userId/reminders/$remId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanTitle = title.trim().take(160)
            val cleanLabel = scheduledLabel.trim().ifBlank { "Upcoming trip" }.take(80)
            require(cleanTitle.isNotEmpty()) { "Reminder title cannot be empty." }

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "title" to cleanTitle,
                "scheduledLabel" to cleanLabel,
                "relatedBookingId" to relatedBookingId?.trim()?.take(64)?.ifBlank { null },
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("users").document(uid)
                .collection("reminders").document(remId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(userId: String, reminderId: String): Result<Unit> {
        val path = "users/$userId/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid)
                .collection("reminders").document(reminderId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
