package com.azan.reminder.core

import android.content.Context
import android.location.Geocoder
import android.os.Handler
import android.os.Looper
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/**
 * High-performance offline and online location search provider.
 * Features:
 * 1. Comprehensive instant offline database (160+ major world cities, with Islamic authority mappings).
 * 2. Aliases/alternate spellings (e.g. Calicut -> Kozhikode, Mecca -> Makkah, Bangalore -> Bengaluru).
 * 3. Direct latitude/longitude coordinate parser (e.g. "25.2048, 55.2708" or "11.25 75.78").
 * 4. Asynchronous live Android Geocoder lookup for any city, village, town, or address worldwide.
 */
object CityDatabase {

    private val mainHandler = Handler(Looper.getMainLooper())

    // Database with city aliases for robust fuzzy matching
    data class CityEntry(
        val city: CityLocation,
        val aliases: List<String> = emptyList()
    )

    private val ENTRIES: List<CityEntry> = listOf(
        // === SAUDI ARABIA & GULF ===
        CityEntry(
            CityLocation("Makkah", "Saudi Arabia", Coordinates(21.4225, 39.8262), CalculationAuthority.UMM_AL_QURA, "Asia/Riyadh"),
            listOf("Mecca", "Macca", "Bakkah", "Holy Kaaba")
        ),
        CityEntry(
            CityLocation("Madinah", "Saudi Arabia", Coordinates(24.4686, 39.6142), CalculationAuthority.UMM_AL_QURA, "Asia/Riyadh"),
            listOf("Medina", "Madina", "Yathrib")
        ),
        CityEntry(
            CityLocation("Riyadh", "Saudi Arabia", Coordinates(24.7136, 46.6753), CalculationAuthority.UMM_AL_QURA, "Asia/Riyadh")
        ),
        CityEntry(
            CityLocation("Jeddah", "Saudi Arabia", Coordinates(21.4858, 39.1925), CalculationAuthority.UMM_AL_QURA, "Asia/Riyadh"),
            listOf("Jiddah", "Jedda")
        ),
        CityEntry(
            CityLocation("Dammam", "Saudi Arabia", Coordinates(26.4207, 50.0888), CalculationAuthority.UMM_AL_QURA, "Asia/Riyadh")
        ),
        CityEntry(
            CityLocation("Al Khobar", "Saudi Arabia", Coordinates(26.2172, 50.1971), CalculationAuthority.UMM_AL_QURA, "Asia/Riyadh"),
            listOf("Khobar")
        ),
        CityEntry(
            CityLocation("Taif", "Saudi Arabia", Coordinates(21.2854, 40.4222), CalculationAuthority.UMM_AL_QURA, "Asia/Riyadh")
        ),
        CityEntry(
            CityLocation("Tabuk", "Saudi Arabia", Coordinates(28.3835, 36.5662), CalculationAuthority.UMM_AL_QURA, "Asia/Riyadh")
        ),
        CityEntry(
            CityLocation("Abha", "Saudi Arabia", Coordinates(18.2164, 42.5053), CalculationAuthority.UMM_AL_QURA, "Asia/Riyadh")
        ),
        CityEntry(
            CityLocation("Jubail", "Saudi Arabia", Coordinates(27.0174, 49.6225), CalculationAuthority.UMM_AL_QURA, "Asia/Riyadh")
        ),
        CityEntry(
            CityLocation("Yanbu", "Saudi Arabia", Coordinates(24.0891, 38.0618), CalculationAuthority.UMM_AL_QURA, "Asia/Riyadh")
        ),
        CityEntry(
            CityLocation("Dubai", "United Arab Emirates", Coordinates(25.2048, 55.2708), CalculationAuthority.DUBAI, "Asia/Dubai")
        ),
        CityEntry(
            CityLocation("Abu Dhabi", "United Arab Emirates", Coordinates(24.4539, 54.3773), CalculationAuthority.DUBAI, "Asia/Dubai")
        ),
        CityEntry(
            CityLocation("Sharjah", "United Arab Emirates", Coordinates(25.3463, 55.4209), CalculationAuthority.DUBAI, "Asia/Dubai"),
            listOf("Shariqah")
        ),
        CityEntry(
            CityLocation("Ajman", "United Arab Emirates", Coordinates(25.4052, 55.5136), CalculationAuthority.DUBAI, "Asia/Dubai")
        ),
        CityEntry(
            CityLocation("Ras Al Khaimah", "United Arab Emirates", Coordinates(25.6741, 55.9804), CalculationAuthority.DUBAI, "Asia/Dubai"),
            listOf("RAK")
        ),
        CityEntry(
            CityLocation("Fujairah", "United Arab Emirates", Coordinates(25.1288, 56.3265), CalculationAuthority.DUBAI, "Asia/Dubai")
        ),
        CityEntry(
            CityLocation("Al Ain", "United Arab Emirates", Coordinates(24.2075, 55.7447), CalculationAuthority.DUBAI, "Asia/Dubai")
        ),
        CityEntry(
            CityLocation("Doha", "Qatar", Coordinates(25.2854, 51.5310), CalculationAuthority.QATAR, "Asia/Qatar")
        ),
        CityEntry(
            CityLocation("Al Wakrah", "Qatar", Coordinates(25.1768, 51.6048), CalculationAuthority.QATAR, "Asia/Qatar")
        ),
        CityEntry(
            CityLocation("Kuwait City", "Kuwait", Coordinates(29.3759, 47.9774), CalculationAuthority.KUWAIT, "Asia/Kuwait")
        ),
        CityEntry(
            CityLocation("Salmiya", "Kuwait", Coordinates(29.3344, 48.0772), CalculationAuthority.KUWAIT, "Asia/Kuwait")
        ),
        CityEntry(
            CityLocation("Manama", "Bahrain", Coordinates(26.2285, 50.5860), CalculationAuthority.UMM_AL_QURA, "Asia/Bahrain")
        ),
        CityEntry(
            CityLocation("Muscat", "Oman", Coordinates(23.5859, 58.4059), CalculationAuthority.UMM_AL_QURA, "Asia/Muscat")
        ),
        CityEntry(
            CityLocation("Salalah", "Oman", Coordinates(17.0151, 54.0924), CalculationAuthority.UMM_AL_QURA, "Asia/Muscat")
        ),

        // === INDIA & KERALA ===
        CityEntry(
            CityLocation("Kozhikode", "India", Coordinates(11.2588, 75.7804), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Calicut", "Kerala", "Malabar")
        ),
        CityEntry(
            CityLocation("Malappuram", "India", Coordinates(11.0510, 76.0711), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Manjeri", "Tirur", "Perinthalmanna", "Ponnani", "Kerala")
        ),
        CityEntry(
            CityLocation("Kochi", "India", Coordinates(9.9312, 76.2673), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Cochin", "Ernakulam", "Kerala")
        ),
        CityEntry(
            CityLocation("Thiruvananthapuram", "India", Coordinates(8.5241, 76.9366), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Trivandrum", "Kerala")
        ),
        CityEntry(
            CityLocation("Kannur", "India", Coordinates(11.8745, 75.3704), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Cannanore", "Thalassery", "Kerala")
        ),
        CityEntry(
            CityLocation("Kasaragod", "India", Coordinates(12.5102, 74.9852), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Kasargod", "Kanhangad", "Kerala")
        ),
        CityEntry(
            CityLocation("Palakkad", "India", Coordinates(10.7867, 76.6548), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Palghat", "Kerala")
        ),
        CityEntry(
            CityLocation("Thrissur", "India", Coordinates(10.5276, 76.2144), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Trichur", "Guruvayur", "Kerala")
        ),
        CityEntry(
            CityLocation("Kollam", "India", Coordinates(8.8932, 76.6141), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Quilon", "Kerala")
        ),
        CityEntry(
            CityLocation("Alappuzha", "India", Coordinates(9.4981, 76.3388), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Alleppey", "Kerala")
        ),
        CityEntry(
            CityLocation("Kottayam", "India", Coordinates(9.5916, 76.5222), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Kerala")
        ),
        CityEntry(
            CityLocation("Wayanad", "India", Coordinates(11.6854, 76.1320), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Kalpetta", "Sulthan Bathery", "Mananthavady", "Kerala")
        ),
        CityEntry(
            CityLocation("Mumbai", "India", Coordinates(19.0760, 72.8777), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Bombay", "Maharashtra")
        ),
        CityEntry(
            CityLocation("Delhi", "India", Coordinates(28.6139, 77.2090), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("New Delhi", "NCR")
        ),
        CityEntry(
            CityLocation("Bengaluru", "India", Coordinates(12.9716, 77.5946), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Bangalore", "Karnataka")
        ),
        CityEntry(
            CityLocation("Hyderabad", "India", Coordinates(17.3850, 78.4867), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Secunderabad", "Telangana")
        ),
        CityEntry(
            CityLocation("Chennai", "India", Coordinates(13.0827, 80.2707), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Madras", "Tamil Nadu")
        ),
        CityEntry(
            CityLocation("Kolkata", "India", Coordinates(22.5726, 88.3639), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Calcutta", "West Bengal")
        ),
        CityEntry(
            CityLocation("Ahmedabad", "India", Coordinates(23.0225, 72.5714), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Amdavad", "Gujarat")
        ),
        CityEntry(
            CityLocation("Surat", "India", Coordinates(21.1702, 72.8311), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Gujarat")
        ),
        CityEntry(
            CityLocation("Pune", "India", Coordinates(18.5204, 73.8567), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Poona", "Maharashtra")
        ),
        CityEntry(
            CityLocation("Jaipur", "India", Coordinates(26.9124, 75.7873), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Pink City", "Rajasthan")
        ),
        CityEntry(
            CityLocation("Lucknow", "India", Coordinates(26.8467, 80.9462), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Uttar Pradesh", "UP")
        ),
        CityEntry(
            CityLocation("Kanpur", "India", Coordinates(26.4499, 80.3319), CalculationAuthority.KARACHI, "Asia/Kolkata")
        ),
        CityEntry(
            CityLocation("Nagpur", "India", Coordinates(21.1458, 79.0882), CalculationAuthority.KARACHI, "Asia/Kolkata")
        ),
        CityEntry(
            CityLocation("Bhopal", "India", Coordinates(23.2599, 77.4126), CalculationAuthority.KARACHI, "Asia/Kolkata")
        ),
        CityEntry(
            CityLocation("Patna", "India", Coordinates(25.5941, 85.1376), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Bihar")
        ),
        CityEntry(
            CityLocation("Srinagar", "India", Coordinates(34.0837, 74.7973), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Kashmir")
        ),
        CityEntry(
            CityLocation("Varanasi", "India", Coordinates(25.3176, 82.9739), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Benares", "Kashi")
        ),
        CityEntry(
            CityLocation("Agra", "India", Coordinates(27.1767, 78.0081), CalculationAuthority.KARACHI, "Asia/Kolkata")
        ),
        CityEntry(
            CityLocation("Mangalore", "India", Coordinates(12.9141, 74.8560), CalculationAuthority.KARACHI, "Asia/Kolkata"),
            listOf("Mangaluru", "Karnataka")
        ),
        CityEntry(
            CityLocation("Coimbatore", "India", Coordinates(11.0168, 76.9558), CalculationAuthority.KARACHI, "Asia/Kolkata")
        ),
        CityEntry(
            CityLocation("Bhatkal", "India", Coordinates(13.9774, 74.5539), CalculationAuthority.KARACHI, "Asia/Kolkata")
        ),

        // === PAKISTAN & BANGLADESH ===
        CityEntry(
            CityLocation("Karachi", "Pakistan", Coordinates(24.8607, 67.0011), CalculationAuthority.KARACHI, "Asia/Karachi"),
            listOf("Sindh")
        ),
        CityEntry(
            CityLocation("Lahore", "Pakistan", Coordinates(31.5204, 74.3587), CalculationAuthority.KARACHI, "Asia/Karachi"),
            listOf("Punjab")
        ),
        CityEntry(
            CityLocation("Islamabad", "Pakistan", Coordinates(33.6844, 73.0479), CalculationAuthority.KARACHI, "Asia/Karachi"),
            listOf("Rawalpindi")
        ),
        CityEntry(
            CityLocation("Faisalabad", "Pakistan", Coordinates(31.4504, 73.1350), CalculationAuthority.KARACHI, "Asia/Karachi"),
            listOf("Lyallpur")
        ),
        CityEntry(
            CityLocation("Peshawar", "Pakistan", Coordinates(34.0151, 71.5249), CalculationAuthority.KARACHI, "Asia/Karachi")
        ),
        CityEntry(
            CityLocation("Multan", "Pakistan", Coordinates(30.1575, 71.5249), CalculationAuthority.KARACHI, "Asia/Karachi")
        ),
        CityEntry(
            CityLocation("Quetta", "Pakistan", Coordinates(30.1798, 66.9750), CalculationAuthority.KARACHI, "Asia/Karachi")
        ),
        CityEntry(
            CityLocation("Dhaka", "Bangladesh", Coordinates(23.8103, 90.4125), CalculationAuthority.KARACHI, "Asia/Dhaka"),
            listOf("Dacca")
        ),
        CityEntry(
            CityLocation("Chittagong", "Bangladesh", Coordinates(22.3569, 91.7832), CalculationAuthority.KARACHI, "Asia/Dhaka"),
            listOf("Chattogram")
        ),
        CityEntry(
            CityLocation("Sylhet", "Bangladesh", Coordinates(24.8949, 91.8687), CalculationAuthority.KARACHI, "Asia/Dhaka")
        ),

        // === MIDDLE EAST & NORTH AFRICA ===
        CityEntry(
            CityLocation("Cairo", "Egypt", Coordinates(30.0444, 31.2357), CalculationAuthority.EGYPTIAN, "Africa/Cairo"),
            listOf("Al Qahirah")
        ),
        CityEntry(
            CityLocation("Alexandria", "Egypt", Coordinates(31.2001, 29.9187), CalculationAuthority.EGYPTIAN, "Africa/Cairo"),
            listOf("Al Iskandariyah")
        ),
        CityEntry(
            CityLocation("Amman", "Jordan", Coordinates(31.9454, 35.9284), CalculationAuthority.EGYPTIAN, "Asia/Amman")
        ),
        CityEntry(
            CityLocation("Jerusalem", "Palestine", Coordinates(31.7683, 35.2137), CalculationAuthority.EGYPTIAN, "Asia/Jerusalem"),
            listOf("Al Quds", "Al-Quds", "Baitul Maqdis", "Quds")
        ),
        CityEntry(
            CityLocation("Beirut", "Lebanon", Coordinates(33.8938, 35.5018), CalculationAuthority.EGYPTIAN, "Asia/Beirut")
        ),
        CityEntry(
            CityLocation("Baghdad", "Iraq", Coordinates(33.3152, 44.3661), CalculationAuthority.EGYPTIAN, "Asia/Baghdad")
        ),
        CityEntry(
            CityLocation("Basra", "Iraq", Coordinates(30.5081, 47.7835), CalculationAuthority.EGYPTIAN, "Asia/Baghdad")
        ),
        CityEntry(
            CityLocation("Erbil", "Iraq", Coordinates(36.1901, 44.0091), CalculationAuthority.EGYPTIAN, "Asia/Baghdad"),
            listOf("Hawler")
        ),
        CityEntry(
            CityLocation("Najaf", "Iraq", Coordinates(31.9961, 44.3142), CalculationAuthority.EGYPTIAN, "Asia/Baghdad")
        ),
        CityEntry(
            CityLocation("Damascus", "Syria", Coordinates(33.5138, 36.2765), CalculationAuthority.EGYPTIAN, "Asia/Damascus"),
            listOf("Dimashq")
        ),
        CityEntry(
            CityLocation("Casablanca", "Morocco", Coordinates(33.5731, -7.5898), CalculationAuthority.EGYPTIAN, "Africa/Casablanca"),
            listOf("Dar al-Baida")
        ),
        CityEntry(
            CityLocation("Rabat", "Morocco", Coordinates(34.0209, -6.8416), CalculationAuthority.EGYPTIAN, "Africa/Casablanca")
        ),
        CityEntry(
            CityLocation("Marrakech", "Morocco", Coordinates(31.6295, -7.9811), CalculationAuthority.EGYPTIAN, "Africa/Casablanca"),
            listOf("Marrakesh")
        ),
        CityEntry(
            CityLocation("Fes", "Morocco", Coordinates(34.0181, -5.0078), CalculationAuthority.EGYPTIAN, "Africa/Casablanca"),
            listOf("Fez")
        ),
        CityEntry(
            CityLocation("Algiers", "Algeria", Coordinates(36.7538, 3.0588), CalculationAuthority.EGYPTIAN, "Africa/Algiers")
        ),
        CityEntry(
            CityLocation("Tunis", "Tunisia", Coordinates(36.8065, 10.1815), CalculationAuthority.EGYPTIAN, "Africa/Tunis")
        ),
        CityEntry(
            CityLocation("Tripoli", "Libya", Coordinates(32.8872, 13.1913), CalculationAuthority.EGYPTIAN, "Africa/Tripoli")
        ),
        CityEntry(
            CityLocation("Khartoum", "Sudan", Coordinates(15.5007, 32.5599), CalculationAuthority.EGYPTIAN, "Africa/Khartoum")
        ),
        CityEntry(
            CityLocation("Istanbul", "Türkiye", Coordinates(41.0082, 28.9784), CalculationAuthority.DIYANET, "Europe/Istanbul"),
            listOf("Turkey", "Constantinople")
        ),
        CityEntry(
            CityLocation("Ankara", "Türkiye", Coordinates(39.9334, 32.8597), CalculationAuthority.DIYANET, "Europe/Istanbul")
        ),
        CityEntry(
            CityLocation("Izmir", "Türkiye", Coordinates(38.4237, 27.1428), CalculationAuthority.DIYANET, "Europe/Istanbul")
        ),
        CityEntry(
            CityLocation("Konya", "Türkiye", Coordinates(37.8746, 32.4932), CalculationAuthority.DIYANET, "Europe/Istanbul")
        ),
        CityEntry(
            CityLocation("Tehran", "Iran", Coordinates(35.6892, 51.3890), CalculationAuthority.TEHRAN, "Asia/Tehran")
        ),
        CityEntry(
            CityLocation("Mashhad", "Iran", Coordinates(36.2605, 59.6168), CalculationAuthority.TEHRAN, "Asia/Tehran")
        ),

        // === SOUTHEAST ASIA ===
        CityEntry(
            CityLocation("Jakarta", "Indonesia", Coordinates(-6.2088, 106.8456), CalculationAuthority.SINGAPORE, "Asia/Jakarta")
        ),
        CityEntry(
            CityLocation("Surabaya", "Indonesia", Coordinates(-7.2575, 112.7521), CalculationAuthority.SINGAPORE, "Asia/Jakarta")
        ),
        CityEntry(
            CityLocation("Bandung", "Indonesia", Coordinates(-6.9175, 107.6191), CalculationAuthority.SINGAPORE, "Asia/Jakarta")
        ),
        CityEntry(
            CityLocation("Medan", "Indonesia", Coordinates(3.5952, 98.6722), CalculationAuthority.SINGAPORE, "Asia/Jakarta")
        ),
        CityEntry(
            CityLocation("Kuala Lumpur", "Malaysia", Coordinates(3.1390, 101.6869), CalculationAuthority.SINGAPORE, "Asia/Kuala_Lumpur"),
            listOf("KL")
        ),
        CityEntry(
            CityLocation("George Town", "Malaysia", Coordinates(5.4141, 100.3288), CalculationAuthority.SINGAPORE, "Asia/Kuala_Lumpur"),
            listOf("Penang")
        ),
        CityEntry(
            CityLocation("Johor Bahru", "Malaysia", Coordinates(1.4927, 103.7414), CalculationAuthority.SINGAPORE, "Asia/Kuala_Lumpur"),
            listOf("JB")
        ),
        CityEntry(
            CityLocation("Singapore", "Singapore", Coordinates(1.3521, 103.8198), CalculationAuthority.SINGAPORE, "Asia/Singapore")
        ),
        CityEntry(
            CityLocation("Bandar Seri Begawan", "Brunei", Coordinates(4.9031, 114.9398), CalculationAuthority.SINGAPORE, "Asia/Brunei"),
            listOf("Brunei")
        ),
        CityEntry(
            CityLocation("Bangkok", "Thailand", Coordinates(13.7563, 100.5018), CalculationAuthority.SINGAPORE, "Asia/Bangkok")
        ),
        CityEntry(
            CityLocation("Colombo", "Sri Lanka", Coordinates(6.9271, 79.8612), CalculationAuthority.KARACHI, "Asia/Colombo")
        ),

        // === EUROPE & UK ===
        CityEntry(
            CityLocation("London", "United Kingdom", Coordinates(51.5074, -0.1278), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/London"),
            listOf("UK", "England")
        ),
        CityEntry(
            CityLocation("Birmingham", "United Kingdom", Coordinates(52.4862, -1.8904), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/London"),
            listOf("UK", "West Midlands")
        ),
        CityEntry(
            CityLocation("Manchester", "United Kingdom", Coordinates(53.4808, -2.2426), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/London"),
            listOf("UK")
        ),
        CityEntry(
            CityLocation("Glasgow", "United Kingdom", Coordinates(55.8642, -4.2518), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/London"),
            listOf("Scotland")
        ),
        CityEntry(
            CityLocation("Leeds", "United Kingdom", Coordinates(53.8008, -1.5491), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/London")
        ),
        CityEntry(
            CityLocation("Bradford", "United Kingdom", Coordinates(53.7960, -1.7594), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/London")
        ),
        CityEntry(
            CityLocation("Paris", "France", Coordinates(48.8566, 2.3522), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Paris")
        ),
        CityEntry(
            CityLocation("Marseille", "France", Coordinates(43.2965, 5.3698), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Paris")
        ),
        CityEntry(
            CityLocation("Lyon", "France", Coordinates(45.7640, 4.8357), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Paris")
        ),
        CityEntry(
            CityLocation("Berlin", "Germany", Coordinates(52.5200, 13.4050), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Berlin"),
            listOf("Deutschland")
        ),
        CityEntry(
            CityLocation("Frankfurt", "Germany", Coordinates(50.1109, 8.6821), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Berlin")
        ),
        CityEntry(
            CityLocation("Munich", "Germany", Coordinates(48.1351, 11.5820), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Berlin"),
            listOf("München")
        ),
        CityEntry(
            CityLocation("Cologne", "Germany", Coordinates(50.9375, 6.9603), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Berlin"),
            listOf("Köln")
        ),
        CityEntry(
            CityLocation("Amsterdam", "Netherlands", Coordinates(52.3676, 4.9041), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Amsterdam"),
            listOf("Holland")
        ),
        CityEntry(
            CityLocation("Rotterdam", "Netherlands", Coordinates(51.9244, 4.4777), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Amsterdam")
        ),
        CityEntry(
            CityLocation("Brussels", "Belgium", Coordinates(50.8503, 4.3517), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Brussels"),
            listOf("Bruxelles")
        ),
        CityEntry(
            CityLocation("Vienna", "Austria", Coordinates(48.2082, 16.3738), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Vienna"),
            listOf("Wien")
        ),
        CityEntry(
            CityLocation("Zurich", "Switzerland", Coordinates(47.3769, 8.5417), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Zurich"),
            listOf("Zürich")
        ),
        CityEntry(
            CityLocation("Geneva", "Switzerland", Coordinates(46.2044, 6.1432), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Zurich"),
            listOf("Genève")
        ),
        CityEntry(
            CityLocation("Rome", "Italy", Coordinates(41.9028, 12.4964), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Rome"),
            listOf("Roma", "Italia")
        ),
        CityEntry(
            CityLocation("Milan", "Italy", Coordinates(45.4642, 9.1900), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Rome"),
            listOf("Milano")
        ),
        CityEntry(
            CityLocation("Madrid", "Spain", Coordinates(40.4168, -3.7038), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Madrid"),
            listOf("España")
        ),
        CityEntry(
            CityLocation("Barcelona", "Spain", Coordinates(41.3851, 2.1734), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Madrid")
        ),
        CityEntry(
            CityLocation("Dublin", "Ireland", Coordinates(53.3498, -6.2603), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Dublin")
        ),
        CityEntry(
            CityLocation("Stockholm", "Sweden", Coordinates(59.3293, 18.0686), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Stockholm")
        ),
        CityEntry(
            CityLocation("Oslo", "Norway", Coordinates(59.9139, 10.7522), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Oslo")
        ),
        CityEntry(
            CityLocation("Copenhagen", "Denmark", Coordinates(55.6761, 12.5683), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Copenhagen")
        ),
        CityEntry(
            CityLocation("Moscow", "Russia", Coordinates(55.7558, 37.6173), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Moscow")
        ),
        CityEntry(
            CityLocation("Kazan", "Russia", Coordinates(55.7887, 49.1221), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/Moscow"),
            listOf("Tatarstan")
        ),

        // === AMERICAS ===
        CityEntry(
            CityLocation("New York, NY", "USA", Coordinates(40.7128, -74.0060), CalculationAuthority.ISNA, "America/New_York"),
            listOf("NYC", "Manhattan", "Brooklyn", "Queens", "Bronx")
        ),
        CityEntry(
            CityLocation("Chicago, IL", "USA", Coordinates(41.8781, -87.6298), CalculationAuthority.ISNA, "America/Chicago"),
            listOf("Illinois")
        ),
        CityEntry(
            CityLocation("Los Angeles, CA", "USA", Coordinates(34.0522, -118.2437), CalculationAuthority.ISNA, "America/Los_Angeles"),
            listOf("LA", "California")
        ),
        CityEntry(
            CityLocation("Houston, TX", "USA", Coordinates(29.7604, -95.3698), CalculationAuthority.ISNA, "America/Chicago"),
            listOf("Texas")
        ),
        CityEntry(
            CityLocation("Dallas, TX", "USA", Coordinates(32.7767, -96.7970), CalculationAuthority.ISNA, "America/Chicago"),
            listOf("Fort Worth", "DFW", "Texas")
        ),
        CityEntry(
            CityLocation("San Francisco, CA", "USA", Coordinates(37.7749, -122.4194), CalculationAuthority.ISNA, "America/Los_Angeles"),
            listOf("Bay Area", "Silicon Valley", "SF")
        ),
        CityEntry(
            CityLocation("Washington, DC", "USA", Coordinates(38.9072, -77.0369), CalculationAuthority.ISNA, "America/New_York"),
            listOf("DC", "District of Columbia")
        ),
        CityEntry(
            CityLocation("Atlanta, GA", "USA", Coordinates(33.7490, -84.3880), CalculationAuthority.ISNA, "America/New_York"),
            listOf("Georgia")
        ),
        CityEntry(
            CityLocation("Miami, FL", "USA", Coordinates(25.7617, -80.1918), CalculationAuthority.ISNA, "America/New_York"),
            listOf("Florida")
        ),
        CityEntry(
            CityLocation("Detroit, MI", "USA", Coordinates(42.3314, -83.0458), CalculationAuthority.ISNA, "America/Detroit"),
            listOf("Dearborn", "Michigan")
        ),
        CityEntry(
            CityLocation("Toronto", "Canada", Coordinates(43.6532, -79.3832), CalculationAuthority.ISNA, "America/Toronto"),
            listOf("Ontario", "GTA", "Mississauga")
        ),
        CityEntry(
            CityLocation("Montreal", "Canada", Coordinates(45.5017, -73.5673), CalculationAuthority.ISNA, "America/Toronto"),
            listOf("Quebec")
        ),
        CityEntry(
            CityLocation("Vancouver", "Canada", Coordinates(49.2827, -123.1207), CalculationAuthority.ISNA, "America/Vancouver"),
            listOf("British Columbia", "BC")
        ),
        CityEntry(
            CityLocation("Calgary", "Canada", Coordinates(51.0447, -114.0719), CalculationAuthority.ISNA, "America/Edmonton"),
            listOf("Alberta")
        ),

        // === OCEANIA & AFRICA ===
        CityEntry(
            CityLocation("Sydney", "Australia", Coordinates(-33.8688, 151.2093), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Australia/Sydney"),
            listOf("NSW")
        ),
        CityEntry(
            CityLocation("Melbourne", "Australia", Coordinates(-37.8136, 144.9631), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Australia/Melbourne"),
            listOf("Victoria")
        ),
        CityEntry(
            CityLocation("Brisbane", "Australia", Coordinates(-27.4698, 153.0251), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Australia/Brisbane")
        ),
        CityEntry(
            CityLocation("Perth", "Australia", Coordinates(-31.9505, 115.8605), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Australia/Perth")
        ),
        CityEntry(
            CityLocation("Auckland", "New Zealand", Coordinates(-36.8485, 174.7633), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Pacific/Auckland")
        ),
        CityEntry(
            CityLocation("Johannesburg", "South Africa", Coordinates(-26.2041, 28.0473), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Africa/Johannesburg")
        ),
        CityEntry(
            CityLocation("Cape Town", "South Africa", Coordinates(-33.9249, 18.4241), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Africa/Johannesburg")
        ),
        CityEntry(
            CityLocation("Nairobi", "Kenya", Coordinates(-1.2921, 36.8219), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Africa/Nairobi")
        ),
        CityEntry(
            CityLocation("Lagos", "Nigeria", Coordinates(6.5244, 3.3792), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Africa/Lagos")
        ),
        CityEntry(
            CityLocation("Kano", "Nigeria", Coordinates(12.0022, 8.5920), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Africa/Lagos")
        )
    )

    val PRESET_CITIES: List<CityLocation> = ENTRIES.map { it.city }

    /**
     * Parses direct coordinates like "25.2048, 55.2708" or "11.2588 75.7804"
     */
    fun parseCoordinates(rawQuery: String): CityLocation? {
        val q = rawQuery.trim()
        val regex = """^\s*([+-]?\d+(?:\.\d+)?)\s*[,/ ]\s*([+-]?\d+(?:\.\d+)?)\s*$""".toRegex()
        val match = regex.find(q) ?: return null

        val lat = match.groupValues[1].toDoubleOrNull() ?: return null
        val lng = match.groupValues[2].toDoubleOrNull() ?: return null

        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null

        val auth = AstronomicalCalculator.getRecommendedAuthority(lat, lng)
        val latDir = if (lat >= 0) "N" else "S"
        val lngDir = if (lng >= 0) "E" else "W"
        val name = String.format(Locale.US, "%.4f° %s, %.4f° %s", abs(lat), latDir, abs(lng), lngDir)

        return CityLocation(
            name = name,
            country = "Custom Coordinates",
            coordinates = Coordinates(lat, lng),
            defaultAuthority = auth,
            timeZoneId = TimeZone.getDefault().id
        )
    }

    /**
     * Instant offline search matching city name, country, and alternate spellings/aliases.
     */
    fun searchOffline(rawQuery: String): List<CityLocation> {
        val q = rawQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) return PRESET_CITIES.take(20)

        // 1. Direct coordinate match?
        val parsedCoords = parseCoordinates(q)
        if (parsedCoords != null) {
            return listOf(parsedCoords)
        }

        // 2. Search preset database with prefix weighting
        val exactMatches = mutableListOf<CityLocation>()
        val prefixMatches = mutableListOf<CityLocation>()
        val containsMatches = mutableListOf<CityLocation>()

        for (entry in ENTRIES) {
            val nameLower = entry.city.name.lowercase(Locale.US)
            val countryLower = entry.city.country.lowercase(Locale.US)
            val aliasesLower = entry.aliases.map { it.lowercase(Locale.US) }

            when {
                nameLower == q || aliasesLower.contains(q) -> exactMatches.add(entry.city)
                nameLower.startsWith(q) || aliasesLower.any { it.startsWith(q) } -> prefixMatches.add(entry.city)
                nameLower.contains(q) || countryLower.contains(q) || aliasesLower.any { it.contains(q) } -> containsMatches.add(entry.city)
            }
        }

        val combined = (exactMatches + prefixMatches + containsMatches).distinctBy { it.name }
        return combined
    }

    /**
     * Comprehensive search combining instant offline results with asynchronous Geocoder online results.
     */
    fun searchAsync(
        context: Context,
        rawQuery: String,
        onInstantResults: (List<CityLocation>) -> Unit,
        onFinalResults: (List<CityLocation>) -> Unit
    ) {
        val q = rawQuery.trim()
        if (q.isEmpty()) {
            val initial = PRESET_CITIES.take(15)
            onInstantResults(initial)
            onFinalResults(initial)
            return
        }

        // Return offline matches instantly (0ms latency)
        val offlineMatches = searchOffline(q)
        onInstantResults(offlineMatches)

        // If coordinates parsed, no need to query Geocoder
        if (parseCoordinates(q) != null) {
            onFinalResults(offlineMatches)
            return
        }

        // Query Android Geocoder on background thread for any city worldwide
        Thread {
            try {
                if (Geocoder.isPresent()) {
                    val geocoder = Geocoder(context, Locale.getDefault())
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocationName(q, 6)
                    val onlineList = addresses?.mapNotNull { addr ->
                        val cityName = addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: addr.featureName ?: return@mapNotNull null
                        val country = addr.countryName ?: addr.countryCode ?: "World"
                        val lat = addr.latitude
                        val lng = addr.longitude
                        val auth = AstronomicalCalculator.getRecommendedAuthority(lat, lng, addr.countryCode)
                        CityLocation(
                            name = cityName,
                            country = country,
                            coordinates = Coordinates(lat, lng),
                            defaultAuthority = auth,
                            timeZoneId = TimeZone.getDefault().id
                        )
                    } ?: emptyList()

                    mainHandler.post {
                        val merged = (offlineMatches + onlineList).distinctBy { 
                            "${it.name.lowercase(Locale.US)}_${it.country.lowercase(Locale.US)}"
                        }
                        onFinalResults(merged)
                    }
                } else {
                    mainHandler.post { onFinalResults(offlineMatches) }
                }
            } catch (e: Exception) {
                mainHandler.post { onFinalResults(offlineMatches) }
            }
        }.start()
    }
}
