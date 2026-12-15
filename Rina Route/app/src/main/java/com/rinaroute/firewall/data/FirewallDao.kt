package com.rinaroute.firewall.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FirewallDao {

    @Query("SELECT * FROM firewall_rules")
    fun getAllRulesFlow(): Flow<List<FirewallRuleEntity>>

    @Query("SELECT * FROM firewall_rules")
    suspend fun getAllRules(): List<FirewallRuleEntity>

    @Query("SELECT * FROM firewall_rules WHERE packageName = :packageName")
    suspend fun getRuleForPackage(packageName: String): FirewallRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateRule(rule: FirewallRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateRules(rules: List<FirewallRuleEntity>)

    @Query("DELETE FROM firewall_rules WHERE packageName = :packageName")
    suspend fun deleteRule(packageName: String)

    @Query("DELETE FROM firewall_rules")
    suspend fun clearAllRules()
}
