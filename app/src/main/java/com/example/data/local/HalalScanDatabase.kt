package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [CartItemEntity::class], version = 1, exportSchema = false)
abstract class HalalScanDatabase : RoomDatabase() {
    abstract fun cartDao(): CartDao

    companion object {
        @Volatile
        private var INSTANCE: HalalScanDatabase? = null

        fun getInstance(context: Context): HalalScanDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HalalScanDatabase::class.java,
                    "halalscan_cart.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
