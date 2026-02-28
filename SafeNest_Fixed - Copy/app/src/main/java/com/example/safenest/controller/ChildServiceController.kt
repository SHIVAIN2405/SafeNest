package com.example.safenest.controller

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Controls all child monitoring services
 */
class ChildServiceController private constructor(private val context: Context) {

    companion object {
        private const val TAG = "ChildServiceController"
        
        @Volatile
        private var instance: ChildServiceController? = null

        fun getInstance(context: Context): ChildServiceController {
            return instance ?: synchronized(this) {
                instance ?: ChildServiceController(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }

    /**
     * Start all monitoring services
     */
    fun startAllServices(): Boolean {
        var allStarted = true
        
        // Start UsageStatsMonitor
        if (startUsageStatsMonitor()) {
            Log.d(TAG, "UsageStatsMonitor started")
        } else {
            Log.e(TAG, "Failed to start UsageStatsMonitor")
            allStarted = false
        }
        
        // Check NotificationMonitorService permission
        if (isNotificationListenerEnabled()) {
            Log.d(TAG, "NotificationMonitorService is enabled")
        } else {
            Log.w(TAG, "NotificationMonitorService permission not granted")
            allStarted = false
        }
        
        return allStarted
    }

    /**
     * Stop all monitoring services
     */
    fun stopAllServices() {
        stopUsageStatsMonitor()
        // Note: NotificationListenerService stops automatically when disabled
        Log.d(TAG, "All services stopped")
    }

    /**
     * Start UsageStatsMonitor service
     */
    private fun startUsageStatsMonitor(): Boolean {
        return try {
            val intent = Intent(context, com.example.safenest.monitor.UsageStatsMonitor::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error starting UsageStatsMonitor", e)
            false
        }
    }

    /**
     * Stop UsageStatsMonitor service
     */
    private fun stopUsageStatsMonitor() {
        try {
            val intent = Intent(context, com.example.safenest.monitor.UsageStatsMonitor::class.java)
            context.stopService(intent)
            Log.d(TAG, "UsageStatsMonitor stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping UsageStatsMonitor", e)
        }
    }

    /**
     * Check if NotificationListenerService is enabled
     */
    fun isNotificationListenerEnabled(): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
    }

    /**
     * Check if Accessibility Service is enabled (required for text monitoring)
     */
    fun isAccessibilityServiceEnabled(): Boolean {
        val accessibilityEnabled = Settings.Secure.getInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_ENABLED,
            0
        )
        if (accessibilityEnabled != 1) return false
        val services = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: ""
        return services.contains(context.packageName)
    }

    /**
     * Check if Usage Stats permission is granted
     */
    fun isUsageStatsPermissionGranted(): Boolean {
        val appOpsManager = context.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
        val mode = appOpsManager.checkOpNoThrow(
            android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
        return mode == android.app.AppOpsManager.MODE_ALLOWED
    }

    /**
     * Check if all required permissions are granted (notification, usage stats, accessibility)
     */
    fun areAllPermissionsGranted(): Boolean {
        return isNotificationListenerEnabled() &&
            isUsageStatsPermissionGranted() &&
            isAccessibilityServiceEnabled()
    }

    /**
     * Get status of all services
     */
    fun getServicesStatus(): String {
        val notifStatus = if (isNotificationListenerEnabled()) "Enabled" else "Disabled"
        val usageStatus = if (isUsageStatsPermissionGranted()) "Enabled" else "Disabled"
        val accessibilityStatus = if (isAccessibilityServiceEnabled()) "Enabled" else "Disabled"
        return """
            Notification Monitor: $notifStatus
            Usage Stats Monitor: $usageStatus
            Accessibility (Text Monitor): $accessibilityStatus
        """.trimIndent()
    }

    fun requestUsageStatsPermission() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun requestAccessibilityPermission() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun requestNotificationListenerPermission() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
