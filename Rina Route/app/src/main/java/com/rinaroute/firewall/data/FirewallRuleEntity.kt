package com.rinaroute.firewall.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "firewall_rules")
data class FirewallRuleEntity(
    @PrimaryKey val packageName: String,
    val isAllowed: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)
