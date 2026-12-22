package com.azan.reminder

import android.Manifest
import androidx.core.app.ActivityCompat
import android.animation.ValueAnimator
import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Geocoder
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.Editable
import android.text.TextWatcher
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.animation.PathInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.azan.reminder.core.AstronomicalCalculator
import com.azan.reminder.core.CalculationAuthority
import com.azan.reminder.core.CityDatabase
import com.azan.reminder.core.CityLocation
import com.azan.reminder.core.Coordinates
import com.azan.reminder.core.HighLatitudeRule
import com.azan.reminder.core.Madhab
import com.azan.reminder.core.PrayerPreferences
import com.azan.reminder.core.PrayerSchedule
import com.azan.reminder.core.UpcomingIqamath
import com.azan.reminder.databinding.ActivityMainBinding
import com.azan.reminder.databinding.FragmentCalendarBinding
import com.azan.reminder.databinding.FragmentCalculationBinding
import com.azan.reminder.databinding.FragmentLocationBinding
import com.azan.reminder.databinding.FragmentQiblaBinding
import com.azan.reminder.databinding.FragmentSettingsBinding
import com.azan.reminder.databinding.FragmentTimesBinding
import com.azan.reminder.databinding.ItemAdjustmentRowBinding
import com.azan.reminder.databinding.ItemCalendarDayBinding
import com.azan.reminder.databinding.ItemLocationRowBinding
import com.azan.reminder.databinding.ItemMethodRowBinding
import com.azan.reminder.notifications.PrayerAlarmScheduler
import com.azan.reminder.notifications.PrayerNotificationManager
import com.azan.reminder.ui.animations.IosAnimationHelper
import com.azan.reminder.ui.animations.IosHaptics
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: PrayerPreferences

    // Screen views
    private var timesBinding: FragmentTimesBinding? = null
    private var qiblaBinding: FragmentQiblaBinding? = null
    private var calendarBinding: FragmentCalendarBinding? = null
    private var settingsBinding: FragmentSettingsBinding? = null
    private var calcBinding: FragmentCalculationBinding? = null
    private var locBinding: FragmentLocationBinding? = null

    // Screen State Navigation
    private enum class Screen {
        TIMES, QIBLA, CALENDAR, SETTINGS, SUB_CALCULATION, SUB_LOCATION
    }

    private var currentScreen: Screen = Screen.TIMES
    private var previousScreen: Screen = Screen.TIMES
    private var isSyncingNav = false

    // Sensors for Qibla compass (Universal rotation vector + geomagnetic vector + accelerometer/magnetometer fallback)
    private var sensorManager: SensorManager? = null
    private var rotationVectorSensor: Sensor? = null
    private var geomagneticVectorSensor: Sensor? = null
    private var accelerometer: Sensor? = null
    private var magnetometer: Sensor? = null

    private val gravityValues = FloatArray(3)
    private val geomagneticValues = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false

    private val rotationMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private var currentAzimuth = 0f
    private var smoothedAzimuth = 0f
    private var lastHapticAlignTime = 0L
    private var isQiblaAlignedState = false
    private var cachedQiblaBearing = 0f

    // Sensor health & watchdog
    private var isCompassListening = false
    private var lastSensorEventTime = 0L
    private var lastVectorEventTime = 0L
    private var lastRawAzimuth = -1f
    private var consecutiveIdenticalAzimuthCount = 0
    private var isCompassAccuracyUnreliable = false

    private val sensorWatchdogHandler = Handler(Looper.getMainLooper())
    private val sensorWatchdogRunnable = object : Runnable {
        override fun run() {
            if (currentScreen == Screen.QIBLA && isCompassListening) {
                checkAndHealSensors()
                sensorWatchdogHandler.postDelayed(this, 1200L)
            }
        }
    }

    // 1-second UI updater ticker
    private val tickerHandler = Handler(Looper.getMainLooper())
    private val tickerRunnable = object : Runnable {
        override fun run() {
            updatePrayerTimesLive()
            tickerHandler.postDelayed(this, 1000L)
        }
    }

    private val timeFormat = SimpleDateFormat("h:mm a", Locale.US)
    private val previewFormat = SimpleDateFormat("h:mm", Locale.US)

    private var lastStatusBarInsetTop = 0
    private var lastNavBarInsetBottom = 0

    private val REQUEST_CODE_NOTIFICATIONS = 1001

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    if (!isFinishing && !isDestroyed) {
                        ActivityCompat.requestPermissions(
                            this,
                            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                            REQUEST_CODE_NOTIFICATIONS
                        )
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE_NOTIFICATIONS) {
            val isGranted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            if (isGranted) {
                prefs.prayerRemindersEnabled = true
                PrayerAlarmScheduler.scheduleAllPrayerAlarms(this)
                updatePrayerTimesLive()
                vibrate(40L)
                Toast.makeText(this, "Prayer notifications enabled", Toast.LENGTH_SHORT).show()
            } else {
                prefs.prayerRemindersEnabled = false
                PrayerAlarmScheduler.cancelAllAlarms(this)
                updatePrayerTimesLive()
                Toast.makeText(this, "Notification permission required for prayer alerts", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Location permissions launcher
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false

        if (fineGranted || coarseGranted) {
            prefs.useCurrentLocation = true
            locBinding?.switchCurrentLocation?.isChecked = true
            fetchAndApplyCurrentLocation()
            vibrate(40L)
        } else {
            prefs.useCurrentLocation = false
            locBinding?.switchCurrentLocation?.isChecked = false
            Toast.makeText(this, "Location permission needed to detect local prayer times", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = PrayerPreferences(this)

        // Apply appearance theme mode (Light, Dark, or System Auto)
        when (prefs.appearanceMode) {
            "Light" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            "Dark" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }

        // Configure edge-to-edge full screen window decor with dynamic theme matching
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val isNightMode = when (prefs.appearanceMode) {
            "Dark" -> true
            "Light" -> false
            else -> (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }
        val bgDarkColor = ContextCompat.getColor(this, R.color.bg_dark)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        window.decorView.setBackgroundColor(bgDarkColor)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        val insetsController = WindowInsetsControllerCompat(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = !isNightMode
        insetsController.isAppearanceLightNavigationBars = !isNightMode

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWindowInsets()

        // Create silent status bar / lockscreen notification channels
        PrayerNotificationManager.createChannels(this)

        // Request initial GPS update if location permission is already available
        val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (prefs.useCurrentLocation && (hasFine || hasCoarse)) {
            fetchAndApplyCurrentLocation()
        }

        setupSensors()
        setupViewPager()
        setupBottomNavigation()
        setupBackHandler()

        // Always show Times page whenever the app is opened fresh.
        // Only restore a non-Times screen if the activity is being recreated during an active session (e.g. theme toggle).
        val initialScreen = if (savedInstanceState != null) {
            try {
                Screen.valueOf(savedInstanceState.getString("KEY_SAVED_SCREEN", Screen.TIMES.name))
            } catch (_: Exception) {
                Screen.TIMES
            }
        } else {
            Screen.TIMES
        }

        val initialPage = savedInstanceState?.getInt("KEY_SAVED_PAGE", -1) ?: -1
        if (initialPage in 0..3) {
            binding.viewPager.setCurrentItem(initialPage, false)
        }
        showScreen(initialScreen, smoothScroll = false)

        if (savedInstanceState == null) {
            binding.splashOverlay.setThemeMode(isNightMode)
            binding.splashOverlay.startAnimation()
            binding.splashOverlay.dismissSplash {
                // Splash intro complete: prompt for notification permission safely if not yet granted on Android 13+
                requestNotificationPermission()
            }
        } else {
            binding.splashOverlay.visibility = View.GONE
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("KEY_SAVED_SCREEN", currentScreen.name)
        outState.putInt("KEY_SAVED_PAGE", binding.viewPager.currentItem)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Whenever the app is opened or brought to foreground via launcher icon, show Times page
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_LAUNCHER)) {
            showScreen(Screen.TIMES, smoothScroll = false)
        }
    }

    private fun setupWindowInsets() {
        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
        val fallbackStatusHeight = if (resId > 0) resources.getDimensionPixelSize(resId) else (28 * resources.displayMetrics.density).toInt()
        lastStatusBarInsetTop = fallbackStatusHeight
        binding.viewPager.updatePadding(top = lastStatusBarInsetTop)
        binding.subScreenContainer.updatePadding(top = lastStatusBarInsetTop, bottom = lastNavBarInsetBottom)

        ViewCompat.setOnApplyWindowInsetsListener(binding.mainRoot) { _, windowInsets ->
            val statusBarInsets = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars())
            val navBarInsets = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())

            if (statusBarInsets.top > 0) {
                lastStatusBarInsetTop = statusBarInsets.top
            }
            lastNavBarInsetBottom = navBarInsets.bottom

            binding.viewPager.updatePadding(top = lastStatusBarInsetTop)
            binding.subScreenContainer.updatePadding(
                top = lastStatusBarInsetTop,
                bottom = lastNavBarInsetBottom
            )

            val baseNavHeight = (56 * resources.displayMetrics.density).toInt()
            binding.bottomNavigation.layoutParams.height = baseNavHeight + lastNavBarInsetBottom
            binding.bottomNavigation.updatePadding(bottom = lastNavBarInsetBottom)

            windowInsets
        }
        ViewCompat.requestApplyInsets(binding.mainRoot)
    }

    override fun onResume() {
        super.onResume()
        tickerHandler.post(tickerRunnable)
        if (currentScreen == Screen.QIBLA) {
            startCompassSensors()
        }
        if (prefs.prayerRemindersEnabled) {
            PrayerAlarmScheduler.scheduleNextPrayerAlarms(this)
        }
    }

    override fun onPause() {
        super.onPause()
        tickerHandler.removeCallbacks(tickerRunnable)
        stopCompassSensors()
    }

    private fun startCompassSensors() {
        if (isCompassListening) return
        isCompassListening = true
        lastSensorEventTime = SystemClock.elapsedRealtime()
        lastVectorEventTime = 0L
        lastRawAzimuth = -1f
        consecutiveIdenticalAzimuthCount = 0

        // 1. Register rotation vector sensors (best precision & fusion)
        var vectorRegistered = false
        rotationVectorSensor?.let {
            if (sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) == true) {
                vectorRegistered = true
            }
        }
        if (!vectorRegistered) {
            geomagneticVectorSensor?.let {
                if (sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) == true) {
                    vectorRegistered = true
                }
            }
        }

        // 2. ALWAYS register physical accelerometer & magnetometer as hot-standby fallback
        accelerometer?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        magnetometer?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }

        // 3. Start sensor watchdog to detect any HAL freezes or event dropouts
        sensorWatchdogHandler.removeCallbacks(sensorWatchdogRunnable)
        sensorWatchdogHandler.postDelayed(sensorWatchdogRunnable, 1200L)
    }

    private fun stopCompassSensors() {
        if (!isCompassListening) return
        isCompassListening = false
        sensorWatchdogHandler.removeCallbacks(sensorWatchdogRunnable)
        sensorManager?.unregisterListener(this)
        hasGravity = false
        hasGeomagnetic = false
    }

    private fun checkAndHealSensors() {
        val now = SystemClock.elapsedRealtime()
        val timeSinceLastEvent = now - lastSensorEventTime
        // If no events arrived for >1400ms or values are frozen for >60 samples while phone is held
        if (timeSinceLastEvent > 1400L || consecutiveIdenticalAzimuthCount > 60) {
            consecutiveIdenticalAzimuthCount = 0
            restartCompassSensors()
        }
    }

    private fun restartCompassSensors() {
        stopCompassSensors()
        smoothedAzimuth = 0f
        startCompassSensors()
        qiblaBinding?.compassView?.resetCompassPhysics()
    }

    private fun setupSensors() {
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        rotationVectorSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        geomagneticVectorSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        magnetometer = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    }

    private fun setupViewPager() {
        binding.viewPager.adapter = MainPagerAdapter()
        binding.viewPager.offscreenPageLimit = 3
        (binding.viewPager.getChildAt(0) as? RecyclerView)?.overScrollMode = View.OVER_SCROLL_NEVER

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            private var lastSelectedPosition = -1

            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                if (position != lastSelectedPosition) {
                    if (lastSelectedPosition != -1) {
                        IosHaptics.selectionTick(this@MainActivity)
                    }
                    lastSelectedPosition = position
                }
                onMainPageSelected(position)
            }
        })
    }

    private fun onMainPageSelected(position: Int) {
        if (isSyncingNav) return
        isSyncingNav = true
        try {
            val targetScreen = when (position) {
                0 -> Screen.TIMES
                1 -> Screen.QIBLA
                2 -> Screen.CALENDAR
                3 -> Screen.SETTINGS
                else -> Screen.TIMES
            }
            if (currentScreen != targetScreen && currentScreen != Screen.SUB_CALCULATION && currentScreen != Screen.SUB_LOCATION) {
                previousScreen = currentScreen
            }
            currentScreen = targetScreen

            val targetNavId = when (position) {
                0 -> R.id.nav_times
                1 -> R.id.nav_qibla
                2 -> R.id.nav_calendar
                3 -> R.id.nav_settings
                else -> R.id.nav_times
            }
            if (binding.bottomNavigation.selectedItemId != targetNavId) {
                binding.bottomNavigation.selectedItemId = targetNavId
            }

            // Battery optimization: Scope sensors strictly to Qibla screen
            if (position == 1) {
                startCompassSensors()
                qiblaBinding?.let { updateQiblaView(it) }
                qiblaBinding?.compassView?.playCalibrationSpinAnimation()
            } else {
                stopCompassSensors()
            }

            when (position) {
                0 -> updatePrayerTimesLive()
                2 -> calendarBinding?.let { setupCalendarView(it) }
                3 -> settingsBinding?.let { setupSettingsView(it) }
            }
        } finally {
            isSyncingNav = false
        }
    }

    private inner class MainPagerAdapter : RecyclerView.Adapter<MainPagerAdapter.PagerViewHolder>() {

        inner class PagerViewHolder(view: View) : RecyclerView.ViewHolder(view)

        override fun getItemCount(): Int = 4

        override fun getItemViewType(position: Int): Int = position

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PagerViewHolder {
            val view = when (viewType) {
                0 -> {
                    if (timesBinding == null) {
                        timesBinding = FragmentTimesBinding.inflate(layoutInflater, parent, false)
                        setupTimesView(timesBinding!!)
                        updatePrayerTimesLive()
                    }
                    timesBinding!!.root
                }
                1 -> {
                    if (qiblaBinding == null) {
                        qiblaBinding = FragmentQiblaBinding.inflate(layoutInflater, parent, false)
                        setupQiblaView(qiblaBinding!!)
                    }
                    qiblaBinding!!.root
                }
                2 -> {
                    if (calendarBinding == null) {
                        calendarBinding = FragmentCalendarBinding.inflate(layoutInflater, parent, false)
                        setupCalendarView(calendarBinding!!)
                    }
                    calendarBinding!!.root
                }
                3 -> {
                    if (settingsBinding == null) {
                        settingsBinding = FragmentSettingsBinding.inflate(layoutInflater, parent, false)
                        setupSettingsView(settingsBinding!!)
                    }
                    settingsBinding!!.root
                }
                else -> View(parent.context)
            }
            (view.parent as? ViewGroup)?.removeView(view)
            return PagerViewHolder(view)
        }

        override fun onBindViewHolder(holder: PagerViewHolder, position: Int) {
            // Long-lived views cached via ViewPager2 offscreenPageLimit
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            if (isSyncingNav) return@setOnItemSelectedListener true
            isSyncingNav = true
            try {
                val targetPage = when (item.itemId) {
                    R.id.nav_times -> 0
                    R.id.nav_qibla -> 1
                    R.id.nav_calendar -> 2
                    R.id.nav_settings -> 3
                    else -> -1
                }
                if (targetPage >= 0) {
                    if (binding.subScreenContainer.visibility == View.VISIBLE) {
                        binding.subScreenContainer.removeAllViews()
                        binding.subScreenContainer.visibility = View.GONE
                        binding.bottomNavigation.visibility = View.VISIBLE
                        binding.navDivider.visibility = View.VISIBLE
                        binding.viewPager.isUserInputEnabled = true
                    }
                    if (binding.viewPager.currentItem != targetPage) {
                        binding.viewPager.setCurrentItem(targetPage, true)
                    }

                    val targetScreen = when (targetPage) {
                        0 -> Screen.TIMES
                        1 -> Screen.QIBLA
                        2 -> Screen.CALENDAR
                        3 -> Screen.SETTINGS
                        else -> Screen.TIMES
                    }
                    if (currentScreen != targetScreen && currentScreen != Screen.SUB_CALCULATION && currentScreen != Screen.SUB_LOCATION) {
                        previousScreen = currentScreen
                    }
                    currentScreen = targetScreen

                    if (targetPage == 1) {
                        startCompassSensors()
                        qiblaBinding?.let { updateQiblaView(it) }
                        qiblaBinding?.compassView?.playCalibrationSpinAnimation()
                    } else {
                        stopCompassSensors()
                    }

                    when (targetPage) {
                        0 -> updatePrayerTimesLive()
                        2 -> calendarBinding?.let { setupCalendarView(it) }
                        3 -> settingsBinding?.let { setupSettingsView(it) }
                    }
                    true
                } else {
                    false
                }
            } finally {
                isSyncingNav = false
            }
        }

        binding.bottomNavigation.setOnItemReselectedListener { item ->
            when (item.itemId) {
                R.id.nav_times -> timesBinding?.root?.smoothScrollTo(0, 0)
                R.id.nav_qibla -> qiblaBinding?.root?.smoothScrollTo(0, 0)
                R.id.nav_calendar -> calendarBinding?.root?.smoothScrollTo(0, 0)
                R.id.nav_settings -> settingsBinding?.root?.smoothScrollTo(0, 0)
            }
        }
    }

    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when (currentScreen) {
                    Screen.SUB_CALCULATION, Screen.SUB_LOCATION -> {
                        navigateBackFromSubscreen()
                    }
                    Screen.QIBLA, Screen.CALENDAR, Screen.SETTINGS -> {
                        showScreen(Screen.TIMES)
                    }
                    Screen.TIMES -> {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        })
    }

    private fun navigateBackFromSubscreen() {
        IosHaptics.selectionTick(this)
        val currentView = binding.subScreenContainer.getChildAt(0)
        val returnScreen = if (previousScreen == Screen.SUB_CALCULATION || previousScreen == Screen.SUB_LOCATION) {
            when (binding.viewPager.currentItem) {
                0 -> Screen.TIMES
                1 -> Screen.QIBLA
                2 -> Screen.CALENDAR
                3 -> Screen.SETTINGS
                else -> Screen.TIMES
            }
        } else {
            previousScreen
        }

        val dismissAction = {
            binding.subScreenContainer.removeAllViews()
            binding.subScreenContainer.visibility = View.GONE
            binding.bottomNavigation.visibility = View.VISIBLE
            binding.navDivider.visibility = View.VISIBLE
            binding.viewPager.isUserInputEnabled = true
            showScreen(returnScreen, smoothScroll = false)
        }

        if (currentView != null) {
            IosAnimationHelper.slideOutToRight(currentView) {
                dismissAction()
            }
        } else {
            dismissAction()
        }
    }

    private fun showScreen(screen: Screen, smoothScroll: Boolean = true) {
        when (screen) {
            Screen.TIMES, Screen.QIBLA, Screen.CALENDAR, Screen.SETTINGS -> {
                if (binding.subScreenContainer.visibility == View.VISIBLE) {
                    binding.subScreenContainer.removeAllViews()
                    binding.subScreenContainer.visibility = View.GONE
                    binding.bottomNavigation.visibility = View.VISIBLE
                    binding.navDivider.visibility = View.VISIBLE
                    binding.viewPager.isUserInputEnabled = true
                }

                val targetPage = when (screen) {
                    Screen.TIMES -> 0
                    Screen.QIBLA -> 1
                    Screen.CALENDAR -> 2
                    Screen.SETTINGS -> 3
                    else -> 0
                }

                if (binding.viewPager.currentItem != targetPage) {
                    binding.viewPager.setCurrentItem(targetPage, smoothScroll)
                } else {
                    onMainPageSelected(targetPage)
                }
            }
            Screen.SUB_CALCULATION -> {
                if (currentScreen != Screen.SUB_CALCULATION) {
                    previousScreen = currentScreen
                }
                currentScreen = Screen.SUB_CALCULATION
                stopCompassSensors()
                binding.viewPager.isUserInputEnabled = false
                binding.bottomNavigation.visibility = View.GONE
                binding.navDivider.visibility = View.GONE

                if (calcBinding == null) {
                    calcBinding = FragmentCalculationBinding.inflate(layoutInflater, binding.subScreenContainer, false)
                }
                val subView = calcBinding!!.root
                (subView.parent as? ViewGroup)?.removeView(subView)
                binding.subScreenContainer.removeAllViews()
                binding.subScreenContainer.addView(subView)
                binding.subScreenContainer.visibility = View.VISIBLE
                IosAnimationHelper.slideInFromRight(subView)
                setupCalculationView(calcBinding!!)
            }
            Screen.SUB_LOCATION -> {
                if (currentScreen != Screen.SUB_LOCATION) {
                    previousScreen = currentScreen
                }
                currentScreen = Screen.SUB_LOCATION
                stopCompassSensors()
                binding.viewPager.isUserInputEnabled = false
                binding.bottomNavigation.visibility = View.GONE
                binding.navDivider.visibility = View.GONE

                if (locBinding == null) {
                    locBinding = FragmentLocationBinding.inflate(layoutInflater, binding.subScreenContainer, false)
                }
                val subView = locBinding!!.root
                (subView.parent as? ViewGroup)?.removeView(subView)
                binding.subScreenContainer.removeAllViews()
                binding.subScreenContainer.addView(subView)
                binding.subScreenContainer.visibility = View.VISIBLE
                IosAnimationHelper.slideInFromRight(subView)
                setupLocationView(locBinding!!)
            }
        }
    }

    // ==========================================
    // 1. TIMES SCREEN (Screen 1)
    // ==========================================
    private fun setupTimesView(tb: FragmentTimesBinding) {
        IosAnimationHelper.attachSpringPress(tb.headerLocationClick, targetScale = 0.96f) {
            showScreen(Screen.SUB_LOCATION)
        }

        IosAnimationHelper.attachSpringPress(tb.badgeMethodClick, targetScale = 0.94f) {
            showScreen(Screen.SUB_CALCULATION)
        }

        IosAnimationHelper.attachSpringPress(tb.cardQiblaClick, targetScale = 0.97f) {
            binding.bottomNavigation.selectedItemId = R.id.nav_qibla
            showScreen(Screen.QIBLA)
        }

        // Interactive per-prayer notification bell toggles
        val prayerBells = listOf(
            Pair("fajr", tb.ivBellFajr),
            Pair("sunrise", tb.ivBellSunrise),
            Pair("dhuhr", tb.ivBellDhuhr),
            Pair("asr", tb.ivBellAsr),
            Pair("maghrib", tb.ivBellMaghrib),
            Pair("isha", tb.ivBellIsha)
        )

        for ((prayerKey, bellView) in prayerBells) {
            bellView.isClickable = true
            bellView.isFocusable = true
            bellView.setOnClickListener {
                togglePrayerNotification(prayerKey)
            }
        }

        // Hero Bell toggles the currently active prayer notification
        tb.btnHeroBell.isClickable = true
        tb.btnHeroBell.isFocusable = true
        tb.btnHeroBell.setOnClickListener {
            val currKey = lastReportedPrayer?.lowercase(Locale.US) ?: "dhuhr"
            togglePrayerNotification(currKey)
        }

        // Prayer time rows are informative (cards scroll smoothly)
        listOf(
            tb.rowFajr, tb.rowSunrise, tb.rowDhuhr, tb.rowAsr, tb.rowMaghrib, tb.rowIsha
        ).forEach { v ->
            v.isClickable = false
            v.isFocusable = false
            v.setOnClickListener(null)
            v.setOnTouchListener(null)
        }
    }

    private fun togglePrayerNotification(prayerKey: String) {
        IosHaptics.selectionTick(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestNotificationPermission()
                return
            }
        }

        val isCurrentlyEnabled = prefs.isPrayerNotificationEnabled(prayerKey)
        val newEnabled = !isCurrentlyEnabled
        prefs.setPrayerNotificationEnabled(prayerKey, newEnabled)

        // If user is enabling a specific prayer and master reminders were turned off, turn master switch on
        if (newEnabled && !prefs.prayerRemindersEnabled) {
            prefs.prayerRemindersEnabled = true
        }

        // Reschedule all exact alarms immediately
        PrayerAlarmScheduler.scheduleAllPrayerAlarms(this)

        // Refresh bell visuals immediately
        updatePrayerTimesLive()

        val displayName = prayerKey.replaceFirstChar { it.uppercase() }
        val msg = if (newEnabled) "$displayName notification enabled" else "$displayName notification disabled"
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    private var lastReportedPrayer: String? = null

    private fun refreshAllPages() {
        updatePrayerTimesLive()
        qiblaBinding?.let { updateQiblaView(it) }
        calendarBinding?.let { setupCalendarView(it) }
        settingsBinding?.let { setupSettingsView(it) }
    }

    private fun updatePrayerTimesLive() {
        val now = Date()
        val city = prefs.getCityLocation()
        val adjustments = prefs.getAllAdjustments()
        val iqamathMinutes = prefs.getAllIqamathMinutes()
        val schedule = AstronomicalCalculator.calculate(
            coordinates = city.coordinates,
            date = now,
            authority = prefs.authority,
            madhab = prefs.madhab,
            adjustmentsMinutes = adjustments,
            highLatitudeRule = prefs.highLatitudeRule
        )

        // Haptic feedback on natural live prayer transition
        if (lastReportedPrayer != null && lastReportedPrayer != schedule.currentPrayer) {
            IosHaptics.successFeedback(this)
            calendarBinding?.let { setupCalendarView(it) }
        }
        lastReportedPrayer = schedule.currentPrayer

        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val accentColor = AzanWidgetProvider.getPrayerAccentColor(schedule.currentPrayer, !isNight)

        val currentPrayerTime = formatPrayerDate(getPrayerDate(schedule, schedule.currentPrayer))
        val nextPrayerTime = formatPrayerDate(getPrayerDate(schedule, schedule.nextPrayer))

        val upcomingIqamath = AstronomicalCalculator.findUpcomingIqamath(
            coordinates = city.coordinates,
            now = now,
            authority = prefs.authority,
            madhab = prefs.madhab,
            adjustmentsMinutes = adjustments,
            highLatitudeRule = prefs.highLatitudeRule,
            iqamathMinutes = iqamathMinutes,
            todaySchedule = schedule
        )

        // Update home screen widget store (throttled to minute / second / prayer / Iqamath shifts)
        updateWidgetPreferences(schedule, upcomingIqamath, city.name)

        val tb = timesBinding ?: return

        tb.tvCityName.text = city.name
        tb.btnHeroBell.alpha = if (prefs.prayerRemindersEnabled) 1.0f else 0.4f
        val sdfDate = SimpleDateFormat("EEE, MMMM d, yyyy", Locale.US)
        tb.tvDateHijri.text = "${sdfDate.format(now)} · ${schedule.hijriDateString}"
        tb.tvMethodBadge.text = prefs.authority.name

        // Hero Left Card - Widget-Style Circular Counter counting down to upcoming Iqamath
        if (upcomingIqamath != null) {
            val iqamathUpper = upcomingIqamath.prayerKey.uppercase(Locale.US)
            val adhanTimeStr = formatPrayerDate(upcomingIqamath.adhanTime)
            val iqamathTimeStr = formatPrayerDate(upcomingIqamath.iqamathTime)

            tb.heroGaugeRing.setRingState(upcomingIqamath.progressPercent, accentColor, !isNight)
            tb.tvHeroGaugeTime.text = AstronomicalCalculator.formatCompactRemaining(upcomingIqamath.remainingMillis)
            tb.tvHeroGaugeLabel.text = "until Iqamath"
            tb.tvHeroGaugeCurrent.text = "$iqamathUpper $adhanTimeStr"
            tb.tvHeroGaugeNext.text = "→ IQAMATH $iqamathTimeStr"
            tb.layoutHeroCounterCard.setOnClickListener {
                IosHaptics.selectionTick(this)
                val title = upcomingIqamath.prayerKey.replaceFirstChar { it.uppercase(Locale.US) }
                showIqamathPickerDialog(upcomingIqamath.prayerKey, title)
            }
        } else {
            val nextCapital = schedule.nextPrayer.replaceFirstChar { it.uppercase(Locale.US) }
            tb.heroGaugeRing.setRingState(schedule.progressPercent, accentColor, !isNight)
            tb.tvHeroGaugeTime.text = AstronomicalCalculator.formatCompactRemaining(schedule.timeRemainingMillis)
            tb.tvHeroGaugeLabel.text = "until $nextCapital"
            tb.tvHeroGaugeCurrent.text = "${schedule.currentPrayer.uppercase(Locale.US)} $currentPrayerTime"
            tb.tvHeroGaugeNext.text = "→ ${schedule.nextPrayer.uppercase(Locale.US)} $nextPrayerTime"
            tb.layoutHeroCounterCard.setOnClickListener(null)
        }

        // Hero Card - Current Prayer Focus
        tb.tvHeroEnglish.text = schedule.currentPrayer.uppercase(Locale.US)
        tb.tvHeroEnglish.setTextColor(accentColor)
        tb.tvHeroArabic.text = getArabicName(schedule.currentPrayer)

        // Next Prayer Info & Countdown: e.g. "العصر 6:09 PM in 5h 6m"
        tb.tvHeroNextArabic.text = getArabicName(schedule.nextPrayer)
        tb.tvHeroTime.text = nextPrayerTime

        val countdownText = AstronomicalCalculator.formatInRemaining(schedule.timeRemainingMillis)
        tb.tvHeroCountdown.text = countdownText

        // Linear Progress Indicator with dynamic prayer accent color
        tb.progressHero.setIndicatorColor(accentColor)
        tb.progressHero.setProgressCompat(schedule.progressPercent, true)

        // Target start time of current prayer
        tb.tvHeroSince.text = "Since $currentPrayerTime"

        // Hero Bottom Strip - Upcoming Iqamath themed with the prayer's accent color
        if (upcomingIqamath != null) {
            tb.dividerHeroIqamath.visibility = View.VISIBLE
            tb.layoutHeroIqamath.visibility = View.VISIBLE

            val r = Color.red(accentColor)
            val g = Color.green(accentColor)
            val b = Color.blue(accentColor)
            tb.layoutHeroIqamath.setBackgroundColor(Color.argb(if (isNight) 28 else 18, r, g, b))
            tb.dividerHeroIqamath.setBackgroundColor(Color.argb(if (isNight) 40 else 30, r, g, b))

            tb.tvHeroIqamathLabel.text = "IQAMATH · ${upcomingIqamath.prayerKey.uppercase(Locale.US)}"
            tb.tvHeroIqamathLabel.setTextColor(accentColor)
            tb.tvHeroIqamathTime.text = formatPrayerDate(upcomingIqamath.iqamathTime)

            val badgeBg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 999f * resources.displayMetrics.density
                setColor(accentColor)
            }
            tb.tvHeroIqamathCountdown.background = badgeBg
            tb.tvHeroIqamathCountdown.setTextColor(contrastTextFor(accentColor))
            tb.tvHeroIqamathCountdown.text = AstronomicalCalculator.formatInRemaining(upcomingIqamath.remainingMillis)
            tb.tvHeroIqamathOffset.text = "${upcomingIqamath.offsetMinutes} min after adhan"

            tb.layoutHeroIqamath.setOnClickListener {
                IosHaptics.selectionTick(this)
                val title = upcomingIqamath.prayerKey.replaceFirstChar { it.uppercase(Locale.US) }
                showIqamathPickerDialog(upcomingIqamath.prayerKey, title)
            }
        } else {
            tb.dividerHeroIqamath.visibility = View.GONE
            tb.layoutHeroIqamath.visibility = View.GONE
        }

        // Prayer Timetable (Adhan + synchronized active-accent Iqamath subtitle)
        tb.tvTimeFajr.text = formatPrayerDate(schedule.fajr)
        tb.tvTimeSunrise.text = formatPrayerDate(schedule.sunrise)
        tb.tvTimeDhuhr.text = formatPrayerDate(schedule.dhuhr)
        tb.tvTimeAsr.text = formatPrayerDate(schedule.asr)
        tb.tvTimeMaghrib.text = formatPrayerDate(schedule.maghrib)
        tb.tvTimeIsha.text = formatPrayerDate(schedule.isha)

        bindRowIqamath(tb.tvIqamathFajr, schedule.fajr, iqamathMinutes["fajr"] ?: 0, accentColor)
        bindRowIqamath(tb.tvIqamathDhuhr, schedule.dhuhr, iqamathMinutes["dhuhr"] ?: 0, accentColor)
        bindRowIqamath(tb.tvIqamathAsr, schedule.asr, iqamathMinutes["asr"] ?: 0, accentColor)
        bindRowIqamath(tb.tvIqamathMaghrib, schedule.maghrib, iqamathMinutes["maghrib"] ?: 0, accentColor)
        bindRowIqamath(tb.tvIqamathIsha, schedule.isha, iqamathMinutes["isha"] ?: 0, accentColor)

        // Highlight the currently active prayer period matching user's current local time
        highlightActiveRow(tb, schedule.currentPrayer, accentColor)

        // Qibla Card
        tb.tvQiblaBearing.text = schedule.qiblaCardinal
    }

    private fun bindRowIqamath(
        tv: TextView,
        adhanDate: Date,
        offsetMinutes: Int,
        activeAccentColor: Int
    ) {
        if (offsetMinutes <= 0) {
            tv.visibility = View.GONE
            return
        }
        tv.visibility = View.VISIBLE
        val iqamathDate = Date(adhanDate.time + offsetMinutes * 60_000L)
        tv.text = "Iqamath ${formatPrayerDate(iqamathDate)}"
        tv.setTextColor(activeAccentColor)
    }

    private fun contrastTextFor(bgColor: Int): Int {
        val darkInk = Color.parseColor("#0A0A0B")
        val darkContrast = ColorUtils.calculateContrast(darkInk, bgColor)
        val lightContrast = ColorUtils.calculateContrast(Color.WHITE, bgColor)
        return if (darkContrast >= lightContrast) darkInk else Color.WHITE
    }

    private fun highlightActiveRow(tb: FragmentTimesBinding, current: String, accentColor: Int) {
        data class PrayerRowViews(
            val key: String,
            val row: View,
            val dot: View,
            val nameTv: TextView,
            val arabicTv: TextView,
            val timeTv: TextView,
            val bellIv: ImageView?
        )

        val rows = listOf(
            PrayerRowViews("fajr", tb.rowFajr, tb.dotFajr, tb.tvNameFajr, tb.tvArabicFajr, tb.tvTimeFajr, tb.ivBellFajr),
            PrayerRowViews("sunrise", tb.rowSunrise, tb.dotSunrise, tb.tvNameSunrise, tb.tvArabicSunrise, tb.tvTimeSunrise, tb.ivBellSunrise),
            PrayerRowViews("dhuhr", tb.rowDhuhr, tb.dotDhuhr, tb.tvNameDhuhr, tb.tvArabicDhuhr, tb.tvTimeDhuhr, tb.ivBellDhuhr),
            PrayerRowViews("asr", tb.rowAsr, tb.dotAsr, tb.tvNameAsr, tb.tvArabicAsr, tb.tvTimeAsr, tb.ivBellAsr),
            PrayerRowViews("maghrib", tb.rowMaghrib, tb.dotMaghrib, tb.tvNameMaghrib, tb.tvArabicMaghrib, tb.tvTimeMaghrib, tb.ivBellMaghrib),
            PrayerRowViews("isha", tb.rowIsha, tb.dotIsha, tb.tvNameIsha, tb.tvArabicIsha, tb.tvTimeIsha, tb.ivBellIsha)
        )

        val isNightMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val activeTextColor = if (isNightMode) Color.WHITE else ContextCompat.getColor(this, R.color.text_white)
        val activeArabicColor = accentColor
        val activeBellColor = accentColor

        // High-visibility, crisp legible grey/silver (replaces dim #636366 with 10.8:1 contrast)
        val inactiveNameColor = if (isNightMode) Color.parseColor("#E2E8F0") else Color.parseColor("#334155")
        val inactiveTimeColor = if (isNightMode) Color.parseColor("#F1F5F9") else Color.parseColor("#1E293B")
        val inactiveArabicColor = if (isNightMode) Color.parseColor("#94A3B8") else Color.parseColor("#64748B")

        val isMasterEnabled = prefs.prayerRemindersEnabled

        for (item in rows) {
            val isActive = item.key.equals(current, ignoreCase = true)
            val isPrayerEnabled = isMasterEnabled && prefs.isPrayerNotificationEnabled(item.key)

            if (isActive) {
                item.row.setBackgroundResource(R.drawable.bg_active_row)
                item.dot.visibility = View.VISIBLE
                item.dot.backgroundTintList = ColorStateList.valueOf(activeBellColor)
                item.nameTv.setTextColor(activeTextColor)
                item.nameTv.typeface = android.graphics.Typeface.DEFAULT_BOLD
                item.timeTv.setTextColor(activeTextColor)
                item.timeTv.typeface = android.graphics.Typeface.DEFAULT_BOLD
                item.arabicTv.setTextColor(activeArabicColor)
            } else {
                item.row.background = null
                item.dot.visibility = View.INVISIBLE
                item.nameTv.setTextColor(inactiveNameColor)
                item.nameTv.typeface = android.graphics.Typeface.DEFAULT_BOLD
                item.timeTv.setTextColor(inactiveTimeColor)
                item.timeTv.typeface = android.graphics.Typeface.DEFAULT_BOLD
                item.arabicTv.setTextColor(inactiveArabicColor)
            }

            // Bell icon state for every prayer row (active vs inactive vs off)
            item.bellIv?.let { bell ->
                if (isPrayerEnabled) {
                    bell.setImageResource(R.drawable.ic_bell)
                    bell.alpha = 1.0f
                    if (isActive) {
                        bell.setColorFilter(activeBellColor)
                    } else {
                        bell.setColorFilter(if (isNightMode) Color.parseColor("#94A3B8") else Color.parseColor("#64748B"))
                    }
                } else {
                    bell.setImageResource(R.drawable.ic_bell_off)
                    bell.alpha = 0.4f
                    bell.setColorFilter(if (isNightMode) Color.parseColor("#64748B") else Color.parseColor("#94A3B8"))
                }
            }
        }

        // Hero Bell icon state matching the currently active prayer
        val currPrayerKey = current.lowercase(Locale.US)
        val isCurrentPrayerEnabled = isMasterEnabled && prefs.isPrayerNotificationEnabled(currPrayerKey)
        tb.btnHeroBell.setImageResource(if (isCurrentPrayerEnabled) R.drawable.ic_bell else R.drawable.ic_bell_off)
        tb.btnHeroBell.alpha = if (isCurrentPrayerEnabled) 1.0f else 0.4f
        tb.btnHeroBell.setColorFilter(if (isCurrentPrayerEnabled) ContextCompat.getColor(this, R.color.text_white) else Color.parseColor("#8E8E93"))
    }

    // ==========================================
    // 2. CALCULATION METHOD SCREEN (Screen 2)
    // ==========================================
    private fun setupCalculationView(cb: FragmentCalculationBinding) {
        IosAnimationHelper.attachSpringPress(cb.btnCalcBack, targetScale = 0.90f) {
            navigateBackFromSubscreen()
        }

        updateCalculationPreview(cb)
        populateCalculationAuthorities(cb)
        setupAsrToggle(cb)
        setupHighLatitudeRule(cb)
    }

    private fun updateCalculationPreview(cb: FragmentCalculationBinding) {
        val city = prefs.getCityLocation()
        val schedule = AstronomicalCalculator.calculate(
            coordinates = city.coordinates,
            date = Date(),
            authority = prefs.authority,
            madhab = prefs.madhab,
            adjustmentsMinutes = prefs.getAllAdjustments(),
            highLatitudeRule = prefs.highLatitudeRule
        )

        cb.tvCalcPreviewCity.text = "${prefs.authority.name} Preview (${city.name})"
        cb.tvCalcPreviewFajr.text = previewFormat.format(schedule.fajr)
        cb.tvCalcPreviewDhuhr.text = previewFormat.format(schedule.dhuhr)
        cb.tvCalcPreviewAsr.text = previewFormat.format(schedule.asr)
        cb.tvCalcPreviewMaghrib.text = previewFormat.format(schedule.maghrib)
        cb.tvCalcPreviewIsha.text = previewFormat.format(schedule.isha)
    }

    private fun populateCalculationAuthorities(cb: FragmentCalculationBinding) {
        cb.containerMethodRows.removeAllViews()

        val authorities = CalculationAuthority.values()
        for (i in authorities.indices) {
            val auth = authorities[i]
            val rowBinding = ItemMethodRowBinding.inflate(layoutInflater, cb.containerMethodRows, false)

            rowBinding.tvMethodTitle.text = auth.name
            rowBinding.tvMethodDesc.text = auth.description

            val isSelected = auth == prefs.authority
            rowBinding.ivMethodCheck.visibility = if (isSelected) View.VISIBLE else View.GONE
            rowBinding.dividerMethod.visibility = if (i == authorities.size - 1) View.GONE else View.VISIBLE

            IosAnimationHelper.attachSpringPress(rowBinding.rowMethodClick, targetScale = 0.98f) {
                IosHaptics.selectionTick(this)
                prefs.authority = auth
                populateCalculationAuthorities(cb)
                updateCalculationPreview(cb)
                refreshAllPages()
                if (prefs.prayerRemindersEnabled) {
                    PrayerAlarmScheduler.scheduleNextPrayerAlarms(this)
                }
            }

            cb.containerMethodRows.addView(rowBinding.root)
        }
    }

    private fun setupAsrToggle(cb: FragmentCalculationBinding) {
        val isHanafi = prefs.madhab == Madhab.HANAFI
        updateAsrToggleUI(cb, isHanafi, animate = false)

        cb.btnAsrStandard.setOnClickListener {
            if (prefs.madhab != Madhab.STANDARD) {
                IosHaptics.selectionTick(this)
                prefs.madhab = Madhab.STANDARD
                updateAsrToggleUI(cb, false, animate = true)
                updateCalculationPreview(cb)
                refreshAllPages()
                if (prefs.prayerRemindersEnabled) {
                    PrayerAlarmScheduler.scheduleNextPrayerAlarms(this)
                }
            }
        }

        cb.btnAsrHanafi.setOnClickListener {
            if (prefs.madhab != Madhab.HANAFI) {
                IosHaptics.selectionTick(this)
                prefs.madhab = Madhab.HANAFI
                updateAsrToggleUI(cb, true, animate = true)
                updateCalculationPreview(cb)
                refreshAllPages()
                if (prefs.prayerRemindersEnabled) {
                    PrayerAlarmScheduler.scheduleNextPrayerAlarms(this)
                }
            }
        }
    }

    private fun updateAsrToggleUI(cb: FragmentCalculationBinding, isHanafi: Boolean, animate: Boolean = false) {
        val selectedTextColor = ContextCompat.getColor(this, R.color.segmented_text_selected)
        val unselectedTextColor = ContextCompat.getColor(this, R.color.segmented_text_unselected)

        val runSlide = {
            val totalWidth = cb.containerAsrSegmented.width - cb.containerAsrSegmented.paddingLeft - cb.containerAsrSegmented.paddingRight
            if (totalWidth > 0) {
                val halfWidth = totalWidth / 2
                val lp = cb.indicatorAsrPill.layoutParams
                if (lp.width != halfWidth) {
                    lp.width = halfWidth
                    cb.indicatorAsrPill.layoutParams = lp
                }
                val targetX = if (isHanafi) halfWidth.toFloat() else 0f
                if (animate) {
                    cb.indicatorAsrPill.animate()
                        .translationX(targetX)
                        .setDuration(260)
                        .setInterpolator(PathInterpolator(0.25f, 0.1f, 0.25f, 1.0f))
                        .start()

                    animateTextColor(cb.btnAsrStandard, if (!isHanafi) selectedTextColor else unselectedTextColor)
                    animateTextColor(cb.btnAsrHanafi, if (isHanafi) selectedTextColor else unselectedTextColor)
                } else {
                    cb.indicatorAsrPill.animate().cancel()
                    cb.indicatorAsrPill.translationX = targetX
                    cb.btnAsrStandard.setTextColor(if (!isHanafi) selectedTextColor else unselectedTextColor)
                    cb.btnAsrHanafi.setTextColor(if (isHanafi) selectedTextColor else unselectedTextColor)
                }
            }
        }

        if (cb.containerAsrSegmented.width == 0) {
            cb.containerAsrSegmented.post { runSlide() }
        } else {
            runSlide()
        }

        val newExplanation = if (isHanafi) {
            "Shadow length equals 2× the object (Hanafi school)."
        } else {
            "Shadow length equals 1× the object (Shafi'i, Maliki, Hanbali)."
        }

        if (cb.tvAsrExplanation.text != newExplanation) {
            if (animate) {
                cb.tvAsrExplanation.animate()
                    .alpha(0f)
                    .setDuration(120)
                    .withEndAction {
                        cb.tvAsrExplanation.text = newExplanation
                        cb.tvAsrExplanation.animate().alpha(1f).setDuration(160).start()
                    }
                    .start()
            } else {
                cb.tvAsrExplanation.alpha = 1f
                cb.tvAsrExplanation.text = newExplanation
            }
        }
    }

    private fun animateTextColor(textView: TextView, targetColor: Int) {
        val startColor = textView.currentTextColor
        if (startColor == targetColor) return
        ValueAnimator.ofArgb(startColor, targetColor).apply {
            duration = 200
            addUpdateListener { animator ->
                textView.setTextColor(animator.animatedValue as Int)
            }
            start()
        }
    }

    private fun setupHighLatitudeRule(cb: FragmentCalculationBinding) {
        cb.tvCalcHighLatVal.text = prefs.highLatitudeRule.title

        IosAnimationHelper.attachSpringPress(cb.cardHighLatitude, targetScale = 0.98f) {
            IosHaptics.selectionTick(this)
            showHighLatitudeRuleDialog(cb)
        }
    }

    private fun showHighLatitudeRuleDialog(cb: FragmentCalculationBinding) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val dialogView = layoutInflater.inflate(R.layout.dialog_high_latitude, null)
        dialog.setContentView(dialogView)

        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                (resources.displayMetrics.widthPixels * 0.92).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val rowAngle = dialogView.findViewById<View>(R.id.row_rule_angle)
        val rowMiddle = dialogView.findViewById<View>(R.id.row_rule_middle)
        val rowSeventh = dialogView.findViewById<View>(R.id.row_rule_seventh)

        val ivCheckAngle = dialogView.findViewById<ImageView>(R.id.iv_check_angle)
        val ivCheckMiddle = dialogView.findViewById<ImageView>(R.id.iv_check_middle)
        val ivCheckSeventh = dialogView.findViewById<ImageView>(R.id.iv_check_seventh)

        fun updateChecks() {
            val current = prefs.highLatitudeRule
            ivCheckAngle.visibility = if (current == HighLatitudeRule.TWILIGHT_ANGLE) View.VISIBLE else View.GONE
            ivCheckMiddle.visibility = if (current == HighLatitudeRule.MIDDLE_OF_THE_NIGHT) View.VISIBLE else View.GONE
            ivCheckSeventh.visibility = if (current == HighLatitudeRule.SEVENTH_OF_THE_NIGHT) View.VISIBLE else View.GONE
        }
        updateChecks()

        fun selectRule(rule: HighLatitudeRule) {
            IosHaptics.selectionTick(this)
            prefs.highLatitudeRule = rule
            cb.tvCalcHighLatVal.text = rule.title
            updateChecks()
            updateCalculationPreview(cb)
            refreshAllPages()
            if (prefs.prayerRemindersEnabled) {
                PrayerAlarmScheduler.scheduleNextPrayerAlarms(this)
            }
            dialog.dismiss()
        }

        IosAnimationHelper.attachSpringPress(rowAngle, targetScale = 0.98f) {
            selectRule(HighLatitudeRule.TWILIGHT_ANGLE)
        }
        IosAnimationHelper.attachSpringPress(rowMiddle, targetScale = 0.98f) {
            selectRule(HighLatitudeRule.MIDDLE_OF_THE_NIGHT)
        }
        IosAnimationHelper.attachSpringPress(rowSeventh, targetScale = 0.98f) {
            selectRule(HighLatitudeRule.SEVENTH_OF_THE_NIGHT)
        }

        dialog.show()
    }

    // ==========================================
    // 3. LOCATION SCREEN (Screen 3)
    // ==========================================
    private var locationSearchRunnable: Runnable? = null
    private val locationSearchHandler = Handler(Looper.getMainLooper())

    private fun setupLocationView(lb: FragmentLocationBinding) {
        IosAnimationHelper.attachSpringPress(lb.btnLocBack, targetScale = 0.90f) {
            hideKeyboard(lb.etSearchLocation)
            navigateBackFromSubscreen()
        }

        val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasLocationPerm = hasFine || hasCoarse

        lb.switchCurrentLocation.setOnCheckedChangeListener(null)
        lb.switchCurrentLocation.isChecked = prefs.useCurrentLocation && hasLocationPerm

        lb.switchCurrentLocation.setOnCheckedChangeListener { _, isChecked ->
            vibrate(30L)
            if (isChecked) {
                val fineGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                val coarseGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

                if (!fineGranted && !coarseGranted) {
                    lb.switchCurrentLocation.isChecked = false
                    locationPermissionLauncher.launch(
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                    )
                    return@setOnCheckedChangeListener
                }

                prefs.useCurrentLocation = true
                fetchAndApplyCurrentLocation()
            } else {
                prefs.useCurrentLocation = false
                populateSavedLocations(lb)
            }
        }

        // Real-time location search listener
        lb.etSearchLocation.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim() ?: ""
                lb.btnClearSearch.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE

                if (query.isEmpty()) {
                    lb.pbSearchLoading.visibility = View.GONE
                    lb.tvSavedLocationsHeader.text = "SAVED LOCATIONS"
                    locationSearchRunnable?.let { locationSearchHandler.removeCallbacks(it) }
                    populateSavedLocations(lb)
                } else {
                    lb.tvSavedLocationsHeader.text = "SEARCH RESULTS"
                    // Instant offline search (0ms)
                    val instantMatches = CityDatabase.searchOffline(query)
                    renderSearchResults(lb, instantMatches)

                    // Debounced live Geocoder search (300ms)
                    locationSearchRunnable?.let { locationSearchHandler.removeCallbacks(it) }
                    locationSearchRunnable = Runnable {
                        lb.pbSearchLoading.visibility = View.VISIBLE
                        CityDatabase.searchAsync(
                            this@MainActivity,
                            query,
                            onInstantResults = { /* already rendered */ },
                            onFinalResults = { finalMatches ->
                                lb.pbSearchLoading.visibility = View.GONE
                                renderSearchResults(lb, finalMatches)
                            }
                        )
                    }
                    locationSearchHandler.postDelayed(locationSearchRunnable!!, 300L)
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        lb.etSearchLocation.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                val query = lb.etSearchLocation.text.toString().trim()
                if (query.isNotEmpty()) {
                    lb.pbSearchLoading.visibility = View.VISIBLE
                    CityDatabase.searchAsync(
                        this@MainActivity,
                        query,
                        onInstantResults = { /* */ },
                        onFinalResults = { finalMatches ->
                            lb.pbSearchLoading.visibility = View.GONE
                            renderSearchResults(lb, finalMatches)
                            hideKeyboard(lb.etSearchLocation)
                        }
                    )
                }
                true
            } else {
                false
            }
        }

        lb.btnClearSearch.setOnClickListener {
            lb.etSearchLocation.setText("")
            lb.etSearchLocation.clearFocus()
            hideKeyboard(lb.etSearchLocation)
        }

        // Tap search bar container focuses input
        lb.btnSearchLocation.setOnClickListener {
            lb.etSearchLocation.requestFocus()
            showKeyboard(lb.etSearchLocation)
        }

        updateSuggestedMethodCard(lb)
        updateMapCard(lb)
        populateSavedLocations(lb)
    }

    private fun updateMapCard(lb: FragmentLocationBinding) {
        val city = prefs.getCityLocation()
        val rawName = city.name.split(",")[0].trim()
        lb.tvMapCityName.text = rawName.uppercase(Locale.US)
        lb.tvMapCountry.text = city.country.uppercase(Locale.US)

        val lat = city.coordinates.latitude
        val lng = city.coordinates.longitude
        val latDir = if (lat >= 0) "N" else "S"
        val lngDir = if (lng >= 0) "E" else "W"
        lb.tvMapCoords.text = String.format(Locale.US, "%.4f° %s / %.4f° %s", abs(lat), latDir, abs(lng), lngDir)

        lb.mapArtView.setLocation(lat, lng, rawName)
    }

    private fun fetchAndApplyCurrentLocation() {
        try {
            val locationManager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
            val fineGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val coarseGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

            if (!fineGranted && !coarseGranted) return

            val location = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)

            if (location != null) {
                val userLat = location.latitude
                val userLng = location.longitude

                prefs.customLatitude = userLat
                prefs.customLongitude = userLng

                try {
                    val geocoder = Geocoder(this, Locale.getDefault())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        geocoder.getFromLocation(userLat, userLng, 1) { addresses ->
                            if (addresses.isNotEmpty()) {
                                val addr = addresses[0]
                                val locality = addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: "My Location"
                                val country = addr.countryName ?: ""
                                val countryCode = addr.countryCode
                                runOnUiThread {
                                    prefs.cityName = "$locality, $country"
                                    prefs.authority = AstronomicalCalculator.getRecommendedAuthority(userLat, userLng, countryCode)
                                    refreshAllPages()
                                    locBinding?.let {
                                        setupLocationView(it)
                                        updateSuggestedMethodCard(it)
                                    }
                                    Toast.makeText(this@MainActivity, "Location: ${prefs.cityName}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        val addresses = geocoder.getFromLocation(userLat, userLng, 1)
                        if (!addresses.isNullOrEmpty()) {
                            val addr = addresses[0]
                            val locality = addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: "My Location"
                            val country = addr.countryName ?: ""
                            val countryCode = addr.countryCode
                            prefs.cityName = "$locality, $country"
                            prefs.authority = AstronomicalCalculator.getRecommendedAuthority(userLat, userLng, countryCode)
                        } else {
                            prefs.cityName = "${String.format(Locale.US, "%.2f°", userLat)}, ${String.format(Locale.US, "%.2f°", userLng)}"
                            prefs.authority = AstronomicalCalculator.getRecommendedAuthority(userLat, userLng, null)
                        }
                        refreshAllPages()
                        locBinding?.let {
                            setupLocationView(it)
                            updateSuggestedMethodCard(it)
                        }
                        Toast.makeText(this, "Location: ${prefs.cityName}", Toast.LENGTH_SHORT).show()
                    }
                } catch (_: Exception) {
                    prefs.cityName = "${String.format(Locale.US, "%.2f°", userLat)}, ${String.format(Locale.US, "%.2f°", userLng)}"
                    prefs.authority = AstronomicalCalculator.getRecommendedAuthority(userLat, userLng, null)
                    refreshAllPages()
                    locBinding?.let {
                        setupLocationView(it)
                        updateSuggestedMethodCard(it)
                    }
                }
            } else {
                Toast.makeText(this, "Turn on GPS for automatic location detection", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) {}
    }

    private fun updateSuggestedMethodCard(lb: FragmentLocationBinding) {
        val city = prefs.getCityLocation()
        lb.tvSuggestedMethodTitle.text = "Suggested method applied"
        val latDir = if (city.coordinates.latitude >= 0) "N" else "S"
        val lngDir = if (city.coordinates.longitude >= 0) "E" else "W"
        val lat = String.format(Locale.US, "%.2f° %s", abs(city.coordinates.latitude), latDir)
        val lng = String.format(Locale.US, "%.2f° %s", abs(city.coordinates.longitude), lngDir)
        lb.tvSuggestedMethodDesc.text = "${city.defaultAuthority.name} is recommended for ${city.name}. $lat, $lng"
    }

    // SAVED LOCATIONS: Only shows user-selected/saved locations (NO hardcoded presets!)
    private fun populateSavedLocations(lb: FragmentLocationBinding) {
        lb.containerSavedLocations.removeAllViews()

        val savedCities = prefs.getSavedLocations()
        if (savedCities.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = "No saved locations yet.\nType any city name or coordinates above to add it."
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_secondary))
                textSize = 13f
                gravity = android.view.Gravity.CENTER
                setPadding(
                    (16 * resources.displayMetrics.density).toInt(),
                    (28 * resources.displayMetrics.density).toInt(),
                    (16 * resources.displayMetrics.density).toInt(),
                    (28 * resources.displayMetrics.density).toInt()
                )
            }
            lb.containerSavedLocations.addView(emptyTv)
            return
        }

        for (i in savedCities.indices) {
            val city = savedCities[i]
            val rowBinding = ItemLocationRowBinding.inflate(layoutInflater, lb.containerSavedLocations, false)
            rowBinding.tvItemCityName.text = city.name
            val lat = String.format(Locale.US, "%.4f°", city.coordinates.latitude)
            val lng = String.format(Locale.US, "%.4f°", city.coordinates.longitude)
            rowBinding.tvItemCitySub.text = "${city.country} · ${city.defaultAuthority.name} · $lat, $lng"

            val isSelected = !prefs.useCurrentLocation && city.name.equals(prefs.cityName, ignoreCase = true)
            rowBinding.ivLocationCheck.visibility = if (isSelected) View.VISIBLE else View.GONE
            rowBinding.dividerLocation.visibility = if (i == savedCities.size - 1) View.GONE else View.VISIBLE

            IosAnimationHelper.attachSpringPress(rowBinding.rowLocationClick, targetScale = 0.98f) {
                IosHaptics.selectionTick(this@MainActivity)
                applySelectedCity(lb, city)
            }

            rowBinding.rowLocationClick.setOnLongClickListener {
                IosHaptics.mediumImpact(this@MainActivity)
                prefs.removeSavedLocation(city.name)
                populateSavedLocations(lb)
                Toast.makeText(this@MainActivity, "Removed ${city.name}", Toast.LENGTH_SHORT).show()
                true
            }

            lb.containerSavedLocations.addView(rowBinding.root)
        }
    }

    private fun renderSearchResults(lb: FragmentLocationBinding, list: List<CityLocation>) {
        lb.containerSavedLocations.removeAllViews()
        if (list.isEmpty()) {
            val noRes = TextView(this@MainActivity).apply {
                text = "No matching location found.\nTry entering city name or coordinates (lat, lng)."
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_secondary))
                textSize = 13f
                gravity = android.view.Gravity.CENTER
                setPadding(
                    (16 * resources.displayMetrics.density).toInt(),
                    (24 * resources.displayMetrics.density).toInt(),
                    (16 * resources.displayMetrics.density).toInt(),
                    (24 * resources.displayMetrics.density).toInt()
                )
            }
            lb.containerSavedLocations.addView(noRes)
            return
        }

        for (i in list.indices) {
            val city = list[i]
            val rowBinding = ItemLocationRowBinding.inflate(layoutInflater, lb.containerSavedLocations, false)
            rowBinding.tvItemCityName.text = city.name
            val lat = String.format(Locale.US, "%.4f°", city.coordinates.latitude)
            val lng = String.format(Locale.US, "%.4f°", city.coordinates.longitude)
            rowBinding.tvItemCitySub.text = "${city.country} · ${city.defaultAuthority.name} · $lat, $lng"

            val isSelected = !prefs.useCurrentLocation && city.name.equals(prefs.cityName, ignoreCase = true)
            rowBinding.ivLocationCheck.visibility = if (isSelected) View.VISIBLE else View.GONE
            rowBinding.dividerLocation.visibility = if (i == list.size - 1) View.GONE else View.VISIBLE

            IosAnimationHelper.attachSpringPress(rowBinding.rowLocationClick, targetScale = 0.98f) {
                IosHaptics.selectionTick(this@MainActivity)
                applySelectedCity(lb, city)
            }

            lb.containerSavedLocations.addView(rowBinding.root)
        }
    }

    private fun applySelectedCity(lb: FragmentLocationBinding, city: CityLocation) {
        prefs.addSavedLocation(city)
        prefs.useCurrentLocation = false
        lb.switchCurrentLocation.isChecked = false
        prefs.cityName = city.name
        prefs.customLatitude = city.coordinates.latitude
        prefs.customLongitude = city.coordinates.longitude
        prefs.authority = city.defaultAuthority

        // Clear search input and restore saved locations view
        lb.etSearchLocation.setText("")
        lb.etSearchLocation.clearFocus()
        hideKeyboard(lb.etSearchLocation)

        populateSavedLocations(lb)
        updateSuggestedMethodCard(lb)
        updateMapCard(lb)
        refreshAllPages()
        if (prefs.prayerRemindersEnabled) {
            PrayerAlarmScheduler.scheduleNextPrayerAlarms(this)
        }
        Toast.makeText(this, "Location set to ${city.name}", Toast.LENGTH_SHORT).show()
    }

    private fun hideKeyboard(view: View) {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    private fun showKeyboard(view: View) {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun showSearchLocationDialog(lb: FragmentLocationBinding) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val textPrimary = ContextCompat.getColor(this, R.color.text_white)
        val textSecondary = ContextCompat.getColor(this, R.color.text_secondary)
        val pillBg = ContextCompat.getColor(this, R.color.pill_active)

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card_squircle)
            setPadding(
                (18 * resources.displayMetrics.density).toInt(),
                (20 * resources.displayMetrics.density).toInt(),
                (18 * resources.displayMetrics.density).toInt(),
                (20 * resources.displayMetrics.density).toInt()
            )
        }

        val titleTv = TextView(this).apply {
            text = "Search Locations"
            textSize = 20f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(textPrimary)
            setPadding(0, 0, 0, (12 * resources.displayMetrics.density).toInt())
        }
        rootLayout.addView(titleTv)

        val searchInput = EditText(this).apply {
            hint = "Search city or enter coordinates..."
            setHintTextColor(textSecondary)
            setTextColor(textPrimary)
            textSize = 14f
            setBackgroundResource(R.drawable.bg_pill_button)
            backgroundTintList = ColorStateList.valueOf(pillBg)
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS
            setPadding(
                (14 * resources.displayMetrics.density).toInt(),
                (10 * resources.displayMetrics.density).toInt(),
                (14 * resources.displayMetrics.density).toInt(),
                (10 * resources.displayMetrics.density).toInt()
            )
        }
        rootLayout.addView(searchInput)

        val resultsScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (280 * resources.displayMetrics.density).toInt()
            ).apply {
                topMargin = (12 * resources.displayMetrics.density).toInt()
            }
        }

        val resultsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        resultsScroll.addView(resultsContainer)
        rootLayout.addView(resultsScroll)

        fun renderDialogResults(list: List<CityLocation>) {
            resultsContainer.removeAllViews()
            if (list.isEmpty()) {
                val noRes = TextView(this@MainActivity).apply {
                    text = "No matching city found"
                    setTextColor(textSecondary)
                    textSize = 13f
                    gravity = android.view.Gravity.CENTER
                    setPadding(0, (24 * resources.displayMetrics.density).toInt(), 0, (24 * resources.displayMetrics.density).toInt())
                }
                resultsContainer.addView(noRes)
                return
            }

            for (city in list) {
                val row = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(
                        (10 * resources.displayMetrics.density).toInt(),
                        (10 * resources.displayMetrics.density).toInt(),
                        (10 * resources.displayMetrics.density).toInt(),
                        (10 * resources.displayMetrics.density).toInt()
                    )
                    isClickable = true
                    isFocusable = true
                }

                val cityNameTv = TextView(this@MainActivity).apply {
                    text = city.name
                    textSize = 15f
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    setTextColor(textPrimary)
                }
                val citySubTv = TextView(this@MainActivity).apply {
                    val lat = String.format(Locale.US, "%.2f°", city.coordinates.latitude)
                    val lng = String.format(Locale.US, "%.2f°", city.coordinates.longitude)
                    text = "${city.country} · ${city.defaultAuthority.name} · $lat, $lng"
                    textSize = 12f
                    setTextColor(textSecondary)
                }
                row.addView(cityNameTv)
                row.addView(citySubTv)

                IosAnimationHelper.attachSpringPress(row, targetScale = 0.97f) {
                    IosHaptics.selectionTick(this@MainActivity)
                    applySelectedCity(lb, city)
                    dialog.dismiss()
                }

                resultsContainer.addView(row)

                val div = View(this@MainActivity).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        (1 * resources.displayMetrics.density).toInt()
                    )
                    setBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.divider_line))
                }
                resultsContainer.addView(div)
            }
        }

        renderDialogResults(CityDatabase.searchOffline(""))

        var dialogSearchRunnable: Runnable? = null
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim() ?: ""
                renderDialogResults(CityDatabase.searchOffline(query))

                dialogSearchRunnable?.let { locationSearchHandler.removeCallbacks(it) }
                if (query.isNotEmpty()) {
                    dialogSearchRunnable = Runnable {
                        CityDatabase.searchAsync(
                            this@MainActivity,
                            query,
                            onInstantResults = { /* */ },
                            onFinalResults = { finalMatches ->
                                renderDialogResults(finalMatches)
                            }
                        )
                    }
                    locationSearchHandler.postDelayed(dialogSearchRunnable!!, 300L)
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        dialog.setContentView(rootLayout)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                (resources.displayMetrics.widthPixels * 0.90).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        dialog.show()
        searchInput.requestFocus()
        showKeyboard(searchInput)
    }

    // ==========================================
    // 4. SETTINGS SCREEN (Screen 4)
    // ==========================================
    private fun setupSettingsView(sb: FragmentSettingsBinding) {
        sb.tvSettingsMethodVal.text = prefs.authority.name
        sb.tvSettingsAsrVal.text = if (prefs.madhab == Madhab.HANAFI) "Hanafi" else "Standard"

        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val city = prefs.getCityLocation()
        val currentPrayerKey = AstronomicalCalculator.calculate(
            coordinates = city.coordinates,
            date = Date(),
            authority = prefs.authority,
            madhab = prefs.madhab,
            adjustmentsMinutes = prefs.getAllAdjustments(),
            highLatitudeRule = prefs.highLatitudeRule
        ).currentPrayer
        val activeAccent = AzanWidgetProvider.getPrayerAccentColor(currentPrayerKey, !isNight)

        val adjustments = prefs.getAllAdjustments()
        val totalOffset = adjustments.values.sum()
        val adjSummary = if (totalOffset == 0) "0m" else "${if (totalOffset > 0) "+" else ""}${totalOffset}m"
        val enabledIqamathCount = PrayerPreferences.IQAMATH_PRAYER_KEYS.count { prefs.getIqamathMinutes(it) > 0 }
        val iqSummary = if (enabledIqamathCount == 0) "Iqamath Off" else "Iqamath"
        sb.tvSettingsAdjustmentsVal.text = "$adjSummary · $iqSummary"
        sb.tvSettingsAdjustmentsVal.setTextColor(activeAccent)

        sb.tvSettingsLocationVal.text = prefs.cityName.split(",")[0]

        IosAnimationHelper.attachSpringPress(sb.rowSettingsMethod, targetScale = 0.98f) {
            showScreen(Screen.SUB_CALCULATION)
        }

        IosAnimationHelper.attachSpringPress(sb.rowSettingsAsr, targetScale = 0.98f) {
            showScreen(Screen.SUB_CALCULATION)
        }

        IosAnimationHelper.attachSpringPress(sb.rowSettingsLocation, targetScale = 0.98f) {
            showScreen(Screen.SUB_LOCATION)
        }

        IosAnimationHelper.attachSpringPress(sb.rowSettingsAdjustments, targetScale = 0.98f) {
            showAdjustmentsDialog()
        }

        // Appearance toggle: Auto, Light, Dark
        setupThemeToggle(sb)

        // About Section: Version & GitHub Profile
        val versionName = try {
            packageManager.getPackageInfo(packageName, 0).versionName
        } catch (_: Exception) {
            "1.0.3"
        }
        sb.tvSettingsVersionVal.text = "v$versionName"
        sb.tvSettingsGithubVal.text = "mohdhashirkm"

        val openGithubAction = {
            IosHaptics.selectionTick(this)
            val url = "https://github.com/mohdhashirkm"
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            } catch (_: Exception) {
                try {
                    val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    val chooser = Intent.createChooser(browserIntent, "Open GitHub Profile")
                    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(chooser)
                } catch (_: Exception) {
                    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("GitHub", url))
                    Toast.makeText(this, "Copied $url to clipboard", Toast.LENGTH_SHORT).show()
                }
            }
        }

        sb.rowSettingsGithub.setOnClickListener { openGithubAction() }
        IosAnimationHelper.attachSpringPress(sb.rowSettingsGithub, targetScale = 0.98f) { openGithubAction() }
    }

    private fun showIqamathPickerDialog(prayerKey: String, displayName: String) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val dialogView = layoutInflater.inflate(R.layout.dialog_iqamath, null)
        dialog.setContentView(dialogView)

        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                (resources.displayMetrics.widthPixels * 0.90).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val city = prefs.getCityLocation()
        val schedule = AstronomicalCalculator.calculate(
            coordinates = city.coordinates,
            date = Date(),
            authority = prefs.authority,
            madhab = prefs.madhab,
            adjustmentsMinutes = prefs.getAllAdjustments(),
            highLatitudeRule = prefs.highLatitudeRule
        )
        val activeAccent = AzanWidgetProvider.getPrayerAccentColor(schedule.currentPrayer, !isNight)
        val adhanDate = getPrayerDate(schedule, prayerKey)
        val defaultMinutes = prefs.getDefaultIqamathMinutes(prayerKey)
        var selectedMinutes = prefs.getIqamathMinutes(prayerKey)

        val tvKicker = dialogView.findViewById<TextView>(R.id.tv_iqamath_dialog_kicker)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tv_iqamath_dialog_title)
        val tvPreview = dialogView.findViewById<TextView>(R.id.tv_iqamath_dialog_preview)
        val tvValue = dialogView.findViewById<TextView>(R.id.tv_iqamath_dialog_value)
        val btnReset = dialogView.findViewById<TextView>(R.id.btn_iqamath_reset)
        val btnMinus = dialogView.findViewById<View>(R.id.btn_iqamath_minus)
        val btnPlus = dialogView.findViewById<View>(R.id.btn_iqamath_plus)
        val btnDone = dialogView.findViewById<TextView>(R.id.btn_iqamath_done)

        val chips = listOf(
            5 to dialogView.findViewById<TextView>(R.id.chip_iqamath_5),
            10 to dialogView.findViewById<TextView>(R.id.chip_iqamath_10),
            15 to dialogView.findViewById<TextView>(R.id.chip_iqamath_15),
            20 to dialogView.findViewById<TextView>(R.id.chip_iqamath_20),
            30 to dialogView.findViewById<TextView>(R.id.chip_iqamath_30)
        )

        tvKicker.setTextColor(activeAccent)
        tvTitle.text = "$displayName Iqamath"
        btnReset.text = "Default (${defaultMinutes}m)"
        btnReset.setTextColor(activeAccent)
        btnDone.backgroundTintList = ColorStateList.valueOf(activeAccent)
        btnDone.setTextColor(contrastTextFor(activeAccent))

        val neutralChipColor = ContextCompat.getColor(this, R.color.pill_active)
        val neutralTextColor = ContextCompat.getColor(this, R.color.text_white)
        val activeTintList = ColorStateList.valueOf(activeAccent)
        val neutralTintList = ColorStateList.valueOf(neutralChipColor)
        val activeChipText = contrastTextFor(activeAccent)
        var lastPresetDrawn = Int.MIN_VALUE

        fun renderSelection() {
            tvValue.text = if (selectedMinutes <= 0) "Off (Adhan only)" else "$selectedMinutes min after adhan"
            tvPreview.text = if (selectedMinutes <= 0) {
                "Adhan ${formatPrayerDate(adhanDate)} · Iqamath hidden"
            } else {
                val iqDate = Date(adhanDate.time + selectedMinutes * 60_000L)
                "Adhan ${formatPrayerDate(adhanDate)} → Iqamath ${formatPrayerDate(iqDate)}"
            }
            if (lastPresetDrawn != selectedMinutes) {
                lastPresetDrawn = selectedMinutes
                for ((preset, chipView) in chips) {
                    val isSelected = selectedMinutes == preset
                    chipView.backgroundTintList = if (isSelected) activeTintList else neutralTintList
                    chipView.setTextColor(if (isSelected) activeChipText else neutralTextColor)
                }
            }
        }

        renderSelection()

        attachAdjustmentStepper(btnMinus) {
            if (selectedMinutes > 0) {
                selectedMinutes--
                renderSelection()
                true
            } else {
                false
            }
        }

        attachAdjustmentStepper(btnPlus) {
            if (selectedMinutes < 60) {
                selectedMinutes++
                renderSelection()
                true
            } else {
                false
            }
        }

        for ((preset, chipView) in chips) {
            chipView.setOnClickListener {
                IosHaptics.selectionTick(this)
                selectedMinutes = preset
                renderSelection()
            }
        }

        btnReset.setOnClickListener {
            IosHaptics.mediumImpact(this)
            selectedMinutes = defaultMinutes
            renderSelection()
        }

        btnDone.setOnClickListener {
            IosHaptics.successFeedback(this)
            prefs.setIqamathMinutes(prayerKey, selectedMinutes)
            dialog.dismiss()
            refreshAllPages()
        }

        dialog.show()
    }

    private fun setupThemeToggle(sb: FragmentSettingsBinding) {
        updateThemeToggleUI(sb, prefs.appearanceMode, animate = false)

        val buttons = listOf(sb.btnThemeAuto, sb.btnThemeLight, sb.btnThemeDark)
        val modes = listOf("Auto", "Light", "Dark")

        for (i in buttons.indices) {
            val btn = buttons[i]
            val mode = modes[i]
            btn.setOnClickListener {
                if (!prefs.appearanceMode.equals(mode, ignoreCase = true)) {
                    IosHaptics.selectionTick(this)
                    prefs.appearanceMode = mode
                    updateThemeToggleUI(sb, mode, animate = true)
                    Handler(Looper.getMainLooper()).postDelayed({
                        when (mode) {
                            "Light" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
                            "Dark" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
                            else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
                        }
                    }, 240L)
                }
            }
        }
    }

    private fun updateThemeToggleUI(sb: FragmentSettingsBinding, currentMode: String, animate: Boolean = false) {
        val selectedTextColor = ContextCompat.getColor(this, R.color.segmented_text_selected)
        val unselectedTextColor = ContextCompat.getColor(this, R.color.segmented_text_unselected)
        val buttons = listOf(sb.btnThemeAuto, sb.btnThemeLight, sb.btnThemeDark)
        val modes = listOf("Auto", "Light", "Dark")
        val selectedIndex = modes.indexOfFirst { it.equals(currentMode, ignoreCase = true) }.coerceAtLeast(0)

        val runSlide = {
            val totalWidth = sb.containerThemeSegmented.width - sb.containerThemeSegmented.paddingLeft - sb.containerThemeSegmented.paddingRight
            if (totalWidth > 0) {
                val segWidth = totalWidth / 3
                val lp = sb.indicatorThemePill.layoutParams
                if (lp.width != segWidth) {
                    lp.width = segWidth
                    sb.indicatorThemePill.layoutParams = lp
                }
                val targetX = (selectedIndex * segWidth).toFloat()

                if (animate) {
                    sb.indicatorThemePill.animate()
                        .translationX(targetX)
                        .setDuration(260)
                        .setInterpolator(PathInterpolator(0.25f, 0.1f, 0.25f, 1.0f))
                        .start()

                    for (i in buttons.indices) {
                        val isSel = i == selectedIndex
                        animateTextColor(buttons[i], if (isSel) selectedTextColor else unselectedTextColor)
                    }
                } else {
                    sb.indicatorThemePill.animate().cancel()
                    sb.indicatorThemePill.translationX = targetX
                    for (i in buttons.indices) {
                        val isSel = i == selectedIndex
                        buttons[i].setTextColor(if (isSel) selectedTextColor else unselectedTextColor)
                    }
                }
            }
        }

        if (sb.containerThemeSegmented.width == 0) {
            sb.containerThemeSegmented.post { runSlide() }
        } else {
            runSlide()
        }
    }

    // ==========================================
    // 5. UNIFIED PRAYER & IQAMATH ADJUSTMENTS DIALOG
    // ==========================================
    private fun showAdjustmentsDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val dialogView = layoutInflater.inflate(R.layout.dialog_adjustments, null)
        dialog.setContentView(dialogView)

        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                (resources.displayMetrics.widthPixels * 0.92).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val city = prefs.getCityLocation()
        val currentPrayerKey = AstronomicalCalculator.calculate(
            coordinates = city.coordinates,
            date = Date(),
            authority = prefs.authority,
            madhab = prefs.madhab,
            adjustmentsMinutes = prefs.getAllAdjustments(),
            highLatitudeRule = prefs.highLatitudeRule
        ).currentPrayer
        val activeAccent = AzanWidgetProvider.getPrayerAccentColor(currentPrayerKey, !isNight)

        val prayerKeys = listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")
        val prayerDisplayNames = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
        val includes = listOf(
            dialogView.findViewById<View>(R.id.adj_fajr),
            dialogView.findViewById<View>(R.id.adj_sunrise),
            dialogView.findViewById<View>(R.id.adj_dhuhr),
            dialogView.findViewById<View>(R.id.adj_asr),
            dialogView.findViewById<View>(R.id.adj_maghrib),
            dialogView.findViewById<View>(R.id.adj_isha)
        )

        val iqamathKeys = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
        val iqamathDisplayNames = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
        val iqamathAdhanIndices = listOf(0, 2, 3, 4, 5)
        val iqamathIncludes = listOf(
            dialogView.findViewById<View>(R.id.iq_adj_fajr),
            dialogView.findViewById<View>(R.id.iq_adj_dhuhr),
            dialogView.findViewById<View>(R.id.iq_adj_asr),
            dialogView.findViewById<View>(R.id.iq_adj_maghrib),
            dialogView.findViewById<View>(R.id.iq_adj_isha)
        )

        val baseSchedule = AstronomicalCalculator.calculate(
            coordinates = city.coordinates,
            date = Date(),
            authority = prefs.authority,
            madhab = prefs.madhab,
            adjustmentsMinutes = emptyMap(),
            highLatitudeRule = prefs.highLatitudeRule
        )

        fun getBaseAdhanDate(index: Int): Date {
            return when (index) {
                0 -> baseSchedule.fajr
                1 -> baseSchedule.sunrise
                2 -> baseSchedule.dhuhr
                3 -> baseSchedule.asr
                4 -> baseSchedule.maghrib
                else -> baseSchedule.isha
            }
        }

        val offsets = IntArray(prayerKeys.size) { prefs.getAdjustment(prayerKeys[it]) }
        val iqamathDelays = IntArray(iqamathKeys.size) { prefs.getIqamathMinutes(iqamathKeys[it]) }

        fun updateIqamathRow(iqIndex: Int) {
            val inc = iqamathIncludes[iqIndex]
            val adhanIdx = iqamathAdhanIndices[iqIndex]
            val delayMin = iqamathDelays[iqIndex]
            val tvName = inc.findViewById<TextView>(R.id.tv_adj_prayer_name)
            val tvOffset = inc.findViewById<TextView>(R.id.tv_adj_offset_val)
            val tvTime = inc.findViewById<TextView>(R.id.tv_adj_preview_time)

            tvName.text = iqamathDisplayNames[iqIndex]
            tvOffset.text = if (delayMin <= 0) "Off" else "$delayMin min"
            tvOffset.setTextColor(activeAccent)

            if (delayMin <= 0) {
                tvTime.text = "Hidden"
            } else {
                val effectiveAdhanMillis = getBaseAdhanDate(adhanIdx).time + offsets[adhanIdx] * 60_000L
                val iqamathMillis = effectiveAdhanMillis + delayMin * 60_000L
                tvTime.text = timeFormat.format(Date(iqamathMillis))
            }
        }

        fun updateRow(index: Int, offset: Int) {
            val inc = includes[index]
            val tvName = inc.findViewById<TextView>(R.id.tv_adj_prayer_name)
            val tvOffset = inc.findViewById<TextView>(R.id.tv_adj_offset_val)
            val tvTime = inc.findViewById<TextView>(R.id.tv_adj_preview_time)

            tvName.text = prayerDisplayNames[index]
            tvOffset.text = if (offset == 0) "0 min" else "${if (offset > 0) "+" else ""}$offset min"
            tvOffset.setTextColor(activeAccent)

            val adjusted = Date(getBaseAdhanDate(index).time + offset * 60_000L)
            tvTime.text = timeFormat.format(adjusted)

            val matchingIqIdx = iqamathAdhanIndices.indexOf(index)
            if (matchingIqIdx >= 0) {
                updateIqamathRow(matchingIqIdx)
            }
        }

        for (i in prayerKeys.indices) {
            val key = prayerKeys[i]
            updateRow(i, offsets[i])

            val inc = includes[i]
            val btnMinus = inc.findViewById<View>(R.id.btn_adj_minus)
            val btnPlus = inc.findViewById<View>(R.id.btn_adj_plus)

            attachAdjustmentStepper(btnMinus) {
                if (offsets[i] > -60) {
                    offsets[i]--
                    prefs.setAdjustment(key, offsets[i])
                    updateRow(i, offsets[i])
                    true
                } else {
                    false
                }
            }

            attachAdjustmentStepper(btnPlus) {
                if (offsets[i] < 60) {
                    offsets[i]++
                    prefs.setAdjustment(key, offsets[i])
                    updateRow(i, offsets[i])
                    true
                } else {
                    false
                }
            }
        }

        for (i in iqamathKeys.indices) {
            val key = iqamathKeys[i]
            updateIqamathRow(i)

            val inc = iqamathIncludes[i]
            val btnMinus = inc.findViewById<View>(R.id.btn_adj_minus)
            val btnPlus = inc.findViewById<View>(R.id.btn_adj_plus)

            attachAdjustmentStepper(btnMinus) {
                if (iqamathDelays[i] > 0) {
                    iqamathDelays[i]--
                    prefs.setIqamathMinutes(key, iqamathDelays[i])
                    updateIqamathRow(i)
                    true
                } else {
                    false
                }
            }

            attachAdjustmentStepper(btnPlus) {
                if (iqamathDelays[i] < 60) {
                    iqamathDelays[i]++
                    prefs.setIqamathMinutes(key, iqamathDelays[i])
                    updateIqamathRow(i)
                    true
                } else {
                    false
                }
            }
        }

        val tvAdhanHeader = dialogView.findViewById<TextView>(R.id.tv_adj_adhan_header)
        val tvIqamathHeader = dialogView.findViewById<TextView>(R.id.tv_adj_iqamath_header)
        val btnResetAll = dialogView.findViewById<TextView>(R.id.btn_adj_reset_all)
        val btnResetIqamath = dialogView.findViewById<TextView>(R.id.btn_iqamath_reset_all)
        val btnDone = dialogView.findViewById<TextView>(R.id.btn_adj_done)

        tvAdhanHeader.setTextColor(activeAccent)
        tvIqamathHeader.setTextColor(activeAccent)
        btnResetAll.setTextColor(activeAccent)
        btnResetIqamath.setTextColor(activeAccent)
        btnDone.backgroundTintList = ColorStateList.valueOf(activeAccent)
        btnDone.setTextColor(contrastTextFor(activeAccent))

        btnResetAll.setOnClickListener {
            IosHaptics.mediumImpact(this)
            prefs.resetAllAdjustments()
            for (i in prayerKeys.indices) {
                offsets[i] = 0
                updateRow(i, 0)
            }
        }

        btnResetIqamath.setOnClickListener {
            IosHaptics.mediumImpact(this)
            prefs.resetAllIqamathMinutes()
            for (i in iqamathKeys.indices) {
                iqamathDelays[i] = prefs.getIqamathMinutes(iqamathKeys[i])
                updateIqamathRow(i)
            }
        }

        btnDone.setOnClickListener {
            IosHaptics.successFeedback(this)
            dialog.dismiss()
            refreshAllPages()
            if (prefs.prayerRemindersEnabled) {
                PrayerAlarmScheduler.scheduleNextPrayerAlarms(this)
            }
        }

        dialog.show()
    }

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private fun attachAdjustmentStepper(button: View, onStep: () -> Boolean) {
        val repeatHandler = Handler(Looper.getMainLooper())
        var isHeld = false
        var lastHapticTimeMs = 0L

        fun triggerHapticThrottled(ctx: Context) {
            val nowMs = SystemClock.uptimeMillis()
            if (nowMs - lastHapticTimeMs >= 35L) {
                lastHapticTimeMs = nowMs
                IosHaptics.selectionTick(ctx)
            }
        }

        val repeatRunnable = object : Runnable {
            override fun run() {
                if (!isHeld || !button.isAttachedToWindow) return
                if (onStep()) {
                    triggerHapticThrottled(button.context)
                    repeatHandler.postDelayed(this, 50L)
                } else {
                    isHeld = false
                }
            }
        }

        button.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    isHeld = true
                    v.parent?.requestDisallowInterceptTouchEvent(true)
                    v.animate().cancel()
                    v.animate()
                        .scaleX(0.90f)
                        .scaleY(0.90f)
                        .alpha(0.84f)
                        .setDuration(40L)
                        .start()
                    if (onStep()) {
                        triggerHapticThrottled(v.context)
                        repeatHandler.removeCallbacks(repeatRunnable)
                        repeatHandler.postDelayed(repeatRunnable, 280L)
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isHeld = false
                    repeatHandler.removeCallbacks(repeatRunnable)
                    v.animate().cancel()
                    v.animate()
                        .scaleX(1.0f)
                        .scaleY(1.0f)
                        .alpha(1.0f)
                        .setDuration(75L)
                        .start()
                    if (event.actionMasked == MotionEvent.ACTION_UP) {
                        v.performClick()
                    }
                    true
                }
                else -> false
            }
        }
    }

    // ==========================================
    // 6. QIBLA COMPASS SCREEN
    // ==========================================
    private fun setupQiblaView(qb: FragmentQiblaBinding) {
        val city = prefs.getCityLocation()
        qb.tvQiblaCity.text = city.name

        val schedule = AstronomicalCalculator.calculate(
            coordinates = city.coordinates,
            date = Date(),
            authority = prefs.authority
        )

        cachedQiblaBearing = schedule.qiblaBearing.toFloat()
        qb.tvQiblaTargetBadge.text = "KAABA: ${cachedQiblaBearing.toInt()}° ${schedule.qiblaCardinal}"
        qb.tvQiblaTargetDirection.text = "${cachedQiblaBearing.toInt()}° ${schedule.qiblaCardinal}"
        qb.compassView.setQiblaBearing(cachedQiblaBearing)

        // Handle user tap on compass view to recalibrate & reset sensor state
        qb.compassView.onCalibrationRequested = {
            restartCompassSensors()
        }

        // Great circle distance to Makkah
        val distanceKm = calculateDistanceKm(city.coordinates.latitude, city.coordinates.longitude, 21.4225, 39.8262)
        val formattedDist = String.format(Locale.US, "%,d km", distanceKm.toInt())
        qb.tvQiblaDistance.text = formattedDist

        // Set initial angle & cardinal direction
        val curAngle = if (currentAzimuth > 0f) currentAzimuth.toInt() else cachedQiblaBearing.toInt()
        val curCard = if (currentAzimuth > 0f) getCardinalDirection(currentAzimuth) else schedule.qiblaCardinal
        qb.tvQiblaAngle.text = "$curAngle°"
        qb.tvQiblaCardinal.text = curCard

        val turnRight = cachedQiblaBearing <= 180f
        qb.tvQiblaStatus.text = "Rotate ${cachedQiblaBearing.toInt()}° ${if (turnRight) "right" else "left"} to face the Qibla"
        qb.ivQiblaTurnIcon.setImageResource(if (turnRight) R.drawable.ic_rotate_right else R.drawable.ic_rotate_left)
        qb.ivQiblaTurnIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.accent_blue))
        qb.layoutQiblaStatusPill.setBackgroundResource(R.drawable.bg_pill_status_default)

        // Calibrate Compass Card (matches user screenshot design)
        IosAnimationHelper.attachSpringPress(qb.cardCalibrateQibla, targetScale = 0.98f) {
            triggerCompassCalibration(qb)
        }
    }

    private fun triggerCompassCalibration(qb: FragmentQiblaBinding) {
        IosHaptics.mediumImpact(this)

        // Subtle tactile pulse on the infinity icon
        qb.ivCalibrateInfinity.animate()
            .scaleX(1.2f)
            .scaleY(1.2f)
            .setDuration(140L)
            .withEndAction {
                qb.ivCalibrateInfinity.animate().scaleX(1f).scaleY(1f).setDuration(140L).start()
            }
            .start()

        // Restart sensors & reset physics
        restartCompassSensors()
        qb.compassView.playCalibrationSpinAnimation {
            IosHaptics.successFeedback(this)
            qb.tvCalibrateSubtitle.text = "Compass recalibrated"
            qb.root.postDelayed({
                qb.tvCalibrateSubtitle.text = "Wave in a figure-8 to improve accuracy"
            }, 2500L)
        }

        Toast.makeText(this, "Compass reset. Move phone in a figure-8 motion for maximum precision.", Toast.LENGTH_SHORT).show()
    }

    private fun updateQiblaView(qb: FragmentQiblaBinding) {
        setupQiblaView(qb)
    }

    private fun calculateRemappedAzimuth(matrix: FloatArray): Float {
        val displayRotation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display?.rotation ?: Surface.ROTATION_0
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.rotation
        }

        val axisX: Int
        val axisY: Int
        when (displayRotation) {
            Surface.ROTATION_90 -> {
                axisX = SensorManager.AXIS_Y
                axisY = SensorManager.AXIS_MINUS_X
            }
            Surface.ROTATION_180 -> {
                axisX = SensorManager.AXIS_MINUS_X
                axisY = SensorManager.AXIS_MINUS_Y
            }
            Surface.ROTATION_270 -> {
                axisX = SensorManager.AXIS_MINUS_Y
                axisY = SensorManager.AXIS_X
            }
            else -> {
                axisX = SensorManager.AXIS_X
                axisY = SensorManager.AXIS_Y
            }
        }

        if (SensorManager.remapCoordinateSystem(matrix, axisX, axisY, remappedMatrix)) {
            SensorManager.getOrientation(remappedMatrix, orientationAngles)
        } else {
            SensorManager.getOrientation(matrix, orientationAngles)
        }

        val rawRad = orientationAngles[0]
        if (rawRad.isNaN() || rawRad.isInfinite()) return Float.NaN
        return (Math.toDegrees(rawRad.toDouble()).toFloat() + 360f) % 360f
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        val now = SystemClock.elapsedRealtime()
        lastSensorEventTime = now

        var azimuthDeg: Float? = null
        val sensorType = event.sensor.type

        if (sensorType == Sensor.TYPE_ROTATION_VECTOR || sensorType == Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR) {
            lastVectorEventTime = now
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            val calculated = calculateRemappedAzimuth(rotationMatrix)
            if (!calculated.isNaN() && !calculated.isInfinite()) {
                azimuthDeg = calculated
            }
        } else if (sensorType == Sensor.TYPE_ACCELEROMETER) {
            // Low-pass filter raw accelerometer to remove hand tremor
            gravityValues[0] = gravityValues[0] * 0.8f + event.values[0] * 0.2f
            gravityValues[1] = gravityValues[1] * 0.8f + event.values[1] * 0.2f
            gravityValues[2] = gravityValues[2] * 0.8f + event.values[2] * 0.2f
            hasGravity = true
        } else if (sensorType == Sensor.TYPE_MAGNETIC_FIELD) {
            // Low-pass filter raw magnetic field to smooth out environmental micro-spikes
            geomagneticValues[0] = geomagneticValues[0] * 0.8f + event.values[0] * 0.2f
            geomagneticValues[1] = geomagneticValues[1] * 0.8f + event.values[1] * 0.2f
            geomagneticValues[2] = geomagneticValues[2] * 0.8f + event.values[2] * 0.2f
            hasGeomagnetic = true
        }

        // Hot standby fallback: If rotation vector has not fired in >400ms or is absent, use raw accelerometer + magnetometer
        if (azimuthDeg == null && (now - lastVectorEventTime > 400L) && hasGravity && hasGeomagnetic) {
            val r = FloatArray(9)
            val i = FloatArray(9)
            if (SensorManager.getRotationMatrix(r, i, gravityValues, geomagneticValues)) {
                val calculated = calculateRemappedAzimuth(r)
                if (!calculated.isNaN() && !calculated.isInfinite()) {
                    azimuthDeg = calculated
                }
            }
        }

        if (azimuthDeg == null || azimuthDeg.isNaN() || azimuthDeg.isInfinite()) {
            return
        }

        // Check for stuck sensor values (identical float for consecutive callbacks)
        if (lastRawAzimuth >= 0f && abs(azimuthDeg - lastRawAzimuth) < 0.0001f) {
            consecutiveIdenticalAzimuthCount++
        } else {
            consecutiveIdenticalAzimuthCount = 0
            lastRawAzimuth = azimuthDeg
        }

        // Low-pass filter for smooth, lifelike compass movement
        if (smoothedAzimuth.isNaN() || smoothedAzimuth.isInfinite() || smoothedAzimuth == 0f) {
            smoothedAzimuth = azimuthDeg
        } else {
            var diff = azimuthDeg - smoothedAzimuth
            while (diff < -180f) diff += 360f
            while (diff > 180f) diff -= 360f
            smoothedAzimuth = (smoothedAzimuth + diff * 0.25f + 360f) % 360f
        }
        currentAzimuth = smoothedAzimuth

        val qb = qiblaBinding
        if (qb != null && currentScreen == Screen.QIBLA) {
            val headingInt = currentAzimuth.toInt()
            qb.tvQiblaAngle.text = "$headingInt°"
            qb.tvQiblaCardinal.text = getCardinalDirection(currentAzimuth)

            // Pass orientation to custom Astrolabe Compass View
            val pitchDeg = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
            val rollDeg = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()
            qb.compassView.setHeading(currentAzimuth, pitchDeg, rollDeg)

            // Level Horizon & Calibration status readout
            if (isCompassAccuracyUnreliable) {
                qb.tvQiblaLevelStatus.text = "Calibrate · Move phone in figure-8"
                qb.tvQiblaLevelStatus.setTextColor(ContextCompat.getColor(this, R.color.accent_orange))
            } else {
                val isLevel = abs(pitchDeg) <= 4.0f && abs(rollDeg) <= 4.0f
                if (isLevel) {
                    qb.tvQiblaLevelStatus.text = "Optimal · Level Flat"
                    qb.tvQiblaLevelStatus.setTextColor(ContextCompat.getColor(this, R.color.accent_blue))
                } else {
                    qb.tvQiblaLevelStatus.text = "Tilted · Hold flat for accuracy"
                    qb.tvQiblaLevelStatus.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
                }
            }

            // Target bearing (cached, no per-tick AstronomicalCalculator allocations)
            val targetBearing = if (cachedQiblaBearing > 0f) cachedQiblaBearing else 58f
            val needleRotation = (targetBearing - currentAzimuth + 360f) % 360f

            // Check alignment with hysteresis (enter at 3.5°, exit at 4.5°)
            var angleDiff = abs(needleRotation)
            if (angleDiff > 180f) angleDiff = 360f - angleDiff
            val isAligned = if (isQiblaAlignedState) angleDiff <= 4.5f else angleDiff <= 3.5f
            isQiblaAlignedState = isAligned

            if (isAligned) {
                val goldColor = Color.parseColor("#F5C042")
                qb.tvQiblaStatus.text = "Facing the Kaaba · Aligned"
                qb.tvQiblaStatus.setTextColor(goldColor)
                qb.ivQiblaTurnIcon.setImageResource(R.drawable.ic_check)
                qb.ivQiblaTurnIcon.imageTintList = ColorStateList.valueOf(goldColor)
                qb.layoutQiblaStatusPill.setBackgroundResource(R.drawable.bg_pill_status_default)
                qb.tvQiblaAngle.setTextColor(ContextCompat.getColor(this, R.color.text_white))
                qb.tvQiblaCardinal.setTextColor(goldColor)
            } else {
                val degOff = angleDiff.toInt()
                val turnRight = needleRotation < 180f
                qb.tvQiblaStatus.text = "Rotate ${degOff}° ${if (turnRight) "right" else "left"} to face the Qibla"
                qb.tvQiblaStatus.setTextColor(ContextCompat.getColor(this, R.color.accent_blue))
                qb.ivQiblaTurnIcon.setImageResource(if (turnRight) R.drawable.ic_rotate_right else R.drawable.ic_rotate_left)
                qb.ivQiblaTurnIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.accent_blue))
                qb.layoutQiblaStatusPill.setBackgroundResource(R.drawable.bg_pill_status_default)
                qb.tvQiblaAngle.setTextColor(ContextCompat.getColor(this, R.color.text_white))
                qb.tvQiblaCardinal.setTextColor(ContextCompat.getColor(this, R.color.accent_blue))
            }
        }
    }

    private fun getCardinalDirection(deg: Float): String {
        val rounded = deg.toInt() % 360
        return when (rounded) {
            in 23..67 -> "NE"
            in 68..112 -> "E"
            in 113..157 -> "SE"
            in 158..202 -> "S"
            in 203..247 -> "SW"
            in 248..292 -> "W"
            in 293..337 -> "NW"
            else -> "N"
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD ||
            sensor?.type == Sensor.TYPE_ROTATION_VECTOR ||
            sensor?.type == Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR) {
            isCompassAccuracyUnreliable = (accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE)
            if (isCompassAccuracyUnreliable && currentScreen == Screen.QIBLA) {
                qiblaBinding?.tvQiblaLevelStatus?.text = "Calibrate · Move phone in figure-8"
                qiblaBinding?.tvQiblaLevelStatus?.setTextColor(ContextCompat.getColor(this, R.color.accent_orange))
            }
        }
    }

    // ==========================================
    // 7. CALENDAR SCREEN
    // ==========================================
    private fun setupCalendarView(calb: FragmentCalendarBinding) {
        val city = prefs.getCityLocation()
        val cal = Calendar.getInstance()
        val today = Date()

        val todayHijri = com.azan.reminder.core.HijriCalendarHelper.getHijriDate(today)
        calb.tvCalHijriHeader.text = "${todayHijri.monthName} ${todayHijri.year}H · ${SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)}"

        val upcomingEvents = com.azan.reminder.core.HijriCalendarHelper.getNextUpcomingEvents(today, count = 2)

        if (upcomingEvents.isNotEmpty()) {
            val ev1 = upcomingEvents[0]
            calb.tvCalEvent1Title.text = ev1.title
            calb.tvCalEvent1Gregorian.text = ev1.subtitle
            calb.tvCalEvent1Hijri.text = ev1.hijriDateText
            calb.rowCalEvent1.visibility = View.VISIBLE
        } else {
            calb.rowCalEvent1.visibility = View.GONE
        }

        if (upcomingEvents.size > 1) {
            val ev2 = upcomingEvents[1]
            calb.tvCalEvent2Title.text = ev2.title
            calb.tvCalEvent2Gregorian.text = ev2.subtitle
            calb.tvCalEvent2Hijri.text = ev2.hijriDateText
            calb.rowCalEvent2.visibility = View.VISIBLE
            calb.dividerCalEvents.visibility = View.VISIBLE
        } else {
            calb.rowCalEvent2.visibility = View.GONE
            calb.dividerCalEvents.visibility = View.GONE
        }

        calb.containerCalendarDays.removeAllViews()

        val dayFormat = SimpleDateFormat("EEE", Locale.US)
        val monthDayFormat = SimpleDateFormat("MMM d", Locale.US)

        val todaySchedule = AstronomicalCalculator.calculate(
            coordinates = city.coordinates,
            date = Date(),
            authority = prefs.authority,
            madhab = prefs.madhab,
            adjustmentsMinutes = prefs.getAllAdjustments(),
            highLatitudeRule = prefs.highLatitudeRule
        )

        val highlightedPrayer = when (todaySchedule.currentPrayer.lowercase(Locale.US)) {
            "fajr" -> "fajr"
            "sunrise" -> "dhuhr"
            "dhuhr" -> "dhuhr"
            "asr" -> "asr"
            "maghrib" -> "maghrib"
            "isha" -> "isha"
            else -> "dhuhr"
        }

        val highlightColor = ContextCompat.getColor(this, R.color.text_white)
        val secondaryColor = ContextCompat.getColor(this, R.color.text_secondary)

        for (i in 0..6) {
            val dayCal = cal.clone() as Calendar
            dayCal.add(Calendar.DAY_OF_YEAR, i)

            val schedule = AstronomicalCalculator.calculate(
                coordinates = city.coordinates,
                date = dayCal.time,
                authority = prefs.authority,
                madhab = prefs.madhab,
                adjustmentsMinutes = prefs.getAllAdjustments(),
                highLatitudeRule = prefs.highLatitudeRule
            )

            val dayBinding = ItemCalendarDayBinding.inflate(layoutInflater, calb.containerCalendarDays, false)
            dayBinding.tvCalDayName.text = if (i == 0) "Today" else dayFormat.format(dayCal.time)
            dayBinding.tvCalDayDate.text = monthDayFormat.format(dayCal.time)

            dayBinding.tvCalFajr.text = previewFormat.format(schedule.fajr)
            dayBinding.tvCalDhuhr.text = previewFormat.format(schedule.dhuhr)
            dayBinding.tvCalAsr.text = previewFormat.format(schedule.asr)
            dayBinding.tvCalMaghrib.text = previewFormat.format(schedule.maghrib)
            dayBinding.tvCalIsha.text = previewFormat.format(schedule.isha)

            val columns = mapOf(
                "fajr" to dayBinding.tvCalFajr,
                "dhuhr" to dayBinding.tvCalDhuhr,
                "asr" to dayBinding.tvCalAsr,
                "maghrib" to dayBinding.tvCalMaghrib,
                "isha" to dayBinding.tvCalIsha
            )

            for ((key, tv) in columns) {
                if (key == highlightedPrayer) {
                    tv.setTextColor(highlightColor)
                    tv.typeface = android.graphics.Typeface.DEFAULT_BOLD
                } else {
                    tv.setTextColor(secondaryColor)
                    tv.typeface = android.graphics.Typeface.DEFAULT
                }
            }

            dayBinding.dividerCalDay.visibility = if (i == 6) View.GONE else View.VISIBLE

            calb.containerCalendarDays.addView(dayBinding.root)
        }
    }

    // ==========================================
    // UTILITY HELPERS
    // ==========================================
    private var lastWidgetPrayer: String? = null
    private var lastWidgetMinute: Int = -1
    private var lastWidgetSecond: Int = -1
    private var lastWidgetCity: String? = null
    private var lastWidgetIqamathSig: String? = null

    private fun updateWidgetPreferences(
        schedule: PrayerSchedule,
        upcomingIqamath: UpcomingIqamath?,
        cityName: String,
        force: Boolean = false
    ) {
        val cal = Calendar.getInstance()
        val currentMinute = cal.get(Calendar.MINUTE)
        val isSubMinute = schedule.timeRemainingMillis <= 60_000L ||
            (upcomingIqamath != null && upcomingIqamath.remainingMillis <= 60_000L)
        val currentSecond = if (isSubMinute) cal.get(Calendar.SECOND) else -1
        val iqamathSig = "${upcomingIqamath?.prayerKey}_${upcomingIqamath?.iqamathTime?.time}_${upcomingIqamath?.offsetMinutes}"
        if (!force &&
            cityName == lastWidgetCity &&
            schedule.currentPrayer == lastWidgetPrayer &&
            iqamathSig == lastWidgetIqamathSig &&
            currentMinute == lastWidgetMinute &&
            currentSecond == lastWidgetSecond
        ) {
            return // Throttled: Skip redundant flash writes & IPC launcher broadcasts
        }

        lastWidgetCity = cityName
        lastWidgetPrayer = schedule.currentPrayer
        lastWidgetIqamathSig = iqamathSig
        lastWidgetMinute = currentMinute
        lastWidgetSecond = currentSecond

        val widgetPrefs = getSharedPreferences("azan_widget_prefs", Context.MODE_PRIVATE)
        val currentPrayerArabic = getArabicName(schedule.currentPrayer)
        val nextPrayerArabic = getArabicName(schedule.nextPrayer)
        val nextPrayerTime = formatPrayerDate(getPrayerDate(schedule, schedule.nextPrayer))

        widgetPrefs.edit()
            .putString("current_prayer", schedule.currentPrayer)
            .putString("current_arabic", currentPrayerArabic)
            .putString("next_arabic", nextPrayerArabic)
            .putString("current_time", formatPrayerDate(getPrayerDate(schedule, schedule.currentPrayer)))
            .putString("next_prayer_info", "${schedule.timeRemainingFormatted} · ${schedule.nextPrayer.replaceFirstChar { it.uppercase() }} $nextPrayerTime")
            .putString("city_name", cityName)
            .putString("qibla_info", "Qibla: ${schedule.qiblaCardinal}")
            .apply()

        AzanWidgetProvider.updateAllWidgets(this)
    }

    private fun getPrayerDate(schedule: PrayerSchedule, key: String): Date {
        return when (key.lowercase(Locale.US)) {
            "fajr" -> schedule.fajr
            "sunrise" -> schedule.sunrise
            "dhuhr" -> schedule.dhuhr
            "asr" -> schedule.asr
            "maghrib" -> schedule.maghrib
            "isha" -> schedule.isha
            else -> schedule.dhuhr
        }
    }

    private fun getArabicName(key: String): String {
        return when (key.lowercase(Locale.US)) {
            "fajr" -> "الفجر"
            "sunrise" -> "الشروق"
            "dhuhr" -> "الظهر"
            "asr" -> "العصر"
            "maghrib" -> "المغرب"
            "isha" -> "العشاء"
            else -> "الظهر"
        }
    }

    private fun formatPrayerDate(date: Date): String {
        return timeFormat.format(date)
    }

    private fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0 // Earth's radius in km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return r * c
    }

    private fun vibrate(durationMs: Long) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(durationMs)
                }
            }
        } catch (_: Exception) {}
    }
}
