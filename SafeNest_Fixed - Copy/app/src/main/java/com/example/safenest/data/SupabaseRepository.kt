package com.example.safenest.data

import android.util.Log
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/**
 * Supabase Repository - Replaces Firebase
 * Handles database operations and file storage
 */
class SupabaseRepository private constructor() {

    private val supabase = createSupabaseClient(
        supabaseUrl = "https://sgxhryunyxtaqpaatkff.supabase.co", 
        supabaseKey = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InNneGhyeXVueXh0YXFwYWF0a2ZmIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzA0NDI3OTMsImV4cCI6MjA4NjAxODc5M30.suCwmuw9yi9JXPVoumyFz32Qybk7hKh9eBmLwJxshQc"
    ) {
        install(Postgrest)
        install(Storage)
    }

    private val scope = CoroutineScope(Dispatchers.IO)

    companion object {
        private const val TAG = "SupabaseRepository"
        
        @Volatile
        private var instance: SupabaseRepository? = null

        fun getInstance(): SupabaseRepository {
            return instance ?: synchronized(this) {
                instance ?: SupabaseRepository().also { instance = it }
            }
        }
    }

    /**
     * Upload screenshot to Supabase Storage
     */
    fun uploadScreenshot(
        imageBytes: ByteArray,
        filename: String,
        callback: (String?) -> Unit
    ) {
        scope.launch {
            try {
                Log.d(TAG, "📤 Uploading screenshot: $filename (${imageBytes.size / 1024}KB)")

                val bucket = supabase.storage.from("screenshots")
                
                // Upload file with upsert = true to avoid conflicts
                // Fixed: Passing upsert as a parameter instead of a lambda block
                bucket.upload(filename, imageBytes, upsert = true)

                // Get public URL
                val publicUrl = bucket.publicUrl(filename)

                Log.d(TAG, "✅ Screenshot uploaded: $publicUrl")
                callback(publicUrl)

            } catch (e: Exception) {
                Log.e(TAG, "❌ Screenshot upload failed: ${e.message}")
                if (e.message?.contains("policy") == true) {
                    Log.e(TAG, "💡 TIP: Go to Supabase Dashboard -> Storage -> screenshots -> Policies and add an INSERT policy for the 'anon' role.")
                }
                callback(null)
            }
        }
    }

    /**
     * Upload risk alert data to Supabase database
     */
    fun uploadRiskData(
        alertData: HashMap<String, Any?>,
        callback: (Boolean) -> Unit
    ) {
        scope.launch {
            try {
                Log.d(TAG, "📤 Uploading risk data...")

                // Convert HashMap to AlertRecord
                val record = AlertRecord(
                    risk_score = alertData["riskScore"] as? Int ?: 0,
                    risk_events = alertData["riskEvents"] as? String ?: "",
                    screenshot_url = alertData["screenshotUrl"] as? String,
                    device_id = alertData["deviceId"] as? String ?: "",
                    status = alertData["status"] as? String ?: "ALERT",
                    device_name = alertData["deviceName"] as? String,
                    resolved = alertData["resolved"] as? Boolean ?: false
                )

                // Insert into database
                supabase.from("alerts").insert(record)

                Log.d(TAG, "✅ Risk data uploaded successfully")
                callback(true)

            } catch (e: Exception) {
                Log.e(TAG, "❌ Risk data upload failed: ${e.message}")
                if (e.message?.contains("policy") == true) {
                    Log.e(TAG, "💡 TIP: Go to Supabase Dashboard -> Table Editor -> alerts -> RLS and add an INSERT policy for the 'anon' role.")
                }
                callback(false)
            }
        }
    }

    /**
     * Fetch all alerts (for parent dashboard)
     */
    suspend fun fetchAlerts(): List<AlertData> {
        return try {
            Log.d(TAG, "📥 Fetching alerts...")

            val alerts = supabase.from("alerts")
                .select()
                .decodeList<AlertRecord>()

            // Convert to AlertData
            val alertDataList = alerts.mapNotNull { record ->
                if (record.id == null) {
                    null
                } else {
                    AlertData(
                        id = record.id.toString(),
                        riskScore = record.risk_score,
                        riskEvents = record.risk_events,
                        screenshotUrl = record.screenshot_url,
                        timestamp = record.created_at?.let { parseTimestamp(it) } ?: System.currentTimeMillis(),
                        deviceId = record.device_id,
                        status = record.status,
                        resolved = record.resolved
                    )
                }
            }.sortedByDescending { it.timestamp }

            Log.d(TAG, "✅ Fetched ${alerts.size} alerts")
            alertDataList
        } catch (e: Throwable) {
            Log.e(TAG, "❌ Failed to fetch alerts: ${e.message}", e)
            emptyList()
        }
    }

    /**
     * Delete an alert (id is Int in DB; we receive String from UI)
     */
    suspend fun deleteAlert(alertId: String): Boolean {
        return try {
            Log.d(TAG, "🗑️ Deleting alert: $alertId")
            val idInt = alertId.toIntOrNull()
            if (idInt != null) {
                supabase.from("alerts").delete { filter { eq("id", idInt) } }
            } else {
                supabase.from("alerts").delete { filter { eq("id", alertId) } }
            }
            Log.d(TAG, "✅ Alert deleted")
            true
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to delete alert: ${e.message}", e)
            false
        }
    }

    /**
     * Parent login/register (simplified - no actual auth for prototype)
     */
    fun loginParent(email: String, password: String, callback: (Boolean, String?) -> Unit) {
        if (email.isNotBlank() && password.length >= 6) {
            Log.d(TAG, "✅ Parent login successful (prototype mode)")
            callback(true, null)
        } else {
            callback(false, "Invalid credentials")
        }
    }

    fun registerParent(email: String, password: String, callback: (Boolean, String?) -> Unit) {
        if (email.contains("@") && password.length >= 6) {
            Log.d(TAG, "✅ Parent registered (prototype mode)")
            callback(true, null)
        } else {
            callback(false, "Invalid email or password too short")
        }
    }

    fun signOut() {
        Log.d(TAG, "User signed out")
    }

    /**
     * Parse Supabase timestamp to milliseconds (handles common formats)
     */
    private fun parseTimestamp(timestamp: String): Long {
        return try {
            val normalized = timestamp.replace(" ", "T").let { if (!it.endsWith("Z") && !it.contains("+")) "${it}Z" else it }
            java.time.Instant.parse(normalized).toEpochMilli()
        } catch (e: Exception) {
            try {
                java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US).parse(timestamp)?.time ?: System.currentTimeMillis()
            } catch (e2: Exception) {
                System.currentTimeMillis()
            }
        }
    }
}

/**
 * Database record model (matches Supabase table schema)
 */
@Serializable
data class AlertRecord(
    val id: Int? = null,
    val created_at: String? = null,
    val risk_score: Int,
    val risk_events: String,
    val screenshot_url: String?,
    val device_id: String,
    val status: String,
    val device_name: String?,
    val resolved: Boolean
)
