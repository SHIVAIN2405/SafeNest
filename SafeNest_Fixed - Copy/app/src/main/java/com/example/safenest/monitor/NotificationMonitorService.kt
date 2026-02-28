package com.example.safenest.monitor

import android.content.Context
import android.content.SharedPreferences
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.safenest.data.NotificationEvent
import com.example.safenest.manager.RiskScoreManager
import java.util.concurrent.ConcurrentHashMap

class NotificationMonitorService : NotificationListenerService() {

    // Apps we want to watch
    private val targetApps = mapOf(
        "com.whatsapp" to "WhatsApp",
        "org.telegram.messenger" to "Telegram",
        "com.instagram.android" to "Instagram",
        "com.discord" to "Discord",
        "com.snapchat.android" to "Snapchat"
    )

    // Track message counts per app (in-memory)
    private val messageCountMap = ConcurrentHashMap<String, Int>()
    
    // Track recent notifications (last hour)
    private val recentNotifications = mutableListOf<NotificationEvent>()
    
    // SharedPreferences for persistence
    private lateinit var prefs: SharedPreferences
    
    // Risk Score Manager
    private lateinit var riskManager: RiskScoreManager
    
    companion object {
        private const val TAG = "SafeNest-NotifMonitor"
        private const val PREFS_NAME = "notification_monitor_prefs"
        private const val HIGH_FREQUENCY_THRESHOLD = 10 // 10 messages in short time = risky
        private const val TIME_WINDOW_MS = 3600000L // 1 hour
    }

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        riskManager = RiskScoreManager.getInstance(this)
        loadSavedCounts()
        Log.d(TAG, "Service Created")
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.d(TAG, "Notification Monitor Connected!")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val packageName = sbn?.packageName ?: return

        // Check if it's a target app
        if (targetApps.containsKey(packageName)) {
            val appName = targetApps[packageName] ?: packageName
            
            // Log the notification
            Log.d(TAG, "Notification from $appName")
            
            // Update message count
            updateMessageCount(packageName, appName)
            
            // Check if frequency is risky
            checkFrequencyRisk(packageName, appName)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // We don't care if notifications are removed
    }

    /**
     * Update the message count for an app
     */
    private fun updateMessageCount(packageName: String, appName: String) {
        // Increment count
        val currentCount = messageCountMap.getOrDefault(packageName, 0)
        val newCount = currentCount + 1
        messageCountMap[packageName] = newCount
        
        // Save to SharedPreferences
        prefs.edit().putInt(packageName, newCount).apply()
        
        // Add to recent notifications list
        val event = NotificationEvent(
            appPackageName = packageName,
            appName = appName,
            timestamp = System.currentTimeMillis(),
            messageCount = newCount
        )
        recentNotifications.add(event)
        
        // Clean old notifications (older than 1 hour)
        cleanOldNotifications()
        
        Log.d(TAG, "$appName - $newCount total messages")
    }

    /**
     * Check if message frequency is risky
     */
    private fun checkFrequencyRisk(packageName: String, appName: String) {
        // Count messages in last hour for this app
        val now = System.currentTimeMillis()
        val recentCount = recentNotifications.count { 
            it.appPackageName == packageName && 
            (now - it.timestamp) < TIME_WINDOW_MS 
        }
        
        if (recentCount >= HIGH_FREQUENCY_THRESHOLD) {
            Log.w(TAG, "HIGH FREQUENCY ALERT - $appName has $recentCount messages in last hour!")
            
            // Notify RiskScoreManager
            riskManager.addRiskPoints(
                points = 20,
                reason = "High message frequency ($recentCount msgs/hour) in $appName",
                source = "NotificationMonitor"
            )
        }
    }

    /**
     * Remove notifications older than 1 hour
     */
    private fun cleanOldNotifications() {
        val now = System.currentTimeMillis()
        recentNotifications.removeAll { (now - it.timestamp) > TIME_WINDOW_MS }
    }

    /**
     * Load saved message counts from SharedPreferences
     */
    private fun loadSavedCounts() {
        targetApps.keys.forEach { packageName ->
            val count = prefs.getInt(packageName, 0)
            if (count > 0) {
                messageCountMap[packageName] = count
                Log.d(TAG, "Loaded saved count for $packageName - $count")
            }
        }
    }

    /**
     * Get total message count for an app
     */
    fun getMessageCount(packageName: String): Int {
        return messageCountMap.getOrDefault(packageName, 0)
    }

    /**
     * Get recent message count (last hour)
     */
    fun getRecentMessageCount(packageName: String): Int {
        val now = System.currentTimeMillis()
        return recentNotifications.count { 
            it.appPackageName == packageName && 
            (now - it.timestamp) < TIME_WINDOW_MS 
        }
    }

    /**
     * Reset all counts (for testing/demo)
     */
    fun resetCounts() {
        messageCountMap.clear()
        recentNotifications.clear()
        prefs.edit().clear().apply()
        Log.d(TAG, "All counts reset")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "Service Destroyed")
    }
}
