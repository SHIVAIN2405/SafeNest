package com.example.safenest.data

/**
 * Represents the current risk assessment
 */
data class RiskData(
    val currentScore: Int = 0,
    val status: String = "SAFE",  // "SAFE", "CAUTION", "ALERT"
    val lastUpdated: Long = System.currentTimeMillis()
)

/**
 * Represents a single notification event
 */
data class NotificationEvent(
    val appPackageName: String,
    val appName: String,
    val timestamp: Long = System.currentTimeMillis(),
    val messageCount: Int = 1
)

/**
 * Represents app usage statistics
 */
data class UsageEvent(
    val appPackageName: String,
    val appName: String,
    val timestamp: Long,
    val isLateNight: Boolean = false  // True if between 10 PM - 6 AM
)

/**
 * Alert item for parent dashboard
 */
data class AlertItem(
    val id: String,
    val timestamp: Long,
    val severity: String, // "LOW", "MEDIUM", "HIGH"
    val message: String,
    val appName: String,
    val screenshotPath: String? = null
)
