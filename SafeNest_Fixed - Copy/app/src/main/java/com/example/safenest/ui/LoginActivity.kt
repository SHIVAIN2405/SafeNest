package com.example.safenest.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.safenest.controller.ChildServiceController
import com.example.safenest.data.SupabaseRepository

class LoginActivity : ComponentActivity() {

    private val supabaseRepo = SupabaseRepository.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    LoginScreen()
                }
            }
        }
    }

    @Composable
    fun LoginScreen() {
        var selectedMode by remember { mutableStateOf<String?>(null) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (selectedMode != null) {
                TextButton(
                    onClick = { selectedMode = null },
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Text("← Back to mode selection", color = Color(0xFF2196F3))
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "SafeNest",
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2196F3)
                )
                Text(
                    text = "Child Safety Monitor",
                    fontSize = 16.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(bottom = 48.dp)
                )
                if (selectedMode == null) {
                    ModeSelectionScreen { mode -> selectedMode = mode }
                } else {
                    when (selectedMode) {
                        "PARENT" -> ParentLoginScreen()
                        "CHILD" -> ChildModeScreen()
                        else -> { }
                    }
                }
            }
        }
    }

    @Composable
    fun ModeSelectionScreen(onModeSelected: (String) -> Unit) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                text = "Select Mode",
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Parent Mode Button
            Button(
                onClick = { onModeSelected("PARENT") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF4CAF50)
                )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("👨‍👩‍👧 PARENT MODE", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("View alerts & monitor", fontSize = 14.sp)
                }
            }

            // Child Mode Button
            Button(
                onClick = { onModeSelected("CHILD") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2196F3)
                )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🛡️ CHILD MODE", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Start monitoring", fontSize = 14.sp)
                }
            }
        }
    }

    @Composable
    fun ParentLoginScreen() {
        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var isLoading by remember { mutableStateOf(false) }
        var errorMessage by remember { mutableStateOf("") }
        var showRegister by remember { mutableStateOf(false) }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (showRegister) "Create Parent Account" else "Parent Login",
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium
            )

            // Email field
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Password field
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )

            // Error message
            if (errorMessage.isNotEmpty()) {
                Text(
                    text = errorMessage,
                    color = Color.Red,
                    fontSize = 14.sp
                )
            }

            // Login/Register button
            Button(
                onClick = {
                    if (email.isBlank() || password.isBlank()) {
                        errorMessage = "Please fill all fields"
                        return@Button
                    }

                    isLoading = true
                    errorMessage = ""

                    if (showRegister) {
                        // Register new account
                        supabaseRepo.registerParent(email, password) { success, error ->
                            isLoading = false
                            if (success) {
                                Toast.makeText(this@LoginActivity, "Account created!", Toast.LENGTH_SHORT).show()
                                try {
                                    openParentDashboard()
                                } catch (e: Exception) {
                                    android.util.Log.e("LoginActivity", "Open dashboard failed", e)
                                    errorMessage = "Could not open dashboard. Check Logcat for details."
                                }
                            } else {
                                errorMessage = error ?: "Registration failed"
                            }
                        }
                    } else {
                        // Login existing account
                        supabaseRepo.loginParent(email, password) { success, error ->
                            isLoading = false
                            if (success) {
                                Toast.makeText(this@LoginActivity, "Login successful!", Toast.LENGTH_SHORT).show()
                                try {
                                    openParentDashboard()
                                } catch (e: Exception) {
                                    android.util.Log.e("LoginActivity", "Open dashboard failed", e)
                                    errorMessage = "Could not open dashboard. Check Logcat for details."
                                }
                            } else {
                                errorMessage = error ?: "Login failed"
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White
                    )
                } else {
                    Text(
                        if (showRegister) "CREATE ACCOUNT" else "LOGIN",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Toggle between login/register
            TextButton(onClick = { showRegister = !showRegister }) {
                Text(
                    if (showRegister) "Already have an account? Login" else "Don't have an account? Register",
                    color = Color(0xFF2196F3)
                )
            }
        }
    }

    @Composable
    fun ChildModeScreen() {
        val serviceController = remember { ChildServiceController.getInstance(this@LoginActivity) }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Child Mode",
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = "Set up monitoring permissions to keep your child safe",
                fontSize = 14.sp,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // NEW: Setup Permissions Button
            Button(
                onClick = {
                    // Launch Permission Setup Activity
                    val intent = Intent(this@LoginActivity, PermissionSetupActivity::class.java)
                    startActivity(intent)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF9800)
                )
            ) {
                Text("SETUP PERMISSIONS", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    if (serviceController.areAllPermissionsGranted()) {
                        serviceController.startAllServices()
                        Toast.makeText(this@LoginActivity, "✅ Monitoring started!", Toast.LENGTH_SHORT).show()
                        // Hide app icon and run in background
                        moveTaskToBack(true)
                    } else {
                        Toast.makeText(
                            this@LoginActivity,
                            "⚠️ Please grant permissions first (click Setup Permissions above)",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF4CAF50)
                )
            ) {
                Text("START MONITORING", fontWeight = FontWeight.Bold)
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFFFF3E0)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "⚠️ Important:",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE65100)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "1. Click 'Setup Permissions' first\n2. Enable all 3 permissions\n3. Return here and click 'Start Monitoring'",
                        fontSize = 12.sp,
                        color = Color(0xFFE65100),
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }

    private fun openParentDashboard() {
        val intent = Intent(this, ParentDashboardActivity::class.java)
        startActivity(intent)
        finish()
    }
}
