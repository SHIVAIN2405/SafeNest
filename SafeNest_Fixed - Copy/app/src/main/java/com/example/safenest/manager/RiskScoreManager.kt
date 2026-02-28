package com.example.safenest.manager

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.safenest.evidence.EvidenceManager
import java.util.concurrent.CopyOnWriteArrayList

/**
 * CRITICAL MODULE: Manages risk scoring and triggers alerts
 * Aggregates signals from all monitoring modules
 */
class RiskScoreManager private constructor(private val context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val evidenceManager: EvidenceManager = EvidenceManager.getInstance(context)
    
    // Thread-safe list of risk events
    private val riskEvents = CopyOnWriteArrayList<RiskEvent>()
    
    private var currentScore: Int = 0
    private var lastTriggerTime: Long = 0L

    companion object {
        private const val TAG = "RiskScoreManager"
        private const val PREFS_NAME = "risk_score_prefs"
        private const val KEY_CURRENT_SCORE = "current_score"
        private const val KEY_LAST_TRIGGER = "last_trigger_time"
        
        // Thresholds
        const val TRIGGER_THRESHOLD = 60 // Red alert at 60+ points
        const val CAUTION_THRESHOLD = 40 // Yellow warning at 40+
        
        // Cooldown to prevent spam (5 minutes)
        private const val TRIGGER_COOLDOWN_MS = 300000L

        @Volatile
        private var instance: RiskScoreManager? = null

        fun getInstance(context: Context): RiskScoreManager {
            return instance ?: synchronized(this) {
                instance ?: RiskScoreManager(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }

    init {
        loadSavedState()
    }

    /**
     * Add risk points from any monitoring module
     * 
     * @param points Number of points to add (from risk scoring table)
     * @param reason Description of why points were added
     * @param source Which module triggered this (e.g., "NotificationMonitor", "TextAnalyzer")
     */
    fun addRiskPoints(points: Int, reason: String, source: String) {
        synchronized(this) {
            currentScore += points
            
            val event = RiskEvent(
                timestamp = System.currentTimeMillis(),
                points = points,
                reason = reason,
                source = source
            )
            riskEvents.add(event)
            
            Log.w(TAG, "⚠️ Risk +$points from $source: $reason (Total: $currentScore)")
            
            saveState()
            checkTriggerThreshold()
        }
    }

    /**
     * Check if score has reached trigger threshold
     */
    private fun checkTriggerThreshold() {
        if (currentScore >= TRIGGER_THRESHOLD) {
            val now = System.currentTimeMillis()
            
            // Check cooldown to prevent spam
            if (now - lastTriggerTime < TRIGGER_COOLDOWN_MS) {
                Log.d(TAG, "Trigger on cooldown, skipping...")
                return
            }
            
            Log.e(TAG, "🚨 TRIGGER THRESHOLD REACHED! Score: $currentScore")
            triggerAlert()
        } else if (currentScore >= CAUTION_THRESHOLD) {
            Log.w(TAG, "⚠️ CAUTION: Score at $currentScore (Trigger at $TRIGGER_THRESHOLD)")
        }
    }

    /**
     * Trigger alert - capture evidence and upload to Firebase
     */
    private fun triggerAlert() {
        lastTriggerTime = System.currentTimeMillis()
        saveState()
        
        // Capture screenshot and upload
        evidenceManager.captureAndUploadEvidence(
            riskScore = currentScore,
            riskEvents = getRiskSummary(),
            onSuccess = {
                Log.d(TAG, "✅ Evidence uploaded successfully")
                resetScore() // Clear after successful upload
            },
            onFailure = { error ->
                Log.e(TAG, "❌ Failed to upload evidence: $error")
                // Don't reset on failure - try again later
            }
        )
    }

    /**
     * Get current risk score
     */
    fun getCurrentScore(): Int = currentScore

    /**
     * Get risk status text
     */
    fun getRiskStatus(): String {
        return when {
            currentScore >= TRIGGER_THRESHOLD -> "ALERT"
            currentScore >= CAUTION_THRESHOLD -> "CAUTION"
            else -> "SAFE"
        }
    }

    /**
     * Get risk status color code
     */
    fun getRiskColor(): Int {
        return when {
            currentScore >= TRIGGER_THRESHOLD -> 0xFFD32F2F.toInt() // Red
            currentScore >= CAUTION_THRESHOLD -> 0xFFFFA000.toInt() // Orange
            else -> 0xFF4CAF50.toInt() // Green
        }
    }

    /**
     * Get summary of recent risk events
     */
    fun getRiskSummary(): String {
        val now = System.currentTimeMillis()
        val recentEvents = riskEvents.filter { (now - it.timestamp) < 3600000L } // Last hour
        
        return buildString {
            appendLine("Total Score: $currentScore")
            appendLine("Status: ${getRiskStatus()}")
            appendLine("\nRecent Events (Last Hour):")
            recentEvents.forEach { event ->
                appendLine("• [${event.source}] +${event.points}: ${event.reason}")
            }
        }
    }

    /**
     * Get all risk events for detailed analysis
     */
    fun getAllRiskEvents(): List<RiskEvent> = riskEvents.toList()

    /**
     * Reset score (after successful alert upload)
     */
    private fun resetScore() {
        synchronized(this) {
            Log.d(TAG, "🔄 Resetting score from $currentScore to 0")
            currentScore = 0
            riskEvents.clear()
            saveState()
        }
    }

    /**
     * Manual reset (for testing/debugging)
     */
    fun manualReset() {
        synchronized(this) {
            currentScore = 0
            riskEvents.clear()
            lastTriggerTime = 0L
            saveState()
            Log.d(TAG, "Manual reset completed")
        }
    }

    /**
     * Save current state to SharedPreferences
     */
    private fun saveState() {
        prefs.edit()
            .putInt(KEY_CURRENT_SCORE, currentScore)
            .putLong(KEY_LAST_TRIGGER, lastTriggerTime)
            .apply()
    }

    /**
     * Load saved state from SharedPreferences
     */
    private fun loadSavedState() {
        currentScore = prefs.getInt(KEY_CURRENT_SCORE, 0)
        lastTriggerTime = prefs.getLong(KEY_LAST_TRIGGER, 0L)
        
        if (currentScore > 0) {
            Log.d(TAG, "Loaded saved score: $currentScore")
        }
    }

    /**
     * Get detailed report for debugging
     */
    fun getDetailedReport(): String {
        return buildString {
            appendLine("=== RISK SCORE REPORT ===")
            appendLine("Current Score: $currentScore")
            appendLine("Status: ${getRiskStatus()}")
            appendLine("Last Trigger: ${if (lastTriggerTime > 0) android.text.format.DateFormat.format("yyyy-MM-dd HH:mm:ss", lastTriggerTime) else "Never"}")
            appendLine("\nAll Risk Events (${riskEvents.size}):")
            riskEvents.forEach { event ->
                val time = android.text.format.DateFormat.format("HH:mm:ss", event.timestamp)
                appendLine("[$time] [${event.source}] +${event.points}: ${event.reason}")
            }
        }
    }
}

/**
 * Represents a single risk-triggering event
 */
data class RiskEvent(
    val timestamp: Long,
    val points: Int,
    val reason: String,
    val source: String
)
