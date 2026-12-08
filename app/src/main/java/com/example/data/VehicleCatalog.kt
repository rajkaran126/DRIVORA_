package com.example.data

import com.example.R
import com.example.model.BookingType
import com.example.model.FareBreakdown
import com.example.model.PackageType
import com.example.model.RentalAddon
import com.example.model.TripMode
import com.example.model.TripSearchConfig
import com.example.model.Vehicle
import com.example.model.VehicleCategory
import com.example.model.VehicleImageMapping
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

object VehicleCatalog {

    val supportedCities = listOf(
        "Bengaluru", "Mysuru", "Hyderabad", "Chennai",
        "Mumbai", "Pune", "Delhi", "Kochi", "Mangaluru"
    )

    val outstationDestinations = listOf(
        "Coorg" to 265,
        "Mysuru" to 150,
        "Chikmagalur" to 245,
        "Ooty" to 275,
        "Nandi Hills" to 62,
        "Goa" to 560,
        "Hyderabad" to 570,
        "Chennai" to 350,
        "Kochi" to 545
    )

    val cityHubs = mapOf(
        "Bengaluru" to listOf("Indiranagar Hub", "Koramangala 4th Block", "Kempegowda Airport", "Whitefield Tech Park"),
        "Mysuru" to listOf("Gokulam Hub", "Mysuru Railway Junction"),
        "Hyderabad" to listOf("HITEC City Hub", "Banjara Hills", "RGIA Airport"),
        "Chennai" to listOf("Adyar Hub", "OMR Tech Corridor", "Chennai Airport"),
        "Mumbai" to listOf("Bandra Kurla Complex", "Powai Hub", "CSMIA Terminal 2"),
        "Pune" to listOf("Koregaon Park", "Hinjewadi Phase 2"),
        "Delhi" to listOf("Connaught Place", "Aerocity Hub"),
        "Kochi" to listOf("MG Road Hub", "Cochin Airport"),
        "Mangaluru" to listOf("Kadri Hub", "Mangaluru Airport")
    )

    val availableAddons = listOf(
        RentalAddon("addon_protection", "Zero-Dep Protection", "Reduces damage liability on road trips", 49900L),
        RentalAddon("addon_driver", "Additional Driver", "Authorise a second verified driver", 35000L),
        RentalAddon("addon_child_seat", "ISOFIX Child Seat", "Safety-certified rear child seat", 29900L),
        RentalAddon("addon_delivery", "Doorstep Delivery", "Hub-to-door delivery & pickup", 39900L),
        RentalAddon("addon_extra_km", "Unlimited Km Boost", "Adds +250 km allowance to package", 69900L)
    )

    private val allCities = supportedCities.toSet()

    // Exact mandatory mapping for Tesla Model 3 using the 3 approved transparent PNG assets
    private val teslaModel3Images = VehicleImageMapping(
        onboardingRes = R.drawable.tesla_onboarding,
        featuredRes = R.drawable.tesla_featured,
        sideProfileRes = R.drawable.tesla_side_profile,
        thumbnailRes = R.drawable.tesla_side_profile,
        transparentPng = true
    )

    private val suvImages = VehicleImageMapping(
        onboardingRes = R.drawable.img_vehicle_suv_1796699552003,
        featuredRes = R.drawable.img_vehicle_suv_1796699552003,
        sideProfileRes = R.drawable.img_vehicle_suv_1796699552003,
        thumbnailRes = R.drawable.img_vehicle_suv_1796699552003,
        transparentPng = false
    )

    private val sedanImages = VehicleImageMapping(
        onboardingRes = R.drawable.img_vehicle_sedan_1796699552081,
        featuredRes = R.drawable.img_vehicle_sedan_1796699552081,
        sideProfileRes = R.drawable.img_vehicle_sedan_1796699552081,
        thumbnailRes = R.drawable.img_vehicle_sedan_1796699552081,
        transparentPng = false
    )

    private val hatchbackImages = VehicleImageMapping(
        onboardingRes = R.drawable.img_vehicle_hatchback_1796699553015,
        featuredRes = R.drawable.img_vehicle_hatchback_1796699553015,
        sideProfileRes = R.drawable.img_vehicle_hatchback_1796699553015,
        thumbnailRes = R.drawable.img_vehicle_hatchback_1796699553015,
        transparentPng = false
    )

