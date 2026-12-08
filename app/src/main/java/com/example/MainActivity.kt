package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.NovaOrchestrator
import com.example.data.DrivoraRepository
import com.example.data.VehicleCatalog
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.model.UiState
import com.example.ui.components.DrivoraBottomNavigation
import com.example.ui.components.NovaAssistantOverlay
import com.example.ui.screens.BookingConfirmationScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.DrivoraAuthScreen
import com.example.ui.screens.ExploreCarsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyRentalsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.VehicleComparisonScreen
import com.example.ui.screens.VehicleDetailsScreen
import com.example.ui.theme.DrivoraTheme
import com.example.ui.theme.GraphiteBlue
import com.example.ui.theme.PearlWhite
import com.example.viewmodel.DrivoraDestination
import com.example.viewmodel.DrivoraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE any UI, ViewModel, or Firebase call
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            DrivoraTheme {
                DrivoraAppRoot()
            }
        }
    }
}

@Composable
private fun DrivoraAppRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        // Unauthenticated session: gate all Firestore listeners & feature ViewModels behind Google Sign-In
        DrivoraAuthScreen(onAuthSuccess = {})
    } else {
        // Key composition and ViewModel by uid for clean teardown on account switches / sign-out
        key(user.uid) {
            AuthenticatedDrivoraShell(
                currentUserId = user.uid,
                displayName = user.displayName ?: "Alex",
                email = user.email ?: ""
            )
        }
    }
}

