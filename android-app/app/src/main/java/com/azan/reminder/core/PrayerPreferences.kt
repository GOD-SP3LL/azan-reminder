package com.azan.reminder.core

import android.content.Context
import android.content.SharedPreferences

class PrayerPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("azan_prefs", Context.MODE_PRIVATE)

    var cityName: String
        get() {
            val saved = prefs.getString("city_name", null)
            if (saved != null) return saved
            return AstronomicalCalculator.getDefaultLocationFromSystem().name
        }
        set(value) = prefs.edit().putString("city_name", value).apply()

    var authority: CalculationAuthority
        get() {
            val name = prefs.getString("authority", null)
            if (name != null) {
                try {
                    return CalculationAuthority.valueOf(name)
                } catch (_: Exception) {}
            }
            return AstronomicalCalculator.getDefaultLocationFromSystem().defaultAuthority
        }
        set(value) = prefs.edit().putString("authority", value.name).apply()

    var madhab: Madhab
        get() {
            val name = prefs.getString("madhab", Madhab.STANDARD.name)
            return try {
                Madhab.valueOf(name ?: Madhab.STANDARD.name)
            } catch (_: Exception) {
                Madhab.STANDARD
            }
        }
        set(value) = prefs.edit().putString("madhab", value.name).apply()

    var highLatitudeRule: HighLatitudeRule
        get() {
            val name = prefs.getString("high_latitude_rule", HighLatitudeRule.TWILIGHT_ANGLE.name)
            return try {
                HighLatitudeRule.valueOf(name ?: HighLatitudeRule.TWILIGHT_ANGLE.name)
            } catch (_: Exception) {
                HighLatitudeRule.TWILIGHT_ANGLE
            }
        }
        set(value) = prefs.edit().putString("high_latitude_rule", value.name).apply()

    var appearanceMode: String
        get() = prefs.getString("appearance_mode", "Dark") ?: "Dark" // "Dark" by default, persists user selection ("Dark", "Light", "Auto")
        set(value) = prefs.edit().putString("appearance_mode", value).apply()

    var lastActiveScreen: String
        get() = "TIMES"
        set(_) {}

    var prayerNamesMode: String
        get() = prefs.getString("prayer_names_mode", "Both") ?: "Both"
        set(value) = prefs.edit().putString("prayer_names_mode", value).apply()

    var sceneImagesEnabled: Boolean
        get() = prefs.getBoolean("scene_images_enabled", true)
        set(value) = prefs.edit().putBoolean("scene_images_enabled", value).apply()

    var prayerRemindersEnabled: Boolean
        get() = prefs.getBoolean("prayer_reminders_enabled", true)
        set(value) = prefs.edit().putBoolean("prayer_reminders_enabled", value).apply()

    fun isPrayerNotificationEnabled(prayerKey: String): Boolean {
        return prefs.getBoolean("notif_enabled_${prayerKey.lowercase()}", true)
    }

    fun setPrayerNotificationEnabled(prayerKey: String, enabled: Boolean) {
        prefs.edit().putBoolean("notif_enabled_${prayerKey.lowercase()}", enabled).apply()
    }

    var remindBeforeMinutes: Int
        get() = prefs.getInt("remind_before_minutes", AstronomicalCalculator.PRE_PRAYER_REMINDER_MINUTES)
        set(value) = prefs.edit().putInt("remind_before_minutes", value).apply()

    var adhanSound: String
        get() = prefs.getString("adhan_sound", "Makkah") ?: "Makkah"
        set(value) = prefs.edit().putString("adhan_sound", value).apply()

    var useCurrentLocation: Boolean
        get() = prefs.getBoolean("use_current_location", true)
        set(value) = prefs.edit().putBoolean("use_current_location", value).apply()

    var customLatitude: Double
        get() = java.lang.Double.longBitsToDouble(prefs.getLong("custom_lat", java.lang.Double.doubleToLongBits(Double.NaN)))
        set(value) = prefs.edit().putLong("custom_lat", java.lang.Double.doubleToLongBits(value)).apply()

    var customLongitude: Double
        get() = java.lang.Double.longBitsToDouble(prefs.getLong("custom_lng", java.lang.Double.doubleToLongBits(Double.NaN)))
        set(value) = prefs.edit().putLong("custom_lng", java.lang.Double.doubleToLongBits(value)).apply()

    fun getAdjustment(prayerKey: String): Int {
        return prefs.getInt("adj_$prayerKey", 0)
    }

    fun setAdjustment(prayerKey: String, offsetMinutes: Int) {
        val clamped = Math.max(-60, Math.min(60, offsetMinutes))
        prefs.edit().putInt("adj_$prayerKey", clamped).apply()
    }

    fun getAllAdjustments(): Map<String, Int> {
        val keys = listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")
        return keys.associateWith { getAdjustment(it) }
    }

    fun resetAllAdjustments() {
        val keys = listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")
        val editor = prefs.edit()
        for (k in keys) {
            editor.putInt("adj_$k", 0)
        }
        editor.apply()
    }

    fun getDefaultIqamathMinutes(prayerKey: String): Int {
        return DEFAULT_IQAMATH_MINUTES[prayerKey.lowercase()] ?: 15
    }

    fun getIqamathMinutes(prayerKey: String): Int {
        val key = prayerKey.lowercase()
        val def = getDefaultIqamathMinutes(key)
        return prefs.getInt("iqamath_$key", def).coerceIn(0, 60)
    }

    fun setIqamathMinutes(prayerKey: String, minutes: Int) {
        val key = prayerKey.lowercase()
        prefs.edit().putInt("iqamath_$key", minutes.coerceIn(0, 60)).apply()
    }

    fun getAllIqamathMinutes(): Map<String, Int> {
        return IQAMATH_PRAYER_KEYS.associateWith { getIqamathMinutes(it) }
    }

    fun resetAllIqamathMinutes() {
        val editor = prefs.edit()
        for (k in IQAMATH_PRAYER_KEYS) {
            editor.putInt("iqamath_$k", getDefaultIqamathMinutes(k))
        }
        editor.apply()
    }

    companion object {
        val IQAMATH_PRAYER_KEYS = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
        val DEFAULT_IQAMATH_MINUTES = mapOf(
            "fajr" to 20,
            "dhuhr" to 15,
            "asr" to 15,
            "maghrib" to 10,
            "isha" to 15
        )
    }

    fun getCityLocation(): CityLocation {
        val lat = customLatitude
        val lng = customLongitude

        if (useCurrentLocation) {
            if (!lat.isNaN() && !lng.isNaN()) {
                return CityLocation(
                    name = cityName,
                    country = "Local",
                    coordinates = Coordinates(lat, lng),
                    defaultAuthority = authority,
                    timeZoneId = java.util.TimeZone.getDefault().id
                )
            }
            return AstronomicalCalculator.getDefaultLocationFromSystem()
        }

        // Check user saved locations
        val saved = getSavedLocations().find { it.name.equals(cityName, ignoreCase = true) }
        if (saved != null) return saved

        if (!lat.isNaN() && !lng.isNaN()) {
            return CityLocation(
                name = cityName,
                country = "Local",
                coordinates = Coordinates(lat, lng),
                defaultAuthority = authority,
                timeZoneId = java.util.TimeZone.getDefault().id
            )
        }

        return AstronomicalCalculator.getDefaultLocationFromSystem()
    }

    fun getSavedLocations(): List<CityLocation> {
        val raw = prefs.getString("saved_locations_v2", null) ?: return emptyList()
        val list = mutableListOf<CityLocation>()
        for (part in raw.split(";;")) {
            if (part.isBlank()) continue
            val fields = part.split("|")
            if (fields.size >= 5) {
                try {
                    val name = fields[0]
                    val country = fields[1]
                    val lat = fields[2].toDouble()
                    val lng = fields[3].toDouble()
                    val auth = CalculationAuthority.valueOf(fields[4])
                    val tz = if (fields.size >= 6) fields[5] else java.util.TimeZone.getDefault().id
                    list.add(CityLocation(name, country, Coordinates(lat, lng), auth, tz))
                } catch (_: Exception) {}
            }
        }
        return list
    }

    fun addSavedLocation(city: CityLocation) {
        val current = getSavedLocations().toMutableList()
        current.removeAll { it.name.equals(city.name, ignoreCase = true) }
        current.add(0, city)
        val raw = current.take(15).joinToString(";;") {
            "${it.name}|${it.country}|${it.coordinates.latitude}|${it.coordinates.longitude}|${it.defaultAuthority.name}|${it.timeZoneId}"
        }
        prefs.edit().putString("saved_locations_v2", raw).apply()
    }

    fun removeSavedLocation(cityName: String) {
        val current = getSavedLocations().toMutableList()
        current.removeAll { it.name.equals(cityName, ignoreCase = true) }
        val raw = current.joinToString(";;") {
            "${it.name}|${it.country}|${it.coordinates.latitude}|${it.coordinates.longitude}|${it.defaultAuthority.name}|${it.timeZoneId}"
        }
        prefs.edit().putString("saved_locations_v2", raw).apply()
    }
}