    private val sportsImages = VehicleImageMapping(
        onboardingRes = R.drawable.img_vehicle_sports_1796699552357,
        featuredRes = R.drawable.img_vehicle_sports_1796699552357,
        sideProfileRes = R.drawable.img_vehicle_sports_1796699552357,
        thumbnailRes = R.drawable.img_vehicle_sports_1796699552357,
        transparentPng = false
    )

    // Demonstration fleet seeded for the Indian market (Tesla Model 3 is the hero vehicle)
    val vehicles: List<Vehicle> = listOf(
        // Featured Electric Flagship
        Vehicle(
            id = "tesla_model_3",
            brand = "Tesla",
            model = "Model 3",
            primaryCategory = VehicleCategory.ELECTRIC,
            categories = setOf(VehicleCategory.ELECTRIC, VehicleCategory.SEDAN, VehicleCategory.LUXURY),
            dailyRatePaise = 249900L,
            hourlyRatePaise = 34900L,
            depositPaise = 500000L,
            electric = true,
            rangeOrMileageLabel = "Electric Range",
            rangeOrMileageValue = "350 km",
            batteryOrEngineLabel = "Battery Capacity",
            batteryOrEngineValue = "60 kWh",
            chargingOrFuelLabel = "Charging",
            chargingOrFuelValue = "DC Fast / Type 2",
            transmission = "Auto",
            seats = 5,
            luggageBags = 3,
            rating = 4.9,
            reviewCount = 148,
            withinCityEligible = true,
            outstationEligible = true,
            oneWayEligible = true,
            availableCities = allCities,
            availableNow = true,
            featured = true,
            images = teslaModel3Images,
            highlightTag = "Featured EV · 360° Ready"
        ),
        // Electric Fleet
        Vehicle(
            id = "hyundai_ioniq_5",
            brand = "Hyundai",
            model = "IONIQ 5",
            primaryCategory = VehicleCategory.ELECTRIC,
            categories = setOf(VehicleCategory.ELECTRIC, VehicleCategory.SUV),
            dailyRatePaise = 349900L,
            hourlyRatePaise = 44900L,
            depositPaise = 600000L,
            electric = true,
            rangeOrMileageLabel = "Electric Range",
            rangeOrMileageValue = "480 km",
            batteryOrEngineLabel = "Battery Capacity",
            batteryOrEngineValue = "72.6 kWh",
            chargingOrFuelLabel = "Charging",
            chargingOrFuelValue = "800V Ultra Fast",
            transmission = "Auto",
            seats = 5,
            luggageBags = 4,
            rating = 4.8,
            reviewCount = 92,
            withinCityEligible = true,
            outstationEligible = true,
            oneWayEligible = true,
            availableCities = allCities,
            availableNow = true,
            featured = false,
            images = suvImages,
            highlightTag = "Long-Range EV"
        ),
        Vehicle(
            id = "tata_nexon_ev",
            brand = "Tata",
            model = "Nexon EV",
            primaryCategory = VehicleCategory.ELECTRIC,
            categories = setOf(VehicleCategory.ELECTRIC, VehicleCategory.SUV),
            dailyRatePaise = 189900L,
            hourlyRatePaise = 24900L,
            depositPaise = 300000L,
            electric = true,
            rangeOrMileageLabel = "Electric Range",
            rangeOrMileageValue = "325 km",
            batteryOrEngineLabel = "Battery Capacity",
            batteryOrEngineValue = "40.5 kWh",
            chargingOrFuelLabel = "Charging",
            chargingOrFuelValue = "CCS2 Fast Charge",
            transmission = "Auto",
            seats = 5,
            luggageBags = 3,
            rating = 4.6,
            reviewCount = 214,
            withinCityEligible = true,
            outstationEligible = true,
            oneWayEligible = false,
            availableCities = allCities,
            availableNow = true,
            featured = false,
            images = suvImages,
            highlightTag = "City EV Favorite"
        ),
        Vehicle(
            id = "bmw_i4",
            brand = "BMW",
            model = "i4 eDrive40",
            primaryCategory = VehicleCategory.ELECTRIC,
            categories = setOf(VehicleCategory.ELECTRIC, VehicleCategory.LUXURY, VehicleCategory.SEDAN),
            dailyRatePaise = 499900L,
            hourlyRatePaise = 64900L,
            depositPaise = 1000000L,
            electric = true,
            rangeOrMileageLabel = "Electric Range",
            rangeOrMileageValue = "490 km",
            batteryOrEngineLabel = "Battery Capacity",
            batteryOrEngineValue = "83.9 kWh",
            chargingOrFuelLabel = "Charging",
            chargingOrFuelValue = "205 kW DC Fast",
            transmission = "Auto",
            seats = 5,
            luggageBags = 3,
            rating = 4.9,
            reviewCount = 67,
            withinCityEligible = true,
            outstationEligible = true,
            oneWayEligible = true,
            availableCities = allCities,
            availableNow = true,
            featured = false,
            images = sedanImages,
            highlightTag = "Executive EV"
        ),
        // Hatchbacks
        Vehicle(
            id = "maruti_swift",
            brand = "Maruti Suzuki",
            model = "Swift",
            primaryCategory = VehicleCategory.HATCHBACK,
            categories = setOf(VehicleCategory.HATCHBACK),
            dailyRatePaise = 119900L,
            hourlyRatePaise = 15900L,
            depositPaise = 200000L,
            electric = false,
            rangeOrMileageLabel = "Mileage",
            rangeOrMileageValue = "24.8 km/l",
            batteryOrEngineLabel = "Fuel Type",
            batteryOrEngineValue = "Petrol",
            chargingOrFuelLabel = "Luggage",
            chargingOrFuelValue = "2 Bags",
            transmission = "Auto",
            seats = 5,
            luggageBags = 2,
            rating = 4.5,
            reviewCount = 340,
            withinCityEligible = true,
            outstationEligible = true,
            oneWayEligible = true,
            availableCities = allCities,
            availableNow = true,
            featured = false,
            images = hatchbackImages,
            highlightTag = "Agile City Hatch"
        ),
        Vehicle(
            id = "hyundai_i20",
            brand = "Hyundai",
            model = "i20 Asta",
            primaryCategory = VehicleCategory.HATCHBACK,
            categories = setOf(VehicleCategory.HATCHBACK),
            dailyRatePaise = 139900L,
            hourlyRatePaise = 18900L,
            depositPaise = 200000L,
            electric = false,
            rangeOrMileageLabel = "Mileage",
            rangeOrMileageValue = "20.4 km/l",
            batteryOrEngineLabel = "Fuel Type",
            batteryOrEngineValue = "Petrol",
            chargingOrFuelLabel = "Luggage",
            chargingOrFuelValue = "2 Bags",
            transmission = "Auto",
            seats = 5,
            luggageBags = 2,
            rating = 4.6,
            reviewCount = 198,
            withinCityEligible = true,
            outstationEligible = true,
            oneWayEligible = false,
            availableCities = allCities,
            availableNow = true,
            featured = false,
            images = hatchbackImages,
            highlightTag = "Premium Hatch"
        ),
        // Sedans
        Vehicle(
            id = "honda_city",
            brand = "Honda",
            model = "City ZX",
            primaryCategory = VehicleCategory.SEDAN,
            categories = setOf(VehicleCategory.SEDAN),
            dailyRatePaise = 179900L,
            hourlyRatePaise = 23900L,
            depositPaise = 300000L,
            electric = false,
            rangeOrMileageLabel = "Mileage",
            rangeOrMileageValue = "18.4 km/l",
            batteryOrEngineLabel = "Fuel Type",
            batteryOrEngineValue = "Petrol",
            chargingOrFuelLabel = "Luggage",
            chargingOrFuelValue = "3 Bags",
            transmission = "Auto",
            seats = 5,
            luggageBags = 3,
            rating = 4.7,
            reviewCount = 276,
            withinCityEligible = true,
            outstationEligible = true,
            oneWayEligible = true,
            availableCities = allCities,
            availableNow = true,
            featured = false,
            images = sedanImages,
            highlightTag = "Business Sedan"
        ),
        Vehicle(
            id = "skoda_slavia",
            brand = "Skoda",
            model = "Slavia 1.5 TSI",
            primaryCategory = VehicleCategory.SEDAN,
            categories = setOf(VehicleCategory.SEDAN),
            dailyRatePaise = 199900L,
            hourlyRatePaise = 26900L,
            depositPaise = 350000L,
            electric = false,
            rangeOrMileageLabel = "Mileage",
            rangeOrMileageValue = "19.0 km/l",
            batteryOrEngineLabel = "Fuel Type",
            batteryOrEngineValue = "Petrol",
            chargingOrFuelLabel = "Luggage",
            chargingOrFuelValue = "4 Bags",
            transmission = "Auto",
            seats = 5,
            luggageBags = 4,
            rating = 4.7,
            reviewCount = 134,
            withinCityEligible = true,
            outstationEligible = true,
            oneWayEligible = true,
            availableCities = allCities,
            availableNow = true,
            featured = false,
            images = sedanImages,
            highlightTag = "Highway Cruiser"
        ),
        // SUVs
        Vehicle(
            id = "hyundai_creta",
            brand = "Hyundai",
            model = "Creta SX(O)",
            primaryCategory = VehicleCategory.SUV,
            categories = setOf(VehicleCategory.SUV),
            dailyRatePaise = 219900L,
            hourlyRatePaise = 28900L,
            depositPaise = 400000L,
            electric = false,
            rangeOrMileageLabel = "Mileage",
            rangeOrMileageValue = "17.4 km/l",
            batteryOrEngineLabel = "Fuel Type",
            batteryOrEngineValue = "Diesel",
            chargingOrFuelLabel = "Luggage",
            chargingOrFuelValue = "4 Bags",
            transmission = "Auto",
            seats = 5,
            luggageBags = 4,
            rating = 4.8,
            reviewCount = 312,
            withinCityEligible = true,
            outstationEligible = true,
            oneWayEligible = true,
            availableCities = allCities,
            availableNow = true,
            featured = true,
            images = suvImages,
            highlightTag = "Top Road-Trip SUV"
        ),
        Vehicle(
            id = "mahindra_scorpio_n",
            brand = "Mahindra",
            model = "Scorpio N Z8L",
            primaryCategory = VehicleCategory.SUV,
            categories = setOf(VehicleCategory.SUV, VehicleCategory.MUV),
            dailyRatePaise = 269900L,
            hourlyRatePaise = 35900L,
            depositPaise = 500000L,
            electric = false,
            rangeOrMileageLabel = "Mileage",
            rangeOrMileageValue = "15.2 km/l",
            batteryOrEngineLabel = "Fuel Type",
            batteryOrEngineValue = "Diesel",
            chargingOrFuelLabel = "Luggage",
            chargingOrFuelValue = "4 Bags",
            transmission = "Auto",
            seats = 7,
            luggageBags = 4,
            rating = 4.8,
            reviewCount = 185,
            withinCityEligible = true,
            outstationEligible = true,
            oneWayEligible = true,
            availableCities = allCities,
            availableNow = true,
            featured = false,
            images = suvImages,
            highlightTag = "7-Seater Outstation"
        ),
        Vehicle(
            id = "mahindra_thar",
            brand = "Mahindra",
            model = "Thar LX 4x4",
            primaryCategory = VehicleCategory.SUV,
            categories = setOf(VehicleCategory.SUV),
            dailyRatePaise = 259900L,
            hourlyRatePaise = 33900L,
            depositPaise = 500000L,
            electric = false,
            rangeOrMileageLabel = "Mileage",
            rangeOrMileageValue = "15.0 km/l",
            batteryOrEngineLabel = "Fuel Type",
            batteryOrEngineValue = "Diesel",
            chargingOrFuelLabel = "Luggage",
            chargingOrFuelValue = "2 Bags",
            transmission = "Auto",
            seats = 4,
            luggageBags = 2,
            rating = 4.7,
            reviewCount = 229,
            withinCityEligible = false,
            outstationEligible = true,
            oneWayEligible = false,
            availableCities = allCities,
            availableNow = true,
            featured = false,
            images = suvImages,
            highlightTag = "Coorg & Hill Ready"
        ),
        // MUVs
        Vehicle(
            id = "toyota_innova_hycross",
            brand = "Toyota",
            model = "Innova Hycross",
            primaryCategory = VehicleCategory.MUV,
            categories = setOf(VehicleCategory.MUV, VehicleCategory.SUV),
            dailyRatePaise = 299900L,
            hourlyRatePaise = 38900L,
            depositPaise = 500000L,
            electric = false,
            rangeOrMileageLabel = "Mileage",
            rangeOrMileageValue = "23.2 km/l",
            batteryOrEngineLabel = "Fuel Type",
            batteryOrEngineValue = "Hybrid",
            chargingOrFuelLabel = "Luggage",
            chargingOrFuelValue = "5 Bags",
            transmission = "Auto",
            seats = 7,
            luggageBags = 5,
            rating = 4.9,
            reviewCount = 247,
            withinCityEligible = true,
            outstationEligible = true,
            oneWayEligible = true,
            availableCities = allCities,
            availableNow = true,
            featured = false,
            images = suvImages,
            highlightTag = "Family 7-Seater Hybrid"
        ),
        Vehicle(
            id = "kia_carens",
            brand = "Kia",
            model = "Carens Luxury+",
            primaryCategory = VehicleCategory.MUV,
            categories = setOf(VehicleCategory.MUV),
            dailyRatePaise = 229900L,
            hourlyRatePaise = 29900L,
            depositPaise = 400000L,
            electric = false,
            rangeOrMileageLabel = "Mileage",
            rangeOrMileageValue = "16.5 km/l",
            batteryOrEngineLabel = "Fuel Type",
            batteryOrEngineValue = "Petrol",
            chargingOrFuelLabel = "Luggage",
            chargingOrFuelValue = "4 Bags",
            transmission = "Auto",
            seats = 7,
            luggageBags = 4,
            rating = 4.6,
            reviewCount = 161,
            withinCityEligible = true,
            outstationEligible = true,
            oneWayEligible = false,
            availableCities = allCities,
            availableNow = true,
            featured = false,
            images = suvImages,
            highlightTag = "Spacious 7-Seater"
        ),
        // Luxury
        Vehicle(
            id = "mercedes_s_class",
            brand = "Mercedes-Benz",
            model = "S-Class S450",
            primaryCategory = VehicleCategory.LUXURY,
            categories = setOf(VehicleCategory.LUXURY, VehicleCategory.SEDAN),
            dailyRatePaise = 799900L,
            hourlyRatePaise = 109900L,
            depositPaise = 1500000L,
            electric = false,
            rangeOrMileageLabel = "Mileage",
            rangeOrMileageValue = "12.8 km/l",
            batteryOrEngineLabel = "Fuel Type",
            batteryOrEngineValue = "Petrol Hybrid",
            chargingOrFuelLabel = "Luggage",
            chargingOrFuelValue = "4 Bags",
            transmission = "Auto",
            seats = 5,
            luggageBags = 4,
            rating = 4.9,
            reviewCount = 58,
            withinCityEligible = true,
            outstationEligible = true,
            oneWayEligible = false,
            availableCities = allCities,
            availableNow = true,
            featured = false,
            images = sedanImages,
            highlightTag = "Flagship Luxury"
        ),
        Vehicle(
            id = "bmw_3_series",
            brand = "BMW",
            model = "3 Series Gran Limousine",
            primaryCategory = VehicleCategory.LUXURY,
            categories = setOf(VehicleCategory.LUXURY, VehicleCategory.SEDAN),
            dailyRatePaise = 449900L,
            hourlyRatePaise = 59900L,
            depositPaise = 1000000L,
            electric = false,
            rangeOrMileageLabel = "Mileage",
            rangeOrMileageValue = "15.3 km/l",
            batteryOrEngineLabel = "Fuel Type",
            batteryOrEngineValue = "Petrol",
            chargingOrFuelLabel = "Luggage",
            chargingOrFuelValue = "3 Bags",
            transmission = "Auto",
            seats = 5,
            luggageBags = 3,
            rating = 4.8,
            reviewCount = 113,
            withinCityEligible = true,
            outstationEligible = true,
            oneWayEligible = true,
            availableCities = allCities,
            availableNow = true,
            featured = false,
            images = sedanImages,
            highlightTag = "Under ₹5k Luxury"
        ),
        // Sports
        Vehicle(
            id = "porsche_911",
            brand = "Porsche",
            model = "911 Carrera",
            primaryCategory = VehicleCategory.SPORTS,
            categories = setOf(VehicleCategory.SPORTS, VehicleCategory.LUXURY),
            dailyRatePaise = 1199900L,
            hourlyRatePaise = 159900L,
            depositPaise = 2500000L,
            electric = false,
            rangeOrMileageLabel = "Mileage",
            rangeOrMileageValue = "10.6 km/l",
            batteryOrEngineLabel = "Fuel Type",
            batteryOrEngineValue = "Petrol",
            chargingOrFuelLabel = "Luggage",
            chargingOrFuelValue = "1 Bag",
            transmission = "Auto",
            seats = 2,
            luggageBags = 1,
            rating = 5.0,
            reviewCount = 41,
            withinCityEligible = true,
            outstationEligible = true,
            oneWayEligible = false,
            availableCities = allCities,
            availableNow = true,
            featured = true,
            images = sportsImages,
            highlightTag = "Grand Tourer"
        ),
        Vehicle(
            id = "bmw_m4",
            brand = "BMW",
            model = "M4 Competition",
            primaryCategory = VehicleCategory.SPORTS,
            categories = setOf(VehicleCategory.SPORTS, VehicleCategory.LUXURY),
            dailyRatePaise = 899900L,
            hourlyRatePaise = 119900L,
            depositPaise = 2000000L,
            electric = false,
            rangeOrMileageLabel = "Mileage",
            rangeOrMileageValue = "10.2 km/l",
            batteryOrEngineLabel = "Fuel Type",
            batteryOrEngineValue = "Petrol",
            chargingOrFuelLabel = "Luggage",
            chargingOrFuelValue = "2 Bags",
            transmission = "Auto",
            seats = 4,
            luggageBags = 2,
            rating = 4.9,
            reviewCount = 34,
            withinCityEligible = true,
            outstationEligible = true,
            oneWayEligible = false,
            availableCities = allCities,
            availableNow = true,
            featured = false,
            images = sportsImages,
            highlightTag = "Track Precision"
        )
    )

