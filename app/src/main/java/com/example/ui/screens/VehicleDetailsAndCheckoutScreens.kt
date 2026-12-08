package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AirlineSeatReclineNormal
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VehicleCatalog
import com.example.model.BookingRecord
import com.example.model.BookingType
import com.example.model.FareBreakdown
import com.example.model.TripSearchConfig
import com.example.model.Vehicle
import com.example.ui.components.Interactive360VehicleViewer
import com.example.ui.components.RatingBadge
import com.example.ui.components.SpecRowCard
import com.example.ui.components.VehicleAssetImage
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.DividerMist
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GraphiteBlue
import com.example.ui.theme.MetallicGrey
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.SoftSteelTint
import com.example.ui.theme.StatusVerifiedGreen
import com.example.ui.theme.SteelBlue

/**
 * Exact reproduction of Reference 01 Screen 3 — Vehicle Details + Interactive 360° Vehicle Viewer.
 * Starts cleanly at 0° showing the approved Tesla Model 3 side-profile transparent PNG;
 * users can drag horizontally or tap presets / auto-spin to rotate 360°.
 */
@Composable
fun VehicleDetailsScreen(
    vehicle: Vehicle,
    tripConfig: TripSearchConfig,
    selectedAddonIds: Set<String>,
    isSaved: Boolean,
    startIn360Mode: Boolean,
    onToggleAddon: (String) -> Unit,
    onToggleWishlist: () -> Unit,
    onCompare: () -> Unit,
    onConfirmBookingClick: () -> Unit,
    onBack: () -> Unit
) {
    val fare = remember(vehicle.id, tripConfig, selectedAddonIds) {
        VehicleCatalog.calculateFare(vehicle, tripConfig, selectedAddonIds)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PearlWhite)
            .statusBarsPadding()
            .testTag("vehicle_details_screen"),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        // Upper section matching Reference 01 Screen 3
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .testTag("details_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CarbonBlack)
                }

                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = vehicle.fullName,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        ),
                        color = CarbonBlack
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${VehicleCatalog.formatInr(vehicle.dailyRatePaise)}/day",
                        style = MaterialTheme.typography.titleMedium,
                        color = GraphiteBlue
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    RatingBadge(rating = vehicle.rating, reviewCount = vehicle.reviewCount)
                }

                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onCompare, modifier = Modifier.testTag("details_compare_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = "Compare this vehicle",
                            tint = GraphiteBlue
                        )
                    }
                    IconButton(onClick = onToggleWishlist, modifier = Modifier.testTag("details_wishlist_button")) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isSaved) "Saved" else "Save to wishlist",
                            tint = if (isSaved) SteelBlue else GraphiteBlue
                        )
                    }
                }
            }
        }

        // Interactive 360° Vehicle Viewer (Defaults to exact Tesla Model 3 side-profile PNG at 0°)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Interactive360VehicleViewer(
                vehicle = vehicle,
                initialAutoSpin = startIn360Mode
            )
            Spacer(modifier = Modifier.height(18.dp))
        }

        // Compact Rounded Frost White Specification Cards matching Reference 01
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpecRowCard(
                    icon = if (vehicle.electric) Icons.Filled.Bolt else Icons.Filled.Speed,
                    label = vehicle.rangeOrMileageLabel,
                    value = vehicle.rangeOrMileageValue
                )
                SpecRowCard(
                    icon = if (vehicle.electric) Icons.Filled.BatteryChargingFull else Icons.Filled.LocalGasStation,
                    label = vehicle.batteryOrEngineLabel,
                    value = vehicle.batteryOrEngineValue
                )
                SpecRowCard(
                    icon = Icons.Filled.Settings,
                    label = "Transmission",
                    value = vehicle.transmission
                )
                SpecRowCard(
                    icon = Icons.Filled.AirlineSeatReclineNormal,
                    label = "Seating",
                    value = "${vehicle.seats}"
                )
                SpecRowCard(
                    icon = if (vehicle.electric) Icons.Filled.Bolt else Icons.Filled.Luggage,
                    label = vehicle.chargingOrFuelLabel,
                    value = vehicle.chargingOrFuelValue
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        // Optional Add-Ons Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = FrostWhite,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Optional Add-Ons",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CarbonBlack
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    VehicleCatalog.availableAddons.forEach { addon ->
                        val checked = addon.id in selectedAddonIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleAddon(addon.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleAddon(addon.id) },
                                colors = CheckboxDefaults.colors(checkedColor = SteelBlue)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(addon.name, style = MaterialTheme.typography.titleSmall, color = CarbonBlack)
                                Text(addon.description, style = MaterialTheme.typography.bodySmall, color = MetallicGrey)
                            }
                            Text(
                                text = "+${VehicleCatalog.formatInr(addon.pricePaise)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = GraphiteBlue
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        // Trip Summary & Confirm Booking CTA matching Reference 01 Screen 3
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = FrostWhite,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("trip_summary_card")
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Trip Summary",
                        style = MaterialTheme.typography.titleLarge,
                        color = CarbonBlack
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    SummaryLine("Booking Type", "${tripConfig.bookingType.label} · ${tripConfig.packageType.label}")
                    SummaryLine("Pickup", "${tripConfig.pickupCity} · ${tripConfig.pickupHub}")
                    if (tripConfig.bookingType == BookingType.OUT_OF_STATION) {
                        SummaryLine("Destination", "${tripConfig.destinationCity} (${tripConfig.tripMode.label})")
                    }
                    SummaryLine("Schedule", "${tripConfig.pickupDateLabel} → ${tripConfig.returnDateLabel}")
                    SummaryLine("Included Allowance", "${fare.includedKm} km (Extra ${VehicleCatalog.formatInr(fare.extraKmRatePaise)}/km)")

                    HorizontalDivider(color = DividerMist, modifier = Modifier.padding(vertical = 10.dp))

                    SummaryLine("Base Fare", VehicleCatalog.formatInr(fare.baseFarePaise))
                    if (fare.addonsPaise > 0) {
                        SummaryLine("Selected Add-Ons", VehicleCatalog.formatInr(fare.addonsPaise))
                    }
                    if (fare.oneWayFeePaise > 0) {
                        SummaryLine("One-Way Drop Fee", VehicleCatalog.formatInr(fare.oneWayFeePaise))
                    }
                    SummaryLine("GST (18%)", VehicleCatalog.formatInr(fare.taxPaise))
                    SummaryLine("Refundable Deposit", VehicleCatalog.formatInr(fare.depositPaise))

                    HorizontalDivider(color = DividerMist, modifier = Modifier.padding(vertical = 10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Payable",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CarbonBlack
                        )
                        Text(
                            text = VehicleCatalog.formatInr(fare.totalPaise),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = GraphiteBlue
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onConfirmBookingClick,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SteelBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("confirm_booking_button")
                    ) {
                        Text(
                            text = "Confirm Booking",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Demonstration fleet specs & transparent INR pricing snapshot.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MetallicGrey,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun CheckoutScreen(
    vehicle: Vehicle,
    tripConfig: TripSearchConfig,
    selectedAddonIds: Set<String>,
    verificationStatus: String,
    isSubmitting: Boolean,
    onPayAndConfirm: (String) -> Unit,
    onBack: () -> Unit
) {
    val fare = remember(vehicle.id, tripConfig, selectedAddonIds) {
        VehicleCatalog.calculateFare(vehicle, tripConfig, selectedAddonIds)
    }
    var selectedMethod by remember { mutableStateOf("TEST_UPI") }

    val paymentMethods = listOf(
        Triple("TEST_UPI", "UPI (Test Payment)", Icons.Filled.QrCode2),
        Triple("TEST_CARD", "Debit / Credit Card (Test Payment)", Icons.Filled.CreditCard),
        Triple("TEST_NETBANKING", "Net Banking (Test Payment)", Icons.Filled.AccountBalance)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PearlWhite)
            .statusBarsPadding()
            .testTag("checkout_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CarbonBlack)
            }
            Text("Checkout & Payment", style = MaterialTheme.typography.titleLarge, color = CarbonBlack)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Vehicle Summary Card reusing approved side-profile asset
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = FrostWhite,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(vehicle.fullName, style = MaterialTheme.typography.titleLarge, color = CarbonBlack)
                            Text(
                                "${tripConfig.bookingType.label} · ${tripConfig.durationDays} day(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = GraphiteBlue
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "${tripConfig.pickupCity} · ${tripConfig.pickupHub}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MetallicGrey
                            )
                        }
                        VehicleAssetImage(
                            resId = vehicle.images.sideProfileRes,
                            contentDescription = vehicle.fullName,
                            transparentPng = vehicle.images.transparentPng,
                            modifier = Modifier
                                .width(114.dp)
                                .height(64.dp)
                        )
                    }
                }
            }

            // Verification status notice
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SoftSteelTint,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (verificationStatus == "VERIFIED") {
                            "Driver licence verified — express hub pickup enabled."
                        } else {
                            "Driver verification status: $verificationStatus. You can submit your Indian Driving Licence in Profile before vehicle pickup."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = GraphiteBlue,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Test Payment Selector (Clearly labelled Test Environment)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = FrostWhite,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Select Test Payment Method",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CarbonBlack
                        )
                        Text(
                            text = "Razorpay sandbox test mode — no real charge is processed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MetallicGrey
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        paymentMethods.forEach { (id, label, icon) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedMethod = id }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedMethod == id,
                                    onClick = { selectedMethod = id },
                                    colors = RadioButtonDefaults.colors(selectedColor = SteelBlue)
                                )
                                Icon(icon, contentDescription = null, tint = GraphiteBlue, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(label, style = MaterialTheme.typography.bodyMedium, color = CarbonBlack)
                            }
                        }
                    }
                }
            }

            // Payable Summary & Submit
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = FrostWhite,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        SummaryLine("Base Fare + Add-Ons", VehicleCatalog.formatInr(fare.baseFarePaise + fare.addonsPaise + fare.oneWayFeePaise))
                        SummaryLine("GST (18%)", VehicleCatalog.formatInr(fare.taxPaise))
                        SummaryLine("Refundable Security Deposit", VehicleCatalog.formatInr(fare.depositPaise))
                        HorizontalDivider(color = DividerMist, modifier = Modifier.padding(vertical = 10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Test Payment", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = CarbonBlack)
                            Text(VehicleCatalog.formatInr(fare.totalPaise), style = MaterialTheme.typography.titleLarge, color = GraphiteBlue)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { onPayAndConfirm(selectedMethod) },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SteelBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("checkout_pay_button")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            } else {
                                Text(
                                    text = "Complete Test Payment · ${VehicleCatalog.formatInr(fare.totalPaise)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookingConfirmationScreen(
    booking: BookingRecord,
    onCreateReturnReminder: () -> Unit,
    onViewMyRentals: () -> Unit,
    onBackHome: () -> Unit
) {
    val vehicle = remember(booking.vehicleId) {
        VehicleCatalog.findById(booking.vehicleId) ?: VehicleCatalog.teslaModel3()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PearlWhite)
            .statusBarsPadding()
            .testTag("booking_confirmation_screen"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(StatusVerifiedGreen.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Confirmed",
                        tint = StatusVerifiedGreen,
                        modifier = Modifier.size(38.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("Booking Confirmed", style = MaterialTheme.typography.headlineMedium, color = CarbonBlack)
                Text(
                    text = "Reference ${booking.bookingRef} · Saved to Cloud",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GraphiteBlue
                )
            }
        }

        item {
            VehicleAssetImage(
                resId = vehicle.images.sideProfileRes,
                contentDescription = vehicle.fullName,
                transparentPng = vehicle.images.transparentPng,
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .height(155.dp)
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = FrostWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(booking.vehicleName, style = MaterialTheme.typography.titleLarge, color = CarbonBlack)
                    Spacer(modifier = Modifier.height(10.dp))
                    SummaryLine("Pickup Hub", booking.pickupLocation)
                    SummaryLine("Schedule", "${booking.pickupDateLabel} → ${booking.returnDateLabel}")
                    SummaryLine("Included Km", "${booking.includedKm} km")
                    SummaryLine("Payment", "${booking.paymentMethod} (${booking.paymentStatus})")
                    SummaryLine("Total Paid", VehicleCatalog.formatInr(booking.totalPaise))
                }
            }
        }

        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCreateReturnReminder,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = SteelBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Remind Me 2 Hours Before Return", color = GraphiteBlue)
                }
                Button(
                    onClick = onViewMyRentals,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SteelBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirmation_view_rentals")
                ) {
                    Text("View in My Rentals", color = Color.White, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                OutlinedButton(
                    onClick = onBackHome,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Back to Home", color = GraphiteBlue)
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MetallicGrey,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = CarbonBlack,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.55f)
        )
    }
}
