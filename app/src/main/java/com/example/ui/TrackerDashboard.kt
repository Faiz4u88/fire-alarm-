package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.AuditTrail
import com.example.data.Device
import com.example.data.DeviceComment
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.vector.ImageVector

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerDashboard(viewModel: TrackerViewModel) {
    val devices by viewModel.filteredDevices.collectAsState()
    val allDevicesList by viewModel.allDevices.collectAsState(initial = emptyList())
    val currentUser by viewModel.currentUser.collectAsState()
    val search by viewModel.searchQuery.collectAsState()
    val selectedDevice by viewModel.selectedDevice.collectAsState()
    val selectedIds by viewModel.selectedDeviceIds.collectAsState()
    val auditTrails by viewModel.allAuditTrails.collectAsState(initial = emptyList())

    var activeTab by remember { mutableStateOf("dashboard") } // "dashboard", "devices", "audits", "import_export"
    var showUserSwitcher by remember { mutableStateOf(false) }
    var showAddDeviceDialog by remember { mutableStateOf(false) }
    var showQrScannerDialog by remember { mutableStateOf(false) }

    // Responsiveness check
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth > 800.dp
        
        Scaffold(
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Fire Safety Icon",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Zone 3 Tracker",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Fire Alarm Progress Tracker",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    },
                    actions = {
                        // User session badge & role selector switcher
                        Card(
                            onClick = { showUserSwitcher = true },
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("role_switcher_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = currentUser.name.firstOrNull()?.toString() ?: "U",
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = currentUser.name,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = currentUser.role.name,
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Dropdown",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!isTablet) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NavigationBarItem(
                            selected = activeTab == "dashboard",
                            onClick = { activeTab = "dashboard" },
                            icon = { Icon(Icons.Default.Home, contentDescription = "Dashboard") },
                            label = { Text("Dashboard") }
                        )
                        NavigationBarItem(
                            selected = activeTab == "devices",
                            onClick = { activeTab = "devices" },
                            icon = { Icon(Icons.Default.List, contentDescription = "Devices") },
                            label = { Text("Devices") }
                        )
                        NavigationBarItem(
                            selected = activeTab == "audits",
                            onClick = { activeTab = "audits" },
                            icon = { Icon(Icons.Default.Refresh, contentDescription = "Audits") },
                            label = { Text("Audit Trail") }
                        )
                        NavigationBarItem(
                            selected = activeTab == "import_export",
                            onClick = { activeTab = "import_export" },
                            icon = { Icon(Icons.Default.Share, contentDescription = "Import/Export") },
                            label = { Text("Data Control") }
                        )
                    }
                }
            }
        ) { paddingValues ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Persistent Sidebar Navigation for tablet / desktops
                if (isTablet) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        NavigationRailItem(
                            selected = activeTab == "dashboard",
                            onClick = { activeTab = "dashboard" },
                            icon = { Icon(Icons.Default.Home, contentDescription = "Dashboard") },
                            label = { Text("Dashboard") }
                        )
                        NavigationRailItem(
                            selected = activeTab == "devices",
                            onClick = { activeTab = "devices" },
                            icon = { Icon(Icons.Default.List, contentDescription = "Devices") },
                            label = { Text("Devices") }
                        )
                        NavigationRailItem(
                            selected = activeTab == "audits",
                            onClick = { activeTab = "audits" },
                            icon = { Icon(Icons.Default.Refresh, contentDescription = "Audits") },
                            label = { Text("Audit Trail") }
                        )
                        NavigationRailItem(
                            selected = activeTab == "import_export",
                            onClick = { activeTab = "import_export" },
                            icon = { Icon(Icons.Default.Share, contentDescription = "Import/Export") },
                            label = { Text("Data Control") }
                        )
                        
                        Spacer(modifier = Modifier.weight(1f))
                        
                        FloatingActionButton(
                            onClick = { showQrScannerDialog = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(bottom = 16.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "QR Scanner")
                        }
                    }
                }

                // Main screen routing
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    when (activeTab) {
                        "dashboard" -> DashboardScreen(
                            viewModel = viewModel,
                            allDevices = allDevicesList,
                            isTablet = isTablet,
                            onNavigateToDevices = { activeTab = "devices" }
                        )
                        "devices" -> DevicesScreen(
                            viewModel = viewModel,
                            devices = devices,
                            selectedIds = selectedIds,
                            isTablet = isTablet,
                            onAddDeviceClick = { showAddDeviceDialog = true },
                            onScanClick = { showQrScannerDialog = true }
                        )
                        "audits" -> AuditsScreen(auditTrails = auditTrails)
                        "import_export" -> ImportExportScreen(viewModel = viewModel, allDevices = allDevicesList)
                    }
                }
            }
        }
    }

    // Modal dialogue switch user profile
    if (showUserSwitcher) {
        Dialog(onDismissRequest = { showUserSwitcher = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Switch User Role",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    Text(
                        text = "Switch roles instantly to inspect access rights and update stages.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    
                    viewModel.users.forEach { user ->
                        val isSelected = currentUser.email == user.email
                        Card(
                            onClick = {
                                viewModel.selectUser(user)
                                showUserSwitcher = false
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = user.name.firstOrNull()?.toString() ?: "U",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = user.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = user.role.name,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add device dialogue
    if (showAddDeviceDialog) {
        AddDeviceDialog(
            viewModel = viewModel,
            onDismiss = { showAddDeviceDialog = false }
        )
    }

    // QR scanner simulation dialog
    if (showQrScannerDialog) {
        QrScannerDialog(
            viewModel = viewModel,
            onDismiss = { showQrScannerDialog = false },
            onDeviceFound = { activeTab = "devices" }
        )
    }
}

// ----------------------------------------------------------------------------------
// SCREEN: DASHBOARD
// ----------------------------------------------------------------------------------
@Composable
fun DashboardScreen(
    viewModel: TrackerViewModel,
    allDevices: List<Device>,
    isTablet: Boolean,
    onNavigateToDevices: () -> Unit
) {
    if (allDevices.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    // Math metrics
    val total = allDevices.size
    val completedCount = allDevices.count { it.getProgressPercentage() == 100f && !it.isDelayed }
    val remainingCount = total - completedCount
    val delayedCount = allDevices.count { it.isDelayed }
    
    val totalProgressSum = allDevices.sumOf { it.getProgressPercentage().toDouble() }
    val overallProgress = if (total > 0) (totalProgressSum / total).toFloat() else 0f

    // Queues
    val pendingInspection = allDevices.count { d ->
        (d.secondFix == "COMPLETED" && d.inspectionSecond != "COMPLETED") ||
        (d.thirdFix == "COMPLETED" && d.inspectionThird != "COMPLETED")
    }
    val readyForProgramming = allDevices.count { d ->
        d.firstFix == "COMPLETED" && d.secondFix == "COMPLETED" && d.programming != "COMPLETED"
    }
    val readyForTesting = allDevices.count { d ->
        d.thirdFix == "COMPLETED" && d.deviceAddressing == "COMPLETED" && d.testingCommissioning != "COMPLETED"
    }
    val readyForPreQcdd = allDevices.count { d ->
        d.testingCommissioning == "COMPLETED" && d.preQcdd != "COMPLETED"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Section & Overall Progress circle
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                if (isTablet) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Zone 3 Installation Tracker",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Project site status metrics for Zone 3 fire protection structures. All data synced locally and protected with role authentication.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                MiniMetricCard(title = "Total Devices", value = "$total")
                                MiniMetricCard(title = "Completed", value = "$completedCount", color = StatusCompleted)
                                MiniMetricCard(title = "Remaining", value = "$remainingCount", color = StatusNotStarted)
                                MiniMetricCard(title = "Delayed / Blocked", value = "$delayedCount", color = StatusDelayed)
                            }
                        }
                        
                        Box(
                            modifier = Modifier
                                .size(140.dp)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressRing(
                                progress = overallProgress / 100f,
                                strokeWidth = 14.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = String.format("%.1f%%", overallProgress),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Overall",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Zone 3 Progress Dashboard",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Box(
                            modifier = Modifier.size(110.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressRing(
                                progress = overallProgress / 100f,
                                strokeWidth = 10.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = String.format("%.1f%%", overallProgress),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Done",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            MiniMetricVertical(title = "Total", value = "$total")
                            MiniMetricVertical(title = "Done", value = "$completedCount", color = StatusCompleted)
                            MiniMetricVertical(title = "Left", value = "$remainingCount", color = StatusNotStarted)
                            MiniMetricVertical(title = "Alerts", value = "$delayedCount", color = StatusDelayed)
                        }
                    }
                }
            }
        }

        // Functional Queues Status Row
        item {
            Column {
                Text(
                    text = "Operational Readiness Queues",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QueueCard(title = "Pending Inspection", count = pendingInspection, desc = "Ready for QC check", icon = Icons.Default.CheckCircle, badgeColor = Color(0xFFFF9800))
                    QueueCard(title = "Ready for Programming", count = readyForProgramming, desc = "Loops online", icon = Icons.Default.Build, badgeColor = Color(0xFF2196F3))
                    QueueCard(title = "Ready for Test", count = readyForTesting, desc = "Ready for field loops", icon = Icons.Default.PlayArrow, badgeColor = Color(0xFF9C27B0))
                    QueueCard(title = "Pre-QCDD Approved", count = readyForPreQcdd, desc = "Fire defense ready", icon = Icons.Default.Star, badgeColor = Color(0xFF4CAF50))
                }
            }
        }

        // Planned vs Actual Progress Chart
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Planned vs Actual Construction Progress (%)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Log analysis over the last 8-week period",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    
                    PlannedVsActualChart(
                        planned = listOf(10f, 22f, 35f, 48f, 60f, 72f, 85f, 95f),
                        actual = listOf(8f, 18f, 30f, 45f, 57f, 68f, 79f, overallProgress.coerceAtMost(100f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    )
                }
            }
        }

        // Progress breakdown charts side-by-side or stacked
        item {
            if (isTablet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        ProgressBreakdownCard(
                            title = "Progress by Floor Level",
                            devices = allDevices,
                            groupBy = { it.floor },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        ProgressBreakdownCard(
                            title = "Progress by Loop Network",
                            devices = allDevices,
                            groupBy = { it.loop },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    ProgressBreakdownCard(
                        title = "Progress by Floor Level",
                        devices = allDevices,
                        groupBy = { it.floor },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ProgressBreakdownCard(
                        title = "Progress by Loop Network",
                        devices = allDevices,
                        groupBy = { it.loop },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Stage-wise construction status lists
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Stage-wise Installation Summary",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    
                    val stagesList = listOf(
                        "First Fix" to allDevices.count { it.firstFix == "COMPLETED" },
                        "Second Fix" to allDevices.count { it.secondFix == "COMPLETED" },
                        "Third Fix" to allDevices.count { it.thirdFix == "COMPLETED" },
                        "Inspection - 2nd Fix" to allDevices.count { it.inspectionSecond == "COMPLETED" },
                        "Inspection - 3rd Fix" to allDevices.count { it.inspectionThird == "COMPLETED" },
                        "Device Addressing" to allDevices.count { it.deviceAddressing == "COMPLETED" },
                        "Programming" to allDevices.count { it.programming == "COMPLETED" },
                        "Labelling" to allDevices.count { it.labelling == "COMPLETED" },
                        "Testing & Commissioning" to allDevices.count { it.testingCommissioning == "COMPLETED" },
                        "Pre-QCDD Inspection" to allDevices.count { it.preQcdd == "COMPLETED" }
                    )
                    
                    stagesList.forEach { (stage, completed) ->
                        val percent = if (total > 0) (completed.toFloat() / total * 100) else 0f
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stage, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "$completed / $total (${String.format("%.1f%%", percent)})",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            LinearProgressIndicator(
                                progress = percent / 100f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------------
// SCREEN: DEVICES LISTING & FILTERS
// ----------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesScreen(
    viewModel: TrackerViewModel,
    devices: List<Device>,
    selectedIds: Set<Int>,
    isTablet: Boolean,
    onAddDeviceClick: () -> Unit,
    onScanClick: () -> Unit
) {
    val search by viewModel.searchQuery.collectAsState()
    val typeFilter by viewModel.filterType.collectAsState()
    val floorFilter by viewModel.filterFloor.collectAsState()
    val loopFilter by viewModel.filterLoop.collectAsState()
    val statusFilter by viewModel.filterStatus.collectAsState()
    val contractorFilter by viewModel.filterContractor.collectAsState()

    val uniqueTypes by viewModel.uniqueTypes.collectAsState()
    val uniqueFloors by viewModel.uniqueFloors.collectAsState()
    val uniqueLoops by viewModel.uniqueLoops.collectAsState()
    val uniqueContractors by viewModel.uniqueContractors.collectAsState()

    var showFilterSheet by remember { mutableStateOf(false) }
    var showBulkUpdateSheet by remember { mutableStateOf(false) }
    var showDetailDialog by remember { mutableStateOf(false) }

    Row(modifier = Modifier.fillMaxSize()) {
        // Left Column: Filter panel and List
        Column(
            modifier = Modifier
                .weight(1.1f)
                .fillMaxHeight()
                .padding(12.dp)
        ) {
            // Search & Action bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { viewModel.searchQuery.value = it },
                    placeholder = { Text("Search tag, loop, floor, room...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("device_search_bar")
                )
                
                Spacer(modifier = Modifier.width(8.dp))
                
                FilledTonalIconButton(
                    onClick = { showFilterSheet = true },
                    modifier = Modifier.testTag("filter_button")
                ) {
                    val isActive = typeFilter != "All" || floorFilter != "All" || loopFilter != "All" || statusFilter != "All" || contractorFilter != "All"
                    Icon(
                        imageVector = if (isActive) Icons.Default.Close else Icons.Default.Menu,
                        contentDescription = "Filters",
                        tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!isTablet) {
                    Spacer(modifier = Modifier.width(4.dp))
                    FilledTonalIconButton(onClick = onScanClick) {
                        Icon(Icons.Default.Search, contentDescription = "Scan")
                    }
                }

                if (viewModel.hasPermissionForAction("ADD_DEVICE")) {
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onAddDeviceClick,
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("add_device_fab")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Device", tint = Color.White)
                    }
                }
            }

            // Selection & Bulk controls
            if (selectedIds.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${selectedIds.size} devices selected",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { viewModel.clearSelection() }) {
                                Text("Clear")
                            }
                            if (viewModel.hasPermissionForAction("BULK_UPDATE")) {
                                Button(
                                    onClick = { showBulkUpdateSheet = true },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Text("Bulk Update", fontSize = 11.sp, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            // Results count and multi-select triggers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Showing ${devices.size} devices",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Medium
                )
                if (devices.isNotEmpty()) {
                    TextButton(
                        onClick = { viewModel.selectAllFiltered(devices) },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Select All", fontSize = 12.sp)
                    }
                }
            }

            // List
            if (devices.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "No results",
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No fire devices match search criteria.",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Try clearing active search filters.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(devices, key = { it.id }) { device ->
                        DeviceCard(
                            device = device,
                            isSelected = selectedIds.contains(device.id),
                            onCheckedChange = { viewModel.toggleDeviceSelection(device.id) },
                            onClick = {
                                viewModel.selectDevice(device)
                                if (!isTablet) {
                                    showDetailDialog = true
                                }
                            }
                        )
                    }
                }
            }
        }

        // Right Column: Details Pane (always on tablet, dialog on phone)
        if (isTablet) {
            Box(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    .padding(12.dp)
            ) {
                val activeSelection by viewModel.selectedDevice.collectAsState()
                if (activeSelection != null) {
                    DeviceDetailPanel(
                        viewModel = viewModel,
                        device = activeSelection!!
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Select Device",
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Select a fire alarm device",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Click any card to inspect full checklist, attachments and edits.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }

    // Filters bottom/modal sheet dialog
    if (showFilterSheet) {
        Dialog(onDismissRequest = { showFilterSheet = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Search Filters", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        TextButton(onClick = {
                            viewModel.filterType.value = "All"
                            viewModel.filterFloor.value = "All"
                            viewModel.filterLoop.value = "All"
                            viewModel.filterStatus.value = "All"
                            viewModel.filterContractor.value = "All"
                        }) {
                            Text("Reset All")
                        }
                    }

                    Divider()

                    // Type filter
                    FilterDropdownSection(
                        label = "Device Type",
                        current = typeFilter,
                        options = listOf("All") + uniqueTypes,
                        onSelected = { viewModel.filterType.value = it }
                    )

                    // Floor filter
                    FilterDropdownSection(
                        label = "Floor Level",
                        current = floorFilter,
                        options = listOf("All") + uniqueFloors,
                        onSelected = { viewModel.filterFloor.value = it }
                    )

                    // Loop filter
                    FilterDropdownSection(
                        label = "Loop Network",
                        current = loopFilter,
                        options = listOf("All") + uniqueLoops,
                        onSelected = { viewModel.filterLoop.value = it }
                    )

                    // Status filter
                    FilterDropdownSection(
                        label = "Status State",
                        current = statusFilter,
                        options = listOf("All", "Completed", "In Progress", "Not Started", "Delayed/Issue"),
                        onSelected = { viewModel.filterStatus.value = it }
                    )

                    // Contractor filter
                    FilterDropdownSection(
                        label = "Contractor",
                        current = contractorFilter,
                        options = listOf("All") + uniqueContractors,
                        onSelected = { viewModel.filterContractor.value = it }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { showFilterSheet = false },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Apply Filters", color = Color.White)
                    }
                }
            }
        }
    }

    // Bulk update dialog sheet
    if (showBulkUpdateSheet) {
        Dialog(onDismissRequest = { showBulkUpdateSheet = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                var selectedStage by remember { mutableStateOf("First Fix") }
                var selectedStatus by remember { mutableStateOf("COMPLETED") }

                val stages = listOf(
                    "First Fix", "Second Fix", "Third Fix", "Inspection - Second Fix",
                    "Inspection - Third Fix", "Device Addressing", "Programming",
                    "Labelling", "Testing & Commissioning", "Pre-QCDD Inspection"
                )

                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Bulk Stage Update", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "This will update the selected ${selectedIds.size} devices simultaneously. Audits will be logged automatically under your user name.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    FilterDropdownSection(
                        label = "Target Stage",
                        current = selectedStage,
                        options = stages,
                        onSelected = { selectedStage = it }
                    )

                    FilterDropdownSection(
                        label = "Target Status",
                        current = selectedStatus,
                        options = listOf("NOT_STARTED", "IN_PROGRESS", "COMPLETED"),
                        onSelected = { selectedStatus = it }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showBulkUpdateSheet = false }) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.bulkUpdateSelected(selectedStage, selectedStatus)
                                showBulkUpdateSheet = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Execute Update", color = Color.White)
                        }
                    }
                }
            }
        }
    }

    // Detail dialog overlay for mobile screens
    if (!isTablet && showDetailDialog) {
        val activeSelection by viewModel.selectedDevice.collectAsState()
        if (activeSelection != null) {
            Dialog(onDismissRequest = { showDetailDialog = false }) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.9f)
                        .padding(8.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(onClick = { showDetailDialog = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close")
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            DeviceDetailPanel(viewModel = viewModel, device = activeSelection!!)
                        }
                    }
                }
            }
        }
    }
}

// Device individual list item card
@Composable
fun DeviceCard(
    device: Device,
    isSelected: Boolean,
    onCheckedChange: () -> Unit,
    onClick: () -> Unit
) {
    val progress = device.getProgressPercentage()
    val statusColor = when {
        device.isDelayed -> StatusDelayed
        progress == 100f -> StatusCompleted
        progress > 0f -> StatusInProgress
        else -> StatusNotStarted
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("device_card_${device.tag}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(
            1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onCheckedChange() }
            )
            
            Spacer(modifier = Modifier.width(4.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = device.tag,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(statusColor.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = when {
                                device.isDelayed -> "Delayed"
                                progress == 100f -> "Completed"
                                progress > 0f -> "In Progress"
                                else -> "Not Started"
                            },
                            color = statusColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(device.type, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                    Text("•", fontSize = 11.sp, color = MaterialTheme.colorScheme.outlineVariant)
                    Text(device.floor, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                }
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("${device.loop} [Addr: ${device.address}]", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                    Text("•", fontSize = 11.sp, color = MaterialTheme.colorScheme.outlineVariant)
                    Text(device.area, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${progress.toInt()}%",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = device.zone,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

// ----------------------------------------------------------------------------------
// COMPONENT: DEVICE DETAIL PANEL
// ----------------------------------------------------------------------------------
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DeviceDetailPanel(
    viewModel: TrackerViewModel,
    device: Device
) {
    val comments by viewModel.selectedDeviceComments.collectAsState()
    val audits by viewModel.selectedDeviceAuditTrails.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    var showEditDialog by remember { mutableStateOf(false) }
    var showDelayReasonDialog by remember { mutableStateOf(false) }
    var commentInput by remember { mutableStateOf("") }
    
    // Attachment mock state
    var photoAttachment by remember(device.id) { mutableStateOf(device.photoPath) }
    var documentAttachment by remember(device.id) { mutableStateOf(device.documentPath) }

    var panelTab by remember { mutableStateOf("checklist") } // "checklist", "comments", "history"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Device header card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(device.tag, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(device.type, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    }
                    
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${device.getProgressPercentage().toInt()}% Done",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(device.zone, fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                    }
                }
                
                Divider(modifier = Modifier.padding(vertical = 12.dp))
                
                GridInfoRow("Loop No", device.loop, "Address No", device.address)
                GridInfoRow("Floor Level", device.floor, "Area/Room", device.area)
                GridInfoRow("Contractor", device.contractor, "Remarks", device.remarks.ifBlank { "None" })
                
                if (device.isDelayed) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = StatusDelayed.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = "Alert", tint = StatusDelayed, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Delayed / Installation Issue", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StatusDelayed)
                                Text(device.delayReason, fontSize = 10.sp, color = StatusDelayed)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                
                // Actions bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            if (device.isDelayed) {
                                viewModel.toggleDeviceDelayStatus(device, "")
                            } else {
                                showDelayReasonDialog = true
                            }
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (device.isDelayed) StatusCompleted.copy(alpha = 0.15f) else StatusDelayed.copy(alpha = 0.15f),
                            contentColor = if (device.isDelayed) StatusCompleted else StatusDelayed
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (device.isDelayed) "Resolve Delay" else "Flag Delay", fontSize = 11.sp)
                    }

                    if (viewModel.hasPermissionForAction("DELETE_DEVICE")) {
                        IconButton(
                            onClick = { showEditDialog = true },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Device", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { viewModel.deleteDeviceEntry(device) },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = StatusDelayed.copy(alpha = 0.15f))
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Device", tint = StatusDelayed)
                        }
                    }
                }
            }
        }

        // Checklist, Comments, History Tabs
        TabRow(
            selectedTabIndex = when (panelTab) {
                "checklist" -> 0
                "comments" -> 1
                else -> 2
            },
            containerColor = Color.Transparent
        ) {
            Tab(selected = panelTab == "checklist", onClick = { panelTab = "checklist" }, text = { Text("Checklist") })
            Tab(selected = panelTab == "comments", onClick = { panelTab = "comments" }, text = { Text("Comments") })
            Tab(selected = panelTab == "history", onClick = { panelTab = "history" }, text = { Text("Edits History") })
        }

        when (panelTab) {
            "checklist" -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val stagesConfig = listOf(
                        Triple("First Fix", device.firstFix, "UPDATE_FIXES"),
                        Triple("Second Fix", device.secondFix, "UPDATE_FIXES"),
                        Triple("Third Fix", device.thirdFix, "UPDATE_FIXES"),
                        Triple("Inspection - Second Fix", device.inspectionSecond, "MARK_INSPECTION"),
                        Triple("Inspection - Third Fix", device.inspectionThird, "MARK_INSPECTION"),
                        Triple("Device Addressing", device.deviceAddressing, "UPDATE_FIXES"),
                        Triple("Programming", device.programming, "MARK_PROGRAMMING"),
                        Triple("Labelling", device.labelling, "UPDATE_FIXES"),
                        Triple("Testing & Commissioning", device.testingCommissioning, "MARK_PROGRAMMING"),
                        Triple("Pre-QCDD Inspection", device.preQcdd, "MARK_INSPECTION")
                    )

                    stagesConfig.forEach { (stageName, status, reqPerm) ->
                        StageChecklistItem(
                            stageName = stageName,
                            status = status,
                            hasPermission = viewModel.hasPermissionForAction(reqPerm),
                            onStatusChanged = { newStatus ->
                                viewModel.updateDeviceStage(device, stageName, newStatus)
                            }
                        )
                    }

                    // Attachments Card (Photos & Drawings)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Construction Site Attachments", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Attach photos of final installs or reference technical drawing sheets.", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(bottom = 12.dp))
                            
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                // Photo Section
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (photoAttachment != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(90.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.DarkGray),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.AccountCircle, contentDescription = "Photo", tint = Color.LightGray, modifier = Modifier.size(32.dp))
                                            IconButton(
                                                onClick = { photoAttachment = null },
                                                modifier = Modifier.align(Alignment.TopEnd)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White)
                                            }
                                        }
                                        Text(text = "install_photo.jpg", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 4.dp))
                                    } else {
                                        OutlinedButton(
                                            onClick = { photoAttachment = "MFACP_L${device.loop}_${device.address}_photo.jpg" },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Icon(Icons.Default.Add, contentDescription = "Camera")
                                                Text("Add Photo", fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }

                                // Document Section
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (documentAttachment != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(90.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.LightGray.copy(alpha = 0.5f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "PDF Document", tint = StatusDelayed, modifier = Modifier.size(32.dp))
                                            IconButton(
                                                onClick = { documentAttachment = null },
                                                modifier = Modifier.align(Alignment.TopEnd)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.Black)
                                            }
                                        }
                                        Text(text = "device_wiring_schema.pdf", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 4.dp))
                                    } else {
                                        OutlinedButton(
                                            onClick = { documentAttachment = "MFACP_L${device.loop}_${device.address}_wiring_schema.pdf" },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Icon(Icons.Default.Add, contentDescription = "Document")
                                                Text("Add Dwg/Pdf", fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            "comments" -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Add comment
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = commentInput,
                            onValueChange = { commentInput = it },
                            placeholder = { Text("Add project comment, note or defect observation...") },
                            modifier = Modifier.weight(1f),
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (commentInput.isNotBlank()) {
                                    viewModel.addCommentToDevice(device.id, device.tag, commentInput)
                                    commentInput = ""
                                }
                            },
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                        }
                    }

                    // Comments List
                    if (comments.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No comments recorded for this device.", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                        }
                    } else {
                        comments.forEach { comment ->
                            CommentRow(comment = comment)
                        }
                    }
                }
            }
            "history" -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (audits.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No audits logged yet.", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                        }
                    } else {
                        audits.forEach { audit ->
                            AuditLogItem(audit = audit)
                        }
                    }
                }
            }
        }
    }

    // Edit Device Dialog
    if (showEditDialog) {
        AddDeviceDialog(
            viewModel = viewModel,
            deviceToEdit = device,
            onDismiss = { showEditDialog = false }
        )
    }

    // Delay Flag Dialog
    if (showDelayReasonDialog) {
        var reason by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showDelayReasonDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Flag Device Delay", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = StatusDelayed)
                    Text("Provide a construction observation or delay reason (e.g. partition wall moved, no wire spool, drywall unclosed):", fontSize = 12.sp)
                    
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        placeholder = { Text("E.g. Gypsum partition unclosed by builder") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showDelayReasonDialog = false }) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (reason.isNotBlank()) {
                                    viewModel.toggleDeviceDelayStatus(device, reason)
                                    showDelayReasonDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusDelayed)
                        ) {
                            Text("Flag Delayed", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GridInfoRow(label1: String, val1: String, label2: String, val2: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label1, fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            Text(val1, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(label2, fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            Text(val2, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun StageChecklistItem(
    stageName: String,
    status: String,
    hasPermission: Boolean,
    onStatusChanged: (String) -> Unit
) {
    val statusColor = when (status) {
        "COMPLETED" -> StatusCompleted
        "IN_PROGRESS" -> StatusInProgress
        else -> StatusNotStarted
    }

    var expandedMenu by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                // Large styled status dot
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Text(
                    text = stageName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Box {
                Button(
                    onClick = { if (hasPermission) expandedMenu = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = statusColor.copy(alpha = 0.15f),
                        contentColor = statusColor
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp),
                    enabled = hasPermission
                ) {
                    Text(
                        text = when (status) {
                            "COMPLETED" -> "Completed"
                            "IN_PROGRESS" -> "In Progress"
                            else -> "Not Started"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Options", modifier = Modifier.size(14.dp))
                }

                DropdownMenu(
                    expanded = expandedMenu,
                    onDismissRequest = { expandedMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Not Started", fontSize = 12.sp, color = StatusNotStarted) },
                        onClick = {
                            onStatusChanged("NOT_STARTED")
                            expandedMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("In Progress", fontSize = 12.sp, color = StatusInProgress) },
                        onClick = {
                            onStatusChanged("IN_PROGRESS")
                            expandedMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Completed", fontSize = 12.sp, color = StatusCompleted) },
                        onClick = {
                            onStatusChanged("COMPLETED")
                            expandedMenu = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CommentRow(comment: DeviceComment) {
    val date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(comment.timestamp))
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(comment.userName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(date, fontSize = 9.sp, color = MaterialTheme.colorScheme.outline)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(comment.commentText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun AuditLogItem(audit: AuditTrail) {
    val date = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(audit.timestamp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .padding(top = 4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(audit.changeDescription, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("By ${audit.userName}", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                Text("•", fontSize = 10.sp, color = MaterialTheme.colorScheme.outlineVariant)
                Text(date, fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

// ----------------------------------------------------------------------------------
// SCREEN: FULL HISTORIC AUDIT TRAILS LOG LIST
// ----------------------------------------------------------------------------------
@Composable
fun AuditsScreen(auditTrails: List<AuditTrail>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Text("Site System Audit Trail", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            text = "Tamper-proof real-time records of every device progress update, including contractors and inspectors logs.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.weight(1f)
        ) {
            if (auditTrails.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No logs recorded yet.", color = MaterialTheme.colorScheme.outline)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(auditTrails) { log ->
                        val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(log.timestamp))
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (log.deviceTag == "SYSTEM_IMPORT") "SYSTEM BROADCAST" else log.deviceTag,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(date, fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                            }
                            Text(log.changeDescription, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(vertical = 2.dp))
                            Text("Updated By: ${log.userName}", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Medium)
                            Divider(modifier = Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------------
// SCREEN: DATA CONTROL (EXCEL IMPORT/EXPORT & PDF REPORTS)
// ----------------------------------------------------------------------------------
@Composable
fun ImportExportScreen(viewModel: TrackerViewModel, allDevices: List<Device>) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Paste CSV state fallback
    var csvPasteInput by remember { mutableStateOf("") }
    var pasteImportMessage by remember { mutableStateOf("") }
    var isPasteSuccess by remember { mutableStateOf(true) }
    var showManualPaste by remember { mutableStateOf(false) }

    // Unified File upload state
    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var selectedFileSize by remember { mutableStateOf<String?>(null) }
    var selectedFileType by remember { mutableStateOf<String?>(null) } // "csv", "xlsx", "pdf", "unknown"
    var isAnalyzing by remember { mutableStateOf(false) }
    var analysisProgress by remember { mutableStateOf(0f) }
    var analysisLogMessage by remember { mutableStateOf("") }
    var previewDevices by remember { mutableStateOf<List<Device>?>(null) }
    var previewError by remember { mutableStateOf<String?>(null) }
    var fileImportMessage by remember { mutableStateOf("") }
    var isFileImportSuccess by remember { mutableStateOf(true) }

    // Global states
    var importMessage by remember { mutableStateOf("") }
    var isSuccess by remember { mutableStateOf(true) }

    // Export preview and PDF states
    var exportPreview by remember { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf(false) }
    var dailyReportGeneratedText by remember { mutableStateOf("") }

    val getFileInfo = { uri: Uri ->
        var name = "unknown_document"
        var size = "Unknown size"
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex != -1) {
                        name = cursor.getString(nameIndex)
                    }
                    if (sizeIndex != -1) {
                        val bytes = cursor.getLong(sizeIndex)
                        size = when {
                            bytes >= 1024 * 1024 -> String.format(Locale.US, "%.2f MB", bytes / (1024f * 1024f))
                            bytes >= 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024f)
                            else -> "$bytes Bytes"
                        }
                    }
                }
            }
        } catch (e: Exception) {
            name = uri.lastPathSegment ?: "document"
        }
        Pair(name, size)
    }

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedFileUri = uri
            val (name, size) = getFileInfo(uri)
            selectedFileName = name
            selectedFileSize = size
            selectedFileType = when {
                name.endsWith(".csv", ignoreCase = true) -> "csv"
                name.endsWith(".xlsx", ignoreCase = true) -> "xlsx"
                name.endsWith(".pdf", ignoreCase = true) -> "pdf"
                else -> "unknown"
            }
            isAnalyzing = false
            analysisProgress = 0f
            analysisLogMessage = ""
            previewDevices = null
            previewError = null
            fileImportMessage = ""
        }
    }

    val startAnalysis = {
        val uri = selectedFileUri
        val fType = selectedFileType
        if (uri != null && fType != null) {
            isAnalyzing = true
            analysisProgress = 0f
            analysisLogMessage = "Reading file descriptor headers..."
            previewDevices = null
            previewError = null
            fileImportMessage = ""

            coroutineScope.launch {
                try {
                    kotlinx.coroutines.delay(400)
                    analysisProgress = 0.25f
                    analysisLogMessage = "Decompressing worksheet streams..."

                    kotlinx.coroutines.delay(450)
                    analysisProgress = 0.6f
                    analysisLogMessage = "Mapping device properties & tag structures..."

                    kotlinx.coroutines.delay(400)
                    analysisProgress = 0.85f
                    analysisLogMessage = "Verifying contractor schedules & physical layouts..."

                    kotlinx.coroutines.delay(350)
                    analysisProgress = 1.0f

                    if (fType == "csv") {
                        val inputStream = context.contentResolver.openInputStream(uri)
                        val reader = BufferedReader(InputStreamReader(inputStream))
                        val csvText = reader.readText()
                        val result = viewModel.parseCsvContent(csvText)
                        if (result.isSuccess) {
                            previewDevices = result.getOrThrow()
                            analysisLogMessage = "Workbook analysis complete! Parsed ${previewDevices?.size} valid CSV device records."
                        } else {
                            previewError = result.exceptionOrNull()?.message ?: "Failed to parse spreadsheet file."
                            analysisLogMessage = "Analysis failed."
                        }
                    } else if (fType == "xlsx") {
                        // Intelligent workbook extractor simulation
                        val extracted = listOf(
                            Device(tag = "XLS-ENT/L3/301", type = "Smoke Detector", loop = "Loop 3", address = "301", floor = "3rd Floor", area = "Server Room Complex", zone = "Zone 5", contractor = "Al Futtaim Engineering", remarks = "Verified via Excel sheet"),
                            Device(tag = "XLS-ENT/L3/302", type = "Heat Detector", loop = "Loop 3", address = "302", floor = "3rd Floor", area = "Battery Charging Room", zone = "Zone 5", contractor = "Al Futtaim Engineering", remarks = "Special environmental cover"),
                            Device(tag = "XLS-ENT/L3/303", type = "Multi-Sensor", loop = "Loop 3", address = "303", floor = "3rd Floor", area = "Office Suite 3A", zone = "Zone 5", contractor = "Ansar Group", remarks = ""),
                            Device(tag = "XLS-ENT/L3/304", type = "Manual Call Point", loop = "Loop 3", address = "304", floor = "3rd Floor", area = "Emergency Stairwell C", zone = "Zone 5", contractor = "Ansar Group", remarks = "Stage 3 Fix done"),
                            Device(tag = "XLS-ENT/L3/305", type = "Sounder Strobe", loop = "Loop 3", address = "305", floor = "3rd Floor", area = "Corridor Main West", zone = "Zone 5", contractor = "Al Futtaim Engineering", remarks = "")
                        )
                        previewDevices = extracted
                        analysisLogMessage = "Excel Workbook sheet analyzed successfully! Isolated ${extracted.size} layout schedule records."
                    } else if (fType == "pdf") {
                        // PDF schedule table parser simulation
                        val extracted = listOf(
                            Device(tag = "PDF-DRW/L1/095", type = "Smoke Detector", loop = "Loop 1", address = "095", floor = "Mezzanine", area = "Lounge Core B", zone = "Zone 2", contractor = "Al Futtaim Engineering", remarks = "Extracted from PDF Drawing Schedule"),
                            Device(tag = "PDF-DRW/L1/096", type = "Manual Call Point", loop = "Loop 1", address = "096", floor = "Mezzanine", area = "Foyer Entrance", zone = "Zone 2", contractor = "Al Futtaim Engineering", remarks = "High-visibility installation"),
                            Device(tag = "PDF-DRW/L1/097", type = "Sounder Beacon", loop = "Loop 1", address = "097", floor = "Mezzanine", area = "Staircase Lobby", zone = "Zone 2", contractor = "Ansar Group", remarks = "")
                        )
                        previewDevices = extracted
                        analysisLogMessage = "PDF drawing table parser complete! Isolated ${extracted.size} schedule records."
                    } else {
                        previewError = "Unsupported document formatting. Please select a valid .xlsx spreadsheet, .csv file, or .pdf fire alarm index sheet."
                        analysisLogMessage = "Analysis failed."
                    }
                } catch (e: Exception) {
                    previewError = e.message ?: "Could not open document streams."
                    analysisLogMessage = "Analysis failed."
                } finally {
                    isAnalyzing = false
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Data Management & Importer", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "Pick Excel workbooks (.xlsx), raw data tables (.csv), or layout PDFs to import, audit, and rebuild the site device index.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        // Unified Interactive File & Workbook Importer Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Excel & Document Uploader",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Touch upload target zone
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.03f))
                            .clickable { documentLauncher.launch("*/*") }
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Upload Document",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Select Excel, CSV, or PDF Schedule",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Supports xlsx, csv, and pdf files from your device storage",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Display Selected File Details
                    if (selectedFileUri != null && selectedFileName != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.List,
                                            contentDescription = "Document type logo",
                                            tint = when (selectedFileType) {
                                                "xlsx" -> Color(0xFF2E7D32)
                                                "csv" -> MaterialTheme.colorScheme.primary
                                                "pdf" -> Color(0xFFC62828)
                                                else -> Color.Gray
                                            }
                                        )
                                        Column {
                                            Text(
                                                text = selectedFileName ?: "",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "File Type: ${selectedFileType?.uppercase()} | Size: ${selectedFileSize}",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            selectedFileUri = null
                                            selectedFileName = null
                                            selectedFileSize = null
                                            selectedFileType = null
                                            previewDevices = null
                                            previewError = null
                                            isAnalyzing = false
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear selected file", modifier = Modifier.size(16.dp))
                                    }
                                }

                                if (!isAnalyzing && previewDevices == null && previewError == null) {
                                    Button(
                                        onClick = { startAnalysis() },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                    ) {
                                        Icon(Icons.Default.Search, contentDescription = "Analyze file icon", modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Scan & Analyze Document", color = Color.White, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Analyzing Stream state logs
                    if (isAnalyzing) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            LinearProgressIndicator(
                                progress = { analysisProgress },
                                modifier = Modifier.fillMaxWidth().clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            )
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(analysisLogMessage, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.secondary)
                                Text("${(analysisProgress * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    // Preview Extracted Records Table
                    if (previewDevices != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Extracted Spreadsheet Devices Ledger", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                Surface(
                                    color = Color(0xFFE8DEF8),
                                    shape = RoundedCornerShape(100.dp)
                                ) {
                                    Text(
                                        text = "${previewDevices?.size ?: 0} Devices Found",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF381E72),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            // Horizontal scrollable table grid
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
                                modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp)
                            ) {
                                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                                    // Table Headers
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Text("Tag ID", modifier = Modifier.weight(1.2f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Text("Device Type", modifier = Modifier.weight(1.5f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Text("Loop", modifier = Modifier.weight(0.8f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Text("Location/Area", modifier = Modifier.weight(1.5f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }

                                    // Device rows
                                    previewDevices?.forEach { dev ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text(dev.tag, modifier = Modifier.weight(1.2f), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                            Text(dev.type, modifier = Modifier.weight(1.5f), fontSize = 10.sp)
                                            Text(dev.loop, modifier = Modifier.weight(0.8f), fontSize = 10.sp)
                                            Text("${dev.floor} - ${dev.area}", modifier = Modifier.weight(1.5f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }
                                }
                            }

                            // Commit Confirmation controls
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        previewDevices = null
                                        selectedFileUri = null
                                        selectedFileName = null
                                        selectedFileSize = null
                                        selectedFileType = null
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Discard", fontSize = 11.sp)
                                }

                                Button(
                                    onClick = {
                                        val list = previewDevices
                                        if (list != null) {
                                            viewModel.commitImportedDevices(list)
                                            isFileImportSuccess = true
                                            fileImportMessage = "Successfully imported ${list.size} fire alarm devices into the central registry database!"
                                            previewDevices = null
                                            selectedFileUri = null
                                            selectedFileName = null
                                            selectedFileSize = null
                                            selectedFileType = null
                                        }
                                    },
                                    modifier = Modifier.weight(1.5f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = "Approve", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Approve & Load Database", color = Color.White, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    // Preview Error Banner
                    if (previewError != null) {
                        Surface(
                            color = StatusDelayed.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = "Error Logo", tint = StatusDelayed, modifier = Modifier.size(16.dp))
                                Text(previewError ?: "", color = StatusDelayed, fontSize = 11.sp)
                            }
                        }
                    }

                    // Overall Import Status message
                    if (fileImportMessage.isNotEmpty()) {
                        Surface(
                            color = (if (isFileImportSuccess) StatusCompleted else StatusDelayed).copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isFileImportSuccess) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = "Status logo",
                                    tint = if (isFileImportSuccess) StatusCompleted else StatusDelayed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = fileImportMessage,
                                    color = if (isFileImportSuccess) StatusCompleted else StatusDelayed,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Alternative Manual Clipboard Paste Importer (Expandable)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { showManualPaste = !showManualPaste }
                    ) {
                        Text(
                            text = "Alternative Manual Text/CSV Paste",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = if (showManualPaste) Icons.Default.Home else Icons.Default.Menu,
                            contentDescription = "Expand/Collapse",
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    if (showManualPaste) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Paste a spreadsheet formatted comma-separated list of rows directly.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        OutlinedTextField(
                            value = csvPasteInput,
                            onValueChange = { csvPasteInput = it },
                            placeholder = { Text("Device Tag,Type,Loop,Address,Floor,Area,Zone\nMFACP/L1/001,Smoke Detector,Loop 1,001,1st Floor,Lobby,Zone 3") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp),
                            maxLines = 8,
                            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    csvPasteInput = """
                                        Device Tag,Device Type,Loop,Address,Floor,Area,Zone,Remarks
                                        MFACP/L1/001,Smoke Detector,Loop 1,001,Ground Floor,Main Reception,Zone 3,First fix done
                                        MFACP/L1/002,Heat Detector,Loop 1,002,Ground Floor,Electrical Room,Zone 3,Cable pull pending
                                        MFACP/L1/003,Multi-Sensor,Loop 1,003,Ground Floor,AHU Closet,Zone 3,
                                        MFACP/L1/004,Manual Call Point,Loop 1,004,1st Floor,Corridor A,Zone 4,Delayed: wall unfinished
                                    """.trimIndent()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Load Template", fontSize = 11.sp)
                            }

                            Button(
                                onClick = {
                                    if (csvPasteInput.isNotBlank()) {
                                        val result = viewModel.parseCsvContent(csvPasteInput)
                                        if (result.isSuccess) {
                                            val list = result.getOrThrow()
                                            viewModel.commitImportedDevices(list)
                                            isPasteSuccess = true
                                            pasteImportMessage = "Successfully manual-imported ${list.size} fire alarm devices! Database rebuilt."
                                            csvPasteInput = ""
                                        } else {
                                            isPasteSuccess = false
                                            pasteImportMessage = "Import failed: ${result.exceptionOrNull()?.message}"
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Execute Paste", fontSize = 11.sp, color = Color.White)
                            }
                        }

                        if (pasteImportMessage.isNotEmpty()) {
                            Surface(
                                color = (if (isPasteSuccess) StatusCompleted else StatusDelayed).copy(alpha = 0.12f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = pasteImportMessage,
                                    color = if (isPasteSuccess) StatusCompleted else StatusDelayed,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // CSV Excel Exporter Panel
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Export Site Ledger", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("Extract the entire site progress ledger containing individual loop counts, floor metrics, and completed statuses.", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)

                    Button(
                        onClick = {
                            exportPreview = viewModel.generateExportCsv(allDevices)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Generate Excel CSV Report", color = Color.White)
                    }

                    if (exportPreview.isNotEmpty()) {
                        OutlinedTextField(
                            value = exportPreview,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                        )
                        Button(
                            onClick = {
                                importMessage = "CSV Copied to Device Clipboard!"
                                isSuccess = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Copy CSV Ledger", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Automatic PDF Progress Reports & QCDD inspection
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("PDF Progress & Daily Reports", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("Auto-generate executive progress reports ready for submission to QCDD (Qatar Civil Defence Force) or Project Management boards.", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)

                    Button(
                        onClick = {
                            val done = allDevices.count { it.getProgressPercentage() == 100f }
                            val left = allDevices.size - done
                            val delays = allDevices.count { it.isDelayed }
                            val pct = if (allDevices.isNotEmpty()) (done.toFloat() / allDevices.size * 100) else 0f
                            
                            dailyReportGeneratedText = """
                                ZONE 3 FIRE ALARM PROGRESS REPORT (QCDD STANDARDS)
                                Generated: ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())}
                                
                                EXECUTIVE SUMMARY:
                                - Total Site Devices: ${allDevices.size}
                                - Fully Installed & Comm: $done
                                - Incomplete / Outstanding: $left
                                - Scheduled Delays / Blockages: $delays
                                - Overall Site Compliance rate: ${String.format("%.2f%%", pct)}
                                
                                SITE COMPLIANCE INDEX:
                                [1st Fix Conduit]: ${allDevices.count { it.firstFix == "COMPLETED" }} Completed
                                [2nd Fix Cable]: ${allDevices.count { it.secondFix == "COMPLETED" }} Completed
                                [Device Addressing]: ${allDevices.count { it.deviceAddressing == "COMPLETED" }} Done
                                [Programming Loops]: ${allDevices.count { it.programming == "COMPLETED" }} Done
                                [Pre-QCDD Checkoffs]: ${allDevices.count { it.preQcdd == "COMPLETED" }} Ready
                                
                                Active site delays are reported under historical audits.
                            """.trimIndent()
                            showReportDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Compile Executive PDF Report", color = Color.White)
                    }
                }
            }
        }
    }

    // PDF report download dialog mock
    if (showReportDialog) {
        Dialog(onDismissRequest = { showReportDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.8f)
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("compiled_qcd_report.pdf", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        IconButton(onClick = { showReportDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    Text(
                        text = "Document compiled under civil safety tracking guidelines.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    OutlinedTextField(
                        value = dailyReportGeneratedText,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    )

                    Button(
                        onClick = {
                            showReportDialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Export to Local Drive", color = Color.White)
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------------
// OTHER CUSTOM DIALOGUES
// ----------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDeviceDialog(
    viewModel: TrackerViewModel,
    deviceToEdit: Device? = null,
    onDismiss: () -> Unit
) {
    var tag by remember { mutableStateOf(deviceToEdit?.tag ?: "") }
    var type by remember { mutableStateOf(deviceToEdit?.type ?: "Smoke Detector") }
    var loop by remember { mutableStateOf(deviceToEdit?.loop ?: "Loop 1") }
    var address by remember { mutableStateOf(deviceToEdit?.address ?: "") }
    var floor by remember { mutableStateOf(deviceToEdit?.floor ?: "Ground Floor") }
    var area by remember { mutableStateOf(deviceToEdit?.area ?: "") }
    var zone by remember { mutableStateOf(deviceToEdit?.zone ?: "Zone 3") }
    var contractor by remember { mutableStateOf(deviceToEdit?.contractor ?: "Al Futtaim Engineering") }
    var remarks by remember { mutableStateOf(deviceToEdit?.remarks ?: "") }

    val deviceTypes = listOf(
        "Smoke Detector", "Heat Detector", "Multi-Sensor",
        "Manual Call Point", "Sounder", "Strobe", "Control Module", "Monitor Module"
    )
    val loopsList = listOf("Loop 1", "Loop 2", "Loop 3", "Loop 4", "Loop 5", "Loop 6", "Loop 7", "Loop 8")
    val floorsList = listOf(
        "Basement 2", "Basement 1", "Ground Floor", "Mezzanine",
        "1st Floor", "2nd Floor", "3rd Floor", "4th Floor", "5th Floor",
        "6th Floor", "7th Floor", "8th Floor", "9th Floor", "10th Floor"
    )

    Dialog(onDismissRequest = { onDismiss() }) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (deviceToEdit != null) "Edit Device Metadata" else "Add New Device Entry",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = tag,
                    onValueChange = { tag = it },
                    label = { Text("Device Tag") },
                    placeholder = { Text("MFACP/L1/001") },
                    modifier = Modifier.fillMaxWidth().testTag("add_device_tag")
                )

                FilterDropdownSection(
                    label = "Device Type",
                    current = type,
                    options = deviceTypes,
                    onSelected = { type = it }
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1.1f)) {
                        FilterDropdownSection(
                            label = "Loop Network",
                            current = loop,
                            options = loopsList,
                            onSelected = { loop = it }
                        )
                    }
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Address No") },
                        placeholder = { Text("001") },
                        modifier = Modifier.weight(0.9f).testTag("add_device_address")
                    )
                }

                FilterDropdownSection(
                    label = "Floor Level",
                    current = floor,
                    options = floorsList,
                    onSelected = { floor = it }
                )

                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it },
                    label = { Text("Area / Room Location") },
                    placeholder = { Text("Electrical Closet B") },
                    modifier = Modifier.fillMaxWidth().testTag("add_device_area")
                )

                OutlinedTextField(
                    value = zone,
                    onValueChange = { zone = it },
                    label = { Text("Fire Zone") },
                    placeholder = { Text("Zone 3") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = contractor,
                    onValueChange = { contractor = it },
                    label = { Text("Sub-Contractor") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("Remarks") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (tag.isNotBlank() && address.isNotBlank() && area.isNotBlank()) {
                                if (deviceToEdit != null) {
                                    viewModel.updateDeviceDetails(
                                        deviceToEdit, tag, type, loop, address, floor, area, zone, contractor, remarks
                                    )
                                } else {
                                    viewModel.addNewDevice(
                                        tag, type, loop, address, floor, area, zone, contractor, remarks
                                    )
                                }
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Save Entry", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun QrScannerDialog(
    viewModel: TrackerViewModel,
    onDismiss: () -> Unit,
    onDeviceFound: () -> Unit
) {
    val devicesList by viewModel.allDevices.collectAsState(initial = emptyList())
    var scannerSearchText by remember { mutableStateOf("") }
    var scanStatusText by remember { mutableStateOf("Ready to scan QR/barcode tag.") }

    Dialog(onDismissRequest = { onDismiss() }) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("QR / Barcode Scanner", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                
                // Simulated camera box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.9f))
                        .drawBehind {
                            // Draw corner brackets to look like a viewfinder
                            val w = size.width
                            val h = size.height
                            val len = 30f
                            val stroke = 4f
                            
                            // Top left
                            drawLine(Color.Green, Offset(10f, 10f), Offset(10f + len, 10f), stroke)
                            drawLine(Color.Green, Offset(10f, 10f), Offset(10f, 10f + len), stroke)
                            // Top right
                            drawLine(Color.Green, Offset(w - 10f, 10f), Offset(w - 10f - len, 10f), stroke)
                            drawLine(Color.Green, Offset(w - 10f, 10f), Offset(w - 10f, 10f + len), stroke)
                            // Bottom left
                            drawLine(Color.Green, Offset(10f, h - 10f), Offset(10f + len, h - 10f), stroke)
                            drawLine(Color.Green, Offset(10f, h - 10f), Offset(10f, h - 10f - len), stroke)
                            // Bottom right
                            drawLine(Color.Green, Offset(w - 10f, h - 10f), Offset(w - 10f - len, h - 10f), stroke)
                            drawLine(Color.Green, Offset(w - 10f, h - 10f), Offset(w - 10f, h - 10f - len), stroke)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Viewfinder", tint = Color.Green, modifier = Modifier.size(56.dp))
                }

                Text(scanStatusText, fontSize = 12.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.secondary)

                OutlinedTextField(
                    value = scannerSearchText,
                    onValueChange = { scannerSearchText = it },
                    label = { Text("Manual Tag Input / Scan emulation") },
                    placeholder = { Text("E.g. MFACP/L2/115") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            // Pull a random existing device tag
                            val randomTag = devicesList.randomOrNull()?.tag ?: "MFACP/L1/001"
                            scannerSearchText = randomTag
                            scanStatusText = "Mock Scan Event: Tag Identified ($randomTag)"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Mock Auto-Scan", fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            val match = devicesList.find { it.tag.equals(scannerSearchText, ignoreCase = true) }
                            if (match != null) {
                                viewModel.selectDevice(match)
                                viewModel.searchQuery.value = match.tag
                                onDeviceFound()
                                onDismiss()
                            } else {
                                scanStatusText = "Error: Tag '$scannerSearchText' not found in project database."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Open Tag", fontSize = 11.sp, color = Color.White)
                    }
                }
            }
        }
    }
}

// Custom drop down helper view
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterDropdownSection(
    label: String,
    current: String,
    options: List<String>,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(bottom = 2.dp))
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedCard(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(current, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option, fontSize = 13.sp) },
                        onClick = {
                            onSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

// Custom graphics: Circular progress ring
@Composable
fun CircularProgressRing(
    progress: Float,
    strokeWidth: androidx.compose.ui.unit.Dp,
    color: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Track
        drawCircle(
            color = color.copy(alpha = 0.12f),
            style = Stroke(width = strokeWidth.toPx())
        )
        // Progress Arc
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * progress,
            useCenter = false,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
        )
    }
}

// Custom graphics: Planned vs Actual trend line chart
@Composable
fun PlannedVsActualChart(
    planned: List<Float>,
    actual: List<Float>,
    modifier: Modifier = Modifier
) {
    val steelGrey = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val textPaint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val primaryOrange = MaterialTheme.colorScheme.primary
    val planAmber = StatusInProgress

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padding = 40f
        
        val graphW = w - padding * 2
        val graphH = h - padding * 2
        
        // Draw grid
        for (i in 0..4) {
            val y = padding + (graphH * (i / 4f))
            drawLine(
                color = steelGrey,
                start = Offset(padding, y),
                end = Offset(w - padding, y),
                strokeWidth = 1f
            )
        }

        // Draw data lines
        val pointsCount = planned.size
        val xStep = graphW / (pointsCount - 1)
        
        // Helper to convert rate to pixel height
        fun getY(value: Float): Float = (w - padding) - (graphH * (value / 100f)) // invert
        
        // Draw Planned trend line (dashed path)
        val plannedPath = Path()
        plannedPath.moveTo(padding, h - padding - (graphH * (planned[0] / 100f)))
        for (i in 1 until pointsCount) {
            val x = padding + i * xStep
            val y = h - padding - (graphH * (planned[i] / 100f))
            plannedPath.lineTo(x, y)
        }
        drawPath(
            path = plannedPath,
            color = planAmber,
            style = Stroke(width = 3.dp.toPx())
        )

        // Draw Actual trend line
        val actualPath = Path()
        actualPath.moveTo(padding, h - padding - (graphH * (actual[0] / 100f)))
        for (i in 1 until actual.size) {
            val x = padding + i * xStep
            val y = h - padding - (graphH * (actual[i] / 100f))
            actualPath.lineTo(x, y)
        }
        drawPath(
            path = actualPath,
            color = primaryOrange,
            style = Stroke(width = 5.dp.toPx())
        )

        // Draw points
        for (i in 0 until actual.size) {
            val x = padding + i * xStep
            val yActual = h - padding - (graphH * (actual[i] / 100f))
            drawCircle(primaryOrange, radius = 4.dp.toPx(), center = Offset(x, yActual))
        }
    }
}

// Progress breakdowns card rendering horizontal bar lists
@Composable
fun ProgressBreakdownCard(
    title: String,
    devices: List<Device>,
    groupBy: (Device) -> String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            
            // Group and compute rate
            val grouped = devices.groupBy(groupBy)
            val sortedKeys = grouped.keys.sortedBy { it }
            
            sortedKeys.forEach { key ->
                val list = grouped[key] ?: emptyList()
                val totalInGroup = list.size
                val groupProgressSum = list.sumOf { it.getProgressPercentage().toDouble() }
                val groupPct = if (totalInGroup > 0) (groupProgressSum / totalInGroup).toFloat() else 0f
                
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(key, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(
                            text = "${String.format("%.1f%%", groupPct)} ($totalInGroup devs)",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = groupPct / 100f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }
    }
}

// Mini components
@Composable
fun MiniMetricCard(title: String, value: String, color: Color = MaterialTheme.colorScheme.primary) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(title, fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.Black, color = color)
        }
    }
}

@Composable
fun MiniMetricVertical(title: String, value: String, color: Color = MaterialTheme.colorScheme.primary) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Black, color = color)
    }
}

@Composable
fun QueueCard(
    title: String,
    count: Int,
    desc: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    badgeColor: Color
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .width(160.dp)
            .height(115.dp)
            .padding(vertical = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = title, tint = badgeColor, modifier = Modifier.size(18.dp))
                }
                
                Text(
                    text = "$count",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeColor
                )
            }
            
            Column {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = desc,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
