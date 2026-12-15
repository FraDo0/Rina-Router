package com.rinaroute.firewall.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [FirewallRuleEntity::class], version = 1, exportSchema = true)
abstract class FirewallDatabase : RoomDatabase() {

    abstract fun firewallDao(): FirewallDao

    companion object {
        @Volatile
        private var INSTANCE: FirewallDatabase? = null

        fun getDatabase(context: Context): FirewallDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FirewallDatabase::class.java,
                    "rina_firewall_db"
                )
                    // No destructive fallback: wiping the rule DB on a schema
                    // upgrade would silently unblock every app (fail-open).
                    // Schema changes must ship with an explicit Migration.
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
