package com.example.safenest.monitor

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.safenest.R
import com.example.safenest.data.UsageEvent
import com.example.safenest.manager.RiskScoreManager
import java.util.Calendar

class UsageStatsMonitor : Service() {

    // Apps we want to watch
    private val targetApps = mapOf(
        "com.whatsapp" to "WhatsApp",
        "org.telegram.messenger" to "Telegram",
        "com.instagram.android" to "Instagram",
        "com.discord" to "Discord",
        "com.snapchat.android" to "Snapchat"
    )

    private lateinit var usageStatsManager: UsageStatsManager
    private val handler = Handler(Looper.getMainLooper())
    private val usageEvents = mutableListOf<UsageEvent>()
    private lateinit var riskManager: RiskScoreManager
    
    companion object {
        private const val TAG = "SafeNest-UsageMonitor"
        private const val NOTIFICATION_ID = 9001
        private const val CHANNEL_ID = "safenest_usage_monitor"
        private const val CHECK_INTERVAL_MS = 60000L // Check every 1 minute
        private const val LATE_NIGHT_START_HOUR = 22 // 10 PM
        private const val LATE_NIGHT_END_HOUR = 6 // 6 AM
    }

    override fun onCreate() {
        super.onCreate()
        usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        riskManager = RiskScoreManager.getInstance(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                createNotificationChannel()
                val notification = buildForegroundNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            } catch (e: Exception) {
                Log.e(TAG, "startForeground failed (notification permission may be denied): ${e.message}")
                stopSelf()
                return
            }
        }
        startMonitoring()
        Log.d(TAG, "UsageStatsMonitor Started")
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.usage_monitor_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            ).apply { setShowBadge(false) }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification() =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.usage_monitor_notification_title))
            .setContentText(getString(R.string.usage_monitor_notification_text))
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY // Restart if killed
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null // Not a bound service
    }

    /**
     * Start periodic monitoring
     */
    private fun startMonitoring() {
        handler.post(object : Runnable {
            override fun run() {
                checkAppUsage()
                handler.postDelayed(this, CHECK_INTERVAL_MS)
            }
        })
    }

    /**
     * Check app usage in the last minute
     */
    private fun checkAppUsage() {
        val now = System.currentTimeMillis()
        val oneMinuteAgo = now - CHECK_INTERVAL_MS

        // Get usage stats for the last minute
        val usageStatsList = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_BEST,
            oneMinuteAgo,
            now
        )

        // Check if any target apps were used
        usageStatsList?.forEach { usageStats ->
            val packageName = usageStats.packageName
            
            if (targetApps.containsKey(packageName)) {
                val appName = targetApps[packageName] ?: packageName
                val isLateNight = isLateNightHour()
                
                // Only log if the app was actually used (not just in background)
                if (usageStats.totalTimeInForeground > 0) {
                    Log.d(TAG, "App Usage: $appName (Late Night: $isLateNight)")
                    
                    // Record the usage event
                    val event = UsageEvent(
                        appPackageName = packageName,
                        appName = appName,
                        timestamp = now,
                        isLateNight = isLateNight
                    )
                    usageEvents.add(event)
                    
                    // Check for risky patterns
                    if (isLateNight) {
                        handleLateNightUsage(appName)
                    }
                    
                    // Clean old events (keep last 24 hours only)
                    cleanOldEvents()
                }
            }
        }
    }

    /**
     * Check if current time is late night (10 PM - 6 AM)
     */
    private fun isLateNightHour(): Boolean {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        
        return hour >= LATE_NIGHT_START_HOUR || hour < LATE_NIGHT_END_HOUR
    }

    /**
     * Handle late night app usage (potential risk)
     */
    private fun handleLateNightUsage(appName: String) {
        Log.w(TAG, "LATE NIGHT ALERT - $appName is being used at ${getCurrentTime()}")
        
        // Count late night usage in last hour
        val lateNightCount = getLateNightUsageCount(3600000L) // Last 1 hour
        
        if (lateNightCount >= 5) {
            Log.w(TAG, "HIGH RISK - Frequent late night usage detected!")
            
            // Notify RiskScoreManager
            riskManager.addRiskPoints(
                points = 15,
                reason = "Late night usage of $appName at ${getCurrentTime()}",
                source = "UsageMonitor"
            )
        }
    }

    /**
     * Get current time as readable string
     */
    private fun getCurrentTime(): String {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)
        return String.format("%02d:%02d", hour, minute)
    }

    /**
     * Count late night usage events in a time window
     */
    private fun getLateNightUsageCount(timeWindowMs: Long): Int {
        val now = System.currentTimeMillis()
        return usageEvents.count { event ->
            event.isLateNight && (now - event.timestamp) < timeWindowMs
        }
    }

    /**
     * Get total usage events for an app
     */
    fun getAppUsageCount(packageName: String): Int {
        return usageEvents.count { it.appPackageName == packageName }
    }

    /**
     * Get late night usage events for an app
     */
    fun getLateNightUsageCount(packageName: String): Int {
        return usageEvents.count { 
            it.appPackageName == packageName && it.isLateNight 
        }
    }

    /**
     * Remove events older than 24 hours
     */
    private fun cleanOldEvents() {
        val now = System.currentTimeMillis()
        val twentyFourHoursAgo = now - (24 * 3600000L)
        usageEvents.removeAll { it.timestamp < twentyFourHoursAgo }
    }

    /**
     * Reset all usage data (for testing/demo)
     */
    fun resetUsageData() {
        usageEvents.clear()
        Log.d(TAG, "All usage data reset")
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        Log.d(TAG, "UsageStatsMonitor Stopped")
    }
}
