package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.IntelAiViewModel
import com.example.ai.configureAppCheck
import com.example.data.local.AppDatabase
import com.example.data.model.MissionThemeMode
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.repository.CommandRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.GoogleAuthHelper
import com.example.ui.screens.AiHubScreen
import com.example.ui.screens.CommandScreen
import com.example.ui.screens.PlannerBoardScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.SyllabusScreen
import com.example.ui.screens.TapasyaScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.OperationAlphaTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.CommandViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val db = AppDatabase.getInstance(applicationContext)
        val cloudRepo = FirestoreSyncRepository(applicationContext)
        val repository = CommandRepository(db, cloudRepo)
        val viewModel = ViewModelProvider(this, CommandViewModel.Factory(repository))[CommandViewModel::class.java]
        val aiViewModel = ViewModelProvider(this)[IntelAiViewModel::class.java]

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose {
                    Firebase.auth.removeAuthStateListener(listener)
                }
            }

            OperationAlphaTheme(themeMode = uiState.themeMode) {
                val signedInUser = currentUser
                if (signedInUser == null) {
                    AuthScreen(
                        onAuthenticated = {
                            currentUser = Firebase.auth.currentUser
                            viewModel.syncOnSignIn()
                        }
                    )
                } else {
                    val uid = signedInUser.uid
                    LaunchedEffect(uid) {
                        viewModel.syncOnSignIn()
                    }
                    key(uid) {
                        OperationAlphaApp(
                            viewModel = viewModel,
                            aiViewModel = aiViewModel,
                            cloudEmail = signedInUser.email
                        )
                    }
                }
            }
        }
    }
}

