package com.example.safenest.accessibility

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.safenest.ai.TextSafetyAnalyzer
import com.example.safenest.manager.RiskScoreManager

/**
 * Accessibility Service that reads text from risky apps
 * Monitors: WhatsApp, Instagram, Snapchat, Telegram, Discord
 */
class ChatAccessibilityService : AccessibilityService() {

    private lateinit var textAnalyzer: TextSafetyAnalyzer
    private lateinit var riskManager: RiskScoreManager
    
    // Temporary local cache for screen text
    private val textCache = StringBuilder()
    
    // Target apps to monitor
    private val targetApps = setOf(
        "com.whatsapp",
        "com.instagram.android",
        "com.snapchat.android",
        "org.telegram.messenger",
        "com.discord"
    )
    
    // Track last analyzed time to avoid spam
    private var lastAnalysisTime = 0L
    private val analysisInterval = 2000L // Analyze every 2 seconds max

    companion object {
        private const val TAG = "ChatAccessibilityService"
        private const val MAX_CACHE_SIZE = 5000 // Max characters to cache
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        textAnalyzer = TextSafetyAnalyzer.getInstance(this)
        riskManager = RiskScoreManager.getInstance(this)
        Log.d(TAG, "✅ ChatAccessibilityService Connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        
        val packageName = event.packageName?.toString() ?: return
        
        // Only monitor target apps
        if (!targetApps.contains(packageName)) return
        
        // Only process content changes and window state changes
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }
        
        // Extract text from the screen
        event.source?.let { rootNode ->
            extractText(rootNode, packageName)
        }
    }

    /**
     * Extract text from accessibility node tree
     */
    private fun extractText(rootNode: AccessibilityNodeInfo, appPackage: String) {
        try {
            // Clear old cache if too large
            if (textCache.length > MAX_CACHE_SIZE) {
                textCache.clear()
            }
            
            // Recursively extract text
            val newText = StringBuilder()
            traverseNodes(rootNode, newText)
            
            if (newText.isNotEmpty()) {
                // Add to cache
                textCache.append(newText).append(" ")
                
                // Check if we should analyze now
                val now = System.currentTimeMillis()
                if (now - lastAnalysisTime > analysisInterval) {
                    lastAnalysisTime = now
                    analyzeText(appPackage)
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error extracting text", e)
        }
    }

    /**
     * Recursively traverse node tree to extract text
     */
    private fun traverseNodes(node: AccessibilityNodeInfo?, output: StringBuilder) {
        if (node == null) return
        
        try {
            // Get text from this node
            val nodeText = when {
                node.text != null -> node.text.toString()
                node.contentDescription != null -> node.contentDescription.toString()
                else -> null
            }
            
            // Add meaningful text (ignore UI labels)
            if (!nodeText.isNullOrBlank() && nodeText.length > 2) {
                // Skip common UI elements
                if (!isUILabel(nodeText)) {
                    output.append(nodeText).append(" ")
                }
            }
            
            // Traverse children
            for (i in 0 until node.childCount) {
                traverseNodes(node.getChild(i), output)
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error traversing node", e)
        }
    }

    /**
     * Check if text is just a UI label (not actual message content)
     */
    private fun isUILabel(text: String): Boolean {
        val lowerText = text.lowercase()
        val uiLabels = setOf(
            "send", "camera", "gallery", "emoji", "sticker",
            "message", "type a message", "search", "call", "video call",
            "menu", "more", "back", "home", "settings"
        )
        return uiLabels.any { lowerText == it || lowerText.contains(it) && lowerText.length < 20 }
    }

    /**
     * Analyze cached text using TextSafetyAnalyzer
     */
    private fun analyzeText(appPackage: String) {
        if (textCache.isEmpty()) return
        
        val textToAnalyze = textCache.toString()
        Log.d(TAG, "Analyzing ${textToAnalyze.length} characters from $appPackage")
        
        // Analyze with TensorFlow Lite
        textAnalyzer.analyzeText(textToAnalyze) { isSafe, riskScore, detectedIssues ->
            if (isSafe) {
                // SAFE: Clear cache immediately (privacy-first)
                Log.d(TAG, "✅ Text SAFE - Cache cleared")
                textCache.clear()
            } else {
                // RISKY: Keep cache for evidence, trigger risk manager
                Log.w(TAG, "⚠️ RISKY content detected! Score: $riskScore")
                Log.w(TAG, "Issues: ${detectedIssues.joinToString(", ")}")
                
                // Add risk points based on severity
                val points = calculateRiskPoints(riskScore, detectedIssues)
                riskManager.addRiskPoints(
                    points = points,
                    reason = "Risky text in ${getAppName(appPackage)}: ${detectedIssues.joinToString(", ")}",
                    source = "TextAnalyzer"
                )
                
                // Don't clear cache yet - it will be uploaded as evidence if threshold reached
            }
        }
    }

    /**
     * Calculate risk points based on AI risk score and detected issues
     */
    private fun calculateRiskPoints(aiRiskScore: Float, issues: List<String>): Int {
        // Base points from AI confidence
        val basePoints = (aiRiskScore * 25).toInt() // 0.0-1.0 → 0-25 points
        
        // Bonus points for severe issues
        val bonusPoints = when {
            issues.any { it.contains("explicit", ignoreCase = true) } -> 20
            issues.any { it.contains("predator", ignoreCase = true) } -> 15
            issues.any { it.contains("meet", ignoreCase = true) } -> 10
            else -> 0
        }
        
        return basePoints + bonusPoints
    }

    /**
     * Get friendly app name
     */
    private fun getAppName(packageName: String): String {
        return when (packageName) {
            "com.whatsapp" -> "WhatsApp"
            "com.instagram.android" -> "Instagram"
            "com.snapchat.android" -> "Snapchat"
            "org.telegram.messenger" -> "Telegram"
            "com.discord" -> "Discord"
            else -> packageName
        }
    }

    override fun onInterrupt() {
        Log.d(TAG, "Service interrupted")
    }

    override fun onDestroy() {
        if (::textAnalyzer.isInitialized) {
            textAnalyzer.cleanup()
        }
        textCache.clear()
        Log.d(TAG, "Service destroyed - cache cleared")
    }
}
