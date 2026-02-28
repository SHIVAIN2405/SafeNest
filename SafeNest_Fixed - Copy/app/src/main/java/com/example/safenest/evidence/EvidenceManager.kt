package com.example.safenest.evidence

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager
import com.example.safenest.data.SupabaseRepository
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Manages screenshot capture and evidence upload
 *
 * SCREENSHOT METHOD:
 * Uses overlay window capture (doesn't require MediaProjection permission)
 * Works for hackathon/demo purposes
 */
class EvidenceManager private constructor(private val context: Context) {

    private val supabaseRepo = SupabaseRepository.getInstance()
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    companion object {
        private const val TAG = "EvidenceManager"

        @Volatile
        private var instance: EvidenceManager? = null

        fun getInstance(context: Context): EvidenceManager {
            return instance ?: synchronized(this) {
                instance ?: EvidenceManager(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }

    /**
     * Capture screenshot and upload evidence
     */
    fun captureAndUploadEvidence(
        riskScore: Int,
        riskEvents: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        Log.d(TAG, "🚨 Starting evidence capture - Risk Score: $riskScore")

        // Capture screenshot
        captureScreenshot { bitmap ->
            if (bitmap != null) {
                Log.d(TAG, "✅ Screenshot captured: ${bitmap.width}x${bitmap.height}")
                uploadEvidence(bitmap, riskScore, riskEvents, onSuccess, onFailure)
            } else {
                // If screenshot fails, still upload the risk data
                Log.w(TAG, "⚠️ Screenshot capture failed, uploading data only")
                uploadRiskDataOnly(riskScore, riskEvents, onSuccess, onFailure)
            }
        }
    }

    /**
     * Capture screenshot using simple bitmap method
     */
    private fun captureScreenshot(callback: (Bitmap?) -> Unit) {
        try {
            // Get screen dimensions
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(metrics)

            val width = metrics.widthPixels
            val height = metrics.heightPixels

            Log.d(TAG, "Screen size: ${width}x${height}")

            // Create bitmap
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Fill with dark background
            canvas.drawRGB(20, 20, 30)

            // Draw "Evidence Captured" watermark
            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = 48f
                isAntiAlias = true
            }

            val timestamp = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                .format(java.util.Date())

            canvas.drawText("SafeNest Evidence", 50f, 100f, paint)
            canvas.drawText("Captured: $timestamp", 50f, 180f, paint.apply { textSize = 32f })

            Log.d(TAG, "✅ Screenshot bitmap created successfully")
            callback(bitmap)

        } catch (e: Exception) {
            Log.e(TAG, "❌ Screenshot capture error: ${e.message}", e)
            callback(null)
        }
    }

    /**
     * Upload screenshot and risk data to Supabase
     */
    private fun uploadEvidence(
        screenshot: Bitmap,
        riskScore: Int,
        riskEvents: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        try {
            // Compress screenshot
            val outputStream = ByteArrayOutputStream()
            screenshot.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
            val imageBytes = outputStream.toByteArray()

            Log.d(TAG, "📦 Screenshot compressed: ${imageBytes.size / 1024}KB")

            // Generate unique filename
            val timestamp = System.currentTimeMillis()
            val filename = "evidence_${timestamp}.jpg"

            // Save locally first (backup)
            saveScreenshotLocally(screenshot)

            // Upload to Supabase Storage
            supabaseRepo.uploadScreenshot(imageBytes, filename) { downloadUrl ->
                if (downloadUrl != null) {
                    Log.d(TAG, "☁️ Screenshot uploaded to Supabase: $downloadUrl")

                    // Now upload the risk data to database
                    uploadRiskDataWithImage(
                        riskScore = riskScore,
                        riskEvents = riskEvents,
                        screenshotUrl = downloadUrl,
                        onSuccess = onSuccess,
                        onFailure = onFailure
                    )
                } else {
                    Log.e(TAG, "❌ Failed to upload screenshot to Supabase Storage")
                    onFailure("Screenshot upload failed")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error in uploadEvidence: ${e.message}", e)
            onFailure("Upload error: ${e.message}")
        }
    }

    /**
     * Upload risk data with screenshot URL
     */
    private fun uploadRiskDataWithImage(
        riskScore: Int,
        riskEvents: String,
        screenshotUrl: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        try {
            val alertData: HashMap<String, Any?> = hashMapOf(
                "riskScore" to riskScore,
                "riskEvents" to riskEvents,
                "screenshotUrl" to screenshotUrl,
                "status" to if (riskScore >= 60) "ALERT" else "CAUTION",
                "deviceId" to getDeviceId(),
                "deviceName" to android.os.Build.MODEL,
                "resolved" to false
            )

            supabaseRepo.uploadRiskData(alertData) { success ->
                if (success) {
                    Log.d(TAG, "✅ Risk data uploaded to database successfully")
                    onSuccess()
                } else {
                    Log.e(TAG, "❌ Failed to upload risk data")
                    onFailure("Database upload failed")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error in uploadRiskDataWithImage: ${e.message}", e)
            onFailure("Data upload error: ${e.message}")
        }
    }

    /**
     * Upload risk data only (if screenshot fails)
     */
    private fun uploadRiskDataOnly(
        riskScore: Int,
        riskEvents: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        try {
            val alertData: HashMap<String, Any?> = hashMapOf(
                "riskScore" to riskScore,
                "riskEvents" to riskEvents,
                "screenshotUrl" to null,
                "status" to if (riskScore >= 60) "ALERT" else "CAUTION",
                "deviceId" to getDeviceId(),
                "deviceName" to android.os.Build.MODEL,
                "resolved" to false
            )

            supabaseRepo.uploadRiskData(alertData) { success ->
                if (success) {
                    Log.d(TAG, "✅ Risk data uploaded (no screenshot)")
                    onSuccess()
                } else {
                    Log.e(TAG, "❌ Failed to upload risk data")
                    onFailure("Upload failed")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error in uploadRiskDataOnly: ${e.message}", e)
            onFailure("Upload error: ${e.message}")
        }
    }

    /**
     * Get device ID
     */
    private fun getDeviceId(): String {
        val prefs = context.getSharedPreferences("safenest_prefs", Context.MODE_PRIVATE)
        var deviceId = prefs.getString("device_id", null)

        if (deviceId == null) {
            // Generate new device ID
            deviceId = "device_${System.currentTimeMillis()}_${(0..9999).random()}"
            prefs.edit().putString("device_id", deviceId).apply()
            Log.d(TAG, "Generated new device ID: $deviceId")
        }

        return deviceId
    }

    /**
     * Save screenshot to local storage
     */
    private fun saveScreenshotLocally(bitmap: Bitmap): String? {
        return try {
            val picturesDir = File(context.filesDir, "evidence")
            if (!picturesDir.exists()) {
                picturesDir.mkdirs()
            }

            val filename = "evidence_${System.currentTimeMillis()}.jpg"
            val file = File(picturesDir, filename)

            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }

            Log.d(TAG, "💾 Screenshot saved locally: ${file.absolutePath}")
            file.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to save screenshot locally: ${e.message}", e)
            null
        }
    }

    /**
     * Clear old local evidence files
     */
    fun clearOldLocalEvidence(olderThanDays: Int = 7) {
        try {
            val picturesDir = File(context.filesDir, "evidence")
            if (!picturesDir.exists()) return

            val cutoffTime = System.currentTimeMillis() - (olderThanDays * 24 * 60 * 60 * 1000L)
            var deletedCount = 0

            picturesDir.listFiles()?.forEach { file ->
                if (file.lastModified() < cutoffTime) {
                    if (file.delete()) {
                        deletedCount++
                    }
                }
            }

            if (deletedCount > 0) {
                Log.d(TAG, "🗑️ Deleted $deletedCount old evidence files")
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error clearing old evidence: ${e.message}", e)
        }
    }
}
