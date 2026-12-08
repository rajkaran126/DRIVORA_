package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.VehicleCatalog
import com.example.model.BookingRecord
import com.example.model.ReminderRecord
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WishlistRecord
import com.example.ui.components.VehicleAssetImage
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.DividerMist
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GraphiteBlue
import com.example.ui.theme.MetallicGrey
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.SoftSteelTint
import com.example.ui.theme.StatusAlertRust
import com.example.ui.theme.StatusVerifiedGreen
import com.example.ui.theme.SteelBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyRentalsScreen(
    bookingsState: UiState<List<BookingRecord>>,
    onExtendBooking: (BookingRecord) -> Unit,
    onCancelBooking: (String) -> Unit,
    onSubmitInspection: (bookingId: String, odometer: Long, fuelOrBattery: Long, notes: String, activate: Boolean) -> Unit,
    onCompleteTrip: (String) -> Unit,
    onExploreCars: () -> Unit
) {
    val tabs = listOf("Upcoming" to "CONFIRMED", "Active" to "ACTIVE", "Completed" to "COMPLETED", "Cancelled" to "CANCELLED")
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var inspectingBooking by remember { mutableStateOf<BookingRecord?>(null) }
    var invoiceBooking by remember { mutableStateOf<BookingRecord?>(null) }
    var cancelTargetBooking by remember { mutableStateOf<BookingRecord?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PearlWhite)
            .statusBarsPadding()
            .testTag("my_rentals_screen")
    ) {
        Text(
            text = "My Rentals",
            style = MaterialTheme.typography.headlineMedium,
            color = CarbonBlack,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
        )

        // 4 Minimal Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { index, (label, _) ->
                val active = selectedTabIndex == index
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) SteelBlue else FrostWhite,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedTabIndex = index }
                        .testTag("rentals_tab_${label.lowercase()}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (active) Color.White else GraphiteBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (bookingsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SteelBlue)
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(bookingsState.message, style = MaterialTheme.typography.bodyMedium, color = StatusAlertRust)
                }
            }
            is UiState.Success -> {
                val targetStatus = tabs[selectedTabIndex].second
                val filtered = bookingsState.data.filter { it.status == targetStatus }
                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = FrostWhite,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(26.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = MetallicGrey, modifier = Modifier.size(40.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "No ${tabs[selectedTabIndex].first.lowercase()} rentals",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CarbonBlack
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Book a silver Tesla Model 3 or explore our fleet to get started.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GraphiteBlue,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = onExploreCars,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SteelBlue)
                                ) {
                                    Text("Explore Fleet", color = Color.White)
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { booking ->
                            RentalBookingCard(
                                booking = booking,
                                onInspect = { inspectingBooking = booking },
                                onExtend = { onExtendBooking(booking) },
                                onInvoice = { invoiceBooking = booking },
                                onCompleteTrip = { onCompleteTrip(booking.id) },
                                onCancel = { cancelTargetBooking = booking }
                            )
                        }
                    }
                }
            }
        }
    }

    // Cancel confirmation dialog
    cancelTargetBooking?.let { bk ->
        AlertDialog(
            onDismissRequest = { cancelTargetBooking = null },
            containerColor = FrostWhite,
            title = { Text("Cancel Booking?", color = CarbonBlack) },
            text = {
                Text(
                    "Cancel ${bk.vehicleName} (${bk.bookingRef})? Your test payment of ${VehicleCatalog.formatInr(bk.totalPaise)} will be marked refunded.",
                    color = GraphiteBlue
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelBooking(bk.id)
                        cancelTargetBooking = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusAlertRust)
                ) {
                    Text("Confirm Cancel", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelTargetBooking = null }) {
                    Text("Keep Booking", color = GraphiteBlue)
                }
            }
        )
    }

    // Invoice Sheet
    invoiceBooking?.let { bk ->
        ModalBottomSheet(
            onDismissRequest = { invoiceBooking = null },
            containerColor = FrostWhite
        ) {
            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)) {
                Text("Tax Invoice & Rental Summary", style = MaterialTheme.typography.titleLarge, color = CarbonBlack)
                Text("Ref: ${bk.bookingRef} · ${bk.status}", style = MaterialTheme.typography.bodySmall, color = GraphiteBlue)
                Spacer(modifier = Modifier.height(14.dp))
                InvoiceRow("Vehicle", bk.vehicleName)
                InvoiceRow("Pickup", bk.pickupLocation)
                InvoiceRow("Return", bk.returnLocation)
                InvoiceRow("Duration", "${bk.durationHours} hrs · ${bk.includedKm} km")
                HorizontalDivider(color = DividerMist, modifier = Modifier.padding(vertical = 10.dp))
                InvoiceRow("Base Fare", VehicleCatalog.formatInr(bk.baseFarePaise))
                InvoiceRow("Add-Ons & Fees", VehicleCatalog.formatInr(bk.addonsPaise))
                InvoiceRow("GST (18%)", VehicleCatalog.formatInr(bk.taxPaise))
                InvoiceRow("Refundable Deposit", VehicleCatalog.formatInr(bk.depositPaise))
                HorizontalDivider(color = DividerMist, modifier = Modifier.padding(vertical = 10.dp))
                InvoiceRow("Total (${bk.paymentStatus})", VehicleCatalog.formatInr(bk.totalPaise), bold = true)
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Digital Vehicle Inspection Modal with Zero-Permission Photo Picker
    inspectingBooking?.let { bk ->
        DigitalInspectionSheet(
            booking = bk,
            onDismiss = { inspectingBooking = null },
            onSubmit = { odo, pct, notes, activate ->
                onSubmitInspection(bk.id, odo, pct, notes, activate)
                inspectingBooking = null
            }
        )
    }
}

