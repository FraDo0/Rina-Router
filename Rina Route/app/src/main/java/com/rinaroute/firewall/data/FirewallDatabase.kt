package com.rinaroute.firewall.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [FirewallRuleEntity::class], version = 1, exportSchema = false)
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
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
