package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class UserProfile(
    val name: String,
    val role: UserRole,
    val email: String
)

enum class UserRole {
    ADMINISTRATOR,
    PROJECT_MANAGER,
    ENGINEER,
    SUPERVISOR,
    INSPECTOR
}

class TrackerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: DeviceRepository

    // User Session
    val users = listOf(
        UserProfile("Eng. Sarah Al-Mansoori", UserRole.ADMINISTRATOR, "sarah.admin@zone3.com"),
        UserProfile("Michael Chang", UserRole.PROJECT_MANAGER, "m.chang@zone3.com"),
        UserProfile("Engineer Hassan", UserRole.ENGINEER, "hassan.eng@zone3.com"),
        UserProfile("Supervisor Kumar", UserRole.SUPERVISOR, "kumar.sup@zone3.com"),
        UserProfile("Inspector James", UserRole.INSPECTOR, "james.insp@zone3.com")
    )
    
    private val _currentUser = MutableStateFlow(users[0])
    val currentUser = _currentUser.asStateFlow()

    // Filters and Search
    val searchQuery = MutableStateFlow("")
    val filterType = MutableStateFlow("All")
    val filterFloor = MutableStateFlow("All")
    val filterLoop = MutableStateFlow("All")
    val filterArea = MutableStateFlow("All")
    val filterStatus = MutableStateFlow("All") // "All", "Completed", "In Progress", "Not Started", "Delayed/Issue"
    val filterContractor = MutableStateFlow("All")

    // Selection for bulk update
    private val _selectedDeviceIds = MutableStateFlow<Set<Int>>(emptySet())
    val selectedDeviceIds = _selectedDeviceIds.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = DeviceRepository(database.deviceDao())
        
        // Ensure initial database seeding of 1,902 devices
        viewModelScope.launch {
            repository.checkAndSeedDatabase()
        }
    }

    val allDevices = repository.allDevices
    val allAuditTrails = repository.allAuditTrails

    // Reactively filter devices based on search query and filter states
    val filteredDevices: StateFlow<List<Device>> = combine(
        listOf(
            repository.allDevices,
            searchQuery,
            filterType,
            filterFloor,
            filterLoop,
            filterArea,
            filterStatus,
            filterContractor
        )
    ) { array ->
        val devices = array[0] as List<Device>
        val search = array[1] as String
        val type = array[2] as String
        val floor = array[3] as String
        val loop = array[4] as String
        val area = array[5] as String
        val status = array[6] as String
        val contractor = array[7] as String

        devices.filter { device ->
            // Search query matches Device Tag, Loop, Address, Floor, or Area
            val matchesSearch = search.isEmpty() || 
                device.tag.contains(search, ignoreCase = true) ||
                device.loop.contains(search, ignoreCase = true) ||
                device.address.contains(search, ignoreCase = true) ||
                device.floor.contains(search, ignoreCase = true) ||
                device.area.contains(search, ignoreCase = true)

            val matchesType = type == "All" || device.type.equals(type, ignoreCase = true)
            val matchesFloor = floor == "All" || device.floor.equals(floor, ignoreCase = true)
            val matchesLoop = loop == "All" || device.loop.equals(loop, ignoreCase = true)
            val matchesArea = area == "All" || device.area.equals(area, ignoreCase = true)
            val matchesContractor = contractor == "All" || device.contractor.equals(contractor, ignoreCase = true)
            
            val progress = device.getProgressPercentage()
            val matchesStatus = when (status) {
                "All" -> true
                "Completed" -> progress == 100f && !device.isDelayed
                "In Progress" -> progress > 0f && progress < 100f && !device.isDelayed
                "Not Started" -> progress == 0f && !device.isDelayed
                "Delayed/Issue" -> device.isDelayed
                else -> true
            }

            matchesSearch && matchesType && matchesFloor && matchesLoop && matchesArea && matchesStatus && matchesContractor
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI helper flows for building unique dropdown options dynamically
    val uniqueTypes: StateFlow<List<String>> = repository.allDevices.map { list ->
        list.map { it.type }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uniqueFloors: StateFlow<List<String>> = repository.allDevices.map { list ->
        list.map { it.floor }.distinct().sortedBy { 
            // Custom sort to keep Basement at bottom, Ground at low, numeric floors in order
            when {
                it.contains("Basement 2", ignoreCase = true) -> -2
                it.contains("Basement 1", ignoreCase = true) -> -1
                it.contains("Ground", ignoreCase = true) -> 0
                it.contains("Mezzanine", ignoreCase = true) -> 1
                else -> {
                    val number = it.filter { char -> char.isDigit() }.toIntOrNull() ?: 99
                    number + 2
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uniqueLoops: StateFlow<List<String>> = repository.allDevices.map { list ->
        list.map { it.loop }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uniqueAreas: StateFlow<List<String>> = repository.allDevices.map { list ->
        list.map { it.area }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uniqueContractors: StateFlow<List<String>> = repository.allDevices.map { list ->
        list.map { it.contractor }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Selected Device details view model elements
    private val _selectedDevice = MutableStateFlow<Device?>(null)
    val selectedDevice = _selectedDevice.asStateFlow()

    val selectedDeviceComments: StateFlow<List<DeviceComment>> = _selectedDevice
        .flatMapLatest { device ->
            if (device != null) repository.getCommentsForDevice(device.id) else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedDeviceAuditTrails: StateFlow<List<AuditTrail>> = _selectedDevice
        .flatMapLatest { device ->
            if (device != null) repository.getAuditTrailsForDevice(device.id) else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectUser(user: UserProfile) {
        _currentUser.value = user
    }

    fun selectDevice(device: Device?) {
        _selectedDevice.value = device
    }

    // Checking if current role has permission for specific action
    fun hasPermissionForAction(action: String): Boolean {
        val role = _currentUser.value.role
        return when (action) {
            "DELETE_DEVICE" -> role == UserRole.ADMINISTRATOR
            "ADD_DEVICE" -> role == UserRole.ADMINISTRATOR || role == UserRole.PROJECT_MANAGER
            "BULK_UPDATE" -> role == UserRole.ADMINISTRATOR || role == UserRole.PROJECT_MANAGER
            "MARK_INSPECTION" -> role == UserRole.ADMINISTRATOR || role == UserRole.PROJECT_MANAGER || role == UserRole.INSPECTOR
            "MARK_PROGRAMMING" -> role == UserRole.ADMINISTRATOR || role == UserRole.PROJECT_MANAGER || role == UserRole.ENGINEER
            "UPDATE_FIXES" -> true // All can update basic installation fixes, though engineers/supervisors focus here
            else -> true
        }
    }

    // CRITICAL CORE ACTION: Update progress on a device stage
    fun updateDeviceStage(device: Device, stageName: String, newStatus: String) {
        viewModelScope.launch {
            val updatedDevice = when (stageName) {
                "First Fix" -> device.copy(firstFix = newStatus)
                "Second Fix" -> device.copy(secondFix = newStatus)
                "Third Fix" -> device.copy(thirdFix = newStatus)
                "Inspection - Second Fix" -> device.copy(inspectionSecond = newStatus)
                "Inspection - Third Fix" -> device.copy(inspectionThird = newStatus)
                "Device Addressing" -> device.copy(deviceAddressing = newStatus)
                "Programming" -> device.copy(programming = newStatus)
                "Labelling" -> device.copy(labelling = newStatus)
                "Testing & Commissioning" -> device.copy(testingCommissioning = newStatus)
                "Pre-QCDD Inspection" -> device.copy(preQcdd = newStatus)
                else -> device
            }.copy(
                lastUpdated = System.currentTimeMillis(),
                lastUpdatedBy = _currentUser.value.name
            )

            repository.update(updatedDevice)
            repository.logAuditTrail(
                deviceId = device.id,
                tag = device.tag,
                change = "Updated stage '$stageName' to '$newStatus'",
                user = _currentUser.value.name
            )
            
            // Update selected device if it is currently open
            if (_selectedDevice.value?.id == device.id) {
                _selectedDevice.value = updatedDevice
            }
        }
    }

    fun updateDeviceDetails(
        device: Device,
        tag: String,
        type: String,
        loop: String,
        address: String,
        floor: String,
        area: String,
        zone: String,
        contractor: String,
        remarks: String
    ) {
        viewModelScope.launch {
            val updated = device.copy(
                tag = tag,
                type = type,
                loop = loop,
                address = address,
                floor = floor,
                area = area,
                zone = zone,
                contractor = contractor,
                remarks = remarks,
                lastUpdated = System.currentTimeMillis(),
                lastUpdatedBy = _currentUser.value.name
            )
            repository.update(updated)
            repository.logAuditTrail(
                deviceId = device.id,
                tag = tag,
                change = "Modified device metadata: Tag=$tag, Type=$type, Loop=$loop, Address=$address, Floor=$floor",
                user = _currentUser.value.name
            )
            if (_selectedDevice.value?.id == device.id) {
                _selectedDevice.value = updated
            }
        }
    }

    fun addNewDevice(
        tag: String,
        type: String,
        loop: String,
        address: String,
        floor: String,
        area: String,
        zone: String,
        contractor: String,
        remarks: String
    ) {
        viewModelScope.launch {
            val newDevice = Device(
                tag = tag,
                type = type,
                loop = loop,
                address = address,
                floor = floor,
                area = area,
                zone = zone,
                contractor = contractor,
                remarks = remarks,
                lastUpdatedBy = _currentUser.value.name
            )
            val generatedId = repository.insert(newDevice)
            repository.logAuditTrail(
                deviceId = generatedId.toInt(),
                tag = tag,
                change = "Created new device entry in the system",
                user = _currentUser.value.name
            )
        }
    }

    fun deleteDeviceEntry(device: Device) {
        viewModelScope.launch {
            repository.logAuditTrail(
                deviceId = device.id,
                tag = device.tag,
                change = "Deleted device entry from database",
                user = _currentUser.value.name
            )
            repository.delete(device)
            _selectedDevice.value = null
        }
    }

    fun toggleDeviceDelayStatus(device: Device, delayReason: String) {
        viewModelScope.launch {
            val isDelayed = !device.isDelayed
            val updatedDevice = device.copy(
                isDelayed = isDelayed,
                delayReason = if (isDelayed) delayReason else "",
                lastUpdated = System.currentTimeMillis(),
                lastUpdatedBy = _currentUser.value.name
            )
            repository.update(updatedDevice)
            repository.logAuditTrail(
                deviceId = device.id,
                tag = device.tag,
                change = if (isDelayed) "Flagged device as DELAYED: $delayReason" else "Resolved device delay status",
                user = _currentUser.value.name
            )
            if (_selectedDevice.value?.id == device.id) {
                _selectedDevice.value = updatedDevice
            }
        }
    }

    fun addCommentToDevice(deviceId: Int, tag: String, commentText: String) {
        viewModelScope.launch {
            if (commentText.isNotBlank()) {
                repository.addComment(deviceId, tag, commentText, _currentUser.value.name)
            }
        }
    }

    // Bulk actions
    fun toggleDeviceSelection(deviceId: Int) {
        val current = _selectedDeviceIds.value
        if (current.contains(deviceId)) {
            _selectedDeviceIds.value = current - deviceId
        } else {
            _selectedDeviceIds.value = current + deviceId
        }
    }

    fun selectAllFiltered(devices: List<Device>) {
        _selectedDeviceIds.value = devices.map { it.id }.toSet()
    }

    fun clearSelection() {
        _selectedDeviceIds.value = emptySet()
    }

    fun bulkUpdateSelected(stageName: String, status: String) {
        viewModelScope.launch {
            val idsToUpdate = _selectedDeviceIds.value
            if (idsToUpdate.isEmpty()) return@launch
            
            val allList = repository.allDevices.take(1).first()
            val targets = allList.filter { idsToUpdate.contains(it.id) }
            
            targets.forEach { device ->
                val updated = when (stageName) {
                    "First Fix" -> device.copy(firstFix = status)
                    "Second Fix" -> device.copy(secondFix = status)
                    "Third Fix" -> device.copy(thirdFix = status)
                    "Inspection - Second Fix" -> device.copy(inspectionSecond = status)
                    "Inspection - Third Fix" -> device.copy(inspectionThird = status)
                    "Device Addressing" -> device.copy(deviceAddressing = status)
                    "Programming" -> device.copy(programming = status)
                    "Labelling" -> device.copy(labelling = status)
                    "Testing & Commissioning" -> device.copy(testingCommissioning = status)
                    "Pre-QCDD Inspection" -> device.copy(preQcdd = status)
                    else -> device
                }.copy(
                    lastUpdated = System.currentTimeMillis(),
                    lastUpdatedBy = _currentUser.value.name
                )
                repository.update(updated)
                repository.logAuditTrail(
                    deviceId = device.id,
                    tag = device.tag,
                    change = "Bulk updated stage '$stageName' to '$status'",
                    user = _currentUser.value.name
                )
            }
            
            // Reset selection after completion
            _selectedDeviceIds.value = emptySet()
        }
    }

    // Excel/CSV Data Importer
    fun parseCsvContent(csvContent: String): Result<List<Device>> {
        return try {
            val lines = csvContent.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty()) {
                return Result.failure(Exception("The spreadsheet is empty."))
            }
            
            val header = lines.first()
            val isHeaderValid = header.contains("Tag", ignoreCase = true) || 
                               header.contains("Device", ignoreCase = true) ||
                               header.split(",").size >= 5

            val dataLines = if (isHeaderValid) lines.drop(1) else lines
            val importedDevices = mutableListOf<Device>()
            
            dataLines.forEach { line ->
                val tokens = line.split(",").map { it.trim().removeSurrounding("\"") }
                if (tokens.size >= 4) {
                    val tag = tokens[0]
                    val type = tokens.getOrElse(1) { "Smoke Detector" }.ifBlank { "Smoke Detector" }
                    val loop = tokens.getOrElse(2) { "Loop 1" }.ifBlank { "Loop 1" }
                    val address = tokens.getOrElse(3) { "001" }.ifBlank { "001" }
                    val floor = tokens.getOrElse(4) { "Ground Floor" }.ifBlank { "Ground Floor" }
                    val area = tokens.getOrElse(5) { "Lobby" }.ifBlank { "Lobby" }
                    val zone = tokens.getOrElse(6) { "Zone 3" }.ifBlank { "Zone 3" }
                    val remarks = tokens.getOrElse(7) { "" }
                    
                    importedDevices.add(
                        Device(
                            tag = tag,
                            type = type,
                            loop = loop,
                            address = address,
                            floor = floor,
                            area = area,
                            zone = zone,
                            remarks = remarks,
                            lastUpdatedBy = _currentUser.value.name
                        )
                    )
                }
            }

            if (importedDevices.isEmpty()) {
                return Result.failure(Exception("No valid records could be extracted. Please check format."))
            }
            Result.success(importedDevices)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun commitImportedDevices(devices: List<Device>) {
        viewModelScope.launch {
            repository.deleteAll()
            repository.insertMultiple(devices)
            
            val firstImported = devices.firstOrNull()
            if (firstImported != null) {
                repository.logAuditTrail(
                    deviceId = 0,
                    tag = "SYSTEM_IMPORT",
                    change = "Imported fresh file sheet with ${devices.size} devices successfully",
                    user = _currentUser.value.name
                )
            }
        }
    }

    fun importSpreadsheetCsv(csvContent: String): Result<Int> {
        return try {
            val lines = csvContent.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty()) {
                return Result.failure(Exception("The spreadsheet is empty."))
            }
            
            // Format check
            val header = lines.first()
            val isHeaderValid = header.contains("Tag", ignoreCase = true) || 
                               header.contains("Device", ignoreCase = true) ||
                               header.split(",").size >= 5

            val dataLines = if (isHeaderValid) lines.drop(1) else lines
            val importedDevices = mutableListOf<Device>()
            
            dataLines.forEach { line ->
                val tokens = line.split(",").map { it.trim().removeSurrounding("\"") }
                if (tokens.size >= 4) {
                    val tag = tokens[0]
                    val type = tokens.getOrElse(1) { "Smoke Detector" }.ifBlank { "Smoke Detector" }
                    val loop = tokens.getOrElse(2) { "Loop 1" }.ifBlank { "Loop 1" }
                    val address = tokens.getOrElse(3) { "001" }.ifBlank { "001" }
                    val floor = tokens.getOrElse(4) { "Ground Floor" }.ifBlank { "Ground Floor" }
                    val area = tokens.getOrElse(5) { "Lobby" }.ifBlank { "Lobby" }
                    val zone = tokens.getOrElse(6) { "Zone 3" }.ifBlank { "Zone 3" }
                    val remarks = tokens.getOrElse(7) { "" }
                    
                    importedDevices.add(
                        Device(
                            tag = tag,
                            type = type,
                            loop = loop,
                            address = address,
                            floor = floor,
                            area = area,
                            zone = zone,
                            remarks = remarks,
                            lastUpdatedBy = "CSV Importer"
                        )
                    )
                }
            }

            if (importedDevices.isEmpty()) {
                return Result.failure(Exception("No valid records could be extracted. Please check the columns: Device Tag, Type, Loop, Address, Floor, Area."))
            }

            viewModelScope.launch {
                // Clear existing and insert imported devices
                repository.deleteAll()
                repository.insertMultiple(importedDevices)
                
                // Log import as system audit
                val firstImported = importedDevices.firstOrNull()
                if (firstImported != null) {
                    repository.logAuditTrail(
                        deviceId = 0,
                        tag = "SYSTEM_IMPORT",
                        change = "Imported fresh spreadsheet with ${importedDevices.size} devices successfully",
                        user = _currentUser.value.name
                    )
                }
            }
            Result.success(importedDevices.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // CSV Spreadsheet exporter string helper
    fun generateExportCsv(devicesList: List<Device>): String {
        val builder = StringBuilder()
        builder.append("Device Tag,Device Type,Loop Number,Address,Floor,Area/Room,Zone,Progress %,Status,Remarks\n")
        devicesList.forEach { d ->
            val status = when {
                d.isDelayed -> "Delayed/Issue"
                d.getProgressPercentage() == 100f -> "Completed"
                d.getProgressPercentage() > 0f -> "In Progress"
                else -> "Not Started"
            }
            val cleanRemarks = d.remarks.replace(",", ";").replace("\n", " ")
            builder.append("\"${d.tag}\",\"${d.type}\",\"${d.loop}\",\"${d.address}\",\"${d.floor}\",\"${d.area}\",\"${d.zone}\",${d.getProgressPercentage()}%,$status,\"$cleanRemarks\"\n")
        }
        return builder.toString()
    }
}
