package com.example.safenest.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import coil.compose.rememberAsyncImagePainter
import com.example.safenest.data.AlertData
import com.example.safenest.data.SupabaseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class ParentDashboardActivity : ComponentActivity() {

    private val supabaseRepo = SupabaseRepository.getInstance()
    private val dateFormatter = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Set up a global exception handler
        Thread.setDefaultUncaughtExceptionHandler {
            thread, e -> 
            android.util.Log.e("ParentDashboard-Uncaught", "FATAL EXCEPTION: ${thread.name}", e)
        }

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    DashboardScreen()
                }
            }
        }
    }

    @Composable
    fun DashboardScreen() {
        var alerts by remember { mutableStateOf<List<AlertData>>(emptyList()) }
        var isLoading by remember { mutableStateOf(true) }
        var errorMessage by remember { mutableStateOf<String?>(null) }

        // Load alerts on start (catch any error so app never crashes)
        LaunchedEffect(Unit) {
            try {
                android.util.Log.d("ParentDashboard", "Starting to load alerts...")
                loadAlerts {
                    fetchedAlerts, error ->
                    if (error != null) {
                        errorMessage = error
                        android.util.Log.e("ParentDashboard", "Error loading alerts: $error")
                    } else {
                        alerts = fetchedAlerts
                        android.util.Log.d("ParentDashboard", "Successfully loaded ${fetchedAlerts.size} alerts.")
                    }
                    isLoading = false
                }
            } catch (e: Throwable) {
                android.util.Log.e("ParentDashboard", "Load alerts failed with exception", e)
                errorMessage = "An unexpected error occurred."
                isLoading = false
            }
        }

        DashboardContent(
            alerts = alerts,
            isLoading = isLoading,
            errorMessage = errorMessage,
            onSignOut = {
                supabaseRepo.signOut()
                finish()
            }
        ) { alert ->
            deleteAlert(alert.id) { success ->
                if (success) {
                    alerts = alerts.filter { it.id != alert.id }
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun DashboardContent(
        alerts: List<AlertData>,
        isLoading: Boolean,
        errorMessage: String?,
        onSignOut: () -> Unit,
        onDeleteAlert: (AlertData) -> Unit,
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "SafeNest Dashboard",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF2196F3),
                        titleContentColor = Color.White
                    ),
                    actions = {
                        TextButton(
                            onClick = onSignOut
                        ) {
                            Text("Logout", color = Color.White)
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when {
                    isLoading -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ){
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Loading Alerts...")
                        }
                    }
                    errorMessage != null -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ){
                            Text("Error", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.Red)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(errorMessage)
                        }
                    }
                    alerts.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                "No Alerts",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Gray
                            )
                            Text(
                                "All clear! You'll be notified if any risky activity is detected.",
                                fontSize = 14.sp,
                                color = Color.Gray,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(alerts, key = { it.id }) { alert ->
                                AlertCard(alert) {
                                    onDeleteAlert(alert)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun AlertCard(alert: AlertData, onDelete: () -> Unit) {
        var showDetails by remember { mutableStateOf(false) }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = when (alert.status) {
                    "ALERT" -> Color(0xFFFFEBEE) // Light red
                    "CAUTION" -> Color(0xFFFFF3E0) // Light orange
                    else -> Color(0xFFF5F5F5) // Light gray
                }
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = alert.status,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = when (alert.status) {
                                "ALERT" -> Color(0xFFD32F2F) // Red
                                "CAUTION" -> Color(0xFFFFA000) // Orange
                                else -> Color.Gray
                            }
                        )
                        Text(
                            text = dateFormatter.format(Date(alert.timestamp)),
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                        Text(
                            text = "Device: ${alert.deviceId}",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }

                    // Risk Score Badge
                    Surface(
                        color = when (alert.status) {
                            "ALERT" -> Color(0xFFD32F2F)
                            "CAUTION" -> Color(0xFFFFA000)
                            else -> Color.Gray
                        },
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "Score: ${alert.riskScore}",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Screenshot (if available)
                if (!alert.screenshotUrl.isNullOrBlank()) {
                    Image(
                        painter = rememberAsyncImagePainter(alert.screenshotUrl),
                        contentDescription = "Evidence Screenshot",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Details toggle
                TextButton(
                    onClick = { showDetails = !showDetails }
                ) {
                    Text(if (showDetails) "Hide Details" else "Show Details")
                }

                if (showDetails) {
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                    Text(
                        text = "Risk Events:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = alert.riskEvents,
                        fontSize = 12.sp,
                        color = Color.DarkGray,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Delete button
                    Button(
                        onClick = onDelete,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD32F2F)
                        )
                    ) {
                        Text("Delete Alert")
                    }
                }
            }
        }
    }

    private fun loadAlerts(callback: (List<AlertData>, String?) -> Unit) {
        lifecycleScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { supabaseRepo.fetchAlerts() }
                callback(result, null)
            } catch (e: Throwable) {
                android.util.Log.e("ParentDashboard", "fetchAlerts error", e)
                callback(emptyList(), e.message ?: "An unknown error occurred")
            }
        }
    }

    private fun deleteAlert(alertId: String, callback: (Boolean) -> Unit) {
        lifecycleScope.launch {
            try {
                val success = withContext(Dispatchers.IO) { supabaseRepo.deleteAlert(alertId) }
                callback(success)
            } catch (e: Throwable) {
                android.util.Log.e("ParentDashboard", "deleteAlert error", e)
                callback(false)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DashboardScreenPreview() {
    val sampleAlerts = listOf(
        AlertData(
            id = "1",
            timestamp = System.currentTimeMillis(),
            deviceId = "Pixel 6",
            status = "ALERT",
            riskScore = 95,
            riskEvents = "High-risk app installed, Suspicious network activity",
            screenshotUrl = "https://picsum.photos/seed/picsum/400/200",
            resolved = false
        ),
        AlertData(
            id = "2",
            timestamp = System.currentTimeMillis() - 3600000,
            deviceId = "Galaxy S22",
            status = "CAUTION",
            riskScore = 60,
            riskEvents = "Accessing sensitive data folder",
            screenshotUrl = null,
            resolved = false
        ),
        AlertData(
            id = "3",
            timestamp = System.currentTimeMillis() - 86400000,
            deviceId = "Pixel 6",
            status = "INFO",
            riskScore = 20,
            riskEvents = "New app installed",
            screenshotUrl = "",
            resolved = false
        )
    )

    MaterialTheme {
        ParentDashboardActivity().DashboardContent(
            alerts = sampleAlerts,
            isLoading = false,
            errorMessage = null,
            onSignOut = {},
            onDeleteAlert = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DashboardScreenEmptyPreview() {
    MaterialTheme {
        ParentDashboardActivity().DashboardContent(
            alerts = emptyList(),
            isLoading = false,
            errorMessage = null,
            onSignOut = {},
            onDeleteAlert = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DashboardScreenLoadingPreview() {
    MaterialTheme {
        ParentDashboardActivity().DashboardContent(
            alerts = emptyList(),
            isLoading = true,
            errorMessage = null,
            onSignOut = {},
            onDeleteAlert = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DashboardScreenErrorPreview() {
    MaterialTheme {
        ParentDashboardActivity().DashboardContent(
            alerts = emptyList(),
            isLoading = false,
            errorMessage = "Failed to load alerts. Please try again later.",
            onSignOut = {},
            onDeleteAlert = {}
        )
    }
}
