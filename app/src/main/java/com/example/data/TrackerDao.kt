package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackerDeviceDao {
    @Query("SELECT * FROM tracker_devices WHERE id = 1 LIMIT 1")
    fun observeDevice(): Flow<TrackerDeviceEntity?>

    @Query("SELECT * FROM tracker_devices WHERE id = 1 LIMIT 1")
    suspend fun getDevice(): TrackerDeviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevice(device: TrackerDeviceEntity)
}

@Dao
interface LocationPointDao {
    @Query("SELECT * FROM location_points ORDER BY timestampMillis DESC")
    fun observeAllPoints(): Flow<List<LocationPointEntity>>

    @Query("SELECT * FROM location_points ORDER BY timestampMillis DESC LIMIT 1")
    suspend fun getLatestPoint(): LocationPointEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoint(point: LocationPointEntity): Long

    @Query("DELETE FROM location_points WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM location_points")
    suspend fun clearAll()
}

@Dao
interface CommandLogDao {
    @Query("SELECT * FROM command_logs ORDER BY timestampMillis DESC LIMIT 50")
    fun observeRecentLogs(): Flow<List<CommandLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: CommandLogEntity)

    @Query("DELETE FROM command_logs")
    suspend fun clearAll()
}

@Dao
interface MaintenanceDao {
    @Query("SELECT * FROM maintenance_items ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MaintenanceItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: MaintenanceItemEntity)

    @Query("DELETE FROM maintenance_items WHERE id = :id")
    suspend fun deleteById(id: Long)
}
