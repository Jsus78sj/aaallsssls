package com.natormail.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        SavedAddressEntity::class,
        CachedMessageEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class NatorMailDatabase : RoomDatabase() {
    abstract fun savedAddressDao(): SavedAddressDao
    abstract fun cachedMessageDao(): CachedMessageDao

    companion object {
        const val DB_NAME = "natormail.db"
    }
}
