package com.example.data

import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take

class DeviceRepository(private val deviceDao: DeviceDao) {
    val allDevices: Flow<List<Device>> = deviceDao.getAllDevices()
    val allAuditTrails: Flow<List<AuditTrail>> = deviceDao.getAllAuditTrails()

    fun getDeviceByIdFlow(id: Int): Flow<Device?> = deviceDao.getDeviceByIdFlow(id)
    
    suspend fun getDeviceById(id: Int): Device? = deviceDao.getDeviceById(id)

    suspend fun getDeviceByTag(tag: String): Device? = deviceDao.getDeviceByTag(tag)

    suspend fun insert(device: Device): Long {
        return deviceDao.insertDevice(device)
    }

    suspend fun insertMultiple(devices: List<Device>) {
        deviceDao.insertDevices(devices)
    }

    suspend fun update(device: Device) {
        deviceDao.updateDevice(device)
    }

    suspend fun delete(device: Device) {
        deviceDao.deleteDevice(device)
    }

    suspend fun deleteById(id: Int) {
        deviceDao.deleteDeviceById(id)
    }

    suspend fun deleteAll() {
        deviceDao.deleteAllDevices()
    }

    // Audit Trails
    fun getAuditTrailsForDevice(deviceId: Int): Flow<List<AuditTrail>> = 
        deviceDao.getAuditTrailsForDevice(deviceId)

    suspend fun logAuditTrail(deviceId: Int, tag: String, change: String, user: String) {
        val trail = AuditTrail(
            deviceId = deviceId,
            deviceTag = tag,
            changeDescription = change,
            userName = user,
            timestamp = System.currentTimeMillis()
        )
        deviceDao.insertAuditTrail(trail)
    }

    // Comments
    fun getCommentsForDevice(deviceId: Int): Flow<List<DeviceComment>> = 
        deviceDao.getCommentsForDevice(deviceId)

    suspend fun addComment(deviceId: Int, tag: String, text: String, user: String) {
        val comment = DeviceComment(
            deviceId = deviceId,
            deviceTag = tag,
            userName = user,
            commentText = text,
            timestamp = System.currentTimeMillis()
        )
        deviceDao.insertComment(comment)
    }

    // Checks and seeds database if empty
    suspend fun checkAndSeedDatabase() {
        try {
            val count = deviceDao.getAllDevices().take(1).first().size
            Log.d("DeviceRepository", "Checking DB size: $count devices found.")
            if (count == 0) {
                Log.d("DeviceRepository", "Database empty. Seeding 1,902 initial devices...")
                val initialDevices = generateSeedDevices()
                deviceDao.insertDevices(initialDevices)
                Log.d("DeviceRepository", "Successfully seeded ${initialDevices.size} devices.")
            }
        } catch (e: Exception) {
            Log.e("DeviceRepository", "Error seeding database: ${e.message}", e)
        }
    }

    private fun generateSeedDevices(): List<Device> {
        val devices = ArrayList<Device>(1902)
        val floors = listOf(
            "Basement 2", "Basement 1", "Ground Floor", "Mezzanine", 
            "1st Floor", "2nd Floor", "3rd Floor", "4th Floor", 
            "5th Floor", "6th Floor", "7th Floor", "8th Floor", 
            "9th Floor", "10th Floor"
        )
        val deviceTypes = listOf(
            "Smoke Detector", "Heat Detector", "Multi-Sensor", 
            "Manual Call Point", "Sounder", "Strobe", 
            "Control Module", "Monitor Module"
        )
        val contractors = listOf("Al Futtaim Engineering", "Zone 3 Fire Systems")
        val areas = listOf(
            "Lobby", "Electrical Room", "AHU Room", "Corridor", 
            "Kitchen", "Meeting Room", "Data Closet", "Battery Room", 
            "Office", "Server Room", "Storage", "Pump Room"
        )
        
        for (i in 1..1902) {
            val loopNo = ((i - 1) / 250) + 1
            val addressNo = ((i - 1) % 250) + 1
            val tag = "MFACP/L${loopNo}/${String.format("%03d", addressNo)}"
            
            // Distribute floor based on i
            val floorIndex = (i - 1) % floors.size
            val floor = floors[floorIndex]
            
            // Type distribution
            val typeIdx = when {
                i % 10 < 5 -> 0 // 50% Smoke
                i % 10 < 6 -> 1 // 10% Heat
                i % 10 < 7 -> 2 // 10% Multi-Sensor
                i % 10 < 8 -> 3 // 10% MCP
                i % 10 < 9 -> 4 // 10% Sounder
                else -> 5       // 10% Strobe/Modules
            }
            val type = deviceTypes[typeIdx]
            
            // Area distribution
            val area = areas[i % areas.size]
            val zone = "Zone " + (((i - 1) / 150) + 1)
            val contractor = contractors[i % contractors.size]
            
            // Set progress based on floors: lower floors are further along
            val stages = when (floorIndex) {
                in 0..3 -> { // Basement 2 to Mezzanine (Highly Completed)
                    val rand = i % 100
                    if (rand < 80) {
                        listOf("COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED")
                    } else if (rand < 95) {
                        listOf("COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "IN_PROGRESS", "NOT_STARTED")
                    } else {
                        listOf("COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED")
                    }
                }
                in 4..8 -> { // Floors 1 to 5 (In progress / Testing)
                    val rand = i % 100
                    if (rand < 50) {
                        listOf("COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "IN_PROGRESS", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED")
                    } else if (rand < 85) {
                        listOf("COMPLETED", "COMPLETED", "COMPLETED", "IN_PROGRESS", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED")
                    } else {
                        listOf("COMPLETED", "COMPLETED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED")
                    }
                }
                else -> { // Floors 6 to 10 (Early stages)
                    val rand = i % 100
                    if (rand < 40) {
                        listOf("COMPLETED", "IN_PROGRESS", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED")
                    } else if (rand < 70) {
                        listOf("IN_PROGRESS", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED")
                    } else {
                        listOf("NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED", "NOT_STARTED")
                    }
                }
            }
            
            val fFix = stages[0]
            val sFix = stages[1]
            val tFix = stages[2]
            val iS = stages[3]
            val iT = stages[4]
            val addr = stages[5]
            val prog = stages[6]
            val lab = stages[7]
            val test = stages[8]
            val pre = stages[9]
            
            val isDelayed = (i % 87 == 0) // ~2% delayed
            val delayReason = if (isDelayed) {
                when (i % 3) {
                    0 -> "Waiting for gypsum ceiling closure"
                    1 -> "Partition layout modified, pending cable rerouting"
                    else -> "Device damaged by other trades, replacement ordered"
                }
            } else ""
            
            devices.add(
                Device(
                    tag = tag,
                    type = type,
                    loop = "Loop $loopNo",
                    address = String.format("%03d", addressNo),
                    floor = floor,
                    area = area,
                    zone = zone,
                    contractor = contractor,
                    remarks = if (isDelayed) "Issue: $delayReason" else "",
                    firstFix = fFix,
                    secondFix = sFix,
                    thirdFix = tFix,
                    inspectionSecond = iS,
                    inspectionThird = iT,
                    deviceAddressing = addr,
                    programming = prog,
                    labelling = lab,
                    testingCommissioning = test,
                    preQcdd = pre,
                    isDelayed = isDelayed,
                    delayReason = delayReason,
                    lastUpdatedBy = "System Initializer"
                )
            )
        }
        return devices
    }
}
