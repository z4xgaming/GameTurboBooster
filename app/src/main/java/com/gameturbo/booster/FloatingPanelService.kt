package com.gameturbo.booster

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.core.app.NotificationCompat
import java.io.File

class FloatingPanelService : Service() {
    companion object { var isRunning = false; var instance: FloatingPanelService? = null }

    private lateinit var windowManager: WindowManager
    private var floatContainer: FrameLayout? = null
    private var floatWheel: RainbowWheelView? = null
    private var floatIconImage: ImageView? = null
    private var floatGtText: TextView? = null

    private var panelContainer: NeonBorderLayout? = null
    private var crosshairView: CrosshairOverlayView? = null
    private var panelScroll: ScrollView? = null
    private var panelHeaderTitle: TextView? = null
    private var liveStatus: TextView? = null

    private var currentPage = 1 // 1=Boost, 2=Pro/FF/God, 3=Border Studio & Icon
    private var borderEnabled = true
    private var borderTheme = "RGB_RAINBOW"
    private var borderSpeed = 1.4f
    private var borderGlow = "HIGH"

    private val gold = Color.parseColor("#FFD400")
    private val green = Color.parseColor("#00E676")
    private val cyan = Color.parseColor("#00E5FF")
    private val orange = Color.parseColor("#FF9800")
    private val red = Color.parseColor("#FF3333")
    private val gray = Color.parseColor("#AAAAAA")

    private var btnParams: WindowManager.LayoutParams? = null
    private var initX = 0; private var initY = 0; private var touchX = 0f; private var touchY = 0f

    private val prefs by lazy { getSharedPreferences("gt_prefs", MODE_PRIVATE) }

    override fun onCreate() {
        super.onCreate()
        instance = this; isRunning = true
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        borderEnabled = prefs.getBoolean("neon_border_on", true)
        borderTheme = prefs.getString("neon_border_theme", "RGB_RAINBOW") ?: "RGB_RAINBOW"
        borderSpeed = prefs.getFloat("neon_border_speed", 1.4f)
        borderGlow = prefs.getString("neon_border_glow", "HIGH") ?: "HIGH"
        createNotificationChannel(); startForegroundSafe(); addFloatingButtonSafe()
    }

