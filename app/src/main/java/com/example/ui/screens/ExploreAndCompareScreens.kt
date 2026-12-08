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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.VehicleCatalog
import com.example.model.BookingType
import com.example.model.PackageType
import com.example.model.SortOption
import com.example.model.TripSearchConfig
import com.example.model.Vehicle
import com.example.model.VehicleCategory
import com.example.ui.components.BookingTypeSelectorRow
import com.example.ui.components.CarTypeCategoryRow
import com.example.ui.components.RatingBadge
import com.example.ui.components.VehicleAssetImage
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.DividerMist
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GraphiteBlue
import com.example.ui.theme.MetallicGrey
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.SoftSteelTint
import com.example.ui.theme.SteelBlue
import com.example.viewmodel.ExploreFilters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreCarsScreen(
    tripConfig: TripSearchConfig,
    filters: ExploreFilters,
    vehicles: List<Vehicle>,
    wishlistIds: Set<String>,
    onSearchChange: (String) -> Unit,
    onSelectBookingType: (BookingType) -> Unit,
    onSelectCategory: (VehicleCategory) -> Unit,
    onUpdateFilters: (maxPrice: Int?, minSeats: Int?, electricOnly: Boolean?, sort: SortOption?) -> Unit,
    onResetFilters: () -> Unit,
    onOpenVehicle: (String) -> Unit,
    onOpenCompare: (String?, String?) -> Unit,
    onToggleWishlist: (Vehicle) -> Unit
) {
    var showFilterSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PearlWhite)
            .statusBarsPadding()
            .testTag("explore_screen"),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Explore Fleet", style = MaterialTheme.typography.headlineMedium, color = CarbonBlack)
                    Text(
                        text = "${vehicles.size} demonstration cars in ${tripConfig.pickupCity}",
                        style = MaterialTheme.typography.bodySmall,
                        color = GraphiteBlue
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SteelBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenCompare("tesla_model_3", null) }
                        .testTag("explore_compare_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = "Compare vehicles",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Compare",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Search Bar + Filter Button
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = filters.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search Tesla, SUV, Electric, Creta...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = GraphiteBlue) },
                    trailingIcon = {
                        if (filters.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = MetallicGrey)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = FrostWhite,
                        unfocusedContainerColor = FrostWhite,
                        focusedBorderColor = SteelBlue,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("explore_search_input")
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = GraphiteBlue,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showFilterSheet = true }
                        .testTag("explore_filter_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Tune, contentDescription = "Open filters", tint = Color.White)
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Booking type selector
        item {
            BookingTypeSelectorRow(
                selected = tripConfig.bookingType,
                onSelect = onSelectBookingType,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Category selector
        item {
            CarTypeCategoryRow(
                selectedCategory = filters.selectedCategory,
                onSelectCategory = onSelectCategory
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Sort Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SortOption.entries) { option ->
                    val active = filters.sortOption == option
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) SteelBlue else FrostWhite,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onUpdateFilters(null, null, null, option) }
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) Color.White else GraphiteBlue,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        items(vehicles, key = { it.id }) { vehicle ->
            AvailableCarCard(
                vehicle = vehicle,
                showHourlyRate = tripConfig.bookingType == BookingType.WITHIN_CITY &&
                    tripConfig.packageType == PackageType.HOURLY,
                isSaved = vehicle.id in wishlistIds,
                onClick = { onOpenVehicle(vehicle.id) },
                onCompare = { onOpenCompare("tesla_model_3", vehicle.id) },
                onToggleWishlist = { onToggleWishlist(vehicle) },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = FrostWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Filter Vehicles", style = MaterialTheme.typography.titleLarge, color = CarbonBlack)
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelLarge,
                        color = SteelBlue,
                        modifier = Modifier.clickable { onResetFilters() }
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "Max Daily Rate: ₹${filters.maxPriceRupees}/day",
                    style = MaterialTheme.typography.titleSmall,
                    color = CarbonBlack
                )
                Slider(
                    value = filters.maxPriceRupees.toFloat(),
                    onValueChange = { onUpdateFilters(it.toInt(), null, null, null) },
                    valueRange = 1500f..15000f,
                    colors = SliderDefaults.colors(thumbColor = SteelBlue, activeTrackColor = SteelBlue)
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("Minimum Seats", style = MaterialTheme.typography.titleSmall, color = CarbonBlack)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(2, 5, 7).forEach { seats ->
                        val active = filters.minSeats == seats
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) GraphiteBlue else PearlWhite,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onUpdateFilters(null, seats, null, null) }
                        ) {
                            Text(
                                text = "$seats+ Seats",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color.White else CarbonBlack,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Electric Vehicles Only", style = MaterialTheme.typography.titleSmall, color = CarbonBlack)
                    Switch(
                        checked = filters.electricOnly,
                        onCheckedChange = { onUpdateFilters(null, null, it, null) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SteelBlue)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = { showFilterSheet = false },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SteelBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Show ${vehicles.size} Vehicles", color = Color.White)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

/**
 * Side-by-Side Vehicle Comparison Screen:
 * Allows users to choose any two vehicles from the catalog (displaying exact Tesla Model 3 assets
 * when Tesla Model 3 is selected) and compare specifications, pricing, eligibility, and ratings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleComparisonScreen(
    leftVehicle: Vehicle,
    rightVehicle: Vehicle,
    onSelectLeft: (String) -> Unit,
    onSelectRight: (String) -> Unit,
    onSwap: () -> Unit,
    onOpenDetails: (String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    var pickingSide by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PearlWhite)
            .statusBarsPadding()
            .testTag("vehicle_comparison_screen")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("compare_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CarbonBlack)
            }
            Text(
                text = "Compare Vehicles",
                style = MaterialTheme.typography.titleLarge,
                color = CarbonBlack
            )
            IconButton(onClick = onSwap, modifier = Modifier.testTag("compare_swap_button")) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = "Swap vehicles", tint = SteelBlue)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Side-by-side Vehicle Hero Cards with exact mapped imagery
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompareVehicleHeaderCard(
                        vehicle = leftVehicle,
                        slotLabel = "Vehicle A",
                        onChangeClick = { pickingSide = "LEFT" },
                        onInspectClick = { onOpenDetails(leftVehicle.id, leftVehicle.id == "tesla_model_3") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("compare_slot_left")
                    )
                    CompareVehicleHeaderCard(
                        vehicle = rightVehicle,
                        slotLabel = "Vehicle B",
                        onChangeClick = { pickingSide = "RIGHT" },
                        onInspectClick = { onOpenDetails(rightVehicle.id, rightVehicle.id == "tesla_model_3") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("compare_slot_right")
                    )
                }
            }

            // Side-by-side Specification Comparison Matrix
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = FrostWhite,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Specification Breakdown",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CarbonBlack
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        CompareSpecRow(
                            label = "Daily Rate",
                            leftVal = "${VehicleCatalog.formatInr(leftVehicle.dailyRatePaise)}/day",
                            rightVal = "${VehicleCatalog.formatInr(rightVehicle.dailyRatePaise)}/day",
                            leftHighlight = leftVehicle.dailyRatePaise < rightVehicle.dailyRatePaise,
                            rightHighlight = rightVehicle.dailyRatePaise < leftVehicle.dailyRatePaise
                        )
                        CompareSpecRow(
                            label = "Hourly Rate",
                            leftVal = "${VehicleCatalog.formatInr(leftVehicle.hourlyRatePaise)}/hr",
                            rightVal = "${VehicleCatalog.formatInr(rightVehicle.hourlyRatePaise)}/hr",
                            leftHighlight = leftVehicle.hourlyRatePaise < rightVehicle.hourlyRatePaise,
                            rightHighlight = rightVehicle.hourlyRatePaise < leftVehicle.hourlyRatePaise
                        )
                        CompareSpecRow(
                            label = "Category",
                            leftVal = leftVehicle.primaryCategory.label,
                            rightVal = rightVehicle.primaryCategory.label
                        )
                        CompareSpecRow(
                            label = "Range / Mileage",
                            leftVal = leftVehicle.rangeOrMileageValue,
                            rightVal = rightVehicle.rangeOrMileageValue
                        )
                        CompareSpecRow(
                            label = "Battery / Fuel",
                            leftVal = leftVehicle.batteryOrEngineValue,
                            rightVal = rightVehicle.batteryOrEngineValue
                        )
                        CompareSpecRow(
                            label = "Charging / Luggage",
                            leftVal = leftVehicle.chargingOrFuelValue,
                            rightVal = rightVehicle.chargingOrFuelValue
                        )
                        CompareSpecRow(
                            label = "Transmission",
                            leftVal = leftVehicle.transmission,
                            rightVal = rightVehicle.transmission
                        )
                        CompareSpecRow(
                            label = "Seating Capacity",
                            leftVal = "${leftVehicle.seats} Seats",
                            rightVal = "${rightVehicle.seats} Seats",
                            leftHighlight = leftVehicle.seats > rightVehicle.seats,
                            rightHighlight = rightVehicle.seats > leftVehicle.seats
                        )
                        CompareSpecRow(
                            label = "Customer Rating",
                            leftVal = "★ ${leftVehicle.rating} (${leftVehicle.reviewCount})",
                            rightVal = "★ ${rightVehicle.rating} (${rightVehicle.reviewCount})",
                            leftHighlight = leftVehicle.rating > rightVehicle.rating,
                            rightHighlight = rightVehicle.rating > leftVehicle.rating
                        )
                        CompareSpecRow(
                            label = "Refundable Deposit",
                            leftVal = VehicleCatalog.formatInr(leftVehicle.depositPaise),
                            rightVal = VehicleCatalog.formatInr(rightVehicle.depositPaise),
                            leftHighlight = leftVehicle.depositPaise < rightVehicle.depositPaise,
                            rightHighlight = rightVehicle.depositPaise < leftVehicle.depositPaise
                        )
                        CompareSpecRow(
                            label = "Outstation Ready",
                            leftVal = if (leftVehicle.outstationEligible) "Eligible" else "City Only",
                            rightVal = if (rightVehicle.outstationEligible) "Eligible" else "City Only",
                            showDivider = false
                        )
                    }
                }
            }

            // Direct Action Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { onOpenDetails(leftVehicle.id, false) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SteelBlue),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Book ${leftVehicle.model}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = Color.White
                        )
                    }
                    Button(
                        onClick = { onOpenDetails(rightVehicle.id, false) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GraphiteBlue),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Book ${rightVehicle.model}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }

    if (pickingSide != null) {
        ModalBottomSheet(
            onDismissRequest = { pickingSide = null },
            containerColor = FrostWhite
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text(
                    text = if (pickingSide == "LEFT") "Select Vehicle A" else "Select Vehicle B",
                    style = MaterialTheme.typography.titleLarge,
                    color = CarbonBlack
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(VehicleCatalog.vehicles, key = { it.id }) { candidate ->
                        val isCurrent = (pickingSide == "LEFT" && candidate.id == leftVehicle.id) ||
                            (pickingSide == "RIGHT" && candidate.id == rightVehicle.id)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isCurrent) SoftSteelTint else PearlWhite,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (pickingSide == "LEFT") onSelectLeft(candidate.id)
                                    else onSelectRight(candidate.id)
                                    pickingSide = null
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VehicleAssetImage(
                                    resId = candidate.images.thumbnailRes,
                                    contentDescription = candidate.fullName,
                                    transparentPng = candidate.images.transparentPng,
                                    modifier = Modifier
                                        .width(82.dp)
                                        .height(48.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = candidate.fullName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = CarbonBlack
                                    )
                                    Text(
                                        text = "${VehicleCatalog.formatInr(candidate.dailyRatePaise)}/day · ${candidate.primaryCategory.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GraphiteBlue
                                    )
                                }
                                if (isCurrent) {
                                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = SteelBlue)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun CompareVehicleHeaderCard(
    vehicle: Vehicle,
    slotLabel: String,
    onChangeClick: () -> Unit,
    onInspectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = FrostWhite,
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = slotLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MetallicGrey
                )
                Text(
                    text = "Change",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = SteelBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onChangeClick)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            VehicleAssetImage(
                resId = vehicle.images.sideProfileRes,
                contentDescription = vehicle.fullName,
                transparentPng = vehicle.images.transparentPng,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = vehicle.fullName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = CarbonBlack,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${VehicleCatalog.formatInr(vehicle.dailyRatePaise)}/day",
                style = MaterialTheme.typography.bodySmall,
                color = GraphiteBlue
            )
            Spacer(modifier = Modifier.height(6.dp))
            RatingBadge(rating = vehicle.rating)
            if (vehicle.id == "tesla_model_3") {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SoftSteelTint,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onInspectClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Autorenew, contentDescription = null, tint = SteelBlue, modifier = Modifier.size(13.dp))
                        Text("360° View", style = MaterialTheme.typography.labelSmall, color = GraphiteBlue)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareSpecRow(
    label: String,
    leftVal: String,
    rightVal: String,
    leftHighlight: Boolean = false,
    rightHighlight: Boolean = false,
    showDivider: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MetallicGrey,
            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (leftHighlight) SoftSteelTint else PearlWhite.copy(alpha = 0.6f),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = leftVal,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (leftHighlight) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (leftHighlight) GraphiteBlue else CarbonBlack,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (rightHighlight) SoftSteelTint else PearlWhite.copy(alpha = 0.6f),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = rightVal,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (rightHighlight) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (rightHighlight) GraphiteBlue else CarbonBlack,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(color = DividerMist)
        }
    }
}