@Composable
private fun RentalBookingCard(
    booking: BookingRecord,
    onInspect: () -> Unit,
    onExtend: () -> Unit,
    onInvoice: () -> Unit,
    onCompleteTrip: () -> Unit,
    onCancel: () -> Unit
) {
    val vehicle = remember(booking.vehicleId) {
        VehicleCatalog.findById(booking.vehicleId) ?: VehicleCatalog.teslaModel3()
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = FrostWhite,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SoftSteelTint
                    ) {
                        Text(
                            text = "${booking.bookingRef} · ${booking.status}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = GraphiteBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(booking.vehicleName, style = MaterialTheme.typography.titleLarge, color = CarbonBlack)
                    Text(
                        text = "${booking.pickupDateLabel} → ${booking.returnDateLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = GraphiteBlue
                    )
                    Text(
                        text = booking.pickupLocation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MetallicGrey,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                VehicleAssetImage(
                    resId = vehicle.images.sideProfileRes,
                    contentDescription = vehicle.fullName,
                    transparentPng = vehicle.images.transparentPng,
                    modifier = Modifier
                        .width(110.dp)
                        .height(62.dp)
                )
            }

            HorizontalDivider(color = DividerMist, modifier = Modifier.padding(vertical = 12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = VehicleCatalog.formatInr(booking.totalPaise),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = CarbonBlack
                )
                TextButton(onClick = onInvoice) {
                    Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = SteelBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Invoice", color = SteelBlue)
                }
            }

            if (booking.status in listOf("CONFIRMED", "ACTIVE")) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!booking.inspectionCompleted || booking.status == "CONFIRMED") {
                        Button(
                            onClick = onInspect,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SteelBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Inspect & Start", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    } else {
                        Button(
                            onClick = onCompleteTrip,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GraphiteBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Return Car", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    OutlinedButton(
                        onClick = onExtend,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.75f)
                    ) {
                        Text("+1 Day", color = GraphiteBlue, style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel", color = StatusAlertRust, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DigitalInspectionSheet(
    booking: BookingRecord,
    onDismiss: () -> Unit,
    onSubmit: (Long, Long, String, Boolean) -> Unit
) {
    var odometerText by remember { mutableStateOf(booking.odometerReading.toString()) }
    var fuelPct by remember { mutableFloatStateOf(booking.fuelOrBatteryPct.toFloat()) }
    var notes by remember { mutableStateOf(booking.inspectionNotes.ifBlank { "No exterior scratches or dents. Tyres and glass inspected." }) }
    var attachedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        attachedPhotoUri = uri
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = FrostWhite) {
        Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
            Text("Digital Vehicle Inspection", style = MaterialTheme.typography.titleLarge, color = CarbonBlack)
            Text(
                text = "${booking.vehicleName} · ${booking.bookingRef}",
                style = MaterialTheme.typography.bodySmall,
                color = GraphiteBlue
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = odometerText,
                onValueChange = { odometerText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Odometer Reading (km)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            Text("Battery / Fuel Level: ${fuelPct.toInt()}%", style = MaterialTheme.typography.titleSmall, color = CarbonBlack)
            Slider(
                value = fuelPct,
                onValueChange = { fuelPct = it },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(thumbColor = SteelBlue, activeTrackColor = SteelBlue)
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Condition, scratches & dents log") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = SteelBlue)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (attachedPhotoUri != null) "Inspection Photo Attached" else "Attach Inspection Photo (Photo Picker)",
                    color = GraphiteBlue
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    val odo = odometerText.toLongOrNull() ?: booking.odometerReading
                    onSubmit(odo, fuelPct.toLong(), notes, true)
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SteelBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Acknowledge & Activate Rental", color = Color.White)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profile: UserProfile?,
    userEmail: String,
    bookings: List<BookingRecord>,
    wishlist: List<WishlistRecord>,
    reminders: List<ReminderRecord>,
    onOpenVehicle: (String) -> Unit,
    onSubmitVerification: (license: String, expiry: String, phone: String) -> Unit,
    onUpdateNovaSettings: (lang: String, voice: Boolean, autoNav: Boolean) -> Unit,
    onAddReminder: (title: String, label: String) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onReplayOnboarding: () -> Unit,
    onSignOut: () -> Unit
) {
    var showVerificationSheet by remember { mutableStateOf(false) }
    var showReminderSheet by remember { mutableStateOf(false) }

    val preferredLang = profile?.preferredLanguage ?: "English"
    val voiceReplies = profile?.novaVoiceReplies ?: true
    val autoNav = profile?.novaAutoNavigate ?: true
    val verificationStatus = profile?.verificationStatus ?: "NOT_SUBMITTED"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PearlWhite)
            .statusBarsPadding()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // User Identity Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = GraphiteBlue,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(SteelBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (profile?.displayName?.firstOrNull() ?: 'D').uppercase(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.displayName ?: "Drivora Member",
                            style = MaterialTheme.typography.titleLarge,
                            color = FrostWhite
                        )
                        Text(
                            text = userEmail.ifBlank { profile?.email ?: "" },
                            style = MaterialTheme.typography.bodySmall,
                            color = FrostWhite.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Licence: $verificationStatus · City: ${profile?.defaultCity ?: "Bengaluru"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FrostWhite.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Driver Verification Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = FrostWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showVerificationSheet = true }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (verificationStatus == "VERIFIED") Icons.Filled.VerifiedUser else Icons.Filled.Badge,
                        contentDescription = null,
                        tint = if (verificationStatus == "VERIFIED") StatusVerifiedGreen else SteelBlue,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Driver Eligibility Verification", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = CarbonBlack)
                        Text(
                            text = if (profile?.licenseNumber.isNullOrBlank()) {
                                "Submit Indian Driving Licence for manual review"
                            } else {
                                "DL ${profile?.licenseNumber} · Status: $verificationStatus"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = GraphiteBlue
                        )
                    }
                    Text("Update", style = MaterialTheme.typography.labelLarge, color = SteelBlue)
                }
            }
        }

        // NOVA Assistant Preferences
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = FrostWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Mic, contentDescription = null, tint = SteelBlue)
                        Text("NOVA Assistant Settings", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = CarbonBlack)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Preferred Voice Language", style = MaterialTheme.typography.labelMedium, color = MetallicGrey)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("English", "Hindi", "Kannada").forEach { lang ->
                            val selected = preferredLang == lang
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) SteelBlue else PearlWhite,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onUpdateNovaSettings(lang, voiceReplies, autoNav) }
                            ) {
                                Text(
                                    text = lang,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else GraphiteBlue,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Spoken Voice Replies (TTS)", style = MaterialTheme.typography.bodyMedium, color = CarbonBlack)
                        Switch(
                            checked = voiceReplies,
                            onCheckedChange = { onUpdateNovaSettings(preferredLang, it, autoNav) },
                            colors = SwitchDefaults.colors(checkedTrackColor = SteelBlue)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto-Navigate & Filter App UI", style = MaterialTheme.typography.bodyMedium, color = CarbonBlack)
                        Switch(
                            checked = autoNav,
                            onCheckedChange = { onUpdateNovaSettings(preferredLang, voiceReplies, it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = SteelBlue)
                        )
                    }
                }
            }
        }

        // Saved Wishlist
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = FrostWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Favorite, contentDescription = null, tint = SteelBlue)
                        Text("Saved Wishlist (${wishlist.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = CarbonBlack)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (wishlist.isEmpty()) {
                        Text("Tap the heart icon on Tesla Model 3 or any car to save it here.", style = MaterialTheme.typography.bodySmall, color = MetallicGrey)
                    } else {
                        wishlist.forEach { item ->
                            val vehicle = VehicleCatalog.findById(item.vehicleId)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenVehicle(item.vehicleId) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (vehicle != null) {
                                    VehicleAssetImage(
                                        resId = vehicle.images.sideProfileRes,
                                        contentDescription = vehicle.fullName,
                                        transparentPng = vehicle.images.transparentPng,
                                        modifier = Modifier
                                            .width(80.dp)
                                            .height(46.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.vehicleName, style = MaterialTheme.typography.titleSmall, color = CarbonBlack)
                                    Text("${VehicleCatalog.formatInr(item.dailyRatePaise)}/day", style = MaterialTheme.typography.bodySmall, color = GraphiteBlue)
                                }
                                Text("Open", style = MaterialTheme.typography.labelMedium, color = SteelBlue)
                            }
                        }
                    }
                }
            }
        }

        // Persistent NOVA Reminders
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = FrostWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = SteelBlue)
                            Text("NOVA Reminders (${reminders.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = CarbonBlack)
                        }
                        IconButton(onClick = { showReminderSheet = true }) {
                            Icon(Icons.Filled.AddAlert, contentDescription = "Add reminder", tint = SteelBlue)
                        }
                    }
                    if (reminders.isEmpty()) {
                        Text("Ask NOVA to remind you before car pickup or return.", style = MaterialTheme.typography.bodySmall, color = MetallicGrey)
                    } else {
                        reminders.forEach { rem ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rem.title, style = MaterialTheme.typography.titleSmall, color = CarbonBlack)
                                    Text(rem.scheduledLabel, style = MaterialTheme.typography.bodySmall, color = MetallicGrey)
                                }
                                IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete reminder", tint = MetallicGrey, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fleet & Rental Analytics Summary
        item {
            val totalSpendPaise = bookings.filter { it.status != "CANCELLED" }.sumOf { it.totalPaise }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = FrostWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Analytics, contentDescription = null, tint = GraphiteBlue)
                        Text("Fleet & Activity Summary", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = CarbonBlack)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MetricTile("Fleet Size", "${VehicleCatalog.vehicles.size} Cars", Modifier.weight(1f))
                        Spacer(modifier = Modifier.width(8.dp))
                        MetricTile("Your Trips", "${bookings.size}", Modifier.weight(1f))
                        Spacer(modifier = Modifier.width(8.dp))
                        MetricTile("Total Value", VehicleCatalog.formatInr(totalSpendPaise), Modifier.weight(1f))
                    }
                }
            }
        }

        // Replay Onboarding & Sign Out
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onReplayOnboarding,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.PlayCircleOutline, contentDescription = null, tint = GraphiteBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("View Onboarding Showcase", color = GraphiteBlue)
                }
                Button(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GraphiteBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("profile_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", color = Color.White)
                }
            }
        }
    }

    if (showVerificationSheet) {
        var license by remember { mutableStateOf(profile?.licenseNumber ?: "") }
        var expiry by remember { mutableStateOf(profile?.licenseExpiry ?: "2032-08-15") }
        var phone by remember { mutableStateOf(profile?.phone ?: "+91 ") }
        var docUri by remember { mutableStateOf<Uri?>(null) }

        val docPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri -> docUri = uri }

        ModalBottomSheet(onDismissRequest = { showVerificationSheet = false }, containerColor = FrostWhite) {
            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                Text("Driver Verification", style = MaterialTheme.typography.titleLarge, color = CarbonBlack)
                Text("Manual review — submit your Indian Driving Licence details.", style = MaterialTheme.typography.bodySmall, color = MetallicGrey)
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = license,
                    onValueChange = { license = it },
                    label = { Text("Driving Licence Number (e.g. KA0120210045678)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = expiry,
                    onValueChange = { expiry = it },
                    label = { Text("Licence Expiry Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Indian Mobile Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { docPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = SteelBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (docUri != null) "Licence Document Selected" else "Select Licence Image (Photo Picker)", color = GraphiteBlue)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        onSubmitVerification(license, expiry, phone)
                        showVerificationSheet = false
                    },
                    enabled = license.trim().length >= 6,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SteelBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Submit for Verification", color = Color.White)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showReminderSheet) {
        var remTitle by remember { mutableStateOf("") }
        var remTime by remember { mutableStateOf("2 hours before return") }
        ModalBottomSheet(onDismissRequest = { showReminderSheet = false }, containerColor = FrostWhite) {
            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                Text("New Trip Reminder", style = MaterialTheme.typography.titleLarge, color = CarbonBlack)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = remTitle,
                    onValueChange = { remTitle = it },
                    label = { Text("Reminder (e.g. Charge Tesla before return)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = remTime,
                    onValueChange = { remTime = it },
                    label = { Text("Schedule") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (remTitle.isNotBlank()) {
                            onAddReminder(remTitle, remTime)
                            showReminderSheet = false
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SteelBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Save Reminder", color = Color.White)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PearlWhite,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = CarbonBlack, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MetallicGrey, maxLines = 1)
        }
    }
}

@Composable
private fun InvoiceRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MetallicGrey)
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodySmall,
            color = CarbonBlack
        )
    }
}
