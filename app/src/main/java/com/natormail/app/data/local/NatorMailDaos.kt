package com.natormail.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedAddressDao {
    @Query("SELECT * FROM saved_addresses ORDER BY is_active DESC, created_at_epoch_ms DESC")
    fun observeAll(): Flow<List<SavedAddressEntity>>

    @Query("SELECT * FROM saved_addresses WHERE is_active = 1 LIMIT 1")
    fun observeActive(): Flow<SavedAddressEntity?>

    @Query("SELECT * FROM saved_addresses WHERE is_active = 1 LIMIT 1")
    suspend fun getActive(): SavedAddressEntity?

    @Query("SELECT * FROM saved_addresses WHERE email = :email LIMIT 1")
    suspend fun getByEmail(email: String): SavedAddressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedAddressEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(entities: List<SavedAddressEntity>)

    @Query("UPDATE saved_addresses SET is_active = 0 WHERE is_active = 1")
    suspend fun clearActiveFlags()

    @Query("UPDATE saved_addresses SET is_active = 1 WHERE email = :email")
    suspend fun markActive(email: String)

    @Transaction
    suspend fun upsertAndActivate(entity: SavedAddressEntity) {
        clearActiveFlags()
        upsert(entity.copy(isActive = true))
    }

    @Transaction
    suspend fun setActive(email: String) {
        clearActiveFlags()
        markActive(email)
    }

    @Query("UPDATE saved_addresses SET expires_at_epoch_ms = :expiresAtEpochMs WHERE email = :email")
    suspend fun updateExpiry(email: String, expiresAtEpochMs: Long)

    @Query("UPDATE saved_addresses SET last_checked_at_epoch_ms = :checkedAtEpochMs WHERE email = :email")
    suspend fun updateLastChecked(email: String, checkedAtEpochMs: Long)

    @Query("DELETE FROM saved_addresses WHERE email = :email")
    suspend fun deleteByEmail(email: String)

    @Query("DELETE FROM saved_addresses")
    suspend fun deleteAll()
}

@Dao
interface CachedMessageDao {
    @Query(
        "SELECT * FROM cached_messages " +
            "WHERE email = :email " +
            "AND (:includeAds = 1 OR is_ad = 0) " +
            "AND (:unlockedOnly = 0 OR is_locked = 0) " +
            "ORDER BY COALESCE(timestamp_epoch_sec, 0) DESC, fetched_at_epoch_ms DESC",
    )
    fun observeByEmail(
        email: String,
        includeAds: Boolean,
        unlockedOnly: Boolean,
    ): Flow<List<CachedMessageEntity>>

    @Query("SELECT * FROM cached_messages WHERE email = :email")
    suspend fun getAllByEmail(email: String): List<CachedMessageEntity>

    @Query("SELECT * FROM cached_messages WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CachedMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CachedMessageEntity>)

    @Query("DELETE FROM cached_messages WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM cached_messages WHERE email = :email")
    suspend fun deleteByEmail(email: String)
}
