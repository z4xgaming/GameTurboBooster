package com.gameturbo.booster

import android.app.AlertDialog
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private val gold = Color.parseColor("#FFD400")
    private val darkGold = Color.parseColor("#A07800")
    private val black = Color.parseColor("#050505")
    private val redColor = Color.parseColor("#FF3333")
    private val greenColor = Color.parseColor("#00E676")
    private val cyan = Color.parseColor("#00E5FF")
    private val gray = Color.parseColor("#888888")

    private lateinit var ramText: TextView
    private lateinit var gamesContainer: LinearLayout
    private lateinit var verifyLayout: LinearLayout
    private lateinit var mainLayout: LinearLayout
    private lateinit var btnOverlay: TextView
    private lateinit var btnWrite: TextView
    private lateinit var btnDnd: TextView
    private lateinit var btnVerifyEnter: TextView
    private lateinit var turboStatusBtn: TextView
    private lateinit var coolStatusBtn: TextView
    private val PREFS = "gt_prefs"
    private val KEY_GAMES = "added_games"
    private val KEY_VERIFIED = "verified_once"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = FrameLayout(this).apply { setBackgroundColor(black) }
        val splash = FrameLayout(this).apply { setBackgroundColor(black) }
        try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            val bmp = BitmapFactory.decodeResource(resources, R.drawable.gameturbo, opts)
            splash.addView(ImageView(this).apply { setImageBitmap(bmp); scaleType = ImageView.ScaleType.FIT_CENTER })
        } catch (_: Exception) {
            splash.addView(ImageView(this).apply { setImageResource(R.drawable.gameturbo); scaleType = ImageView.ScaleType.FIT_CENTER })
        }
        verifyLayout = buildVerifyScreen()
        mainLayout = buildMainScreen()
        root.addView(splash); root.addView(verifyLayout); root.addView(mainLayout)
        setContentView(root)
        Handler(Looper.getMainLooper()).postDelayed({
            splash.visibility = View.GONE
            val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val verifiedOnce = prefs.getBoolean(KEY_VERIFIED, false)
            val overlayOk = Settings.canDrawOverlays(this)
            val writeOk = Settings.System.canWrite(this)
            if (verifiedOnce && overlayOk && writeOk) {
                verifyLayout.visibility = View.GONE; mainLayout.visibility = View.VISIBLE; updateRAMInfo(); refreshGamesGrid()
            } else {
                verifyLayout.visibility = View.VISIBLE; mainLayout.visibility = View.GONE; refreshVerifyStatus()
            }
        }, 1200)
    }
    private fun startGTService() {
        if (!Settings.canDrawOverlays(this)) return
        try {
            val intent = Intent(this, FloatingPanelService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
        } catch (_: Exception) {}
    }
    private fun buildVerifyScreen(): LinearLayout {
        val v = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(black); setPadding(40, 50, 40, 40); gravity = Gravity.CENTER; visibility = View.GONE }
        v.addView(TextView(this).apply { text = "ONE-TIME VERIFICATION"; textSize = 22f; setTextColor(gold); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(0, 0, 0, 6) })
        v.addView(TextView(this).apply { text = "Ek baar Green karke Enter karein.\nDobara nahi puchega."; textSize = 12f; setTextColor(gray); gravity = Gravity.CENTER; setPadding(0, 0, 0, 24) })
        btnOverlay = makeVerifyRow("1. Overlay Permission (Floating Panel)") { if (!Settings.canDrawOverlays(this)) startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
        v.addView(btnOverlay)
        btnWrite = makeVerifyRow("2. System Write (All Boosters)") { if (!Settings.System.canWrite(this)) startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName"))) }
        v.addView(btnWrite)
        btnDnd = makeVerifyRow("3. DND Access (Game Mode)") { val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager; if (!nm.isNotificationPolicyAccessGranted) startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
        v.addView(btnDnd)
        btnVerifyEnter = TextView(this).apply {
            text = "🔴 VERIFYING..."; textSize = 15f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(32, 20, 32, 20)
            background = GradientDrawable().apply { setColor(Color.parseColor("#330000")); setStroke(3, redColor); cornerRadius = 24f }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = 28 }
            setOnClickListener {
                if (Settings.canDrawOverlays(this@MainActivity) && Settings.System.canWrite(this@MainActivity)) {
                    getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_VERIFIED, true).apply()
                    Toast.makeText(this@MainActivity, "✅ Verified! Ab dobara nahi puchega", Toast.LENGTH_SHORT).show()
                    verifyLayout.visibility = View.GONE; mainLayout.visibility = View.VISIBLE; updateRAMInfo(); refreshGamesGrid()
                } else Toast.makeText(this@MainActivity, "❌ Pehle Red permissions Green karein!", Toast.LENGTH_SHORT).show()
            }
        }
        v.addView(btnVerifyEnter)
        return v
    }
    private fun makeVerifyRow(label: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER_VERTICAL; setPadding(26, 18, 26, 18)
        background = GradientDrawable().apply { setColor(Color.parseColor("#220000")); setStroke(2, redColor); cornerRadius = 16f }
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 12 }
        setOnClickListener { onClick() }
    }
    private fun refreshVerifyStatus() {
        val overlayOk = Settings.canDrawOverlays(this); val writeOk = Settings.System.canWrite(this)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager; val dndOk = nm.isNotificationPolicyAccessGranted
        styleVerifyRow(btnOverlay, overlayOk, "1. Overlay (Floating Panel)")
        styleVerifyRow(btnWrite, writeOk, "2. System Write (All Boosters)")
        styleVerifyRow(btnDnd, dndOk, "3. DND Access (Game Mode)")
        if (overlayOk && writeOk) {
            btnVerifyEnter.text = "✅ 100% VERIFIED - ENTER GAME TURBO"; btnVerifyEnter.setTextColor(Color.BLACK)
            btnVerifyEnter.background = GradientDrawable().apply { setColor(greenColor); setStroke(3, Color.WHITE); cornerRadius = 24f }
        } else {
            btnVerifyEnter.text = "❌ PERMISSIONS PENDING (Red ON karein)"; btnVerifyEnter.setTextColor(Color.WHITE)
            btnVerifyEnter.background = GradientDrawable().apply { setColor(Color.parseColor("#330000")); setStroke(3, redColor); cornerRadius = 24f }
        }
    }
    private fun styleVerifyRow(row: TextView, ok: Boolean, base: String) {
        row.text = if (ok) "✅ $base — ON" else "❌ $base — OFF (Tap)"
        row.setTextColor(if (ok) Color.BLACK else Color.WHITE)
        row.background = GradientDrawable().apply { setColor(if (ok) greenColor else Color.parseColor("#220000")); setStroke(2, if (ok) Color.WHITE else redColor); cornerRadius = 16f }
    }
    private fun buildMainScreen(): LinearLayout {
        val mainRoot = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(black); setPadding(24, 22, 24, 22); visibility = View.GONE }
        val topBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 8, 0, 8) }
        topBar.addView(TextView(this).apply { text = "🏠"; textSize = 22f; setOnClickListener { mainLayout.visibility = View.GONE; verifyLayout.visibility = View.VISIBLE; refreshVerifyStatus() } })
        topBar.addView(TextView(this).apply { text = "GAMES"; textSize = 22f; setTextColor(gold); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) })
        topBar.addView(TextView(this).apply { text = "⋮"; textSize = 28f; setTextColor(gold); setPadding(16, 0, 8, 0); setOnClickListener { showMenuDialog() } })
        mainRoot.addView(topBar)
        ramText = TextView(this).apply { text = "RAM & Temp: Loading..."; textSize = 12f; setTextColor(greenColor); gravity = Gravity.CENTER; setPadding(0, 4, 0, 10) }
        mainRoot.addView(ramText)
        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 12 } }
        turboStatusBtn = TextView(this).apply {
            text = "⚡ LAG FIX"; textSize = 14f; setTextColor(gold); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(14, 16, 14, 16)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 8 }
            setOnClickListener { Toast.makeText(this@MainActivity, RealBooster.toggleLagFix(this@MainActivity), Toast.LENGTH_SHORT).show(); updateButtonsUI(); updateRAMInfo() }
        }
        btnRow.addView(turboStatusBtn)
        coolStatusBtn = TextView(this).apply {
            text = "❄ COOL MODE"; textSize = 14f; setTextColor(gold); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(14, 16, 14, 16)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { Toast.makeText(this@MainActivity, RealBooster.toggleCoolMode(this@MainActivity), Toast.LENGTH_SHORT).show(); updateButtonsUI(); updateRAMInfo() }
        }
        btnRow.addView(coolStatusBtn); mainRoot.addView(btnRow)
        val scroll = HorizontalScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 230) }
        gamesContainer = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(6, 6, 6, 6) }
        scroll.addView(gamesContainer); mainRoot.addView(scroll)
        mainRoot.addView(TextView(this).apply {
            text = "ADD GAMES"; textSize = 14f; setTextColor(gold); gravity = Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD; setPadding(32, 12, 32, 12)
            background = GradientDrawable().apply { setColor(Color.parseColor("#1A1A00")); setStroke(2, gold); cornerRadius = 22f }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER; topMargin = 6 }
            setOnClickListener { showAddGamesDialog() }
        })
        mainRoot.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, 0, 1f) })
        mainRoot.addView(TextView(this).apply {
            text = "🎯 OPEN GT MULTI-PANEL"; textSize = 14f; setTextColor(Color.BLACK); gravity = Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD; setPadding(22, 14, 22, 14)
            background = GradientDrawable().apply { setColor(gold); setStroke(2, Color.BLACK); cornerRadius = 20f }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 10 }
            setOnClickListener {
                if (Settings.canDrawOverlays(this@MainActivity)) {
                    if (!FloatingPanelService.isRunning) { startGTService(); Toast.makeText(this@MainActivity, "🎯 GT Multi-Panel ON!", Toast.LENGTH_SHORT).show() }
                    else Toast.makeText(this@MainActivity, "GT Already Running hai ✅", Toast.LENGTH_SHORT).show()
                } else Toast.makeText(this@MainActivity, "Overlay permission ON karein!", Toast.LENGTH_SHORT).show()
            }
        })
        mainRoot.addView(createToggleRow("🚀 120 FPS Boost Mode", false) { on -> if (RealBooster.is120FpsActive != on) Toast.makeText(this, RealBooster.toggle120Fps(this), Toast.LENGTH_SHORT).show(); updateRAMInfo() })
        mainRoot.addView(createToggleRow("🎯 Free Fire Lag Fix (New Update)", false) { on -> if (RealBooster.isFreeFireFixActive != on) Toast.makeText(this, RealBooster.toggleFreeFireFix(this), Toast.LENGTH_SHORT).show(); updateRAMInfo() })
        mainRoot.addView(createToggleRow("❄ Cooler Fan Sound (Real Audio)", false) { on -> if (RealBooster.isCoolerSoundActive != on) Toast.makeText(this, RealBooster.toggleCoolerSound(this), Toast.LENGTH_SHORT).show(); updateRAMInfo() })
        return mainRoot
    }
    private fun updateButtonsUI() {
        if (RealBooster.isLagFixActive) { turboStatusBtn.text = "✅ LAG FIX ON"; turboStatusBtn.setTextColor(Color.BLACK); turboStatusBtn.background = GradientDrawable().apply { setColor(greenColor); setStroke(2, Color.WHITE); cornerRadius = 16f } }
        else { turboStatusBtn.text = "⚡ LAG FIX"; turboStatusBtn.setTextColor(gold); turboStatusBtn.background = GradientDrawable().apply { setColor(Color.parseColor("#1A1A00")); setStroke(2, gold); cornerRadius = 16f } }
        if (RealBooster.isCoolModeActive) { coolStatusBtn.text = "✅ COOL ON"; coolStatusBtn.setTextColor(Color.BLACK); coolStatusBtn.background = GradientDrawable().apply { setColor(cyan); setStroke(2, Color.WHITE); cornerRadius = 16f } }
        else { coolStatusBtn.text = "❄ COOL MODE"; coolStatusBtn.setTextColor(gold); coolStatusBtn.background = GradientDrawable().apply { setColor(Color.parseColor("#1A1A00")); setStroke(2, cyan); cornerRadius = 16f } }
    }
    override fun onResume() { super.onResume(); if (::verifyLayout.isInitialized && verifyLayout.visibility == View.VISIBLE) refreshVerifyStatus(); if (::ramText.isInitialized) updateRAMInfo() }
    private fun refreshGamesGrid() {
        gamesContainer.removeAllViews()
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = prefs.getStringSet(KEY_GAMES, emptySet())?.toMutableList() ?: mutableListOf()
        gamesContainer.addView(makeAddBox())
        val pm = packageManager
        for (pkg in saved) {
            try {
                val info = pm.getApplicationInfo(pkg, 0); val icon = pm.getApplicationIcon(info); val appName = pm.getApplicationLabel(info).toString()
                val item = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(14, 8, 14, 8) }
                item.addView(ImageView(this).apply { setImageDrawable(icon); layoutParams = LinearLayout.LayoutParams(110, 110) })
                item.addView(TextView(this).apply { text = appName; textSize = 11f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(0, 6, 0, 0) })
                item.setOnClickListener { launchGameWithPanel(pkg) }
                gamesContainer.addView(item)
            } catch (_: Exception) {}
        }
    }
    private fun makeAddBox(): FrameLayout {
        val frame = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(130, 130).apply { marginEnd = 12 }; background = GradientDrawable().apply { setColor(Color.parseColor("#1A1A00")); setStroke(3, darkGold); cornerRadius = 16f }; setOnClickListener { showAddGamesDialog() } }
        frame.addView(TextView(this).apply { text = "+"; textSize = 40f; setTextColor(gold); gravity = Gravity.CENTER; layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT) })
        return frame
    }
    private fun showAddGamesDialog() {
        val pm = packageManager; val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        val list = mutableListOf<Pair<String, String>>()
        for (app in apps) if ((app.flags and ApplicationInfo.FLAG_SYSTEM) == 0) list.add(app.packageName to pm.getApplicationLabel(app).toString())
        list.sortBy { it.second }
        if (list.isEmpty()) { Toast.makeText(this, "No Apps Found", Toast.LENGTH_SHORT).show(); return }
        AlertDialog.Builder(this).setTitle("Select Game/App to Add").setItems(list.map { it.second }.toTypedArray()) { _, which ->
            val pkg = list[which].first
            val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val set = prefs.getStringSet(KEY_GAMES, emptySet())?.toMutableSet() ?: mutableSetOf()
            set.add(pkg); prefs.edit().putStringSet(KEY_GAMES, set).apply(); refreshGamesGrid()
            Toast.makeText(this, "${list[which].second} Added!", Toast.LENGTH_SHORT).show()
        }.show()
    }
    private fun launchGameWithPanel(pkg: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
        if (launchIntent == null) { Toast.makeText(this, "App open nahi ho paya", Toast.LENGTH_SHORT).show(); return }
        if (pkg.contains("freefire", true) || pkg.contains("dts.freefire", true)) {
            if (!RealBooster.isFreeFireFixActive) RealBooster.toggleFreeFireFix(this) else RealBooster.ultraRamSweep(this)
            Toast.makeText(this, "🎯 Free Fire Lag Fix 100% Active!", Toast.LENGTH_SHORT).show()
        }
        if (Settings.canDrawOverlays(this) && !FloatingPanelService.isRunning) {
            startGTService(); Handler(Looper.getMainLooper()).postDelayed({ try { startActivity(launchIntent) } catch (_: Exception) {} }, 260)
        } else try { startActivity(launchIntent) } catch (_: Exception) {}
    }
    private fun createToggleRow(title: String, initialState: Boolean, onChange: (Boolean) -> Unit): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 10, 0, 10) }
        row.addView(TextView(this).apply { text = title; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) })
        row.addView(Switch(this).apply {
            isChecked = initialState; thumbTintList = ColorStateList.valueOf(if (initialState) greenColor else redColor); trackTintList = ColorStateList.valueOf(if (initialState) Color.parseColor("#004400") else Color.parseColor("#440000"))
            setOnCheckedChangeListener { _, isChecked ->
                thumbTintList = ColorStateList.valueOf(if (isChecked) greenColor else redColor); trackTintList = ColorStateList.valueOf(if (isChecked) Color.parseColor("#004400") else Color.parseColor("#440000")); onChange(isChecked)
            }
        })
        return row
    }
    private fun showMenuDialog() {
        val options = arrayOf("Re-Verify System", "MIUI Background Permission", "Stop GT Panel", "Reset Verification", "Exit")
        AlertDialog.Builder(this).setTitle("Menu").setItems(options) { _, which ->
            when (which) {
                0 -> { mainLayout.visibility = View.GONE; verifyLayout.visibility = View.VISIBLE; refreshVerifyStatus() }
                1 -> try { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) } catch (_: Exception) {}
                2 -> { stopService(Intent(this, FloatingPanelService::class.java)); Toast.makeText(this, "GT Panel Stopped", Toast.LENGTH_SHORT).show() }
                3 -> { getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_VERIFIED, false).apply(); Toast.makeText(this, "Verification Reset!", Toast.LENGTH_SHORT).show() }
                4 -> finish()
            }
        }.show()
    }
    private fun updateRAMInfo() {
        val total = RealBooster.getTotalRamMb(this); val avail = RealBooster.getAvailRamMb(this)
        val used = if (total > 0) (((total - avail) * 100) / total).toInt() else 0
        val temp = RealBooster.getBatteryTemp(this); val warn = if (temp >= 39.5f) "🔥" else "❄"
        val fpsTag = if (RealBooster.is120FpsActive) "120FPS" else "60FPS"
        ramText.text = "RAM: $used% | ${avail}MB | ${temp}°C $warn | $fpsTag | ON: ${RealBooster.activeCount()}/11"
    }
}
