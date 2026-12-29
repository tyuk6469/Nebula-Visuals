package com.nebula.visuals

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.Toast
import android.widget.FrameLayout
import android.view.ContextThemeWrapper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import android.app.ActivityManager
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.widget.TextView
import kotlin.math.abs

class OverlayService : Service() {
    private lateinit var windows: WindowManager
    private lateinit var store: ConfigStore
    // Compose state, so the in-game menu redraws when a value changes.
    private var config by mutableStateOf(Config())
    private var visuals: FrameLayout? = null
    private var owner: OverlayOwner? = null
    private val added = mutableListOf<View>()
    private var crosshair: CrosshairView? = null
    private var effects: EffectsView? = null
    private var island: TextView? = null
    private var button: TextView? = null
    private val handler = Handler(Looper.getMainLooper())
    private var startedAt = 0L
    private var nextBreak = 0L
    private var breakSetting = -1f
    private val ticker = object : Runnable {
        override fun run() {
            updateIsland()
            remindBreak()
            handler.postDelayed(this, 1000)
        }
    }
    private var menu: View? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP || !Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        startInForeground()
        if (added.isEmpty()) {
            windows = getSystemService(WINDOW_SERVICE) as WindowManager
            store = ConfigStore(this)
            config = store.load()
            startedAt = SystemClock.elapsedRealtime()
            createWindows()
            handler.post(ticker)
            running = true
        } else {
            config = store.load()
        }
        render()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        added.toList().forEach { remove(it) }
        owner?.destroy()
        running = false
        super.onDestroy()
    }

    private fun startInForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel("overlay", "Overlay", NotificationManager.IMPORTANCE_LOW)
        )
        val stop = PendingIntent.getService(
            this, 0, Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, "overlay")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("NEBULA overlay is on")
            .addAction(Notification.Action.Builder(null, "Stop", stop).build())
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notification)
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun params(width: Int, height: Int, touchable: Boolean): WindowManager.LayoutParams {
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (!touchable) flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        return WindowManager.LayoutParams(
            width, height, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags, PixelFormat.TRANSLUCENT
        ).apply {
            // Android 12+ blocks touches passing through overlays that are more opaque than this.
            if (!touchable) alpha = 0.8f
            if (Build.VERSION.SDK_INT >= 30) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                fitInsetsTypes = 0
            } else if (Build.VERSION.SDK_INT >= 28) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun add(view: View, params: WindowManager.LayoutParams) {
        windows.addView(view, params)
        added += view
    }

    private fun remove(view: View) {
        if (added.remove(view)) windows.removeView(view)
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), config.accent)
    }

    private fun label(text: String) = TextView(this).apply {
        this.text = text
        setTextColor(Color.WHITE)
        textSize = 13f
        setPadding(dp(14), dp(8), dp(14), dp(8))
    }

    private fun createWindows() {
        val match = WindowManager.LayoutParams.MATCH_PARENT
        val wrap = WindowManager.LayoutParams.WRAP_CONTENT

        val root = FrameLayout(this)
        effects = EffectsView(this).also { root.addView(it, FrameLayout.LayoutParams(match, match)) }
        crosshair = CrosshairView(this).also {
            root.addView(it, FrameLayout.LayoutParams(dp(240), dp(240), Gravity.CENTER))
        }
        island = label("").also {
            root.addView(it, FrameLayout.LayoutParams(wrap, wrap, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        }
        visuals = root
        add(root, params(match, match, false))
        createButton()
    }

    private fun updateIsland() {
        val view = island ?: return
        val c = config
        val parts = mutableListOf<String>()
        if (c.nickname.isNotBlank()) parts += c.nickname
        if (c.clock) parts += SimpleDateFormat(if (c.seconds) "HH:mm:ss" else "HH:mm", Locale.getDefault()).format(Date())
        if (c.battery) {
            val manager = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            parts += "${manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}%"
        }
        if (c.temperature) {
            val state = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val tenths = state?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            parts += "${tenths / 10}°C"
        }
        if (c.session) {
            val total = (SystemClock.elapsedRealtime() - startedAt) / 1000
            parts += "⏱ %d:%02d".format(total / 60, total % 60)
        }
        if (c.ram) {
            val info = ActivityManager.MemoryInfo()
            (getSystemService(ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(info)
            parts += "RAM %.1f GB free".format(info.availMem / 1_073_741_824.0)
        }
        view.text = parts.joinToString("  •  ")
    }

    private fun remindBreak() {
        if (config.breakMinutes < 1f) return
        if (SystemClock.elapsedRealtime() >= nextBreak) {
            Toast.makeText(this, "NEBULA: time for a short break", Toast.LENGTH_LONG).show()
            nextBreak = SystemClock.elapsedRealtime() + (config.breakMinutes * 60_000).toLong()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createButton() {
        val button = label("N").apply {
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 0)
            background = rounded(0xCC151020.toInt(), 23)
        }
        val position = params(dp(46), dp(46), true).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12)
            y = dp(90)
        }
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var dragged = false
        button.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = position.x
                    startY = position.y
                    dragged = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (abs(dx) > slop || abs(dy) > slop) dragged = true
                    if (dragged) {
                        position.x = startX + dx.toInt()
                        position.y = startY + dy.toInt()
                        windows.updateViewLayout(button, position)
                    }
                }
                MotionEvent.ACTION_UP -> if (!dragged) toggleMenu()
            }
            true
        }
        this.button = button
        add(button, position)
    }

    private fun change(next: Config) {
        config = next
        store.save(next)
        render()
    }

    private fun change(next: Config) {
        config = next
        store.save(next)
        render()
    }

    private fun closeMenu() {
        menu?.let { remove(it) }
        menu = null
        owner?.destroy()
        owner = null
    }

    private fun toggleMenu() {
        if (menu != null) {
            closeMenu()
            return
        }
        val newOwner = OverlayOwner()
        val view = ComposeView(ContextThemeWrapper(this, android.R.style.Theme_Material_NoActionBar)).apply {
            setViewTreeLifecycleOwner(newOwner)
            setViewTreeSavedStateRegistryOwner(newOwner)
            setViewTreeViewModelStoreOwner(newOwner)
            setContent {
                OverlayMenu(config, store, ::change, onClose = { post { closeMenu() } }, onStop = { stopSelf() })
            }
        }
        val screen = resources.displayMetrics
        val position = params((screen.widthPixels * 0.46f).toInt(), (screen.heightPixels * 0.94f).toInt(), true).apply {
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            // Focusable for the keyboard and clipboard; touches outside still reach the game.
            flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        }
        owner = newOwner
        menu = view
        add(view, position)
    }

    private fun render() {
        val c = config
        crosshair?.let {
            it.config = c
            it.visibility = if (c.crosshair) View.VISIBLE else View.GONE
            it.translationX = dp(c.offsetX.toInt()).toFloat()
            it.translationY = dp(c.offsetY.toInt()).toFloat()
        }
        effects?.config = c
        island?.let {
            it.visibility = if (c.island) View.VISIBLE else View.GONE
            it.textSize = 13f * c.islandScale
            it.alpha = c.islandOpacity
            it.background = rounded(0xFF151020.toInt(), 20)
            val p = it.layoutParams as FrameLayout.LayoutParams
            p.gravity = Gravity.TOP or when (c.islandPosition) {
                "Left" -> Gravity.START
                "Right" -> Gravity.END
                else -> Gravity.CENTER_HORIZONTAL
            }
            val side = if (c.islandPosition == "Center") 0 else dp(10)
            p.setMargins(side, dp(6), side, 0)
            it.layoutParams = p
        }
        button?.let {
            it.alpha = c.buttonOpacity
            it.background = rounded(0xCC151020.toInt(), 35)
            val p = it.layoutParams as WindowManager.LayoutParams
            p.width = dp(c.buttonSize.toInt())
            p.height = dp(c.buttonSize.toInt())
            windows.updateViewLayout(it, p)
        }
        if (c.breakMinutes != breakSetting) {
            breakSetting = c.breakMinutes
            nextBreak = SystemClock.elapsedRealtime() + (c.breakMinutes * 60_000).toLong()
        }
        updateIsland()
    }

    /** Compose needs these owners when it runs outside an Activity. */
    private class OverlayOwner : SavedStateRegistryOwner, ViewModelStoreOwner {
        private val registry = LifecycleRegistry(this)
        private val controller = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry get() = controller.savedStateRegistry
        override val viewModelStore = ViewModelStore()

        init {
            controller.performRestore(null)
            registry.currentState = Lifecycle.State.RESUMED
        }

        fun destroy() {
            registry.currentState = Lifecycle.State.DESTROYED
            viewModelStore.clear()
        }
    }

    companion object {
        const val ACTION_STOP = "com.nebula.visuals.STOP"
        var running = false
            private set
    }
}
