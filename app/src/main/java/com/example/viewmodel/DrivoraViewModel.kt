package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.NovaActionPlan
import com.example.ai.NovaOrchestrator
import com.example.data.DrivoraRepository
import com.example.data.VehicleCatalog
import com.example.model.BookingRecord
import com.example.model.BookingType
import com.example.model.PackageType
import com.example.model.ReminderRecord
import com.example.model.SortOption
import com.example.model.TripMode
import com.example.model.TripSearchConfig
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.Vehicle
import com.example.model.VehicleCategory
import com.example.model.WishlistRecord
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val TAG = "DrivoraViewModel"
private const val STOP_TIMEOUT_MS = 5000L

enum class DrivoraDestination {
    ONBOARDING,
    HOME,
    EXPLORE,
    VEHICLE_DETAILS,
    COMPARE,
    CHECKOUT,
    BOOKING_CONFIRMATION,
    MY_RENTALS,
    PROFILE
}

enum class NovaStatus(val label: String) {
    IDLE("Ready"),
    LISTENING("Listening"),
    UNDERSTANDING("Understanding"),
    EXECUTING("Executing"),
    AWAITING_CONFIRMATION("Awaiting Confirmation"),
    SPEAKING("Speaking"),
    COMPLETED("Completed"),
    ERROR("Attention")
}

data class NovaMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val recommendedVehicles: List<Vehicle> = emptyList(),
    val actionBadge: String? = null
)

data class PendingConfirmation(
    val title: String,
    val description: String,
    val bookingIdToCancel: String? = null
)

data class ExploreFilters(
    val searchQuery: String = "",
    val selectedCategory: VehicleCategory = VehicleCategory.ALL,
    val maxPriceRupees: Int = 15000,
    val minSeats: Int = 2,
    val electricOnly: Boolean = false,
    val sortOption: SortOption = SortOption.RECOMMENDED
)

data class NovaUiState(
    val visible: Boolean = false,
    val status: NovaStatus = NovaStatus.IDLE,
    val liveTranscript: String = "",
    val messages: List<NovaMessage> = listOf(
        NovaMessage(
            id = "welcome",
            fromUser = false,
            text = "Hi, I'm NOVA. Ask me to find an electric car, compare Tesla Model 3, switch to Out of Station, or set a trip reminder.",
            recommendedVehicles = listOf(VehicleCatalog.teslaModel3())
        )
    ),
    val pendingConfirmation: PendingConfirmation? = null,
    val pendingSpeechText: String? = null,
    val errorMessage: String? = null
)

