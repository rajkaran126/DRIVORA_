package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VehicleCatalog
import com.example.model.BookingType
import com.example.model.PackageType
import com.example.model.TripMode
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
import java.util.Calendar

/**
 * Exact reproduction of Reference 02 Home Screen section order:
 * 1. Personalised greeting
 * 2. Featured Tesla Model 3 carousel (Image 2: tesla_featured.png)
 * 3. Choose Booking Type (Within City / Out of Station)
 * 4. Select Car Type
 * 5. Pickup & Return dynamic card
 * 6. Available Cars (Tesla Model 3 first with tesla_side_profile.png)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    firstName: String,
    tripConfig: TripSearchConfig,
    selectedCategory: VehicleCategory,
    availableVehicles: List<Vehicle>,
    wishlistIds: Set<String>,
    onSelectBookingType: (BookingType) -> Unit,
    onSelectPackageType: (PackageType) -> Unit,
    onSelectTripMode: (TripMode) -> Unit,
    onSelectCategory: (VehicleCategory) -> Unit,
    onSelectCity: (String) -> Unit,
    onSelectDestination: (String) -> Unit,
    onAdjustDays: (Int) -> Unit,
    onOpenVehicle: (String) -> Unit,
    onCompareVehicle: (String) -> Unit,
    onToggleWishlist: (Vehicle) -> Unit,
    onViewAllCars: () -> Unit,
    onOpenProfile: () -> Unit,
    onLocationFeedback: (String) -> Unit
) {
    val featuredVehicles = remember { VehicleCatalog.featuredCarouselVehicles() }
    val pagerState = rememberPagerState(pageCount = { featuredVehicles.size })
    var showCitySheet by remember { mutableStateOf(false) }
    var showDestinationSheet by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSelectCity("Bengaluru")
            onLocationFeedback("Pickup updated to Bengaluru · Indiranagar Hub")
        } else {
            onLocationFeedback("Location permission declined. Choose your city manually.")
        }
    }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good Morning"
            hour < 17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PearlWhite)
            .statusBarsPadding()
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        // 1. Personalised Greeting + Top-Right Shortcut Emblem
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "$greeting,\n$firstName",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 29.sp,
                        lineHeight = 35.sp
                    ),
                    color = CarbonBlack,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                // Minimal 3-dot circular profile shortcut matching Reference 02
                Surface(
                    shape = CircleShape,
                    color = FrostWhite,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenProfile)
                        .testTag("home_profile_shortcut")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(CarbonBlack)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(CarbonBlack)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(CarbonBlack)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Featured Tesla Vehicle Carousel (Image 2: tesla_featured.png — NO borders/boxes/overlays!)
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(198.dp)
                        .testTag("featured_vehicle_carousel")
                ) { page ->
                    val vehicle = featuredVehicles[page]
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { onOpenVehicle(vehicle.id) }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (vehicle.images.transparentPng) {
                            Image(
                                painter = painterResource(id = vehicle.images.featuredRes),
                                contentDescription = vehicle.fullName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth(0.96f)
                                    .height(188.dp)
                                    .testTag("featured_tesla_image")
                            )
                        } else {
                            VehicleAssetImage(
                                resId = vehicle.images.featuredRes,
                                contentDescription = vehicle.fullName,
                                transparentPng = false,
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .height(176.dp)
                            )
                        }
                    }
                }

                // Subtle carousel pagination indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                ) {
                    repeat(featuredVehicles.size) { index ->
                        val active = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .size(if (active) 8.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (active) SteelBlue else GraphiteBlue.copy(alpha = 0.4f))
                        )
                    }
                }
            }
        }

        // 3. Choose Booking Type
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = "Choose Booking Type",
                    style = MaterialTheme.typography.titleLarge,
                    color = CarbonBlack
                )
                Spacer(modifier = Modifier.height(12.dp))
                BookingTypeSelectorRow(
                    selected = tripConfig.bookingType,
                    onSelect = onSelectBookingType
                )
            }
        }

        // 4. Select Car Type
        item {
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Select Car Type",
                style = MaterialTheme.typography.titleLarge,
                color = CarbonBlack,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            CarTypeCategoryRow(
                selectedCategory = selectedCategory,
                onSelectCategory = onSelectCategory
            )
        }

        // 5. Pickup & Return Card (Dynamic for Within City vs Out of Station)
        item {
            Spacer(modifier = Modifier.height(20.dp))
            PickupAndReturnCard(
                tripConfig = tripConfig,
                onPickupCityClick = { showCitySheet = true },
                onDestinationClick = { showDestinationSheet = true },
                onUseCurrentLocation = {
                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                },
                onSelectPackage = onSelectPackageType,
                onSelectTripMode = onSelectTripMode,
                onAdjustDays = onAdjustDays,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        // 6. Available Cars
        item {
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Available Cars",
                    style = MaterialTheme.typography.titleLarge,
                    color = CarbonBlack
                )
                Text(
                    text = "View All",
                    style = MaterialTheme.typography.labelLarge,
                    color = GraphiteBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onViewAllCars)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("home_view_all_cars")
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (availableVehicles.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = FrostWhite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DirectionsCar,
                            contentDescription = null,
                            tint = MetallicGrey,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No vehicles match this category & booking mode",
                            style = MaterialTheme.typography.titleSmall,
                            color = CarbonBlack
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap All Cars or switch booking type to view more vehicles.",
                            style = MaterialTheme.typography.bodySmall,
                            color = GraphiteBlue
                        )
                    }
                }
            }
        } else {
            items(availableVehicles.take(5), key = { it.id }) { vehicle ->
                AvailableCarCard(
                    vehicle = vehicle,
                    showHourlyRate = tripConfig.bookingType == BookingType.WITHIN_CITY &&
                        tripConfig.packageType == PackageType.HOURLY,
                    isSaved = vehicle.id in wishlistIds,
                    onClick = { onOpenVehicle(vehicle.id) },
                    onCompare = { onCompareVehicle(vehicle.id) },
                    onToggleWishlist = { onToggleWishlist(vehicle) },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }
        }
    }

    if (showCitySheet) {
        ModalBottomSheet(
            onDismissRequest = { showCitySheet = false },
            containerColor = FrostWhite
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("Select Pickup City", style = MaterialTheme.typography.titleLarge, color = CarbonBlack)
                Spacer(modifier = Modifier.height(12.dp))
                VehicleCatalog.supportedCities.forEach { city ->
                    val selected = city == tripConfig.pickupCity
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) SoftSteelTint else Color.Transparent)
                            .clickable {
                                onSelectCity(city)
                                showCitySheet = false
                            }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = city,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = CarbonBlack
                        )
                        Text(
                            text = VehicleCatalog.cityHubs[city]?.firstOrNull() ?: "Central Hub",
                            style = MaterialTheme.typography.bodySmall,
                            color = GraphiteBlue
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showDestinationSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDestinationSheet = false },
            containerColor = FrostWhite
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("Select Outstation Destination", style = MaterialTheme.typography.titleLarge, color = CarbonBlack)
                Spacer(modifier = Modifier.height(12.dp))
                VehicleCatalog.outstationDestinations.forEach { (dest, distKm) ->
                    val selected = dest == tripConfig.destinationCity
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) SoftSteelTint else Color.Transparent)
                            .clickable {
                                onSelectDestination(dest)
                                showDestinationSheet = false
                            }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dest,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = CarbonBlack
                        )
                        Text(
                            text = "~${distKm} km one-way",
                            style = MaterialTheme.typography.bodySmall,
                            color = GraphiteBlue
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PickupAndReturnCard(
    tripConfig: TripSearchConfig,
    onPickupCityClick: () -> Unit,
    onDestinationClick: () -> Unit,
    onUseCurrentLocation: () -> Unit,
    onSelectPackage: (PackageType) -> Unit,
    onSelectTripMode: (TripMode) -> Unit,
    onAdjustDays: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = FrostWhite,
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("pickup_return_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pickup & Return",
                    style = MaterialTheme.typography.titleLarge,
                    color = CarbonBlack
                )

                // Dynamic Package or TripMode pill toggle
                if (tripConfig.bookingType == BookingType.WITHIN_CITY) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(PackageType.DAILY, PackageType.HOURLY).forEach { pkg ->
                            val active = tripConfig.packageType == pkg
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) SteelBlue else PearlWhite,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onSelectPackage(pkg) }
                            ) {
                                Text(
                                    text = pkg.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White else GraphiteBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TripMode.entries.forEach { mode ->
                            val active = tripConfig.tripMode == mode
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) SteelBlue else PearlWhite,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onSelectTripMode(mode) }
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White else GraphiteBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Pickup Location Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onPickupCityClick)
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = "Pickup location",
                    tint = GraphiteBlue,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (tripConfig.bookingType == BookingType.OUT_OF_STATION) "Starting City" else "Location",
                        style = MaterialTheme.typography.bodySmall,
                        color = MetallicGrey
                    )
                    Text(
                        text = "${tripConfig.pickupCity} · ${tripConfig.pickupHub}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CarbonBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onUseCurrentLocation,
                    modifier = Modifier.testTag("use_current_location_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.NearMe,
                        contentDescription = "Use current location",
                        tint = SteelBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (tripConfig.bookingType == BookingType.OUT_OF_STATION) {
                HorizontalDivider(color = DividerMist, modifier = Modifier.padding(vertical = 6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onDestinationClick)
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Route,
                        contentDescription = "Destination city",
                        tint = SteelBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Destination · Est. ${tripConfig.estimatedOutstationKm} km",
                            style = MaterialTheme.typography.bodySmall,
                            color = MetallicGrey
                        )
                        Text(
                            text = tripConfig.destinationCity,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CarbonBlack
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "Change destination",
                        tint = MetallicGrey
                    )
                }
            }

            HorizontalDivider(color = DividerMist, modifier = Modifier.padding(vertical = 6.dp))

            // Pickup date & time
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarToday,
                    contentDescription = "Pickup date",
                    tint = GraphiteBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pickup date & time",
                        style = MaterialTheme.typography.bodySmall,
                        color = MetallicGrey
                    )
                    Text(
                        text = tripConfig.pickupDateLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = CarbonBlack
                    )
                }
            }

            HorizontalDivider(color = DividerMist, modifier = Modifier.padding(vertical = 6.dp))

            // Return date & time with quick +/- duration stepper
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarToday,
                    contentDescription = "Return date",
                    tint = GraphiteBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Return date & time (${tripConfig.durationDays}d · ${tripConfig.selectedKmPackage} km)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MetallicGrey
                    )
                    Text(
                        text = tripConfig.returnDateLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = CarbonBlack
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = PearlWhite,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onAdjustDays(-1) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Remove, contentDescription = "Fewer days", tint = GraphiteBlue, modifier = Modifier.size(16.dp))
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = SteelBlue,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onAdjustDays(1) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Add, contentDescription = "Add day", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AvailableCarCard(
    vehicle: Vehicle,
    showHourlyRate: Boolean,
    isSaved: Boolean,
    onClick: () -> Unit,
    onCompare: () -> Unit,
    onToggleWishlist: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = FrostWhite,
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("vehicle_card_${vehicle.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (vehicle.electric) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(SteelBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = "Electric vehicle",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = vehicle.fullName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = CarbonBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (showHourlyRate) {
                        "${VehicleCatalog.formatInr(vehicle.hourlyRatePaise)}/hr"
                    } else {
                        "${VehicleCatalog.formatInr(vehicle.dailyRatePaise)}/day"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = GraphiteBlue
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RatingBadge(rating = vehicle.rating)
                    Text(
                        text = "${vehicle.transmission} · ${vehicle.seats} seats",
                        style = MaterialTheme.typography.labelSmall,
                        color = MetallicGrey
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = PearlWhite,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onCompare)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = "Compare vehicle",
                                tint = GraphiteBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Compare",
                                style = MaterialTheme.typography.labelSmall,
                                color = GraphiteBlue
                            )
                        }
                    }
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isSaved) "Remove from wishlist" else "Save to wishlist",
                        tint = if (isSaved) SteelBlue else MetallicGrey,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable(onClick = onToggleWishlist)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right-aligned proportional vehicle image (uses approved tesla_side_profile for Tesla Model 3!)
            VehicleAssetImage(
                resId = vehicle.images.thumbnailRes,
                contentDescription = vehicle.fullName,
                transparentPng = vehicle.images.transparentPng,
                modifier = Modifier
                    .width(126.dp)
                    .height(74.dp)
            )
        }
    }
}
