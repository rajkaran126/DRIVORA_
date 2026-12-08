package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BookingType
import com.example.model.Vehicle
import com.example.model.VehicleCategory
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.DividerMist
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GraphiteBlue
import com.example.ui.theme.MetallicGrey
import com.example.ui.theme.MutedGold
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.SoftSteelTint
import com.example.ui.theme.SteelBlue
import com.example.viewmodel.DrivoraDestination
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders any Drivora vehicle asset cleanly:
 * - Zero borders, zero artificial backgrounds, ContentScale.Fit, full wheels & bumpers preserved.
 * - Preserves Tesla Model 3 transparent PNGs directly against Pearl White / Frost White surfaces.
 */
@Composable
fun VehicleAssetImage(
    @DrawableRes resId: Int,
    contentDescription: String,
    transparentPng: Boolean,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = if (transparentPng) {
            modifier.background(Color.Transparent)
        } else {
            modifier.clip(RoundedCornerShape(14.dp))
        }
    )
}

/**
 * Interactive 360-Degree Vehicle Viewer component for Vehicle Details (optimized for Tesla Model 3
 * using all three approved high-resolution transparent PNG assets).
 * Users drag horizontally to smoothly orbit 0°–359° or tap quick studio angles / auto-spin.
 */
@Composable
fun Interactive360VehicleViewer(
    vehicle: Vehicle,
    initialAutoSpin: Boolean = false,
    modifier: Modifier = Modifier
) {
    var rotationDegrees by remember(vehicle.id) { mutableFloatStateOf(0f) }
    var autoSpin by remember(vehicle.id) { mutableStateOf(initialAutoSpin) }

    LaunchedEffect(autoSpin, vehicle.id) {
        while (autoSpin) {
            rotationDegrees = (rotationDegrees + 2.2f) % 360f
            delay(32L)
        }
    }

    val normalizedAngle = ((rotationDegrees % 360f) + 360f) % 360f

    // Map orbit angle to the closest high-resolution asset + horizontal mirror for 360° coverage
    data class OrbitFrame(
        @DrawableRes val resId: Int,
        val flipX: Boolean,
        val angleLabel: String,
        val tiltFactor: Float
    )

    val frame = remember(normalizedAngle, vehicle.id) {
        if (vehicle.id == "tesla_model_3") {
            when {
                normalizedAngle < 35f || normalizedAngle >= 325f ->
                    OrbitFrame(R.drawable.tesla_side_profile, false, "Side Profile", (normalizedAngle.let { if (it > 180f) it - 360f else it }) / 35f)
                normalizedAngle < 115f ->
                    OrbitFrame(R.drawable.tesla_onboarding, false, "Front Three-Quarter", (normalizedAngle - 75f) / 40f)
                normalizedAngle < 165f ->
                    OrbitFrame(R.drawable.tesla_featured, false, "Front Studio View", (normalizedAngle - 140f) / 25f)
                normalizedAngle < 215f ->
                    OrbitFrame(R.drawable.tesla_side_profile, true, "Opposite Profile", (normalizedAngle - 190f) / 25f)
                normalizedAngle < 280f ->
                    OrbitFrame(R.drawable.tesla_featured, true, "Opposite Front 3/4", (normalizedAngle - 247f) / 33f)
                else ->
                    OrbitFrame(R.drawable.tesla_onboarding, true, "Studio Three-Quarter", (normalizedAngle - 302f) / 23f)
            }
        } else {
            val mirrored = normalizedAngle in 135f..315f
            val label = when {
                normalizedAngle < 45f || normalizedAngle >= 315f -> "Primary Angle"
                normalizedAngle < 135f -> "Quarter Orbit"
                normalizedAngle < 225f -> "Opposite Side"
                else -> "Studio Turn"
            }
            OrbitFrame(vehicle.images.sideProfileRes, mirrored, label, sin(Math.toRadians(normalizedAngle.toDouble())).toFloat() * 0.4f)
        }
    }

    val animatedYaw by animateFloatAsState(
        targetValue = frame.tiltFactor * 9f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "yaw"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vehicle_360_viewer"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(214.dp)
                .pointerInput(vehicle.id) {
                    detectHorizontalDragGestures(
                        onDragStart = { autoSpin = false },
                        onHorizontalDrag = { _, dragAmount ->
                            rotationDegrees = (rotationDegrees + dragAmount * 0.65f) % 360f
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // Subtle metallic elliptical turntable floor guide
            Canvas(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .height(44.dp)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
            ) {
                val arcColor = MetallicGrey.copy(alpha = 0.35f)
                drawOval(
                    color = arcColor,
                    topLeft = Offset(0f, size.height * 0.25f),
                    size = Size(size.width, size.height * 0.65f),
                    style = Stroke(width = 2.dp.toPx())
                )
                // Active orbit indicator dot along ellipse
                val rad = Math.toRadians(normalizedAngle.toDouble())
                val cx = size.width / 2f + (size.width / 2f) * cos(rad).toFloat()
                val cy = size.height * 0.575f + (size.height * 0.325f) * sin(rad).toFloat()
                drawCircle(
                    color = SteelBlue,
                    radius = 5.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }

            AnimatedContent(
                targetState = Pair(frame.resId, frame.flipX),
                transitionSpec = {
                    fadeIn(animationSpec = tween(140)) togetherWith fadeOut(animationSpec = tween(140))
                },
                label = "tesla_orbit_asset"
            ) { (resId, flipX) ->
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = "${vehicle.fullName} ${frame.angleLabel}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(0.96f)
                        .height(190.dp)
                        .graphicsLayer {
                            scaleX = if (flipX) -1f else 1f
                            rotationY = if (flipX) -animatedYaw else animatedYaw
                            cameraDistance = 14f * density
                        }
                )
            }
        }

        // Studio angle indicator + interactive preset pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Autorenew,
                    contentDescription = "Drag to rotate 360 degrees",
                    tint = SteelBlue,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Drag to rotate · ${normalizedAngle.toInt()}° · ${frame.angleLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = GraphiteBlue
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = if (autoSpin) SteelBlue else FrostWhite,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { autoSpin = !autoSpin }
                    .testTag("toggle_360_autospin")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (autoSpin) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (autoSpin) "Pause spin" else "Auto spin",
                        tint = if (autoSpin) Color.White else GraphiteBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (autoSpin) "Spinning" else "360° Spin",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (autoSpin) Color.White else GraphiteBlue
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val presets = listOf(
            "Side 0°" to 0f,
            "Front 3/4" to 75f,
            "Showcase" to 140f,
            "Opposite" to 190f
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(presets) { (label, targetAngle) ->
                val selected = kotlin.math.abs(normalizedAngle - targetAngle) < 28f
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) GraphiteBlue else FrostWhite,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            autoSpin = false
                            rotationDegrees = targetAngle
                        }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Color.White else GraphiteBlue,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

/**
 * Reference 02 Booking Type Cards: Within City vs Out of Station
 */
@Composable
fun BookingTypeSelectorRow(
    selected: BookingType,
    onSelect: (BookingType) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BookingTypeCard(
            type = BookingType.WITHIN_CITY,
            selected = selected == BookingType.WITHIN_CITY,
            icon = Icons.Filled.Apartment,
            onClick = { onSelect(BookingType.WITHIN_CITY) },
            modifier = Modifier
                .weight(1f)
                .testTag("booking_type_within_city")
        )
        BookingTypeCard(
            type = BookingType.OUT_OF_STATION,
            selected = selected == BookingType.OUT_OF_STATION,
            icon = Icons.Filled.Landscape,
            onClick = { onSelect(BookingType.OUT_OF_STATION) },
            modifier = Modifier
                .weight(1f)
                .testTag("booking_type_outstation")
        )
    }
}

@Composable
private fun BookingTypeCard(
    type: BookingType,
    selected: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) SteelBlue else FrostWhite
    val titleColor = if (selected) Color.White else CarbonBlack
    val subColor = if (selected) Color.White.copy(alpha = 0.88f) else GraphiteBlue
    val iconColor = if (selected) Color.White else GraphiteBlue

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        tonalElevation = if (selected) 0.dp else 1.dp,
        shadowElevation = if (selected) 4.dp else 1.dp,
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier
                        .size(18.dp)
                        .align(Alignment.TopEnd)
                )
            }
            Row(
                modifier = Modifier.align(Alignment.CenterStart),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = type.label,
                    tint = iconColor,
                    modifier = Modifier.size(30.dp)
                )
                Column {
                    Text(
                        text = type.label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = type.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                        color = subColor,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

/**
 * Reference 02 Select Car Type horizontal category pills
 */
@Composable
fun CarTypeCategoryRow(
    selectedCategory: VehicleCategory,
    onSelectCategory: (VehicleCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val orderedCategories = listOf(
        VehicleCategory.ALL,
        VehicleCategory.HATCHBACK,
        VehicleCategory.SEDAN,
        VehicleCategory.SUV,
        VehicleCategory.LUXURY,
        VehicleCategory.ELECTRIC,
        VehicleCategory.MUV,
        VehicleCategory.SPORTS
    )

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(orderedCategories) { category ->
            val isSelected = selectedCategory == category
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) GraphiteBlue else FrostWhite,
                shadowElevation = if (isSelected) 3.dp else 1.dp,
                modifier = Modifier
                    .width(76.dp)
                    .height(74.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectCategory(category) }
                    .testTag("category_${category.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (category == VehicleCategory.ELECTRIC) {
                        Image(
                            painter = painterResource(id = R.drawable.tesla_side_profile),
                            contentDescription = "Electric Tesla Model 3",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                        )
                    } else {
                        Icon(
                            imageVector = when (category) {
                                VehicleCategory.ALL -> Icons.Filled.DirectionsCar
                                VehicleCategory.ELECTRIC -> Icons.Filled.Bolt
                                else -> Icons.Outlined.DirectionsCar
                            },
                            contentDescription = category.label,
                            tint = if (isSelected) Color.White else GraphiteBlue,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (category == VehicleCategory.ALL) "All" else category.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = if (isSelected) Color.White else CarbonBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Muted Gold Rating Pill (strictly uses Muted Gold #D8BD78 only for ratings)
 */
@Composable
fun RatingBadge(
    rating: Double,
    reviewCount: Int? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = "Rating",
            tint = MutedGold,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = if (reviewCount != null) "$rating ($reviewCount)" else "$rating",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = GraphiteBlue
        )
    }
}

/**
 * Reference 01 Vehicle Details Specification Row Card
 */
@Composable
fun SpecRowCard(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = FrostWhite,
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(PearlWhite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = GraphiteBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = CarbonBlack,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = CarbonBlack
            )
        }
    }
}

/**
 * Reference 02 Persistent 5-item Bottom Navigation with prominent Steel Blue central NOVA mic button
 */
@Composable
fun DrivoraBottomNavigation(
    currentScreen: DrivoraDestination,
    onNavigate: (DrivoraDestination) -> Unit,
    onNovaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = FrostWhite,
        shadowElevation = 10.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            BottomNavItem(
                label = "Home",
                selected = currentScreen == DrivoraDestination.HOME,
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                onClick = { onNavigate(DrivoraDestination.HOME) },
                testTag = "nav_home"
            )
            BottomNavItem(
                label = "Explore",
                selected = currentScreen == DrivoraDestination.EXPLORE || currentScreen == DrivoraDestination.COMPARE,
                selectedIcon = Icons.Filled.Search,
                unselectedIcon = Icons.Outlined.Search,
                onClick = { onNavigate(DrivoraDestination.EXPLORE) },
                testTag = "nav_explore"
            )

            // Prominent Central Circular Steel Blue NOVA Microphone Button
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .shadow(elevation = 6.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(SteelBlue, Color(0xFF5A8091))
                        )
                    )
                    .clickable(onClick = onNovaClick)
                    .testTag("nav_nova_mic"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "Activate NOVA Voice Assistant",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }

            BottomNavItem(
                label = "My Rentals",
                selected = currentScreen == DrivoraDestination.MY_RENTALS,
                selectedIcon = Icons.Outlined.CalendarToday,
                unselectedIcon = Icons.Outlined.CalendarToday,
                onClick = { onNavigate(DrivoraDestination.MY_RENTALS) },
                testTag = "nav_rentals"
            )
            BottomNavItem(
                label = "Profile",
                selected = currentScreen == DrivoraDestination.PROFILE,
                selectedIcon = Icons.Filled.Person,
                unselectedIcon = Icons.Outlined.Person,
                onClick = { onNavigate(DrivoraDestination.PROFILE) },
                testTag = "nav_profile"
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    val tint = if (selected) SteelBlue else GraphiteBlue
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 11.sp
            ),
            color = tint,
            maxLines = 1
        )
    }
}