class DrivoraViewModel(
    private val repository: DrivoraRepository,
    private val novaOrchestrator: NovaOrchestrator,
    private val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String
) : ViewModel() {

    private val _currentScreen = MutableStateFlow(DrivoraDestination.ONBOARDING)
    val currentScreen: StateFlow<DrivoraDestination> = _currentScreen.asStateFlow()

    private val _backStack = MutableStateFlow<List<DrivoraDestination>>(emptyList())

    private val _tripConfig = MutableStateFlow(TripSearchConfig())
    val tripConfig: StateFlow<TripSearchConfig> = _tripConfig.asStateFlow()

    private val _filters = MutableStateFlow(ExploreFilters())
    val filters: StateFlow<ExploreFilters> = _filters.asStateFlow()

    private val _selectedVehicleId = MutableStateFlow("tesla_model_3")
    val selectedVehicleId: StateFlow<String> = _selectedVehicleId.asStateFlow()

    private val _startIn360Mode = MutableStateFlow(false)
    val startIn360Mode: StateFlow<Boolean> = _startIn360Mode.asStateFlow()

    private val _compareLeftId = MutableStateFlow("tesla_model_3")
    val compareLeftId: StateFlow<String> = _compareLeftId.asStateFlow()

    private val _compareRightId = MutableStateFlow("hyundai_ioniq_5")
    val compareRightId: StateFlow<String> = _compareRightId.asStateFlow()

    private val _selectedAddonIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedAddonIds: StateFlow<Set<String>> = _selectedAddonIds.asStateFlow()

    private val _lastConfirmedBooking = MutableStateFlow<BookingRecord?>(null)
    val lastConfirmedBooking: StateFlow<BookingRecord?> = _lastConfirmedBooking.asStateFlow()

    private val _actionBanner = MutableStateFlow<String?>(null)
    val actionBanner: StateFlow<String?> = _actionBanner.asStateFlow()

    private val _isSubmittingBooking = MutableStateFlow(false)
    val isSubmittingBooking: StateFlow<Boolean> = _isSubmittingBooking.asStateFlow()

    private val _novaState = MutableStateFlow(NovaUiState())
    val novaState: StateFlow<NovaUiState> = _novaState.asStateFlow()

    private val _navigationIntentCity = MutableStateFlow<String?>(null)
    val navigationIntentCity: StateFlow<String?> = _navigationIntentCity.asStateFlow()

    private var hasInitializedOnboardingGate = false

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { profile ->
            if (!hasInitializedOnboardingGate && profile != null) {
                hasInitializedOnboardingGate = true
                if (profile.onboardingCompleted && _currentScreen.value == DrivoraDestination.ONBOARDING) {
                    _currentScreen.value = DrivoraDestination.HOME
                }
                if (profile.defaultCity.isNotBlank()) {
                    _tripConfig.update { it.copy(pickupCity = profile.defaultCity) }
                }
            }
            UiState.Success(profile)
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Profile observation failed", root)
            emit(UiState.Error(root.message ?: "Unable to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val bookingsState: StateFlow<UiState<List<BookingRecord>>> = repository.observeBookings(currentUserId)
        .map<List<BookingRecord>, UiState<List<BookingRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Bookings observation failed", root)
            emit(UiState.Error(root.message ?: "Unable to load rentals"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val wishlistState: StateFlow<UiState<List<WishlistRecord>>> = repository.observeWishlist(currentUserId)
        .map<List<WishlistRecord>, UiState<List<WishlistRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Wishlist observation failed", root)
            emit(UiState.Error(root.message ?: "Unable to load wishlist"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val remindersState: StateFlow<UiState<List<ReminderRecord>>> = repository.observeReminders(currentUserId)
        .map<List<ReminderRecord>, UiState<List<ReminderRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Reminders observation failed", root)
            emit(UiState.Error(root.message ?: "Unable to load reminders"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val filteredVehicles: StateFlow<List<Vehicle>> = combine(_tripConfig, _filters) { trip, filter ->
        VehicleCatalog.vehicles.filter { v ->
            val bookingEligible = when (trip.bookingType) {
                BookingType.WITHIN_CITY -> v.withinCityEligible
                BookingType.OUT_OF_STATION -> v.outstationEligible &&
                    (trip.tripMode == TripMode.ROUND_TRIP || v.oneWayEligible)
            }
            val categoryMatch = filter.selectedCategory == VehicleCategory.ALL ||
                filter.selectedCategory in v.categories
            val queryMatch = filter.searchQuery.isBlank() ||
                v.fullName.contains(filter.searchQuery, ignoreCase = true) ||
                v.primaryCategory.label.contains(filter.searchQuery, ignoreCase = true) ||
                v.chargingOrFuelValue.contains(filter.searchQuery, ignoreCase = true)
            val priceMatch = (v.dailyRatePaise / 100L) <= filter.maxPriceRupees
            val seatsMatch = v.seats >= filter.minSeats
            val evMatch = !filter.electricOnly || v.electric

            bookingEligible && categoryMatch && queryMatch && priceMatch && seatsMatch && evMatch
        }.let { list ->
            when (filter.sortOption) {
                SortOption.RECOMMENDED -> list.sortedWith(
                    compareByDescending<Vehicle> { it.id == "tesla_model_3" }
                        .thenByDescending { it.featured }
                        .thenByDescending { it.rating }
                )
                SortOption.PRICE_LOW_HIGH -> list.sortedBy { it.dailyRatePaise }
                SortOption.PRICE_HIGH_LOW -> list.sortedByDescending { it.dailyRatePaise }
                SortOption.HIGHEST_RATED -> list.sortedByDescending { it.rating }
                SortOption.MOST_POPULAR -> list.sortedByDescending { it.reviewCount }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), VehicleCatalog.vehicles)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                userId = currentUserId,
                displayName = initialDisplayName,
                email = initialEmail
            )
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun showBanner(message: String) {
        _actionBanner.value = message
    }

    fun dismissBanner() {
        _actionBanner.value = null
    }

    fun consumeNavigationIntent() {
        _navigationIntentCity.value = null
    }

    // --- Navigation ---

    fun completeOnboarding() {
        _currentScreen.value = DrivoraDestination.HOME
        _backStack.value = emptyList()
        viewModelScope.launch {
            repository.updateProfilePreferences(currentUserId, onboardingCompleted = true)
        }
    }

    fun replayOnboarding() {
        _backStack.value = emptyList()
        _currentScreen.value = DrivoraDestination.ONBOARDING
    }

    fun navigateTopLevel(dest: DrivoraDestination) {
        _backStack.value = emptyList()
        _currentScreen.value = dest
    }

    fun navigateTo(dest: DrivoraDestination) {
        if (_currentScreen.value != dest) {
            _backStack.update { it + _currentScreen.value }
            _currentScreen.value = dest
        }
    }

    fun navigateBack(): Boolean {
        val stack = _backStack.value
        return if (stack.isNotEmpty()) {
            _currentScreen.value = stack.last()
            _backStack.value = stack.dropLast(1)
            true
        } else if (_currentScreen.value != DrivoraDestination.HOME && _currentScreen.value != DrivoraDestination.ONBOARDING) {
            _currentScreen.value = DrivoraDestination.HOME
            true
        } else {
            false
        }
    }

    fun openVehicleDetails(vehicleId: String, launch360: Boolean = false) {
        _selectedVehicleId.value = vehicleId
        _startIn360Mode.value = launch360
        navigateTo(DrivoraDestination.VEHICLE_DETAILS)
    }

    fun openCompare(leftId: String? = null, rightId: String? = null) {
        leftId?.let { _compareLeftId.value = it }
        rightId?.let { _compareRightId.value = it }
        if (_compareLeftId.value == _compareRightId.value) {
            _compareRightId.value = VehicleCatalog.vehicles.first { it.id != _compareLeftId.value }.id
        }
        navigateTo(DrivoraDestination.COMPARE)
    }

    fun setCompareLeft(vehicleId: String) {
        _compareLeftId.value = vehicleId
    }

    fun setCompareRight(vehicleId: String) {
        _compareRightId.value = vehicleId
    }

    fun swapCompareVehicles() {
        val left = _compareLeftId.value
        _compareLeftId.value = _compareRightId.value
        _compareRightId.value = left
    }

    // --- Trip & Filter Controls ---

    fun setBookingType(type: BookingType) {
        _tripConfig.update { current ->
            val updatedPkg = if (type == BookingType.OUT_OF_STATION) PackageType.MULTI_DAY else PackageType.DAILY
            current.copy(
                bookingType = type,
                packageType = updatedPkg,
                selectedKmPackage = if (type == BookingType.OUT_OF_STATION) 600 else 450
            )
        }
    }

    fun setPackageType(packageType: PackageType) {
        _tripConfig.update { current ->
            val hours = when (packageType) {
                PackageType.HOURLY -> 8
                PackageType.DAILY -> current.durationDays * 24
                PackageType.MULTI_DAY -> maxOf(2, current.durationDays) * 24
            }
            current.copy(packageType = packageType, durationHours = hours)
        }
    }

    fun setTripMode(mode: TripMode) {
        _tripConfig.update { it.copy(tripMode = mode) }
    }

    fun setPickupCity(city: String) {
        val hub = VehicleCatalog.cityHubs[city]?.firstOrNull() ?: "Central Hub"
        _tripConfig.update {
            it.copy(
                pickupCity = city,
                pickupHub = hub,
                returnLocation = "$city · $hub"
            )
        }
    }

    fun setDestinationCity(destination: String) {
        val dist = VehicleCatalog.outstationDestinations.firstOrNull { it.first == destination }?.second ?: 260
        _tripConfig.update {
            it.copy(
                destinationCity = destination,
                estimatedOutstationKm = dist * 2
            )
        }
    }

    fun adjustDurationDays(delta: Int) {
        _tripConfig.update { current ->
            val newDays = (current.durationDays + delta).coerceIn(1, 14)
            val newReturn = when (newDays) {
                1 -> "Apr 26, Fri · 10:00 AM"
                2 -> "Apr 27, Sat · 10:00 AM"
                3 -> "Apr 28, Sun · 10:00 AM"
                4 -> "Apr 29, Mon · 10:00 AM"
                5 -> "Apr 30, Tue · 10:00 AM"
                else -> "May ${newDays - 5}, · 10:00 AM"
            }
            current.copy(
                durationDays = newDays,
                durationHours = newDays * 24,
                returnDateLabel = newReturn
            )
        }
    }

    fun setCategory(category: VehicleCategory) {
        _filters.update { it.copy(selectedCategory = category) }
    }

    fun setSearchQuery(query: String) {
        _filters.update { it.copy(searchQuery = query) }
    }

    fun updateFilters(
        maxPriceRupees: Int? = null,
        minSeats: Int? = null,
        electricOnly: Boolean? = null,
        sortOption: SortOption? = null
    ) {
        _filters.update { f ->
            f.copy(
                maxPriceRupees = maxPriceRupees ?: f.maxPriceRupees,
                minSeats = minSeats ?: f.minSeats,
                electricOnly = electricOnly ?: f.electricOnly,
                sortOption = sortOption ?: f.sortOption
            )
        }
    }

    fun resetFilters() {
        _filters.value = ExploreFilters()
    }

    fun toggleAddon(addonId: String) {
        _selectedAddonIds.update { set ->
            if (addonId in set) set - addonId else set + addonId
        }
    }

    // --- Firestore Persistent Actions ---

    fun toggleWishlist(vehicle: Vehicle) {
        val currentList = (wishlistState.value as? UiState.Success)?.data.orEmpty()
        val isSaved = currentList.any { it.vehicleId == vehicle.id }
        viewModelScope.launch {
            val result = repository.toggleWishlist(
                userId = currentUserId,
                vehicleId = vehicle.id,
                vehicleName = vehicle.fullName,
                dailyRatePaise = vehicle.dailyRatePaise,
                currentlySaved = isSaved
            )
            result.onSuccess { nowSaved ->
                _actionBanner.value = if (nowSaved) "${vehicle.fullName} saved to Wishlist"
                else "${vehicle.fullName} removed from Wishlist"
            }.onFailure { err ->
                _actionBanner.value = err.localizedMessage ?: "Wishlist update failed"
            }
        }
    }

    fun confirmBookingPayment(paymentMethod: String) {
        val vehicle = VehicleCatalog.findById(_selectedVehicleId.value) ?: VehicleCatalog.teslaModel3()
        val trip = _tripConfig.value
        val addons = _selectedAddonIds.value
        val fare = VehicleCatalog.calculateFare(vehicle, trip, addons)
        val addonsText = VehicleCatalog.availableAddons
            .filter { it.id in addons }
            .joinToString(", ") { it.name }

        val ref = "DRV-${Random.nextInt(100000, 999999)}"
        val record = BookingRecord(
            userId = currentUserId,
            bookingRef = ref,
            vehicleId = vehicle.id,
            vehicleName = vehicle.fullName,
            vehicleBrand = vehicle.brand,
            vehicleCategory = vehicle.primaryCategory.label,
            bookingType = trip.bookingType.name,
            packageType = trip.packageType.name,
            tripMode = trip.tripMode.name,
            pickupLocation = "${trip.pickupCity} · ${trip.pickupHub}",
            returnLocation = if (trip.bookingType == BookingType.OUT_OF_STATION && trip.tripMode == TripMode.ONE_WAY) {
                "${trip.destinationCity} · City Hub"
            } else {
                "${trip.pickupCity} · ${trip.pickupHub}"
            },
            destinationCity = if (trip.bookingType == BookingType.OUT_OF_STATION) trip.destinationCity else "",
            pickupDateLabel = trip.pickupDateLabel,
            returnDateLabel = trip.returnDateLabel,
            durationHours = trip.durationHours.toLong(),
            includedKm = fare.includedKm.toLong(),
            baseFarePaise = fare.baseFarePaise,
            addonsPaise = fare.addonsPaise + fare.oneWayFeePaise,
            taxPaise = fare.taxPaise,
            depositPaise = fare.depositPaise,
            totalPaise = fare.totalPaise,
            addonsSummary = addonsText,
            paymentMethod = paymentMethod,
            paymentStatus = "PAID_TEST",
            status = "CONFIRMED",
            inspectionCompleted = false,
            odometerReading = 12420L,
            fuelOrBatteryPct = 94L
        )

        viewModelScope.launch {
            _isSubmittingBooking.value = true
            val result = repository.createBooking(currentUserId, record)
            _isSubmittingBooking.value = false
            result.onSuccess { docId ->
                _lastConfirmedBooking.value = record.copy(id = docId)
                _selectedAddonIds.value = emptySet()
                navigateTo(DrivoraDestination.BOOKING_CONFIRMATION)
            }.onFailure { err ->
                _actionBanner.value = err.localizedMessage ?: "Booking failed. Please retry."
            }
        }
    }

    fun cancelBooking(bookingId: String) {
        viewModelScope.launch {
            repository.cancelBooking(currentUserId, bookingId)
                .onSuccess { _actionBanner.value = "Booking cancelled and test payment refunded." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to cancel booking." }
        }
    }

    fun extendBooking(booking: BookingRecord) {
        val vehicle = VehicleCatalog.findById(booking.vehicleId)
        val extraDayPaise = vehicle?.dailyRatePaise ?: 249900L
        viewModelScope.launch {
            repository.extendBookingByOneDay(currentUserId, booking, extraDayPaise)
                .onSuccess { _actionBanner.value = "Extended ${booking.vehicleName} by +1 day." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to extend booking." }
        }
    }

    fun submitInspection(
        bookingId: String,
        odometer: Long,
        fuelOrBatteryPct: Long,
        notes: String,
        activateTrip: Boolean
    ) {
        viewModelScope.launch {
            repository.submitVehicleInspection(currentUserId, bookingId, odometer, fuelOrBatteryPct, notes, activateTrip)
                .onSuccess { _actionBanner.value = "Digital vehicle inspection saved." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Inspection save failed." }
        }
    }

    fun completeTrip(bookingId: String) {
        viewModelScope.launch {
            repository.completeActiveBooking(currentUserId, bookingId)
                .onSuccess { _actionBanner.value = "Trip marked completed. Deposit release initiated." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not complete trip." }
        }
    }

    fun submitVerification(licenseNumber: String, licenseExpiry: String, phone: String) {
        viewModelScope.launch {
            repository.submitDriverVerification(currentUserId, licenseNumber, licenseExpiry, phone)
                .onSuccess { _actionBanner.value = "Driver verification submitted for review." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Verification submission failed." }
        }
    }

    fun updateNovaSettings(language: String, voiceReplies: Boolean, autoNavigate: Boolean) {
        viewModelScope.launch {
            repository.updateProfilePreferences(
                userId = currentUserId,
                preferredLanguage = language,
                novaVoiceReplies = voiceReplies,
                novaAutoNavigate = autoNavigate
            ).onSuccess { _actionBanner.value = "NOVA preferences saved." }
        }
    }

    fun createReminder(title: String, scheduledLabel: String, bookingId: String? = null) {
        viewModelScope.launch {
            repository.addReminder(currentUserId, title, scheduledLabel, bookingId)
                .onSuccess { _actionBanner.value = "Reminder saved." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not save reminder." }
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            repository.deleteReminder(currentUserId, reminderId)
        }
    }

    // --- NOVA Intelligent Voice Automation Agent ---

    fun openNova() {
        _novaState.update { it.copy(visible = true, errorMessage = null) }
    }

    fun closeNova() {
        _novaState.update { it.copy(visible = false, status = NovaStatus.IDLE, pendingSpeechText = null) }
    }

    fun setNovaListening(listening: Boolean, partialTranscript: String = "") {
        _novaState.update {
            it.copy(
                status = if (listening) NovaStatus.LISTENING else NovaStatus.IDLE,
                liveTranscript = partialTranscript,
                errorMessage = null
            )
        }
    }

    fun clearPendingSpeech() {
        _novaState.update { it.copy(pendingSpeechText = null) }
    }

    fun setNovaSpeaking(speaking: Boolean) {
        _novaState.update {
            it.copy(status = if (speaking) NovaStatus.SPEAKING else NovaStatus.COMPLETED)
        }
    }

    fun submitNovaPrompt(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return

        val profile = (profileState.value as? UiState.Success)?.data
        val activeBookings = (bookingsState.value as? UiState.Success)?.data.orEmpty()
        val trip = _tripConfig.value

        val userMsg = NovaMessage(
            id = "u_${System.currentTimeMillis()}",
            fromUser = true,
            text = trimmed
        )

        _novaState.update {
            it.copy(
                status = NovaStatus.UNDERSTANDING,
                liveTranscript = trimmed,
                messages = it.messages + userMsg,
                errorMessage = null,
                pendingConfirmation = null
            )
        }

        viewModelScope.launch {
            try {
                val contextSummary = buildString {
                    append("Screen=${_currentScreen.value.name}; ")
                    append("BookingType=${trip.bookingType.name}; ")
                    append("City=${trip.pickupCity}; ")
                    append("Destination=${trip.destinationCity}; ")
                    append("Days=${trip.durationDays}; ")
                    append("SelectedVehicle=${_selectedVehicleId.value}; ")
                    append("ActiveBookings=${activeBookings.count { it.status in listOf("CONFIRMED", "ACTIVE") }}")
                    activeBookings.firstOrNull { it.status in listOf("CONFIRMED", "ACTIVE") }?.let { bk ->
                        append(" (Latest: ${bk.vehicleName}, ref=${bk.bookingRef}, return=${bk.returnDateLabel}, pickup=${bk.pickupLocation})")
                    }
                }

                val plan = novaOrchestrator.interpretCommand(
                    userQuery = trimmed,
                    contextSummary = contextSummary,
                    preferredLanguage = profile?.preferredLanguage ?: "English"
                )

                _novaState.update { it.copy(status = NovaStatus.EXECUTING) }
                executeNovaActionPlan(plan, profile?.novaAutoNavigate ?: true, profile?.novaVoiceReplies ?: true)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "NOVA request timed out", e)
                _novaState.update {
                    it.copy(
                        status = NovaStatus.ERROR,
                        errorMessage = "NOVA timed out. Please try your request again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "NOVA orchestration failed", e)
                _novaState.update {
                    it.copy(
                        status = NovaStatus.ERROR,
                        errorMessage = e.localizedMessage ?: "NOVA could not process that request."
                    )
                }
            }
        }
    }

    private suspend fun executeNovaActionPlan(
        plan: NovaActionPlan,
        autoNavigate: Boolean,
        voiceReplies: Boolean
    ) {
        var badge: String? = null
        var confirmation: PendingConfirmation? = null

        plan.bookingType?.let { bt ->
            BookingType.entries.firstOrNull { it.name == bt }?.let { setBookingType(it) }
        }
        plan.category?.let { cat ->
            VehicleCategory.entries.firstOrNull { it.name == cat }?.let { setCategory(it) }
        }
        plan.city?.let { city ->
            VehicleCatalog.supportedCities.firstOrNull { it.equals(city, ignoreCase = true) }?.let {
                setPickupCity(it)
            }
        }
        plan.destination?.let { dest ->
            setDestinationCity(dest)
        }
        plan.durationDays?.let { days ->
            val current = _tripConfig.value.durationDays
            adjustDurationDays(days - current)
        }
        if (plan.maxPriceRupees != null || plan.minSeats != null) {
            updateFilters(
                maxPriceRupees = plan.maxPriceRupees,
                minSeats = plan.minSeats
            )
        }

        when (plan.action) {
            "SEARCH_VEHICLES" -> {
                badge = "Filtered Fleet"
                if (autoNavigate) navigateTo(DrivoraDestination.EXPLORE)
            }
            "SET_BOOKING_TYPE" -> {
                badge = "Updated Booking Mode"
                if (autoNavigate) navigateTopLevel(DrivoraDestination.HOME)
            }
            "OPEN_VEHICLE_DETAILS" -> {
                val targetId = plan.vehicleId?.takeIf { VehicleCatalog.findById(it) != null } ?: "tesla_model_3"
                badge = "Opened Details"
                if (autoNavigate) openVehicleDetails(targetId, launch360 = false)
            }
            "OPEN_360_VIEWER" -> {
                val targetId = plan.vehicleId?.takeIf { VehicleCatalog.findById(it) != null } ?: "tesla_model_3"
                badge = "360° Studio View"
                if (autoNavigate) openVehicleDetails(targetId, launch360 = true)
            }
            "COMPARE_VEHICLES" -> {
                val left = plan.vehicleId?.takeIf { VehicleCatalog.findById(it) != null } ?: "tesla_model_3"
                val right = plan.compareVehicleId?.takeIf { VehicleCatalog.findById(it) != null }
                    ?: VehicleCatalog.vehicles.first { it.id != left }.id
                badge = "Side-by-Side Compare"
                if (autoNavigate) openCompare(left, right)
            }
            "UPDATE_TRIP" -> {
                badge = "Trip Updated"
                if (autoNavigate) navigateTopLevel(DrivoraDestination.HOME)
            }
            "CREATE_REMINDER" -> {
                val title = plan.reminderTitle?.ifBlank { null } ?: "Drivora trip reminder"
                val time = plan.reminderTimeLabel?.ifBlank { null } ?: _tripConfig.value.returnDateLabel
                val latestBooking = (bookingsState.value as? UiState.Success)?.data?.firstOrNull()
                repository.addReminder(currentUserId, title, time, latestBooking?.id)
                badge = "Reminder Saved"
            }
            "ADD_TO_WISHLIST" -> {
                val vehicle = VehicleCatalog.findById(plan.vehicleId ?: _selectedVehicleId.value)
                    ?: VehicleCatalog.teslaModel3()
                val alreadySaved = (wishlistState.value as? UiState.Success)?.data.orEmpty()
                    .any { it.vehicleId == vehicle.id }
                if (!alreadySaved) {
                    repository.toggleWishlist(currentUserId, vehicle.id, vehicle.fullName, vehicle.dailyRatePaise, false)
                }
                badge = "Saved to Wishlist"
            }
            "VIEW_RENTALS" -> {
                badge = "Opened My Rentals"
                if (autoNavigate) navigateTopLevel(DrivoraDestination.MY_RENTALS)
            }
            "REQUEST_CANCEL_BOOKING" -> {
                val cancellable = (bookingsState.value as? UiState.Success)?.data
                    ?.firstOrNull { it.status in listOf("CONFIRMED", "ACTIVE") }
                if (cancellable != null) {
                    confirmation = PendingConfirmation(
                        title = "Confirm Cancellation",
                        description = plan.confirmationSummary
                            ?: "Cancel ${cancellable.vehicleName} (${cancellable.bookingRef}) and issue test refund of ${VehicleCatalog.formatInr(cancellable.totalPaise)}?",
                        bookingIdToCancel = cancellable.id
                    )
                    badge = "Level 3 Confirmation"
                } else {
                    badge = "No Active Booking"
                }
            }
            "OPEN_NAVIGATION" -> {
                val pickup = (bookingsState.value as? UiState.Success)?.data
                    ?.firstOrNull { it.status in listOf("CONFIRMED", "ACTIVE") }
                    ?.pickupLocation ?: "${_tripConfig.value.pickupCity} ${_tripConfig.value.pickupHub}"
                _navigationIntentCity.value = pickup
                badge = "Navigation Ready"
            }
        }

        // Resolve recommended vehicles with exact approved asset mappings (Tesla Model 3 included whenever eligible)
        val recVehicles = plan.recommendedVehicleIds
            .mapNotNull { VehicleCatalog.findById(it) }
            .ifEmpty {
                if (plan.category == "ELECTRIC" || plan.action == "SEARCH_VEHICLES") {
                    filteredVehicles.value.take(3)
                } else emptyList()
            }

        val replyMsg = NovaMessage(
            id = "n_${System.currentTimeMillis()}",
            fromUser = false,
            text = plan.spokenReply,
            recommendedVehicles = recVehicles,
            actionBadge = badge
        )

        _novaState.update {
            it.copy(
                status = if (confirmation != null) NovaStatus.AWAITING_CONFIRMATION else NovaStatus.COMPLETED,
                messages = it.messages + replyMsg,
                pendingConfirmation = confirmation,
                pendingSpeechText = if (voiceReplies) plan.spokenReply else null
            )
        }
    }

    fun confirmPendingNovaAction() {
        val pending = _novaState.value.pendingConfirmation ?: return
        pending.bookingIdToCancel?.let { id ->
            cancelBooking(id)
        }
        _novaState.update {
            it.copy(
                status = NovaStatus.COMPLETED,
                pendingConfirmation = null,
                messages = it.messages + NovaMessage(
                    id = "c_${System.currentTimeMillis()}",
                    fromUser = false,
                    text = "Done — your booking has been cancelled and the test refund has been initiated.",
                    actionBadge = "Confirmed"
                )
            )
        }
    }

    fun dismissPendingNovaConfirmation() {
        _novaState.update {
            it.copy(
                status = NovaStatus.IDLE,
                pendingConfirmation = null,
                messages = it.messages + NovaMessage(
                    id = "d_${System.currentTimeMillis()}",
                    fromUser = false,
                    text = "Understood — I kept your booking unchanged."
                )
            )
        }
    }
}