    fun findById(id: String): Vehicle? = vehicles.firstOrNull { it.id == id }

    fun teslaModel3(): Vehicle = vehicles.first { it.id == "tesla_model_3" }

    fun featuredCarouselVehicles(): List<Vehicle> =
        listOf(
            teslaModel3(),
            vehicles.first { it.id == "hyundai_creta" },
            vehicles.first { it.id == "porsche_911" }
        )

    fun calculateFare(
        vehicle: Vehicle,
        trip: TripSearchConfig,
        selectedAddonIds: Set<String>
    ): FareBreakdown {
        val baseFare = when {
            trip.bookingType == BookingType.WITHIN_CITY && trip.packageType == PackageType.HOURLY -> {
                val hours = max(4, trip.durationHours)
                vehicle.hourlyRatePaise * hours
            }
            trip.bookingType == BookingType.OUT_OF_STATION -> {
                val days = max(1, trip.durationDays)
                (vehicle.dailyRatePaise * days * 1.12).roundToLong()
            }
            else -> {
                val days = max(1, trip.durationDays)
                vehicle.dailyRatePaise * days
            }
        }

        val addonsPaise = availableAddons
            .filter { it.id in selectedAddonIds }
            .sumOf { it.pricePaise }

        val oneWayFeePaise = if (
            trip.bookingType == BookingType.OUT_OF_STATION &&
            trip.tripMode == TripMode.ONE_WAY
        ) 149900L else 0L

        val subtotal = baseFare + addonsPaise + oneWayFeePaise
        val taxPaise = (subtotal * 0.18).roundToLong()
        val totalPaise = subtotal + taxPaise + vehicle.depositPaise

        val baseKm = when {
            trip.bookingType == BookingType.WITHIN_CITY && trip.packageType == PackageType.HOURLY ->
                max(4, trip.durationHours) * 15
            trip.bookingType == BookingType.OUT_OF_STATION ->
                max(250, max(1, trip.durationDays) * 300)
            else ->
                max(1, trip.durationDays) * 150
        }
        val extraBoostKm = if ("addon_extra_km" in selectedAddonIds) 250 else 0

        return FareBreakdown(
            baseFarePaise = baseFare,
            addonsPaise = addonsPaise,
            oneWayFeePaise = oneWayFeePaise,
            taxPaise = taxPaise,
            depositPaise = vehicle.depositPaise,
            totalPaise = totalPaise,
            includedKm = baseKm + extraBoostKm,
            extraKmRatePaise = if (vehicle.electric) 1200L else 1500L
        )
    }

    fun formatInr(paise: Long): String {
        val rupees = paise / 100L
        val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))
        return "₹${formatter.format(rupees)}"
    }
}
