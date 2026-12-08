package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BookingType(val label: String, val subtitle: String) {
    WITHIN_CITY("Within City", "Local rentals\n(hourly / daily)"),
    OUT_OF_STATION("Out of Station", "Intercity trips\n(weekend / long drive)")
}

enum class PackageType(val label: String) {
    HOURLY("Hourly"),
    DAILY("Daily"),
    MULTI_DAY("Multi-Day")
}

enum class TripMode(val label: String) {
    ROUND_TRIP("Round Trip"),
    ONE_WAY("One Way")
}

enum class VehicleCategory(val label: String) {
    ALL("All Cars"),
    HATCHBACK("Hatchback"),
    SEDAN("Sedan"),
    SUV("SUV"),
    LUXURY("Luxury"),
    ELECTRIC("Electric"),
    MUV("MUV"),
    SPORTS("Sports")
}

enum class SortOption(val label: String) {
    RECOMMENDED("Recommended"),
    PRICE_LOW_HIGH("Price: Low to High"),
    PRICE_HIGH_LOW("Price: High to Low"),
    HIGHEST_RATED("Highest Rated"),
    MOST_POPULAR("Most Popular")
}

data class VehicleImageMapping(
    @DrawableRes val onboardingRes: Int,
    @DrawableRes val featuredRes: Int,
    @DrawableRes val sideProfileRes: Int,
    @DrawableRes val thumbnailRes: Int,
    val transparentPng: Boolean = false
)

data class Vehicle(
    val id: String,
    val brand: String,
    val model: String,
    val primaryCategory: VehicleCategory,
    val categories: Set<VehicleCategory>,
    val dailyRatePaise: Long,
    val hourlyRatePaise: Long,
    val depositPaise: Long,
    val electric: Boolean,
    val rangeOrMileageLabel: String,
    val rangeOrMileageValue: String,
    val batteryOrEngineLabel: String,
    val batteryOrEngineValue: String,
    val chargingOrFuelLabel: String,
    val chargingOrFuelValue: String,
    val transmission: String,
    val seats: Int,
    val luggageBags: Int,
    val rating: Double,
    val reviewCount: Int,
    val withinCityEligible: Boolean,
    val outstationEligible: Boolean,
    val oneWayEligible: Boolean,
    val availableCities: Set<String>,
    val availableNow: Boolean,
    val featured: Boolean,
    val images: VehicleImageMapping,
    val highlightTag: String
) {
    val fullName: String get() = "$brand $model"
}

data class RentalAddon(
    val id: String,
    val name: String,
    val description: String,
    val pricePaise: Long
)

data class TripSearchConfig(
    val bookingType: BookingType = BookingType.WITHIN_CITY,
    val packageType: PackageType = PackageType.DAILY,
    val tripMode: TripMode = TripMode.ROUND_TRIP,
    val pickupCity: String = "Bengaluru",
    val pickupHub: String = "Indiranagar Hub",
    val returnLocation: String = "Bengaluru · Indiranagar Hub",
    val destinationCity: String = "Coorg",
    val pickupDateLabel: String = "Apr 25, Thu · 10:00 AM",
    val returnDateLabel: String = "Apr 28, Sun · 10:00 AM",
    val durationDays: Int = 3,
    val durationHours: Int = 72,
    val selectedKmPackage: Int = 450,
    val estimatedOutstationKm: Int = 520
)

data class FareBreakdown(
    val baseFarePaise: Long,
    val addonsPaise: Long,
    val oneWayFeePaise: Long,
    val taxPaise: Long,
    val depositPaise: Long,
    val totalPaise: Long,
    val includedKm: Int,
    val extraKmRatePaise: Long
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

// --- Firestore Persisted Models (Strict 1:1 parity with firestore.rules) ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Driver",
    val email: String = "",
    val phone: String = "",
    val defaultCity: String = "Bengaluru",
    val preferredLanguage: String = "English",
    val preferredCategory: String = "",
    val verificationStatus: String = "NOT_SUBMITTED",
    val licenseNumber: String = "",
    val licenseExpiry: String = "",
    val onboardingCompleted: Boolean = false,
    val novaVoiceReplies: Boolean = true,
    val novaAutoNavigate: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookingRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookingRef: String = "",
    val vehicleId: String = "",
    val vehicleName: String = "",
    val vehicleBrand: String = "",
    val vehicleCategory: String = "",
    val bookingType: String = "WITHIN_CITY",
    val packageType: String = "DAILY",
    val tripMode: String = "ROUND_TRIP",
    val pickupLocation: String = "",
    val returnLocation: String = "",
    val destinationCity: String = "",
    val pickupDateLabel: String = "",
    val returnDateLabel: String = "",
    val durationHours: Long = 24L,
    val includedKm: Long = 150L,
    val baseFarePaise: Long = 0L,
    val addonsPaise: Long = 0L,
    val taxPaise: Long = 0L,
    val depositPaise: Long = 0L,
    val totalPaise: Long = 0L,
    val addonsSummary: String = "",
    val paymentMethod: String = "TEST_UPI",
    val paymentStatus: String = "PAID_TEST",
    val status: String = "CONFIRMED",
    val inspectionCompleted: Boolean = false,
    val inspectionNotes: String = "",
    val odometerReading: Long = 0L,
    val fuelOrBatteryPct: Long = 100L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WishlistRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val vehicleId: String = "",
    val vehicleName: String = "",
    val dailyRatePaise: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReminderRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val scheduledLabel: String = "",
    val relatedBookingId: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
