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
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import kotlin.math.abs

class OverlayService : Service() {
    private lateinit var windows: WindowManager
    private lateinit var store: ConfigStore
    private lateinit var config: Config
    private val added = mutableListOf<View>()
    private var crosshair: CrosshairView? = null
    private var frame: FrameView? = null
    private var island: View? = null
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
            createWindows()
            running = true
        } else {
            config = store.load()
        }
        render()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        added.toList().forEach { remove(it) }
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
        setStroke(dp(1), 0xFF9B6DFF.toInt())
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

        frame = FrameView(this).also { add(it, params(match, match, false)) }
        crosshair = CrosshairView(this).also {
            add(it, params(dp(140), dp(140), false).apply { gravity = Gravity.CENTER })
        }
        island = createIsland().also {
            add(it, params(wrap, wrap, false).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = dp(6)
            })
        }
        createButton()
    }

    private fun createIsland(): View {
        val battery = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        fun charge() = "${battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}%"
        val batteryLabel = label(charge())
        val clock = TextClock(this).apply {
            format12Hour = "HH:mm"
            format24Hour = "HH:mm"
            setTextColor(Color.WHITE)
            textSize = 13f
            // Refresh the battery level whenever the clock text changes.
            doAfterTextChanged { batteryLabel.text = charge() }
        }
        return LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(0xFF151020.toInt(), 20)
            setPadding(dp(14), 0, 0, 0)
            addView(label("NEBULA").apply { setTextColor(0xFFB88CFF.toInt()) })
            addView(clock)
            addView(batteryLabel)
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
        add(button, position)
    }

    private fun toggleMenu() {
        menu?.let {
            remove(it)
            menu = null
            return
        }
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(0xEE151020.toInt(), 16)
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        fun row(name: String, get: () -> Boolean, set: (Boolean) -> Config) {
            val item = label("")
            fun refresh() {
                item.text = (if (get()) "●  " else "○  ") + name
                item.setTextColor(if (get()) 0xFFB88CFF.toInt() else 0xFF9A91AC.toInt())
            }
            refresh()
            item.setOnClickListener {
                config = set(!get())
                store.save(config)
                render()
                refresh()
            }
            panel.addView(item)
        }
        row("Crosshair", { config.crosshair }, { config.copy(crosshair = it) })
        row("Neon glow", { config.glow }, { config.copy(glow = it) })
        row("Screen frame", { config.frame }, { config.copy(frame = it) })
        row("Info island", { config.island }, { config.copy(island = it) })
        panel.addView(label("✕  Stop overlay").apply { setOnClickListener { stopSelf() } })
        menu = panel
        add(panel, params(dp(190), WindowManager.LayoutParams.WRAP_CONTENT, true).apply {
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            x = dp(70)
        })
    }

    private fun render() {
        crosshair?.config = config
        crosshair?.visibility = if (config.crosshair) View.VISIBLE else View.GONE
        frame?.color = STYLES[config.style] ?: 0xFFB27CFF.toInt()
        frame?.visibility = if (config.frame) View.VISIBLE else View.GONE
        island?.visibility = if (config.island) View.VISIBLE else View.GONE
    }

    /** Soft glowing border around the screen edges. */
    private class FrameView(context: Context) : View(context) {
        var color = Color.MAGENTA
            set(value) { field = value; invalidate() }
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        override fun onDraw(canvas: Canvas) {
            val density = resources.displayMetrics.density
            listOf(18f to 25, 10f to 55, 3f to 220).forEach { (w, a) ->
                paint.color = color
                paint.alpha = a
                paint.strokeWidth = w * density
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            }
        }
    }

    companion object {
        const val ACTION_STOP = "com.nebula.visuals.STOP"
        var running = false
            private set
    }
}
