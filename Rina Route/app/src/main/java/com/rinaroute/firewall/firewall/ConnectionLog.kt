package com.rinaroute.firewall.firewall

data class ConnectionLog(
    val id: Long = System.currentTimeMillis() + (0..999).random(),
    val timestamp: Long = System.currentTimeMillis(),
    val packageName: String,
    val appName: String,
    val protocol: String, // "TCP", "UDP", etc.
    val destAddress: String,
    val destPort: Int,
    val isAllowed: Boolean,
    val bytes: Long = 0L
)
