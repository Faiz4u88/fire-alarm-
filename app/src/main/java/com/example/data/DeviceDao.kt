package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceDao {
    @Query("SELECT * FROM devices ORDER BY tag ASC")
    fun getAllDevices(): Flow<List<Device>>

    @Query("SELECT * FROM devices WHERE id = :id")
    suspend fun getDeviceById(id: Int): Device?

    @Query("SELECT * FROM devices WHERE id = :id")
    fun getDeviceByIdFlow(id: Int): Flow<Device?>

    @Query("SELECT * FROM devices WHERE tag = :tag LIMIT 1")
    suspend fun getDeviceByTag(tag: String): Device?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevice(device: Device): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevices(devices: List<Device>)

    @Update
    suspend fun updateDevice(device: Device)

    @Delete
    suspend fun deleteDevice(device: Device)

    @Query("DELETE FROM devices WHERE id = :id")
    suspend fun deleteDeviceById(id: Int)

    @Query("DELETE FROM devices")
    suspend fun deleteAllDevices()

    // Audit Trails
    @Query("SELECT * FROM audit_trails ORDER BY timestamp DESC")
    fun getAllAuditTrails(): Flow<List<AuditTrail>>

    @Query("SELECT * FROM audit_trails WHERE deviceId = :deviceId ORDER BY timestamp DESC")
    fun getAuditTrailsForDevice(deviceId: Int): Flow<List<AuditTrail>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditTrail(trail: AuditTrail)

    // Comments
    @Query("SELECT * FROM device_comments WHERE deviceId = :deviceId ORDER BY timestamp DESC")
    fun getCommentsForDevice(deviceId: Int): Flow<List<DeviceComment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: DeviceComment)
}
