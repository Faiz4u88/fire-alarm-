package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "devices")
data class Device(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val tag: String,
    val type: String, // "Smoke Detector", "Heat Detector", "Multi-Sensor", "Manual Call Point", "Sounder", "Strobe", "Control Module", "Monitor Module"
    val loop: String, // e.g. "Loop 1", "Loop 2"
    val address: String, // e.g. "001", "002"
    val floor: String, // e.g. "Ground Floor", "1st Floor"
    val area: String, // e.g. "Electrical Room", "Lobby"
    val zone: String, // e.g. "Zone 3", "Zone 4"
    val contractor: String = "Al Futtaim Engineering",
    val remarks: String = "",
    
    // 10 Construction Stages
    val firstFix: String = "NOT_STARTED", // "NOT_STARTED", "IN_PROGRESS", "COMPLETED"
    val secondFix: String = "NOT_STARTED",
    val thirdFix: String = "NOT_STARTED",
    val inspectionSecond: String = "NOT_STARTED",
    val inspectionThird: String = "NOT_STARTED",
    val deviceAddressing: String = "NOT_STARTED",
    val programming: String = "NOT_STARTED",
    val labelling: String = "NOT_STARTED",
    val testingCommissioning: String = "NOT_STARTED",
    val preQcdd: String = "NOT_STARTED",
    
    // State Flags
    val isDelayed: Boolean = false,
    val delayReason: String = "",
    val photoPath: String? = null,
    val documentPath: String? = null,
    val lastUpdated: Long = System.currentTimeMillis(),
    val lastUpdatedBy: String = "System"
) {
    fun getProgressPercentage(): Float {
        val stages = listOf(
            firstFix, secondFix, thirdFix, inspectionSecond, inspectionThird,
            deviceAddressing, programming, labelling, testingCommissioning, preQcdd
        )
        val score = stages.sumOf { stage ->
            when (stage) {
                "COMPLETED" -> 10.0
                "IN_PROGRESS" -> 5.0
                else -> 0.0
            }
        }
        return score.toFloat()
    }
}

@Entity(tableName = "audit_trails")
data class AuditTrail(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val deviceId: Int,
    val deviceTag: String,
    val changeDescription: String, // e.g. "Updated stage 'First Fix' to 'Completed'"
    val userName: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "device_comments")
data class DeviceComment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val deviceId: Int,
    val deviceTag: String,
    val userName: String,
    val commentText: String,
    val timestamp: Long = System.currentTimeMillis()
)
