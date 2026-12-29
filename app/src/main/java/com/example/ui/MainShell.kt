package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.AppModule
import com.example.data.ai.VisionScannerService
import com.example.data.ar.ArCoreGuidanceServiceImpl
import com.example.data.model.AppLanguage
import com.example.data.privacy.AnalyticsConsentStore
import com.example.data.repository.CmmsRepository
import com.example.data.sync.OfflineSyncQueue
import com.example.ui.ar.ArRepairScreen
import com.example.ui.ar.ArRepairViewModel
import com.example.ui.auth.AuthViewModel
import com.example.ui.auth.signOutUser
import com.example.ui.components.SyncStatusBadge
import com.example.ui.screens.AccountDeletionScreen
import com.example.ui.screens.CameraAiScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EquipmentScreen
import com.example.ui.screens.MaintenanceScreen
import com.example.ui.screens.OperationsScreen
import com.example.ui.screens.ReportsScreen
import com.google.firebase.analytics.FirebaseAnalytics
import kotlinx.coroutines.launch
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldMuted
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.Surface1
import com.example.ui.theme.Surface2
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.CmmsViewModel
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_AR_REPAIR = "ar_repair/{assetId}"

private enum class MainTab(
    val labelResId: Int,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    DASHBOARD(
        labelResId = R.string.nav_dashboard,
        labelEn = "Dashboard",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_tab_dashboard",
    ),
    OPERATIONS(
        labelResId = R.string.nav_operations,
        labelEn = "Operations",
        selectedIcon = Icons.Filled.FactCheck,
        unselectedIcon = Icons.Outlined.FactCheck,
        testTag = "nav_tab_operations",
    ),
    EQUIPMENT(
        labelResId = R.string.nav_equipment,
        labelEn = "Equipment",
        selectedIcon = Icons.Filled.PrecisionManufacturing,
        unselectedIcon = Icons.Outlined.PrecisionManufacturing,
        testTag = "nav_tab_equipment",
    ),
    MAINTENANCE(
        labelResId = R.string.nav_maintenance,
        labelEn = "Work Orders",
        selectedIcon = Icons.Filled.Build,
        unselectedIcon = Icons.Outlined.Build,
        testTag = "nav_tab_maintenance",
    ),
    CAMERA_AI(
        labelResId = R.string.nav_camera_ai,
        labelEn = "Camera AI",
        selectedIcon = Icons.Filled.CameraAlt,
        unselectedIcon = Icons.Outlined.CameraAlt,
        testTag = "nav_tab_camera_ai",
    ),
    REPORTS(
        labelResId = R.string.nav_reports,
        labelEn = "Reports",
        selectedIcon = Icons.Filled.Assessment,
        unselectedIcon = Icons.Outlined.Assessment,
        testTag = "nav_tab_reports",
    ),
}