    private fun startForegroundSafe() {
        try {
            val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val notif = NotificationCompat.Builder(this, "gt_channel")
                .setContentTitle("Game Turbo v13.0 ⚡")
                .setContentText("Neon Rainbow Border + God Mode + Crosshair")
                .setSmallIcon(android.R.drawable.ic_menu_compass).setContentIntent(pi).setOngoing(true).build()
            startForeground(101, notif)
        } catch (_: Exception) {}
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel("gt_channel", "Game Turbo Service", NotificationManager.IMPORTANCE_LOW))
        }
    }

    private fun overlayType(): Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

    private fun addFloatingButtonSafe() {
        if (!Settings.canDrawOverlays(this)) { Toast.makeText(this, "Overlay Permission ON karein!", Toast.LENGTH_LONG).show(); stopSelf(); return }
        val container = FrameLayout(this); floatContainer = container
        val wheel = RainbowWheelView(this); floatWheel = wheel; wheel.setSpinning(true)
        container.addView(wheel, FrameLayout.LayoutParams(126, 126))
        val iconImg = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP; visibility = View.GONE }
        floatIconImage = iconImg; container.addView(iconImg, FrameLayout.LayoutParams(84, 84, Gravity.CENTER))
        val gtText = TextView(this).apply {
            text = "GT"; textSize = 15f; setTextColor(Color.BLACK); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(gold); setStroke(3, Color.BLACK) }
        }
        floatGtText = gtText; container.addView(gtText, FrameLayout.LayoutParams(84, 84, Gravity.CENTER))
        reloadCustomIcon()
        val params = WindowManager.LayoutParams(126, 126, overlayType(), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.START; x = 14; y = 165
        }
        btnParams = params
        var moved = false
        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { initX = params.x; initY = params.y; touchX = event.rawX; touchY = event.rawY; moved = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt(); val dy = (event.rawY - touchY).toInt()
                    if (Math.abs(dx) > 8 || Math.abs(dy) > 8) moved = true
                    params.x = initX + dx; params.y = initY + dy
                    try { windowManager.updateViewLayout(container, params) } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP -> { if (!moved) togglePanel(); true }
                else -> true
            }
        }
        try { windowManager.addView(container, params) } catch (_: Exception) {
            Toast.makeText(this, "MIUI Other Permissions ON karein!", Toast.LENGTH_LONG).show(); stopSelf()
        }
    }

    fun reloadCustomIcon() {
        val file = File(filesDir, "custom_gt_icon.png")
        val bmp = if (file.exists()) BitmapFactory.decodeFile(file.path) else null
        if (bmp != null) { floatIconImage?.setImageBitmap(bmp); floatIconImage?.visibility = View.VISIBLE; floatGtText?.visibility = View.GONE }
        else { floatIconImage?.visibility = View.GONE; floatGtText?.visibility = View.VISIBLE; refreshButtonColors() }
    }

    private fun refreshButtonColors() {
        val anyActive = RealBooster.anyActive()
        if (floatIconImage?.visibility != View.VISIBLE) {
            floatGtText?.text = if (anyActive) "✓" else "GT"
            floatGtText?.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(if (anyActive) green else gold); setStroke(3, Color.BLACK) }
        }
        panelContainer?.configure(borderEnabled, borderTheme, borderSpeed, borderGlow)
        syncCrosshairView()
    }

    private fun syncCrosshairView() {
        if (RealBooster.isCrosshairActive) {
            if (crosshairView == null) {
                val size = (120 * resources.displayMetrics.density).toInt()
                val cv = CrosshairOverlayView(this)
                crosshairView = cv
                val lp = WindowManager.LayoutParams(
                    size, size, overlayType(),
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                    PixelFormat.TRANSLUCENT
                ).apply { gravity = Gravity.CENTER }
                try { windowManager.addView(cv, lp) } catch (_: Exception) {}
            }
        } else {
            crosshairView?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
            crosshairView = null
        }
    }

    private fun updateLiveStatus() {
        val total = RealBooster.getTotalRamMb(this); val avail = RealBooster.getAvailRamMb(this)
        val usedPct = if (total > 0) (((total - avail) * 100) / total).toInt() else 0
        val temp = RealBooster.getBatteryTemp(this)
        val fpsTag = if (RealBooster.is120FpsActive) "120FPS" else "60FPS"
        liveStatus?.text = "RAM:$usedPct% | ${avail}MB | ${temp}°C | $fpsTag | ON:${RealBooster.activeCount()}/13"
    }

    private fun togglePanel() {
        if (panelContainer != null) { closePanel(); return }

        val dm = resources.displayMetrics
        val screenW = dm.widthPixels
        val screenH = dm.heightPixels
        val scrollHeight = (screenH * 0.50).toInt()

        // Panel root with NEON COLOR BORDER directly ON perimeter
        val root = NeonBorderLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FA050505"))
                cornerRadius = 28f
            }
            setPadding(24, 20, 24, 20)
            configure(borderEnabled, borderTheme, borderSpeed, borderGlow)
        }

        // Clean Header (No overlapping circle)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(6, 4, 6, 10)
        }
        panelHeaderTitle = TextView(this).apply {
            text = "⚡ PANEL 1/3 · BOOSTER  ⠿"; textSize = 14f; setTextColor(gold); typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        header.addView(panelHeaderTitle)
        val closeBtn = TextView(this).apply {
            text = "✖"; textSize = 18f; setTextColor(gold); setPadding(14, 0, 6, 0)
            setOnClickListener { closePanel() }
        }
        header.addView(closeBtn)
        root.addView(header)

        // Nav Bar
        val navBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(2, 2, 2, 10)
        }
        val prevBtn = TextView(this).apply {
            text = "◀ PREV"; textSize = 12f; setTextColor(gold); typeface = Typeface.DEFAULT_BOLD; setPadding(16, 9, 16, 9)
            background = GradientDrawable().apply { setColor(Color.parseColor("#1A1A00")); setStroke(2, gold); cornerRadius = 12f }
            setOnClickListener { currentPage = if (currentPage <= 1) 3 else currentPage - 1; renderPanelPage() }
        }
        navBar.addView(prevBtn)
        val hint = TextView(this).apply {
            text = "⠿ DRAG"; textSize = 11f; setTextColor(gray); gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        navBar.addView(hint)
        val nextBtn = TextView(this).apply {
            text = "NEXT ▶"; textSize = 12f; setTextColor(gold); typeface = Typeface.DEFAULT_BOLD; setPadding(16, 9, 16, 9)
            background = GradientDrawable().apply { setColor(Color.parseColor("#1A1A00")); setStroke(2, gold); cornerRadius = 12f }
            setOnClickListener { currentPage = if (currentPage >= 3) 1 else currentPage + 1; renderPanelPage() }
        }
        navBar.addView(nextBtn)
        root.addView(navBar)

        liveStatus = TextView(this).apply {
            textSize = 11f; setTextColor(green); gravity = Gravity.CENTER; setPadding(0, 0, 0, 10)
        }
        root.addView(liveStatus)
        updateLiveStatus()

        panelScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams((screenW * 0.78).toInt().coerceAtMost(620), scrollHeight)
        }
        root.addView(panelScroll)

        val rawX = ((btnParams?.x ?: 14) + 30)
        val rawY = ((btnParams?.y ?: 165) + 20)
        val pParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = rawX.coerceIn(12, (screenW - 580).coerceAtLeast(12))
            y = rawY.coerceIn(30, (screenH - (scrollHeight + 340)).coerceAtLeast(30))
        }

        val drag = View.OnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> { initX = pParams.x; initY = pParams.y; touchX = ev.rawX; touchY = ev.rawY; true }
                MotionEvent.ACTION_MOVE -> {
                    pParams.x = initX + (ev.rawX - touchX).toInt()
                    pParams.y = initY + (ev.rawY - touchY).toInt()
                    try { windowManager.updateViewLayout(root, pParams) } catch (_: Exception) {}
                    true
                }
                else -> true
            }
        }
        header.setOnTouchListener(drag)
        hint.setOnTouchListener(drag)

        try {
            windowManager.addView(root, pParams)
            panelContainer = root
            renderPanelPage()
        } catch (e: Exception) {
            Toast.makeText(this, "Panel error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun renderPanelPage() {
        val titles = mapOf(
            1 to "⚡ PANEL 1/3 · BOOSTER  ⠿",
            2 to "🔥 PANEL 2/3 · PRO & GOD MODE  ⠿",
            3 to "🎨 PANEL 3/3 · NEON BORDER STUDIO  ⠿"
        )
        panelHeaderTitle?.text = titles[currentPage] ?: "GAME TURBO ⠿"

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        when (currentPage) {
            1 -> {
                col.addView(makePanelBtn("⚡ LAG FIX 100%", RealBooster.isLagFixActive, green) {
                    Toast.makeText(this, RealBooster.toggleLagFix(this), Toast.LENGTH_SHORT).show(); renderPanelPage(); updateLiveStatus(); refreshButtonColors()
                })
                col.addView(makePanelBtn("❄ COOL MODE (Phone Thanda)", RealBooster.isCoolModeActive, cyan) {
                    Toast.makeText(this, RealBooster.toggleCoolMode(this), Toast.LENGTH_SHORT).show(); renderPanelPage(); updateLiveStatus(); refreshButtonColors()
                })
                col.addView(makePanelBtn("🔋 BATTERY SAVER", RealBooster.isBatterySaverActive, green) {
                    Toast.makeText(this, RealBooster.toggleBatterySaver(this), Toast.LENGTH_SHORT).show(); renderPanelPage(); updateLiveStatus(); refreshButtonColors()
                })
                col.addView(makePanelBtn("🎮 GAME MODE (DND)", RealBooster.isGameModeActive, green) {
                    Toast.makeText(this, RealBooster.toggleGameMode(this), Toast.LENGTH_SHORT).show(); renderPanelPage(); updateLiveStatus()
                })
                col.addView(makePanelBtn("🌙 SCREEN AWAKE (10m)", RealBooster.isScreenAwakeActive, orange) {
                    Toast.makeText(this, RealBooster.toggleScreenAwake(this), Toast.LENGTH_SHORT).show(); renderPanelPage(); updateLiveStatus()
                })
                col.addView(makePanelBtn("👆 TOUCH BOOST", RealBooster.isTouchBoostActive, cyan) {
                    Toast.makeText(this, RealBooster.toggleTouchBoost(this), Toast.LENGTH_SHORT).show(); renderPanelPage()
                })
                col.addView(makePanelBtn("📳 VIBRATION OFF", RealBooster.isVibrationOffActive, green) {
                    Toast.makeText(this, RealBooster.toggleVibrationOff(this), Toast.LENGTH_SHORT).show(); renderPanelPage()
                })
                col.addView(makePanelBtn("☀ BRIGHTNESS BOOST", RealBooster.isBrightnessBoostActive, orange) {
                    Toast.makeText(this, RealBooster.toggleBrightnessBoost(this), Toast.LENGTH_SHORT).show(); renderPanelPage()
                })
                col.addView(makePanelBtn("🧹 ULTRA RAM SWEEP", false, gold) {
                    Toast.makeText(this, RealBooster.ultraRamSweep(this), Toast.LENGTH_SHORT).show(); updateLiveStatus()
                })
                col.addView(makePanelBtn("↺ RESTORE ALL NORMAL", false, gold) {
                    Toast.makeText(this, RealBooster.restoreNormal(this), Toast.LENGTH_SHORT).show(); renderPanelPage(); updateLiveStatus(); refreshButtonColors()
                })
            }
            2 -> {
                // GOD MODE NEW
                col.addView(makePanelBtn("🔥 GOD MODE (1-TAP ALL BOOST)", false, orange) {
                    Toast.makeText(this, RealBooster.activateGodMode(this), Toast.LENGTH_LONG).show()
                    renderPanelPage(); updateLiveStatus(); refreshButtonColors()
                })
                col.addView(makePanelBtn("🚀 120 FPS BOOST MODE", RealBooster.is120FpsActive, green) {
                    Toast.makeText(this, RealBooster.toggle120Fps(this), Toast.LENGTH_SHORT).show(); renderPanelPage(); updateLiveStatus(); refreshButtonColors()
                })
                col.addView(makePanelBtn("🎯 FREE FIRE LAG FIX 100%", RealBooster.isFreeFireFixActive, orange) {
                    Toast.makeText(this, RealBooster.toggleFreeFireFix(this), Toast.LENGTH_SHORT).show(); renderPanelPage(); updateLiveStatus(); refreshButtonColors()
                })
                col.addView(makePanelBtn("❄ REAL COOLER SOUND (Fan Audio)", RealBooster.isCoolerSoundActive, cyan) {
                    Toast.makeText(this, RealBooster.toggleCoolerSound(this), Toast.LENGTH_SHORT).show(); renderPanelPage()
                })
                // NEW: MAX AUDIO BOOST
                col.addView(makePanelBtn("🔊 MAX GAME AUDIO BOOST (100%)", RealBooster.isAudioMaxActive, green) {
                    Toast.makeText(this, RealBooster.toggleAudioMax(this), Toast.LENGTH_SHORT).show(); renderPanelPage(); updateLiveStatus()
                })
                // NEW: AIM CROSSHAIR
                col.addView(makePanelBtn("🎯 AIM CROSSHAIR OVERLAY (FF/BGMI)", RealBooster.isCrosshairActive, cyan) {
                    Toast.makeText(this, RealBooster.toggleCrosshair(this), Toast.LENGTH_SHORT).show()
                    syncCrosshairView(); renderPanelPage(); updateLiveStatus()
                })
                col.addView(makePanelBtn("↺ RESTORE NORMAL", false, gold) {
                    RealBooster.restoreNormal(this); syncCrosshairView(); renderPanelPage(); updateLiveStatus(); refreshButtonColors()
                    Toast.makeText(this, "↺ Restored", Toast.LENGTH_SHORT).show()
                })
            }
            else -> {
                // NEON BORDER STUDIO
                col.addView(makePanelBtn("🌈 NEON PANEL BORDER ON/OFF", borderEnabled, cyan) {
                    borderEnabled = !borderEnabled
                    prefs.edit().putBoolean("neon_border_on", borderEnabled).apply()
                    panelContainer?.configure(borderEnabled, borderTheme, borderSpeed, borderGlow)
                    Toast.makeText(this, if (borderEnabled) "🌈 Neon Border ON" else "Border OFF", Toast.LENGTH_SHORT).show()
                    renderPanelPage()
                })

                col.addView(makeSmallLabel("🎨 PANEL BORDER COLOR THEME (LIVE ON LINE):"))
                val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                row1.addView(makeThemeChip("🌈 RGB", "RGB_RAINBOW"))
                row1.addView(makeThemeChip("⚡ CYBER", "CYBER_CYAN"))
                row1.addView(makeThemeChip("🔥 FIRE", "FIRE"))
                col.addView(row1)

                val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                row2.addView(makeThemeChip("🟢 MATRIX", "MATRIX"))
                row2.addView(makeThemeChip("🟡 GOLD", "GOLD"))
                row2.addView(makeThemeChip("🟣 PURPLE", "PURPLE"))
                col.addView(row2)

                col.addView(makeSmallLabel("⏩ BORDER SPEED:"))
                val sRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                sRow.addView(makeSpeedChip("🐢 SLOW", 0.7f))
                sRow.addView(makeSpeedChip("▶ NORMAL", 1.4f))
                sRow.addView(makeSpeedChip("⚡ TURBO", 2.6f))
                col.addView(sRow)

                col.addView(makeSmallLabel("✨ NEON GLOW INTENSITY:"))
                val gRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                gRow.addView(makeGlowChip("LOW", "LOW"))
                gRow.addView(makeGlowChip("MED", "MEDIUM"))
                gRow.addView(makeGlowChip("HIGH", "HIGH"))
                col.addView(gRow)

                col.addView(makePanelBtn("📷 CHANGE GT ICON (Gallery)", false, cyan) {
                    try {
                        val i = Intent(this, IconPickerActivity::class.java); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i)
                    } catch (_: Exception) { Toast.makeText(this, "Gallery error", Toast.LENGTH_SHORT).show() }
                })
                col.addView(makePanelBtn("🔄 RESET DEFAULT GT ICON", false, gold) {
                    val f = File(filesDir, "custom_gt_icon.png"); if (f.exists()) f.delete()
                    reloadCustomIcon(); Toast.makeText(this, "✅ Default Icon Restored", Toast.LENGTH_SHORT).show()
                })
                col.addView(makePanelBtn("⏹ STOP GT SERVICE", false, red) { stopSelf() })
            }
        }
        panelScroll?.removeAllViews(); panelScroll?.addView(col)
    }

    private fun makeSmallLabel(text: String) = TextView(this).apply {
        this.text = text; textSize = 11f; setTextColor(gray); setPadding(4, 10, 4, 6)
    }

    private fun makeThemeChip(label: String, theme: String): TextView {
        val selected = borderTheme == theme
        return TextView(this).apply {
            text = label; textSize = 12f; setTextColor(if (selected) Color.BLACK else gold); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setPadding(8, 11, 8, 11)
            background = GradientDrawable().apply { setColor(if (selected) cyan else Color.parseColor("#1A1A00")); setStroke(2, if (selected) Color.WHITE else gold); cornerRadius = 12f }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 6; bottomMargin = 6 }
            setOnClickListener {
                borderTheme = theme
                prefs.edit().putString("neon_border_theme", theme).apply()
                panelContainer?.configure(borderEnabled, borderTheme, borderSpeed, borderGlow)
                Toast.makeText(this@FloatingPanelService, "🎨 Border Theme: $theme", Toast.LENGTH_SHORT).show()
                renderPanelPage()
            }
        }
    }

    private fun makeSpeedChip(label: String, spd: Float): TextView {
        val selected = borderSpeed == spd
        return TextView(this).apply {
            text = label; textSize = 12f; setTextColor(if (selected) Color.BLACK else gold); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setPadding(8, 11, 8, 11)
            background = GradientDrawable().apply { setColor(if (selected) green else Color.parseColor("#1A1A00")); setStroke(2, if (selected) Color.WHITE else gold); cornerRadius = 12f }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 6 }
            setOnClickListener {
                borderSpeed = spd
                prefs.edit().putFloat("neon_border_speed", spd).apply()
                panelContainer?.configure(borderEnabled, borderTheme, borderSpeed, borderGlow)
                renderPanelPage()
            }
        }
    }

    private fun makeGlowChip(label: String, glow: String): TextView {
        val selected = borderGlow == glow
        return TextView(this).apply {
            text = label; textSize = 12f; setTextColor(if (selected) Color.BLACK else gold); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setPadding(8, 11, 8, 11)
            background = GradientDrawable().apply { setColor(if (selected) orange else Color.parseColor("#1A1A00")); setStroke(2, if (selected) Color.WHITE else gold); cornerRadius = 12f }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 6 }
            setOnClickListener {
                borderGlow = glow
                prefs.edit().putString("neon_border_glow", glow).apply()
                panelContainer?.configure(borderEnabled, borderTheme, borderSpeed, borderGlow)
                renderPanelPage()
            }
        }
    }

    private fun makePanelBtn(label: String, active: Boolean, activeColor: Int, action: () -> Unit): TextView {
        return TextView(this).apply {
            text = if (active) "$label  ✓ ON" else label
            textSize = 13f; setTextColor(if (active) Color.BLACK else gold); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setPadding(14, 13, 14, 13)
            background = GradientDrawable().apply {
                setColor(if (active) activeColor else Color.parseColor("#1A1A00"))
                setStroke(2, if (active) Color.WHITE else gold)
                cornerRadius = 14f
            }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 9 }
            setOnClickListener { action() }
        }
    }

    private fun closePanel() {
        panelContainer?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
        panelContainer = null
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false; instance = null
        CoolerSoundPlayer.stop()
        closePanel()
        crosshairView?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
        floatContainer?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
