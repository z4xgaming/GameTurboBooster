package com.gameturbo.booster

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import android.provider.Settings
import java.io.File

object RealBooster {
    var isLagFixActive = false
    var isCoolModeActive = false
    var isBatterySaverActive = false
    var isGameModeActive = false
    var isScreenAwakeActive = false
    var isTouchBoostActive = false
    var isVibrationOffActive = false
    var isBrightnessBoostActive = false
    var is120FpsActive = false
    var isFreeFireFixActive = false
    var isCoolerSoundActive = false
    var isAudioMaxActive = false
    var isCrosshairActive = false

    var lastFreedMb = 0L
    private val protectedPkgs = setOf(
        "com.miui.home","com.android.systemui","com.android.launcher","com.android.launcher3",
        "com.google.android.inputmethod.latin","com.sohu.inputmethod.sogou","com.miui.securitycenter","android"
    )

    fun anyActive(): Boolean =
        isLagFixActive || isCoolModeActive || isBatterySaverActive || isGameModeActive ||
        isScreenAwakeActive || isTouchBoostActive || isVibrationOffActive || isBrightnessBoostActive ||
        is120FpsActive || isFreeFireFixActive || isCoolerSoundActive || isAudioMaxActive || isCrosshairActive

    fun activeCount(): Int = listOf(
        isLagFixActive, isCoolModeActive, isBatterySaverActive, isGameModeActive,
        isScreenAwakeActive, isTouchBoostActive, isVibrationOffActive, isBrightnessBoostActive,
        is120FpsActive, isFreeFireFixActive, isCoolerSoundActive, isAudioMaxActive, isCrosshairActive
    ).count { it }