@Composable
private fun AuthenticatedDrivoraShell(
    currentUserId: String,
    displayName: String,
    email: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: DrivoraViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                DrivoraViewModel(
                    repository = DrivoraRepository(db),
                    novaOrchestrator = NovaOrchestrator(),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email
                )
            }
        }
    )

    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val tripConfig by viewModel.tripConfig.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val filteredVehicles by viewModel.filteredVehicles.collectAsStateWithLifecycle()
    val selectedVehicleId by viewModel.selectedVehicleId.collectAsStateWithLifecycle()
    val startIn360Mode by viewModel.startIn360Mode.collectAsStateWithLifecycle()
    val compareLeftId by viewModel.compareLeftId.collectAsStateWithLifecycle()
    val compareRightId by viewModel.compareRightId.collectAsStateWithLifecycle()
    val selectedAddonIds by viewModel.selectedAddonIds.collectAsStateWithLifecycle()
    val lastConfirmedBooking by viewModel.lastConfirmedBooking.collectAsStateWithLifecycle()
    val isSubmittingBooking by viewModel.isSubmittingBooking.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val wishlistState by viewModel.wishlistState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val novaState by viewModel.novaState.collectAsStateWithLifecycle()
    val actionBanner by viewModel.actionBanner.collectAsStateWithLifecycle()
    val navIntentCity by viewModel.navigationIntentCity.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionBanner) {
        val message = actionBanner
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.dismissBanner()
        }
    }

    // Native Android Maps Intent when NOVA executes OPEN_NAVIGATION
    LaunchedEffect(navIntentCity) {
        val destination = navIntentCity
        if (!destination.isNullOrBlank()) {
            val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(destination)}")
            val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
            runCatching { context.startActivity(mapIntent) }
            viewModel.consumeNavigationIntent()
        }
    }

    // Hardware Back navigation for sub-screens and NOVA overlay
    BackHandler(enabled = novaState.visible || currentScreen != DrivoraDestination.HOME && currentScreen != DrivoraDestination.ONBOARDING) {
        if (novaState.visible) {
            viewModel.closeNova()
        } else {
            viewModel.navigateBack()
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val firstName = remember(profile?.displayName, displayName) {
        (profile?.displayName?.takeIf { it.isNotBlank() } ?: displayName)
            .trim()
            .substringBefore(" ")
            .ifBlank { "Driver" }
    }
    val wishlistList = (wishlistState as? UiState.Success)?.data.orEmpty()
    val wishlistIds = remember(wishlistList) { wishlistList.map { it.vehicleId }.toSet() }
    val bookingsList = (bookingsState as? UiState.Success)?.data.orEmpty()
    val remindersList = (remindersState as? UiState.Success)?.data.orEmpty()

    val showBottomBar = currentScreen != DrivoraDestination.ONBOARDING

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = PearlWhite,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = GraphiteBlue,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            },
            bottomBar = {
                if (showBottomBar) {
                    DrivoraBottomNavigation(
                        currentScreen = currentScreen,
                        onNavigate = { viewModel.navigateTopLevel(it) },
                        onNovaClick = { viewModel.openNova() }
                    )
                }
            }
        ) { _ ->
            when (currentScreen) {
                DrivoraDestination.ONBOARDING -> {
                    OnboardingScreen(onStartBooking = { viewModel.completeOnboarding() })
                }

                DrivoraDestination.HOME -> {
                    HomeScreen(
                        firstName = firstName,
                        tripConfig = tripConfig,
                        selectedCategory = filters.selectedCategory,
                        availableVehicles = filteredVehicles,
                        wishlistIds = wishlistIds,
                        onSelectBookingType = { viewModel.setBookingType(it) },
                        onSelectPackageType = { viewModel.setPackageType(it) },
                        onSelectTripMode = { viewModel.setTripMode(it) },
                        onSelectCategory = { viewModel.setCategory(it) },
                        onSelectCity = { viewModel.setPickupCity(it) },
                        onSelectDestination = { viewModel.setDestinationCity(it) },
                        onAdjustDays = { viewModel.adjustDurationDays(it) },
                        onOpenVehicle = { viewModel.openVehicleDetails(it) },
                        onCompareVehicle = { viewModel.openCompare("tesla_model_3", it) },
                        onToggleWishlist = { viewModel.toggleWishlist(it) },
                        onViewAllCars = { viewModel.navigateTo(DrivoraDestination.EXPLORE) },
                        onOpenProfile = { viewModel.navigateTopLevel(DrivoraDestination.PROFILE) },
                        onLocationFeedback = { msg ->
                            viewModel.showBanner(msg)
                        }
                    )
                }

                DrivoraDestination.EXPLORE -> {
                    ExploreCarsScreen(
                        tripConfig = tripConfig,
                        filters = filters,
                        vehicles = filteredVehicles,
                        wishlistIds = wishlistIds,
                        onSearchChange = { viewModel.setSearchQuery(it) },
                        onSelectBookingType = { viewModel.setBookingType(it) },
                        onSelectCategory = { viewModel.setCategory(it) },
                        onUpdateFilters = { maxP, minS, ev, sort ->
                            viewModel.updateFilters(maxP, minS, ev, sort)
                        },
                        onResetFilters = { viewModel.resetFilters() },
                        onOpenVehicle = { viewModel.openVehicleDetails(it) },
                        onOpenCompare = { l, r -> viewModel.openCompare(l, r) },
                        onToggleWishlist = { viewModel.toggleWishlist(it) }
                    )
                }

                DrivoraDestination.VEHICLE_DETAILS -> {
                    val vehicle = VehicleCatalog.findById(selectedVehicleId) ?: VehicleCatalog.teslaModel3()
                    VehicleDetailsScreen(
                        vehicle = vehicle,
                        tripConfig = tripConfig,
                        selectedAddonIds = selectedAddonIds,
                        isSaved = vehicle.id in wishlistIds,
                        startIn360Mode = startIn360Mode,
                        onToggleAddon = { viewModel.toggleAddon(it) },
                        onToggleWishlist = { viewModel.toggleWishlist(vehicle) },
                        onCompare = { viewModel.openCompare(vehicle.id, null) },
                        onConfirmBookingClick = { viewModel.navigateTo(DrivoraDestination.CHECKOUT) },
                        onBack = { viewModel.navigateBack() }
                    )
                }

                DrivoraDestination.COMPARE -> {
                    val leftVehicle = VehicleCatalog.findById(compareLeftId) ?: VehicleCatalog.teslaModel3()
                    val rightVehicle = VehicleCatalog.findById(compareRightId) ?: VehicleCatalog.vehicles[1]
                    VehicleComparisonScreen(
                        leftVehicle = leftVehicle,
                        rightVehicle = rightVehicle,
                        onSelectLeft = { viewModel.setCompareLeft(it) },
                        onSelectRight = { viewModel.setCompareRight(it) },
                        onSwap = { viewModel.swapCompareVehicles() },
                        onOpenDetails = { id, spin -> viewModel.openVehicleDetails(id, launch360 = spin) },
                        onBack = { viewModel.navigateBack() }
                    )
                }

                DrivoraDestination.CHECKOUT -> {
                    val vehicle = VehicleCatalog.findById(selectedVehicleId) ?: VehicleCatalog.teslaModel3()
                    CheckoutScreen(
                        vehicle = vehicle,
                        tripConfig = tripConfig,
                        selectedAddonIds = selectedAddonIds,
                        verificationStatus = profile?.verificationStatus ?: "NOT_SUBMITTED",
                        isSubmitting = isSubmittingBooking,
                        onPayAndConfirm = { method -> viewModel.confirmBookingPayment(method) },
                        onBack = { viewModel.navigateBack() }
                    )
                }

                DrivoraDestination.BOOKING_CONFIRMATION -> {
                    val confirmed = lastConfirmedBooking
                    if (confirmed != null) {
                        BookingConfirmationScreen(
                            booking = confirmed,
                            onCreateReturnReminder = {
                                viewModel.createReminder(
                                    title = "Return ${confirmed.vehicleName} (${confirmed.bookingRef})",
                                    scheduledLabel = "2 hours before ${confirmed.returnDateLabel}",
                                    bookingId = confirmed.id
                                )
                            },
                            onViewMyRentals = { viewModel.navigateTopLevel(DrivoraDestination.MY_RENTALS) },
                            onBackHome = { viewModel.navigateTopLevel(DrivoraDestination.HOME) }
                        )
                    } else {
                        viewModel.navigateTopLevel(DrivoraDestination.MY_RENTALS)
                    }
                }

                DrivoraDestination.MY_RENTALS -> {
                    MyRentalsScreen(
                        bookingsState = bookingsState,
                        onExtendBooking = { viewModel.extendBooking(it) },
                        onCancelBooking = { viewModel.cancelBooking(it) },
                        onSubmitInspection = { id, odo, pct, notes, activate ->
                            viewModel.submitInspection(id, odo, pct, notes, activate)
                        },
                        onCompleteTrip = { viewModel.completeTrip(it) },
                        onExploreCars = { viewModel.navigateTopLevel(DrivoraDestination.EXPLORE) }
                    )
                }

                DrivoraDestination.PROFILE -> {
                    ProfileScreen(
                        profile = profile,
                        userEmail = email,
                        bookings = bookingsList,
                        wishlist = wishlistList,
                        reminders = remindersList,
                        onOpenVehicle = { viewModel.openVehicleDetails(it) },
                        onSubmitVerification = { lic, exp, ph -> viewModel.submitVerification(lic, exp, ph) },
                        onUpdateNovaSettings = { lang, voice, nav -> viewModel.updateNovaSettings(lang, voice, nav) },
                        onAddReminder = { title, label -> viewModel.createReminder(title, label) },
                        onDeleteReminder = { viewModel.deleteReminder(it) },
                        onReplayOnboarding = { viewModel.replayOnboarding() },
                        onSignOut = { signOutUser(credentialManager, scope) }
                    )
                }
            }
        }

        // NOVA Floating Voice Assistant Overlay
        if (novaState.visible) {
            Box(modifier = Modifier.fillMaxSize()) {
                NovaAssistantOverlay(
                    state = novaState,
                    preferredLanguage = profile?.preferredLanguage ?: "English",
                    onDismiss = { viewModel.closeNova() },
                    onSubmitQuery = { viewModel.submitNovaPrompt(it) },
                    onListeningChange = { listening, partial -> viewModel.setNovaListening(listening, partial) },
                    onSpeakingChange = { viewModel.setNovaSpeaking(it) },
                    onSpeechConsumed = { viewModel.clearPendingSpeech() },
                    onSelectRecommendedVehicle = { vehicleId -> viewModel.openVehicleDetails(vehicleId) },
                    onConfirmPending = { viewModel.confirmPendingNovaAction() },
                    onDismissPending = { viewModel.dismissPendingNovaConfirmation() }
                )
            }
        }
    }
}
