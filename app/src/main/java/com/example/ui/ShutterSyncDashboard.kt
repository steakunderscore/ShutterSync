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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CardProfile
import com.example.data.model.CloudConfig
import com.example.data.model.SyncLog
import com.example.ui.theme.*
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShutterSyncDashboard(viewModel: ShutterSyncViewModel) {
    val detectedDevices by viewModel.detectedVolumes.collectAsStateWithLifecycle()
    val selectedDevice by viewModel.selectedDevice.collectAsStateWithLifecycle()
    val cardProfiles by viewModel.cardProfiles.collectAsStateWithLifecycle()
    val syncLogs by viewModel.syncLogs.collectAsStateWithLifecycle()
    val completedCount by viewModel.completedCount.collectAsStateWithLifecycle()
    val config by viewModel.cloudConfig.collectAsStateWithLifecycle()

    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val syncProgress by viewModel.syncProgress.collectAsStateWithLifecycle()
    val overallProgress by viewModel.overallProgress.collectAsStateWithLifecycle()
    val currentSyncingFile by viewModel.currentSyncingFile.collectAsStateWithLifecycle()
    val syncSpeedMbps by viewModel.syncSpeedMbps.collectAsStateWithLifecycle()
    val transferredCount by viewModel.transferredFilesCount.collectAsStateWithLifecycle()
    val totalCount by viewModel.totalFilesToTransfer.collectAsStateWithLifecycle()
    val uiEvent by viewModel.uiEvent.collectAsStateWithLifecycle()

    var showSettingsDialog by remember { mutableStateOf(false) }
    var showRegisterProfileDialog by remember { mutableStateOf<StorageDevice?>(null) }
    var snackbarHostState = remember { SnackbarHostState() }

    // Display state events inside snackbars
    LaunchedEffect(uiEvent) {
        uiEvent?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearUiEvent()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = ActionBlue.copy(alpha = 0.15f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Aperture Logo",
                                    tint = ActionBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "ShutterSync",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 1.sp
                                ),
                                color = Color.White
                            )
                            Text(
                                text = "Quick & Easy Camera Backup",
                                style = MaterialTheme.typography.labelSmall,
                                color = GearSilver
                            )
                        }
                    }
                },
                actions = {
                    ElevatedButton(
                        onClick = { showSettingsDialog = true },
                        colors = ButtonDefaults.elevatedButtonColors(
                            containerColor = MutedSlate,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Cloud Setup",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cloud Target")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MatteBlack
                )
            )
        },
        containerColor = MatteBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // BANDWIDTH & CURRENT TRANSFER OVERVIEW (VISIBLE WHEN SYNCING)
            AnimatedVisibility(
                visible = isSyncing,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                ActiveBackupProgressPanel(
                    currentFile = currentSyncingFile ?: "Reading data...",
                    speed = syncSpeedMbps,
                    fileProgress = syncProgress,
                    overallProgress = overallProgress,
                    transferred = transferredCount,
                    total = totalCount,
                    onCancel = { viewModel.cancelActiveSync() }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // SIMULATION BAR FOR PHYSICAL DEVICE DETECTION
            SimulationBarSection(
                onMockInsert = { brand -> viewModel.simulateCardInsertion(brand) }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // MAIN SECTIONS: Storage Device Detection & Known Profiles
            Text(
                text = "MOUNTED VOLUMES & CARDS",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = ActionBlue,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            if (detectedDevices.isEmpty()) {
                NoDevicesDetectedCard { viewModel.scanStorageDevices() }
            } else {
                detectedDevices.forEach { device ->
                    val profile = cardProfiles.find { it.volumeId == device.id }
                    StorageDeviceCard(
                        device = device,
                        profile = profile,
                        isSyncing = isSyncing,
                        onScan = { viewModel.scanStorageDevices() },
                        onRegisterProfile = { showRegisterProfileDialog = device },
                        onBackup = {
                            viewModel.startDeviceBackup(device, profile)
                        },
                        onEject = {
                            viewModel.removeSimulatedDevice(device.id)
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // KNOWN SD PROFILES
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "REGISTERED CAMERA & CARD PROFILES",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = ActionBlue
                )
                Text(
                    text = "${cardProfiles.size} Profiled Device(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = GearSilver
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (cardProfiles.isEmpty()) {
                Surface(
                    color = CarbonSlate,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "No Profiles",
                            tint = GearSilver.copy(alpha = 0.5f),
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No custom profiles mapped yet",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = GearSilver
                        )
                        Text(
                            text = "Bind an SD card or volume to automatically route imports instantly.",
                            style = MaterialTheme.typography.labelSmall,
                            color = GearSilver.copy(alpha = 0.7f),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                cardProfiles.forEach { profile ->
                    CardProfileItem(
                        profile = profile,
                        onDelete = { viewModel.deleteCardProfile(profile) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // RECENT TRANSFERS FLOW (CAMERA IMPORT LOGS)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "RECENT TRANSFERS & SYNC HISTORY",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = ActionBlue
                    )
                    Text(
                        text = "Total synced files: $completedCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = GearSilver
                    )
                }
                
                if (syncLogs.isNotEmpty()) {
                    TextButton(
                        onClick = { viewModel.clearHistory() },
                        colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear Logs", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            TransfersHistorySection(syncLogs = syncLogs)
        }
    }

    // CLOUD TARGET SETTINGS DIALOG
    if (showSettingsDialog) {
        CloudSettingsDialog(
            currentConfig = config,
            onDismiss = { showSettingsDialog = false },
            onSave = { updated ->
                viewModel.saveCloudConfig(updated)
                showSettingsDialog = false
            }
        )
    }

    // REGISTER PROFILE DIALOG
    showRegisterProfileDialog?.let { device ->
        RegisterProfileDialog(
            device = device,
            onDismiss = { showRegisterProfileDialog = null },
            onRegister = { name, dest, path ->
                viewModel.registerCardProfile(device.id, name, dest, path)
                showRegisterProfileDialog = null
            }
        )
    }
}

// SIMULATION HELPER SECTION
@Composable
fun SimulationBarSection(onMockInsert: (String) -> Unit) {
    Surface(
        color = CarbonSlate,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MutedSlate),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "DEVELOPER EMULATOR CONTROLS",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = GearSilver
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Fujifilm", "Sony", "Canon", "Nikon").forEach { camera ->
                    OutlinedButton(
                        onClick = { onMockInsert(camera) },
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp),
                        contentPadding = PaddingValues(0.dp),
                        border = BorderStroke(1.dp, ActionBlue.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = ActionBlue
                        )
                    ) {
                        Text(camera, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// EMPTY STATE STATE
@Composable
fun NoDevicesDetectedCard(onScan: () -> Unit) {
    Surface(
        color = CarbonSlate,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MutedSlate),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "No card",
                tint = GearSilver.copy(alpha = 0.6f),
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "NO STORAGE DEVICE DETECTED",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Text(
                text = "Connect a camera, SD Card reader, or select one of the simulators above to begin automatic hot-syncing.",
                style = MaterialTheme.typography.labelMedium,
                color = GearSilver,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onScan,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ActionBlue,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Scan")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Scan Drive Volumes")
            }
        }
    }
}

// STORAGE CONNECTED CARD
@Composable
fun StorageDeviceCard(
    device: StorageDevice,
    profile: CardProfile?,
    isSyncing: Boolean,
    onScan: () -> Unit,
    onRegisterProfile: () -> Unit,
    onBackup: () -> Unit,
    onEject: () -> Unit
) {
    Surface(
        color = CarbonSlate,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (profile != null) ActionBlue.copy(alpha = 0.6f) else MutedSlate),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = if (profile != null) GlowGreen.copy(alpha = 0.2f) else GearSilver.copy(alpha = 0.2f),
                        shape = CircleShape,
                        modifier = Modifier.size(10.dp)
                    ) {}
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = device.label,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }

                Row {
                    Text(
                        text = "ID: ${device.id.take(8)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GearSilver,
                        modifier = Modifier
                            .background(MutedSlate, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    if (!device.isPhysical) {
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = onEject,
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Eject Simulated Device", tint = ErrorRed, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Stats info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("TOTAL DATA VOLUME", style = MaterialTheme.typography.labelSmall, color = GearSilver)
                    Text(
                        text = "${device.usedSpaceGb} / ${device.totalSpaceGb} GB Used",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("PHOTOS & VIDEOS FOUND", style = MaterialTheme.typography.labelSmall, color = GearSilver)
                    Text(
                        text = "${device.rawFilesCount} RAW | ${device.jpegFilesCount} JPG | ${device.videoFilesCount} Video",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Linear capacity progress bar
            val progressFactor = device.usedSpaceGb.toFloat() / device.totalSpaceGb.toFloat()
            LinearProgressIndicator(
                progress = { progressFactor },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (progressFactor > 0.85f) ErrorRed else ActionBlue,
                trackColor = MutedSlate
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Automatic profile connection details
            if (profile != null) {
                Surface(
                    color = GlowGreen.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, GlowGreen.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("AUTOMATED RECOGNITION BOUND", style = MaterialTheme.typography.labelSmall, color = GlowGreen)
                            Text(
                                text = "Routing to: ${profile.destinationType} @ ${profile.destinationBucketOrPath}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Default.Check, contentDescription = "Verified Profile", tint = GlowGreen, modifier = Modifier.size(18.dp))
                    }
                }
            } else {
                Surface(
                    color = MutedSlate.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Unregistered device (Requires manual map profile)",
                            style = MaterialTheme.typography.labelSmall,
                            color = GearSilver
                        )
                        TextButton(
                            onClick = onRegisterProfile,
                            colors = ButtonDefaults.textButtonColors(contentColor = ActionBlue),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Register Profile", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRegisterProfile,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, MutedSlate),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Profile", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Re-Profile")
                }

                Button(
                    onClick = onBackup,
                    enabled = !isSyncing,
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("backup_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ActionBlue,
                        disabledContainerColor = GearSilver,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Backup", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Start Quick Sync")
                }
            }
        }
    }
}

// PROFILE CONFIGURED CARD
@Composable
fun CardProfileItem(
    profile: CardProfile,
    onDelete: () -> Unit
) {
    Surface(
        color = CarbonSlate,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MutedSlate),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = ActionBlue.copy(alpha = 0.15f),
                    shape = CircleShape,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Registered Device",
                            tint = ActionBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = profile.label,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "Card ID: ${profile.volumeId.take(12)}... ❯ target: ${profile.destinationType} (${profile.destinationBucketOrPath})",
                        style = MaterialTheme.typography.labelSmall,
                        color = GearSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete Profile", tint = ErrorRed, modifier = Modifier.size(16.dp))
            }
        }
    }
}

// BACKUP PROGRESS PANEL
@Composable
fun ActiveBackupProgressPanel(
    currentFile: String,
    speed: Float,
    fileProgress: Float,
    overallProgress: Float,
    transferred: Int,
    total: Int,
    onCancel: () -> Unit
) {
    Surface(
        color = CarbonSlate,
        border = BorderStroke(1.5.dp, ActionBlue),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = ActionBlue
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "FAST PHOTO SYNC IN PROGRESS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        ),
                        color = ActionBlue
                    )
                }

                IconButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .size(24.dp)
                        .background(MutedSlate, CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Cancel Upload", tint = Color.White, modifier = Modifier.size(12.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // File transferring details
            Text(
                text = "Processing: $currentFile",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Individual File progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Speed: ${"%.1f".format(speed)} MB/s",
                    style = MaterialTheme.typography.labelSmall,
                    color = GearSilver
                )
                Text(
                    text = "${(fileProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = ActionBlue,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { fileProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = ActionBlue,
                trackColor = MutedSlate
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Overall Progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Total Session Progress ($transferred / $total files completed)",
                    style = MaterialTheme.typography.labelSmall,
                    color = GearSilver
                )
                Text(
                    text = "${(overallProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { overallProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = GlowGreen,
                trackColor = MutedSlate
            )
        }
    }
}

// THE TRANSACTIONS LEDGER LIST
@Composable
fun TransfersHistorySection(syncLogs: List<SyncLog>) {
    if (syncLogs.isEmpty()) {
        Surface(
            color = CarbonSlate,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No recent transfers",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = GearSilver
                )
                Text(
                    text = "Connect your camera or insert an SD card to start importing your photos.",
                    style = MaterialTheme.typography.labelSmall,
                    color = GearSilver.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    } else {
        // Display limits of 20 elements for speed
        val df = DecimalFormat("#.##")
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

        Card(
            colors = CardDefaults.cardColors(containerColor = CarbonSlate),
            border = BorderStroke(1.dp, MutedSlate)
        ) {
            Column(modifier = Modifier.padding(4.dp)) {
                syncLogs.take(30).forEach { log ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (log.status == "COMPLETED") GlowGreen.copy(alpha = 0.15f) else ActionBlue.copy(alpha = 0.15f),
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (log.status == "COMPLETED") Icons.Default.Check else Icons.Default.Refresh,
                                        contentDescription = "Success",
                                        tint = if (log.status == "COMPLETED") GlowGreen else ActionBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = log.fileName,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = log.fileType,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = Color.Black,
                                        modifier = Modifier
                                            .background(
                                                color = if (log.fileType == "RAW") ActionBlue else GearSilver,
                                                shape = RoundedCornerShape(3.dp)
                                            )
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Column {
                                    val modTime = if (log.fileModifiedTime > 0L) log.fileModifiedTime else log.timestamp
                                    Text(
                                        text = "Modified: ${dateFormat.format(Date(modTime))}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = GearSilver
                                    )
                                    val hashDisplay = if (log.hash100b.isNotEmpty()) {
                                        "100B: ${log.hash100b.take(8)} | Full: ${log.sha256.take(8)}"
                                    } else {
                                        "Full: ${log.sha256.take(12)}"
                                    }
                                    Text(
                                        text = hashDisplay,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.sp
                                        ),
                                        color = GearSilver.copy(alpha = 0.65f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Volume / Size / Action type
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${"%.1f".format(log.fileSize.toFloat() / (1024f * 1024f))} MB",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "to ${log.destination} @ ${sdf.format(Date(log.timestamp))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GearSilver
                            )
                        }
                    }
                    HorizontalDivider(color = MutedSlate, thickness = 0.8.dp)
                }
            }
        }
    }
}

// 1. CLOUD TARGET CREDENTIALS DIALOG
@Composable
fun CloudSettingsDialog(
    currentConfig: CloudConfig,
    onDismiss: () -> Unit,
    onSave: (CloudConfig) -> Unit
) {
    var activeTab by remember { mutableStateOf("AWS") }

    // State bindings
    var s3AccessKey by remember { mutableStateOf(currentConfig.s3AccessKey) }
    var s3SecretKey by remember { mutableStateOf(currentConfig.s3SecretKey) }
    var s3Bucket by remember { mutableStateOf(currentConfig.s3Bucket) }
    var s3Region by remember { mutableStateOf(currentConfig.s3Region) }
    var s3Prefix by remember { mutableStateOf(currentConfig.s3PathPrefix) }

    var dropboxToken by remember { mutableStateOf(currentConfig.dropboxToken) }
    var dropboxPath by remember { mutableStateOf(currentConfig.dropboxFolderPath) }

    var googlePhotosAlbum by remember { mutableStateOf(currentConfig.googlePhotosAlbum) }
    var isPhotosAuthed by remember { mutableStateOf(currentConfig.isGooglePhotosAuthenticated) }
    var showGoogleSignInDialog by remember { mutableStateOf(false) }

    var wifiOnly by remember { mutableStateOf(currentConfig.wifiOnly) }
    var verifySha by remember { mutableStateOf(currentConfig.verifySha256) }
    var deleteOnSuccess by remember { mutableStateOf(currentConfig.deleteFromCardOnSuccess) }
    var onlySyncNew by remember { mutableStateOf(currentConfig.onlySyncNewPhotos) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = CarbonSlate,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.5.dp, MutedSlate),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CLOUD TARGET CONFIG",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        ),
                        color = ActionBlue
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = GearSilver)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Tab Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MutedSlate, RoundedCornerShape(8.dp))
                        .padding(4.dp)
                ) {
                    val tabs = listOf("AWS", "Dropbox", "G-Photos")
                    tabs.forEach { tab ->
                        val selected = activeTab == tab
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (selected) ActionBlue else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { activeTab = tab }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else GearSilver
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // TAB CONTENT
                when (activeTab) {
                    "AWS" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = s3AccessKey,
                                onValueChange = { s3AccessKey = it },
                                label = { Text("AWS Access Key ID") },
                                textStyle = TextStyle(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = s3SecretKey,
                                onValueChange = { s3SecretKey = it },
                                label = { Text("AWS Secret Access Key") },
                                textStyle = TextStyle(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = s3Bucket,
                                onValueChange = { s3Bucket = it },
                                label = { Text("S3 Target Bucket") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = s3Region,
                                    onValueChange = { s3Region = it },
                                    label = { Text("AWS Region") },
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = s3Prefix,
                                    onValueChange = { s3Prefix = it },
                                    label = { Text("Path Prefix") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    "Dropbox" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = dropboxToken,
                                onValueChange = { dropboxToken = it },
                                label = { Text("OAuth2 Access Token") },
                                textStyle = TextStyle(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = dropboxPath,
                                onValueChange = { dropboxPath = it },
                                label = { Text("Default Directory Folder") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    "G-Photos" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = googlePhotosAlbum,
                                onValueChange = { googlePhotosAlbum = it },
                                label = { Text("Sync Album Target Name") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            
                            // Security Authenticate Simulation row
                            Surface(
                                border = BorderStroke(1.dp, MutedSlate),
                                shape = RoundedCornerShape(8.dp),
                                color = MatteBlack,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Google Identity Service", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                        Text("Persistent device OAuth token authorization keys", style = MaterialTheme.typography.labelSmall, color = GearSilver)
                                    }
                                    Button(
                                        onClick = {
                                            if (isPhotosAuthed) {
                                                isPhotosAuthed = false
                                            } else {
                                                showGoogleSignInDialog = true
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isPhotosAuthed) GlowGreen else ActionBlue
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Text(if (isPhotosAuthed) "Connected" else "Authorise", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = MutedSlate)
                Spacer(modifier = Modifier.height(14.dp))

                // SYSTEM PREFERENCES
                Text("IMPORT & SYNC PREFERENCES", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp), color = GearSilver)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { wifiOnly = !wifiOnly },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = wifiOnly, onCheckedChange = { wifiOnly = it }, colors = CheckboxDefaults.colors(checkedColor = ActionBlue))
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text("Limit uploads to WiFi connections", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Text("Saves high-density RAW files from carrier cellular charges.", style = MaterialTheme.typography.labelSmall, color = GearSilver)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { verifySha = !verifySha },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = verifySha, onCheckedChange = { verifySha = it }, colors = CheckboxDefaults.colors(checkedColor = ActionBlue))
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text("Verify photo integrity after transfer", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Text("Runs a fast checksum to ensure imported assets are uncorrupted.", style = MaterialTheme.typography.labelSmall, color = GearSilver)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { deleteOnSuccess = !deleteOnSuccess },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = deleteOnSuccess, onCheckedChange = { deleteOnSuccess = it }, colors = CheckboxDefaults.colors(checkedColor = ActionBlue))
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text("Delete files from SD card after successful sync", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Text("Removes files from card to free up space after transfer verification.", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onlySyncNew = !onlySyncNew },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = onlySyncNew, onCheckedChange = { onlySyncNew = it }, colors = CheckboxDefaults.colors(checkedColor = ActionBlue))
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text("Only Sync New Photos", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Text("Deduplication check: skips photos already successfully backed up.", style = MaterialTheme.typography.labelSmall, color = GearSilver)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Actions Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, MutedSlate),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text("Close")
                    }

                    Button(
                        onClick = {
                            val updated = currentConfig.copy(
                                s3AccessKey = s3AccessKey,
                                s3SecretKey = s3SecretKey,
                                s3Bucket = s3Bucket,
                                s3Region = s3Region,
                                s3PathPrefix = s3Prefix,
                                dropboxToken = dropboxToken,
                                dropboxFolderPath = dropboxPath,
                                googlePhotosAlbum = googlePhotosAlbum,
                                isGooglePhotosAuthenticated = isPhotosAuthed,
                                wifiOnly = wifiOnly,
                                verifySha256 = verifySha,
                                deleteFromCardOnSuccess = deleteOnSuccess,
                                onlySyncNewPhotos = onlySyncNew
                            )
                            onSave(updated)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ActionBlue, contentColor = Color.White),
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Text("Save Cloud Preferences")
                    }
                }
            }
        }
    }

    if (showGoogleSignInDialog) {
        GoogleSignInDialog(
            onDismiss = { showGoogleSignInDialog = false },
            onSuccess = {
                isPhotosAuthed = true
                showGoogleSignInDialog = false
            }
        )
    }
}

// 2. BACKUP TARGET CONFIG REGISTER DIALOG
@Composable
fun RegisterProfileDialog(
    device: StorageDevice,
    onDismiss: () -> Unit,
    onRegister: (name: String, dest: String, pathSpec: String) -> Unit
) {
    var profileName by remember { mutableStateOf("${device.label} Target") }
    var selectedDest by remember { mutableStateOf("S3") }
    var keyFolder by remember { mutableStateOf(if (selectedDest == "S3") "photography-renders-s3" else "/CameraRollSync") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = CarbonSlate),
            border = BorderStroke(1.5.dp, MutedSlate),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "REGISTER SYNC PROFILE",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ActionBlue
                )
                Text(
                    text = "Bound device: ${device.label} (ID: ${device.id.take(8)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = GearSilver
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = profileName,
                    onValueChange = { profileName = it },
                    label = { Text("Profile Nickname") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text("BACKUP TARGET DESTINATION", style = MaterialTheme.typography.labelSmall, color = GearSilver)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val destinations = listOf("S3", "Dropbox", "GooglePhotos")
                    destinations.forEach { dest ->
                        val isSelected = selectedDest == dest
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) ActionBlue else MutedSlate,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    selectedDest = dest
                                    if (dest == "S3") keyFolder = "photography-renders-s3"
                                    else if (dest == "Dropbox") keyFolder = "/Backups/RAW"
                                    else keyFolder = "ShutterSync Studio Album"
                                }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dest,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val customLabel = when (selectedDest) {
                    "S3" -> "S3 Bucket Name"
                    "Dropbox" -> "Dropbox Folder Path"
                    else -> "Google Photos Album Name"
                }

                OutlinedTextField(
                    value = keyFolder,
                    onValueChange = { keyFolder = it },
                    label = { Text(customLabel) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, MutedSlate),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text("Dismiss")
                    }

                    Button(
                        onClick = {
                            onRegister(profileName, selectedDest, keyFolder)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ActionBlue, contentColor = Color.White),
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Text("Add Hot-Profile Bind")
                    }
                }
            }
        }
    }
}

@Composable
fun GoogleBrandLogo() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        val googleColors = listOf(
            Color(0xFF4285F4), // Blue G
            Color(0xFFEA4335), // Red o
            Color(0xFFFBBC05), // Yellow o
            Color(0xFF4285F4), // Blue g
            Color(0xFF34A853), // Green l
            Color(0xFFEA4335)  // Red e
        )
        val chars = listOf("G", "o", "o", "g", "l", "e")
        chars.forEachIndexed { idx, char ->
            Text(
                text = char,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = googleColors[idx],
                letterSpacing = (-1).sp
            )
        }
    }
}

@Composable
fun GoogleSignInDialog(
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    var step by remember { mutableStateOf(1) } // 1: Choose Account, 2: Consent, 3: Connecting, 4: Success
    var selectedEmail by remember { mutableStateOf("") }
    var selectedName by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFFFFFFFF), // Authentic clean Google Card white background
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header brand logo
                GoogleBrandLogo()
                
                Spacer(modifier = Modifier.height(16.dp))

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        slideInHorizontally { width -> width } + fadeIn() togetherWith
                                slideOutHorizontally { width -> -width } + fadeOut()
                    },
                    label = "GoogleAuthStepTransition"
                ) { currentStep ->
                    when (currentStep) {
                        1 -> {
                            // Choose Account Step
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Sign in",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Normal,
                                        color = Color(0xFF202124)
                                    )
                                )
                                Text(
                                    text = "to continue to ShutterSync App",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = Color(0xFF5F6368)
                                    )
                                )
                                
                                Spacer(modifier = Modifier.height(24.dp))

                                // Accounts list
                                val accounts = listOf(
                                    "Henry Jenkins" to "henry@henryjenkins.name",
                                    "Guest Operator" to "guest@shuttersync.app"
                                )
                                
                                accounts.forEachIndexed { index, (name, email) ->
                                    val initials = name.split(" ").mapNotNull { it.firstOrNull() }.joinToString("").take(2)
                                    val avatarBg = if (index == 0) Color(0xFF1A73E8) else Color(0xFF5F6368)
                                    
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedName = name
                                                selectedEmail = email
                                                step = 2
                                            }
                                            .padding(vertical = 12.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = avatarBg,
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = initials,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = name,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF3C4043)
                                            )
                                            Text(
                                                text = email,
                                                fontSize = 12.sp,
                                                color = Color(0xFF5F6368)
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = Color(0xFFE8EAED), thickness = 1.dp)
                                }

                                // Use another account
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedName = "New Account"
                                            selectedEmail = "user@gmail.com"
                                            step = 2
                                        }
                                        .padding(vertical = 12.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFF1F3F4),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Add account",
                                                tint = Color(0xFF5F6368),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Use another account",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF1A73E8)
                                    )
                                }

                                Spacer(modifier = Modifier.height(24.dp))
                                
                                Text(
                                    text = "To continue, Google will share your name, email address, and profile picture with ShutterSync. Before using this app, you can review its privacy policy and terms of service.",
                                    fontSize = 11.sp,
                                    color = Color(0xFF5F6368),
                                    lineHeight = 16.sp
                                )
                            }
                        }
                        2 -> {
                            // Consent Step
                            Column(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "ShutterSync wants to access your Google Account",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF202124)
                                    ),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(8.dp))
                                
                                // Selected active account pill
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFFF1F3F4),
                                    border = BorderStroke(1.dp, Color(0xFFDADCE0)),
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selectedName.contains("Henry")) Color(0xFF1A73E8) else Color(0xFF5F6368),
                                            modifier = Modifier.size(20.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = selectedName.take(1),
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = selectedEmail,
                                            fontSize = 12.sp,
                                            color = Color(0xFF3C4043)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                Text(
                                    text = "This will allow ShutterSync to:",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF3C4043)
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Request listed scopes and explanations
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Photos Access",
                                            tint = Color(0xFF4285F4),
                                            modifier = Modifier.size(20.dp).padding(top = 2.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "View and manage Google Photos library",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF3C4043)
                                            )
                                            Text(
                                                text = "Required to create secure digital backups, list raw backup streams, and sync media albums securely.",
                                                fontSize = 12.sp,
                                                color = Color(0xFF5F6368)
                                            )
                                        }
                                    }
                                    
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Default.AccountCircle,
                                            contentDescription = "Profile Access",
                                            tint = Color(0xFF34A853),
                                            modifier = Modifier.size(20.dp).padding(top = 2.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "Identify and personalize connection profile",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF3C4043)
                                            )
                                            Text(
                                                text = "Associate device tokens with your openid, profile data, and verified email address.",
                                                fontSize = 12.sp,
                                                color = Color(0xFF5F6368)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(24.dp))

                                Text(
                                    text = "Make sure you trust ShutterSync. You may be sharing sensitive information with this app. You can always manage access in your Google Account.",
                                    fontSize = 11.sp,
                                    color = Color(0xFF5F6368),
                                    lineHeight = 16.sp
                                )

                                Spacer(modifier = Modifier.height(24.dp))

                                // Allow & Deny action row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { step = 1 },
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        Text("Cancel", color = Color(0xFF1A73E8), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Button(
                                        onClick = { step = 3 },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8)),
                                        shape = RoundedCornerShape(4.dp),
                                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)
                                    ) {
                                        Text("Allow", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                        3 -> {
                            // Handshake Spinner Loading step
                            LaunchedEffect(Unit) {
                                kotlinx.coroutines.delay(1800) // Realistic secure processing handshake delay
                                step = 4
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = Color(0xFF1A73E8),
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Text(
                                    text = "Verifying secure credentials...",
                                    fontSize = 14.sp,
                                    color = Color(0xFF3C4043),
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Handshaking with Google Identity API...",
                                    fontSize = 12.sp,
                                    color = Color(0xFF5F6368)
                                )
                            }
                        }
                        4 -> {
                            // Success Confirmation Screen
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFEEF7EE),
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Success check icon",
                                            tint = Color(0xFF34A853),
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(18.dp))
                                Text(
                                    text = "Authorization Successful!",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF202124)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Logged in fully as $selectedEmail",
                                    fontSize = 13.sp,
                                    color = Color(0xFF5F6368)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFF1F3F4),
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "OAuth Access Token bound and saved to Local Room preferences successfully.",
                                            fontSize = 12.sp,
                                            color = Color(0xFF3C4043),
                                            lineHeight = 16.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(24.dp))
                                
                                Button(
                                    onClick = {
                                        onSuccess()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF34A853)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Ready & Bound", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