    fun applyAllSettings(context: Context) {
        val cr = context.contentResolver
        val animScale = when {
            is120FpsActive || isFreeFireFixActive || isBatterySaverActive -> 0f
            isLagFixActive || isCoolModeActive -> 0.5f
            else -> 1.0f
        }
        if (Settings.System.canWrite(context)) {
            try {
                Settings.Global.putFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, animScale)
                Settings.Global.putFloat(cr, Settings.Global.TRANSITION_ANIMATION_SCALE, animScale)
                Settings.Global.putFloat(cr, Settings.Global.WINDOW_ANIMATION_SCALE, animScale)

                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                val brightness = when {
                    isBatterySaverActive -> 40
                    isCoolModeActive -> 70
                    isBrightnessBoostActive -> 230
                    else -> 140
                }
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, brightness)

                val timeout = when {
                    isBatterySaverActive -> 15000
                    isCoolModeActive -> 20000
                    isScreenAwakeActive || is120FpsActive || isFreeFireFixActive -> 600000
                    else -> 30000
                }
                Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, timeout)
                Settings.System.putInt(cr, "pointer_speed", if (isTouchBoostActive || is120FpsActive || isFreeFireFixActive) 2 else 0)
                Settings.System.putInt(cr, Settings.System.HAPTIC_FEEDBACK_ENABLED, if (isVibrationOffActive || isFreeFireFixActive) 0 else 1)
            } catch (_: Exception) {}
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.isNotificationPolicyAccessGranted) {
            try {
                if (isGameModeActive || isBatterySaverActive || is120FpsActive || isFreeFireFixActive)
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                else
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
            } catch (_: Exception) {}
        }
    }

    fun toggleLagFix(context: Context): String {
        isLagFixActive = !isLagFixActive
        if (isLagFixActive) { lastFreedMb = killSafeBackgroundApps(context); clearOwnCache(context) }
        applyAllSettings(context)
        return if (isLagFixActive) "⚡ Lag Fix ON (~${lastFreedMb} MB Free)" else "⚡ Lag Fix OFF"
    }

    fun toggleCoolMode(context: Context): String {
        isCoolModeActive = !isCoolModeActive
        if (isCoolModeActive) lastFreedMb = killSafeBackgroundApps(context)
        applyAllSettings(context)
        return if (isCoolModeActive) "❄ Cool Mode ON (${getBatteryTemp(context)}°C)" else "❄ Cool Mode OFF"
    }

    fun toggleBatterySaver(context: Context): String {
        isBatterySaverActive = !isBatterySaverActive
        if (isBatterySaverActive) lastFreedMb = killSafeBackgroundApps(context)
        applyAllSettings(context)
        return if (isBatterySaverActive) "🔋 Battery Saver ON" else "🔋 Battery Saver OFF"
    }

    fun toggleGameMode(context: Context): String {
        isGameModeActive = !isGameModeActive; applyAllSettings(context)
        return if (isGameModeActive) "🎮 Game Mode DND ON" else "🎮 Game Mode DND OFF"
    }

    fun toggleScreenAwake(context: Context): String {
        isScreenAwakeActive = !isScreenAwakeActive; applyAllSettings(context)
        return if (isScreenAwakeActive) "🌙 Screen Awake ON (10 min)" else "🌙 Screen Awake OFF"
    }

    fun toggleTouchBoost(context: Context): String {
        isTouchBoostActive = !isTouchBoostActive; applyAllSettings(context)
        return if (isTouchBoostActive) "👆 Touch Boost ON" else "👆 Touch Boost OFF"
    }

    fun toggleVibrationOff(context: Context): String {
        isVibrationOffActive = !isVibrationOffActive; applyAllSettings(context)
        return if (isVibrationOffActive) "📳 Vibration OFF" else "📳 Vibration ON"
    }

    fun toggleBrightnessBoost(context: Context): String {
        isBrightnessBoostActive = !isBrightnessBoostActive; applyAllSettings(context)
        return if (isBrightnessBoostActive) "☀ Brightness Boost ON" else "☀ Brightness Boost OFF"
    }

    fun toggle120Fps(context: Context): String {
        is120FpsActive = !is120FpsActive
        if (is120FpsActive) { lastFreedMb = killSafeBackgroundApps(context); clearOwnCache(context); try { Runtime.getRuntime().gc() } catch (_: Exception) {} }
        applyAllSettings(context)
        return if (is120FpsActive) "🚀 120 FPS Boost Mode ON" else "🚀 120 FPS Mode OFF"
    }

    fun toggleFreeFireFix(context: Context): String {
        isFreeFireFixActive = !isFreeFireFixActive
        if (isFreeFireFixActive) {
            lastFreedMb = killSafeBackgroundApps(context); clearOwnCache(context); try { Runtime.getRuntime().gc() } catch (_: Exception) {}
            isScreenAwakeActive = true; isTouchBoostActive = true; isVibrationOffActive = true; isGameModeActive = true
        }
        applyAllSettings(context)
        return if (isFreeFireFixActive) "🎯 Free Fire Lag Fix 100% ON (~${lastFreedMb}MB Free)" else "🎯 Free Fire Lag Fix OFF"
    }

    fun toggleCoolerSound(context: Context): String {
        isCoolerSoundActive = CoolerSoundPlayer.toggle()
        return if (isCoolerSoundActive) "❄ Real Cooler Fan Sound ON" else "❄ Cooler Sound OFF"
    }

    // NEW: Max Audio Boost for Game Footsteps
    fun toggleAudioMax(context: Context): String {
        isAudioMaxActive = !isAudioMaxActive
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val maxMusic = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val maxRing = am.getStreamMaxVolume(AudioManager.STREAM_RING)
            val maxNotif = am.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION)
            if (isAudioMaxActive) {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, maxMusic, 0)
                am.setStreamVolume(AudioManager.STREAM_RING, maxRing, 0)
                am.setStreamVolume(AudioManager.STREAM_NOTIFICATION, maxNotif, 0)
            } else {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, (maxMusic * 0.6f).toInt(), 0)
            }
        } catch (_: Exception) {}
        return if (isAudioMaxActive) "🔊 Max Game Audio Boost ON (100%)" else "🔊 Max Audio OFF"
    }

    // NEW: Crosshair Toggle (Service handles actual view)
    fun toggleCrosshair(context: Context): String {
        isCrosshairActive = !isCrosshairActive
        return if (isCrosshairActive) "🎯 Aim Crosshair ON" else "🎯 Aim Crosshair OFF"
    }

    // NEW: GOD MODE 1-Tap
    fun activateGodMode(context: Context): String {
        isLagFixActive = true
        is120FpsActive = true
        isFreeFireFixActive = true
        isCoolModeActive = true
        isScreenAwakeActive = true
        isTouchBoostActive = true
        isVibrationOffActive = true
        isGameModeActive = true
        if (!CoolerSoundPlayer.isPlaying) {
            CoolerSoundPlayer.start()
            isCoolerSoundActive = true
        }
        if (!isAudioMaxActive) toggleAudioMax(context)
        if (!isCrosshairActive) isCrosshairActive = true
        lastFreedMb = killSafeBackgroundApps(context)
        clearOwnCache(context)
        try { Runtime.getRuntime().gc() } catch (_: Exception) {}
        applyAllSettings(context)
        return "🔥 GOD MODE ACTIVE! 120FPS + FF Fix + Audio + Crosshair"
    }

    fun ultraRamSweep(context: Context): String {
        val freed = killSafeBackgroundApps(context); clearOwnCache(context); try { Runtime.getRuntime().gc() } catch (_: Exception) {}; lastFreedMb = freed
        return "🧹 RAM Sweep Done! ~${freed} MB Free"
    }

    fun restoreNormal(context: Context): String {
        isLagFixActive = false; isCoolModeActive = false; isBatterySaverActive = false; isGameModeActive = false
        isScreenAwakeActive = false; isTouchBoostActive = false; isVibrationOffActive = false; isBrightnessBoostActive = false
        is120FpsActive = false; isFreeFireFixActive = false; isAudioMaxActive = false; isCrosshairActive = false
        if (CoolerSoundPlayer.isPlaying) CoolerSoundPlayer.stop()
        isCoolerSoundActive = false
        applyAllSettings(context)
        return "↺ All Normal Restored"
    }

    fun killSafeBackgroundApps(context: Context): Long {
        val before = getAvailRamMb(context)
        try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val processes = am.runningAppProcesses ?: return 0L
            var count = 0
            for (p in processes) {
                if (count >= 8) break
                if (p.pkgList != null) for (pkg in p.pkgList) {
                    if (pkg != context.packageName && !protectedPkgs.contains(pkg) &&
                        !pkg.startsWith("com.android.") && !pkg.startsWith("com.miui.") &&
                        !pkg.startsWith("com.google.android.gms")) {
                        try { am.killBackgroundProcesses(pkg); count++ } catch (_: Exception) {}
                    }
                }
            }
        } catch (_: Exception) {}
        return (getAvailRamMb(context) - before).coerceAtLeast(0L)
    }

    private fun clearOwnCache(context: Context) {
        try { context.cacheDir?.listFiles()?.forEach { File(it.path).deleteRecursively() } } catch (_: Exception) {}
    }

    fun getBatteryTemp(context: Context): Float {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 350) ?: 350) / 10f
        } catch (_: Exception) { 35.0f }
    }

    fun getAvailRamMb(context: Context): Long {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo(); am.getMemoryInfo(mi); return mi.availMem / (1024 * 1024)
    }

    fun getTotalRamMb(context: Context): Long {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo(); am.getMemoryInfo(mi); return mi.totalMem / (1024 * 1024)
    }
}