private data class NavItem(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
private fun OperationAlphaApp(
    viewModel: CommandViewModel,
    aiViewModel: IntelAiViewModel,
    cloudEmail: String?
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val showVault by viewModel.showVault.collectAsStateWithLifecycle()
    val showOps by viewModel.showOps.collectAsStateWithLifecycle()
    val phase1 by viewModel.phase1Countdown.collectAsStateWithLifecycle()
    val phase2 by viewModel.phase2Countdown.collectAsStateWithLifecycle()
    val liveClock by viewModel.liveClock.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val selectedBlipId by viewModel.selectedBlipId.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = withContext(Dispatchers.IO) { viewModel.exportIntelJson() }
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                    viewModel.emitMessage("[BACKUP SAVED] Offline JSON intel exported.")
                }.onFailure {
                    viewModel.emitMessage("Export failed: ${it.message}")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val content = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: ""
                    }
                    viewModel.importIntelJson(content)
                }.onFailure {
                    viewModel.emitMessage("Import failed: ${it.message}")
                }
            }
        }
    }

    val aiTabLabel = if (uiState.themeMode == MissionThemeMode.SPACE_MISSION) "Astra" else "Oracle"
    val navItems = remember(aiTabLabel) {
        listOf(
            NavItem(AppTab.COMMAND, "Command", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
            NavItem(AppTab.RADAR, "Radar", Icons.Filled.Radar, Icons.Outlined.Radar),
            NavItem(AppTab.SYLLABUS, "Syllabus", Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
            NavItem(AppTab.TAPASYA, "Tapasya", Icons.Filled.SelfImprovement, Icons.Outlined.SelfImprovement),
            NavItem(AppTab.AI, aiTabLabel, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
        )
    }

    val isSubScreen = showVault || showOps

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = cs.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = cs.surfaceVariant,
                        contentColor = cs.primary
                    )
                }
            },
            bottomBar = {
                if (!useRail && !isSubScreen) {
                    NavigationBar(containerColor = cs.surface, contentColor = cs.onSurface) {
                        navItems.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = cs.primary,
                                    selectedTextColor = cs.primary,
                                    indicatorColor = cs.primaryContainer,
                                    unselectedIconColor = cs.onSurfaceVariant,
                                    unselectedTextColor = cs.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${item.tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !isSubScreen) {
                    NavigationRail(
                        containerColor = cs.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                    ) {
                        navItems.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = cs.primary,
                                    selectedTextColor = cs.primary,
                                    indicatorColor = cs.primaryContainer,
                                    unselectedIconColor = cs.onSurfaceVariant,
                                    unselectedTextColor = cs.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when {
                        showVault -> VaultScreen(
                            items = uiState.strategyItems,
                            onToggleItem = viewModel::toggleStrategyItem,
                            onBack = viewModel::closeVault
                        )
                        showOps -> PlannerBoardScreen(
                            scheduleBlocks = uiState.scheduleBlocks,
                            stickyNotes = uiState.stickyNotes,
                            onToggleScheduleExecuted = viewModel::toggleScheduleExecuted,
                            onUpdateScheduleBlock = viewModel::updateScheduleBlock,
                            onAddStickyNote = viewModel::addStickyNote,
                            onMoveStickyZone = viewModel::moveStickyNote,
                            onDeleteStickyNote = viewModel::deleteStickyNote,
                            onOpenVault = viewModel::openVault,
                            onBack = viewModel::closeOps
                        )
                        else -> Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                            when (tab) {
                                AppTab.COMMAND -> CommandScreen(
                                    uiState = uiState,
                                    phase1 = phase1,
                                    phase2 = phase2,
                                    liveClock = liveClock,
                                    onOpenRadar = { viewModel.selectTab(AppTab.RADAR) },
                                    onOpenVault = viewModel::openVault,
                                    onOpenOps = viewModel::openOps,
                                    onOpenAi = { viewModel.selectTab(AppTab.AI) },
                                    onOpenSyllabus = { viewModel.selectTab(AppTab.SYLLABUS) },
                                    onOpenTapasya = { viewModel.selectTab(AppTab.TAPASYA) },
                                    onToggleSound = viewModel::toggleSound,
                                    onSelectClass = viewModel::selectCharacterClass,
                                    onUpdateCallsign = viewModel::updateCallsign,
                                    onSetThemeMode = viewModel::setThemeMode,
                                    onExportJson = { exportLauncher.launch("operation_alpha_backup.json") },
                                    onImportJson = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                    onResetAll = viewModel::resetAllIntel,
                                    cloudEmail = cloudEmail,
                                    onSignOut = {
                                        scope.launch {
                                            GoogleAuthHelper.signOut(context)
                                        }
                                    }
                                )
                                AppTab.RADAR -> RadarScreen(
                                    uiState = uiState,
                                    selectedBlipId = selectedBlipId,
                                    onSelectBlip = viewModel::selectBlip,
                                    onAddTrack = viewModel::addRadarTrack,
                                    onPingTrack = viewModel::pingRadarTrack,
                                    onUpdateTrackThreat = viewModel::updateRadarTrackThreat,
                                    onDeleteTrack = viewModel::deleteRadarTrack,
                                    onCycleChapterStatus = { id ->
                                        uiState.syllabus.find { it.id == id }?.let(viewModel::cycleChapterStatus)
                                    },
                                    onMoveStickyZone = viewModel::moveStickyNote,
                                    onDeployTapasya = viewModel::deployTapasyaFor
                                )
                                AppTab.SYLLABUS -> SyllabusScreen(
                                    syllabus = uiState.syllabus,
                                    overallPercent = uiState.overallCompletionPercent,
                                    onCycleStatus = viewModel::cycleChapterStatus,
                                    onSaveNotes = viewModel::saveChapterNotes,
                                    onDeployTapasya = viewModel::deployTapasyaFor
                                )
                                AppTab.TAPASYA -> TapasyaScreen(
                                    timerState = timerState,
                                    syllabus = uiState.syllabus,
                                    sessions = uiState.sessions,
                                    onSelectMode = viewModel::selectFocusMode,
                                    onSetMission = viewModel::setTimerMission,
                                    onToggleRunning = viewModel::toggleTimerRunning,
                                    onReset = viewModel::resetTimer,
                                    onCompleteNow = viewModel::completeAndLogNow,
                                    onSubmitDebrief = viewModel::submitSessionDebrief,
                                    onDismissDebrief = viewModel::dismissDebriefDialog,
                                    onDeleteSession = viewModel::deleteSession
                                )
                                AppTab.AI -> AiHubScreen(
                                    aiViewModel = aiViewModel,
                                    onAwardXp = viewModel::awardXp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