@Composable
fun MainShell(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String,
    initialDeepLink: Uri? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CmmsViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                CmmsViewModel(
                    repository = CmmsRepository(db),
                    visionScanner = VisionScannerService(app.applicationContext),
                    currentUserId = currentUserId,
                )
            }
        },
    )

    val assetsState by viewModel.assetsState.collectAsStateWithLifecycle()
    val logsState by viewModel.operationLogsState.collectAsStateWithLifecycle()
    val workOrdersState by viewModel.workOrdersState.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val selectedFormId by viewModel.selectedFormId.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val visionState by viewModel.visionState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
    var openScannerImmediately by remember { mutableStateOf(false) }
    var activeArAssetId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAccountDeletion by rememberSaveable { mutableStateOf(false) }

    val consentStore = remember(context) { AnalyticsConsentStore(context.applicationContext) }
    val analyticsEnabled by consentStore.analyticsConsent.collectAsStateWithLifecycle(initialValue = false)

    val connectivityMonitor = remember(context) { AppModule.provideConnectivityMonitor(context) }
    val syncQueue = remember(context, connectivityMonitor) {
        OfflineSyncQueue(context = context.applicationContext, connectivity = connectivityMonitor)
    }
    val isOnline by connectivityMonitor.observeOnlineStatus()
        .collectAsStateWithLifecycle(initialValue = connectivityMonitor.isCurrentlyOnline())
    val pendingSyncCount by syncQueue.pendingCount.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val defaultTechnician = remember(userDisplayName, userEmail) {
        userDisplayName.ifBlank { userEmail.substringBefore("@") }.ifBlank { "Kỹ sư trực ca" }
    }

    LaunchedEffect(initialDeepLink) {
        val path = initialDeepLink?.path.orEmpty()
        when {
            path.startsWith("/ar/") -> activeArAssetId = path.removePrefix("/ar/").takeIf { it.isNotBlank() }
            path.startsWith("/workorders") -> currentTab = MainTab.MAINTENANCE
            path.startsWith("/equipment") -> currentTab = MainTab.EQUIPMENT
        }
    }

    LaunchedEffect(currentUserId) {
        viewModel.ensureStarterCatalogSeeded()
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    BackHandler(enabled = activeArAssetId == null && currentTab != MainTab.DASHBOARD) {
        currentTab = MainTab.DASHBOARD
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = Surface2,
                        contentColor = GoldLight,
                    )
                }
            },
            topBar = {
                CmmsTopHeader(
                    language = language,
                    currentTab = currentTab,
                    technicianName = defaultTechnician,
                    pendingSyncCount = pendingSyncCount,
                    isOnline = isOnline,
                    onToggleLanguage = { viewModel.toggleLanguage() },
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = Surface1,
                        contentColor = TextPrimary,
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            val label = if (language == AppLanguage.VI) {
                                stringResource(id = tab.labelResId)
                            } else {
                                tab.labelEn
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = GoldAccent,
                                    selectedTextColor = GoldAccent,
                                    indicatorColor = GoldMuted,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .let { if (useRail) it.navigationBarsPadding() else it },
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = Surface1,
                        contentColor = TextPrimary,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.size(12.dp))
                        MainTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            val label = if (language == AppLanguage.VI) {
                                stringResource(id = tab.labelResId)
                            } else {
                                tab.labelEn
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = GoldAccent,
                                    selectedTextColor = GoldAccent,
                                    indicatorColor = GoldMuted,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                ),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 1040.dp)
                            .fillMaxWidth(),
                    ) {
                        when (currentTab) {
                            MainTab.DASHBOARD -> DashboardScreen(
                                language = language,
                                assetsState = assetsState,
                                logsState = logsState,
                                workOrdersState = workOrdersState,
                                onOpenAiScan = {
                                    openScannerImmediately = true
                                    currentTab = MainTab.OPERATIONS
                                },
                                onOpenEquipment = { currentTab = MainTab.EQUIPMENT },
                                onOpenMaintenance = { currentTab = MainTab.MAINTENANCE },
                                onOpenReports = { currentTab = MainTab.REPORTS },
                                onSeedCatalog = { viewModel.forceSeedStarterAssets() },
                            )

                            MainTab.OPERATIONS -> OperationsScreen(
                                language = language,
                                selectedFormId = selectedFormId,
                                selectedMonth = selectedMonth,
                                logsState = logsState,
                                visionState = visionState,
                                defaultTechnician = defaultTechnician,
                                openScannerImmediately = openScannerImmediately,
                                onConsumeOpenScanner = { openScannerImmediately = false },
                                onSelectForm = { viewModel.selectForm(it) },
                                onShiftMonth = { viewModel.shiftMonth(it) },
                                onScanImages = { form, uris, sampleRes ->
                                    viewModel.scanFormImages(form, uris, sampleRes)
                                },
                                onResetVision = { viewModel.resetVisionScan() },
                                onSaveLog = { log ->
                                    viewModel.saveOperationLog(log, onSaved = {})
                                },
                            )

                            MainTab.EQUIPMENT -> EquipmentScreen(
                                language = language,
                                assetsState = assetsState,
                                defaultTechnician = defaultTechnician,
                                onSaveAsset = { asset ->
                                    viewModel.saveAsset(asset, onSaved = {})
                                },
                                onCreateWorkOrder = { wo ->
                                    viewModel.createWorkOrder(wo, onSaved = {})
                                },
                                onSeedCatalog = { viewModel.forceSeedStarterAssets() },
                                onOpenArRepair = { assetId -> activeArAssetId = assetId },
                            )

                            MainTab.MAINTENANCE -> MaintenanceScreen(
                                language = language,
                                workOrdersState = workOrdersState,
                                assetsState = assetsState,
                                defaultTechnician = defaultTechnician,
                                onCreateWorkOrder = { wo ->
                                    viewModel.createWorkOrder(wo, onSaved = {})
                                },
                                onToggleChecklistItem = { wo, step ->
                                    viewModel.toggleChecklistItem(wo, step)
                                },
                                onCompleteWorkOrder = { wo, asset ->
                                    viewModel.completeWorkOrder(wo, asset)
                                },
                            )

                            MainTab.CAMERA_AI -> CameraAiScreen(
                                language = language,
                                assetsState = assetsState,
                                defaultTechnician = defaultTechnician,
                                onCreateWorkOrder = { wo ->
                                    viewModel.createWorkOrder(wo, onSaved = { currentTab = MainTab.MAINTENANCE })
                                },
                                onPostMessage = { msg -> viewModel.postMessage(msg) },
                            )

                            MainTab.REPORTS -> ReportsScreen(
                                language = language,
                                userEmail = userEmail,
                                selectedFormId = selectedFormId,
                                selectedMonth = selectedMonth,
                                assetsState = assetsState,
                                logsState = logsState,
                                onSelectForm = { viewModel.selectForm(it) },
                                onShiftMonth = { viewModel.shiftMonth(it) },
                                onToggleLanguage = { viewModel.toggleLanguage() },
                                onPostMessage = { msg -> viewModel.postMessage(msg) },
                                onSignOut = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                    )
                                },
                                analyticsEnabled = analyticsEnabled,
                                onToggleAnalytics = { enabled ->
                                    scope.launch {
                                        consentStore.setConsent(enabled)
                                        runCatching {
                                            FirebaseAnalytics.getInstance(context)
                                                .setAnalyticsCollectionEnabled(enabled)
                                        }
                                    }
                                },
                                onRequestDeleteAccount = { showAccountDeletion = true },
                            )
                        }
                    }
                }
            }
        }

        val arAssetId = activeArAssetId
        if (arAssetId != null) {
            val arVm: ArRepairViewModel = viewModel(
                key = "ar_repair_${currentUserId}_$arAssetId",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val repo = AppModule.provideCmmsRepository(app.applicationContext)
                        val guidance = ArCoreGuidanceServiceImpl(
                            repo = repo,
                            context = app.applicationContext,
                            userId = currentUserId,
                        )
                        ArRepairViewModel(
                            assetId = arAssetId,
                            guidanceService = guidance,
                        )
                    }
                },
            )
            ArRepairScreen(
                assetId = arAssetId,
                onBack = { activeArAssetId = null },
                vm = arVm,
            )
        }

        if (showAccountDeletion) {
            val authVm: AuthViewModel = viewModel(
                key = "auth_delete_$currentUserId",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        AuthViewModel(repo = AppModule.provideAuthRepository(app.applicationContext))
                    }
                },
            )
            AccountDeletionScreen(
                vm = authVm,
                isVi = language == AppLanguage.VI,
                onCancel = { showAccountDeletion = false },
                onDone = { showAccountDeletion = false },
            )
        }
    }
}

@Composable
private fun CmmsTopHeader(
    language: AppLanguage,
    currentTab: MainTab,
    technicianName: String,
    pendingSyncCount: Int,
    isOnline: Boolean,
    onToggleLanguage: () -> Unit,
) {
    Surface(
        color = Surface1,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_cmms_emblem),
                        contentDescription = stringResource(id = R.string.cd_app_emblem),
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "XSOFT CMMS",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = BrandRed.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, BrandRed.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = if (language == AppLanguage.VI) {
                                        stringResource(id = currentTab.labelResId)
                                    } else {
                                        currentTab.labelEn
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldLight,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = technicianName,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SyncStatusBadge(
                        pendingCount = pendingSyncCount,
                        isOnline = isOnline,
                        modifier = Modifier.testTag("header_sync_status_badge"),
                    )
                    IconButton(
                        onClick = onToggleLanguage,
                        modifier = Modifier.testTag("header_language_toggle"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = if (language == AppLanguage.VI) "Switch to English" else "Chuyển sang Tiếng Việt",
                            tint = GoldAccent,
                        )
                    }
                }
            }
            HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
        }
    }
}
