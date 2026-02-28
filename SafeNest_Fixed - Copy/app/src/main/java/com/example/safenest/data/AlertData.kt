package com.example.safenest.data

data class AlertData(
    val id: String,
    val riskScore: Int,
    val riskEvents: String,
    val screenshotUrl: String?,
    val timestamp: Long,
    val deviceId: String,
    val status: String,
    val resolved: Boolean
)
