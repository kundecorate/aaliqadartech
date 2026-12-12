package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.BackupRestoreRepository
import com.example.data.ChildSyncRepository
import com.example.data.CrochetCraftRepository
import com.example.data.NetworkStatusObserver
import com.example.data.ThemePreferences
import com.example.model.BirthdayWishEngine
import com.example.model.DispatchCalendarEngine
import com.example.model.ProgressEventStatus
import com.example.model.ThemeMode
import com.example.model.UserRole
import com.example.security.AdminIssuedCodeCache
import com.example.security.PinSecurityState
import com.example.security.createActivationRateLimiter
import com.example.security.createPinSecurityCoordinator
import com.example.ui.auth.ActivationScreen
import com.example.ui.auth.PinLockScreen
import com.example.ui.auth.reauthenticateCurrentUserWithGoogle
import com.example.ui.auth.signOutUser
import com.example.ui.components.BirthdayCelebrationPopupDialog
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.CrochetTopBar
import com.example.ui.components.DispatchReminderPopupDialog
import com.example.ui.components.LocalShowRecordedBy
import com.example.ui.components.WarasCelebrationPopupDialog
import com.example.ui.screens.ActivationCodesScreen
import com.example.ui.screens.AppTab
import com.example.ui.screens.ArtisanChildPortalScreen
import com.example.ui.screens.ArtisansScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DispatchScreen
import com.example.ui.screens.HtOfficePaymentsScreen
import com.example.ui.screens.MaterialCalculationScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToysAndMaterialsScreen
import com.example.ui.theme.CrochetCraftTheme
import com.example.viewmodel.ActivationSessionState
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun MainAppShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                MainViewModel(
                    repository = CrochetCraftRepository(app),
                    childSyncRepository = ChildSyncRepository(app),
                    themePreferences = ThemePreferences(app),
                    networkObserver = NetworkStatusObserver(app),
                    currentUserId = currentUserId,
                    pinSecurityCoordinator = createPinSecurityCoordinator(app, currentUserId),
                    activationRateLimiter = createActivationRateLimiter(app, currentUserId),
                    adminIssuedCodeCache = AdminIssuedCodeCache(app),
                    appContext = app,
                    backupRestoreRepository = BackupRestoreRepository(app)
                )
            }
        }
    )

    val activationSessionState by viewModel.activationSessionState.collectAsStateWithLifecycle()
    val activationLockoutState by viewModel.activationLockoutState.collectAsStateWithLifecycle()
    val activationError by viewModel.activationError.collectAsStateWithLifecycle()
    val isActivatingCode by viewModel.isActivatingCode.collectAsStateWithLifecycle()
    val roleActivationCodesState by viewModel.roleActivationCodesState.collectAsStateWithLifecycle()
    val localPlaintextCodes by viewModel.localPlaintextCodes.collectAsStateWithLifecycle()
    val lastGeneratedCodeResult by viewModel.lastGeneratedCodeResult.collectAsStateWithLifecycle()

    val pinSecurityState by viewModel.pinSecurityState.collectAsStateWithLifecycle()
    val isPinBusy by viewModel.isPinBusy.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val colorPalette by viewModel.colorPalette.collectAsStateWithLifecycle()
    val showRecordedBy by viewModel.showRecordedBy.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val effectiveRole by viewModel.effectiveRole.collectAsStateWithLifecycle()
    val allUsersState by viewModel.allUsersState.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val materialsState by viewModel.materialsState.collectAsStateWithLifecycle()
    val toysState by viewModel.toysState.collectAsStateWithLifecycle()
    val artisansState by viewModel.artisansState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val assignmentsState by viewModel.assignmentsState.collectAsStateWithLifecycle()
    val collectionsState by viewModel.collectionsState.collectAsStateWithLifecycle()
    val dispatchesState by viewModel.dispatchesState.collectAsStateWithLifecycle()
    val dispatchRemindersState by viewModel.dispatchRemindersState.collectAsStateWithLifecycle()
    val childSessionsState by viewModel.childSessionsState.collectAsStateWithLifecycle()
    val progressEventsState by viewModel.progressEventsState.collectAsStateWithLifecycle()
    val materialCalculationsState by viewModel.materialCalculationsState.collectAsStateWithLifecycle()
    val activeChildSession by viewModel.activeChildSession.collectAsStateWithLifecycle()
    val childArtisanProfile by viewModel.childArtisanProfile.collectAsStateWithLifecycle()
    val childTeamBirthdayDirectory by viewModel.childTeamBirthdayDirectory.collectAsStateWithLifecycle()
    val childToys by viewModel.childToys.collectAsStateWithLifecycle()
    val childAssignments by viewModel.childAssignments.collectAsStateWithLifecycle()
    val childCollections by viewModel.childCollections.collectAsStateWithLifecycle()
    val childProgressEvents by viewModel.childProgressEvents.collectAsStateWithLifecycle()
    val childDispatchReminders by viewModel.childDispatchReminders.collectAsStateWithLifecycle()
    val childHtOfficePayments by viewModel.childHtOfficePayments.collectAsStateWithLifecycle()
    val htOfficePaymentsState by viewModel.htOfficePaymentsState.collectAsStateWithLifecycle()
    val pdfImportState by viewModel.pdfImportState.collectAsStateWithLifecycle()
    val previewChildArtisan by viewModel.previewChildArtisan.collectAsStateWithLifecycle()
    val workspaceOwnerUid by viewModel.workspaceOwnerUid.collectAsStateWithLifecycle()
    val artisanScheduleConfig by viewModel.artisanScheduleConfig.collectAsStateWithLifecycle()
    val shownPopupSlotsToday by viewModel.shownPopupSlotsToday.collectAsStateWithLifecycle()
    val seenBirthdayPopupRecord by viewModel.seenBirthdayPopupRecord.collectAsStateWithLifecycle()
    val seenWarasPopupRecord by viewModel.seenWarasPopupRecord.collectAsStateWithLifecycle()
    val seenHtOfficePaymentKeys by viewModel.seenHtOfficePaymentKeys.collectAsStateWithLifecycle()
    val activeReminderPopup by viewModel.activeReminderPopup.collectAsStateWithLifecycle()
    val reportSummary by viewModel.reportSummary.collectAsStateWithLifecycle()
    val reportFilters by viewModel.reportFilters.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val backupOperationState by viewModel.backupOperationState.collectAsStateWithLifecycle()
    val pendingRestorePreview by viewModel.pendingRestorePreview.collectAsStateWithLifecycle()
    val lastBackupStatusMessage by viewModel.lastBackupStatusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    var currentTab by remember { mutableStateOf(AppTab.DASHBOARD) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    val isActivated = activationSessionState is ActivationSessionState.ActivatedMother ||
        activationSessionState is ActivationSessionState.ActivatedArtisan
    val isPreviewChild = activeChildSession == null && previewChildArtisan != null
    val isChildMode = activeChildSession != null || previewChildArtisan != null
    val isUnlocked = isActivated && pinSecurityState is PinSecurityState.Unlocked

    var notificationPermissionRequested by rememberSaveable(currentUserId) { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Permission decision handled gracefully; notifications post only when granted.
    }

    LaunchedEffect(isUnlocked) {
        if (isUnlocked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationPermissionRequested) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionRequested = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(effectiveRole, currentTab, isActivated, isChildMode) {
        if (isActivated && !isChildMode) {
            val allowed = allowedTabsForRole(effectiveRole)
            if (currentTab !in allowed) {
                currentTab = AppTab.DASHBOARD
            }
        }
    }

    LaunchedEffect(currentTab, isChildMode, isUnlocked) {
        if (isUnlocked) {
            viewModel.refreshPinSessionActivity()
        }
    }

    LaunchedEffect(
        isUnlocked,
        isChildMode,
        activeChildSession,
        previewChildArtisan,
        childAssignments,
        childDispatchReminders,
        assignmentsState,
        dispatchRemindersState,
        artisanScheduleConfig
    ) {
        if (isUnlocked && isChildMode) {
            viewModel.evaluateArtisanReminderPopup()
        }
    }

    if (isUnlocked && isPreviewChild) {
        BackHandler { viewModel.setPreviewChildArtisan(null) }
    } else if (isUnlocked && !isChildMode && currentTab != AppTab.DASHBOARD) {
        BackHandler { currentTab = AppTab.DASHBOARD }
    }

    val userProfile = (userProfileState as? UiState.Success)?.data
    val actualRole = userProfile?.roleEnum ?: effectiveRole
    val allUsers = (allUsersState as? UiState.Success)?.data.orEmpty()
    val usersById = remember(allUsers) {
        allUsers.associateBy { it.userId.ifBlank { it.id } }
    }
    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val materials = (materialsState as? UiState.Success)?.data.orEmpty()
    val toys = (toysState as? UiState.Success)?.data.orEmpty()
    val artisans = (artisansState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val assignments = (assignmentsState as? UiState.Success)?.data.orEmpty()
    val collections = (collectionsState as? UiState.Success)?.data.orEmpty()
    val dispatches = (dispatchesState as? UiState.Success)?.data.orEmpty()
    val dispatchReminders = (dispatchRemindersState as? UiState.Success)?.data.orEmpty()
    val childSessions = (childSessionsState as? UiState.Success)?.data.orEmpty()
    val progressEvents = (progressEventsState as? UiState.Success)?.data.orEmpty()
    val savedCalculations = (materialCalculationsState as? UiState.Success)?.data.orEmpty()
    val htOfficePayments = (htOfficePaymentsState as? UiState.Success)?.data.orEmpty()
    val roleActivationCodes = (roleActivationCodesState as? UiState.Success)?.data.orEmpty()

    val isInitialLoading = isActivated && !isChildMode && listOf(
        toysState, artisansState, ordersState
    ).any { it is UiState.Loading }

    var birthdayPopupDismissed by rememberSaveable(
        currentUserId,
        isUnlocked,
        previewChildArtisan?.id
    ) {
        mutableStateOf(false)
    }
    val popupBirthdayArtisans = remember(
        isChildMode,
        previewChildArtisan,
        childArtisanProfile,
        artisansState,
        seenBirthdayPopupRecord
    ) {
        val todaysCelebrants = BirthdayWishEngine.resolveStartupCelebrants(
            isChildMode = isChildMode,
            childArtisan = previewChildArtisan ?: childArtisanProfile,
            teamArtisans = (artisansState as? UiState.Success)?.data
        )
        BirthdayWishEngine.filterUnseenCelebrants(
            celebrants = todaysCelebrants,
            seenRecord = seenBirthdayPopupRecord,
            todayDateKey = DispatchCalendarEngine.formatLocalDateKey()
        )
    }
    val showBirthdayPopup = isActivated &&
        isUnlocked &&
        !birthdayPopupDismissed &&
        popupBirthdayArtisans.isNotEmpty() &&
        !showSignOutDialog

    var warasPopupDismissed by rememberSaveable(
        currentUserId,
        isUnlocked,
        previewChildArtisan?.id
    ) {
        mutableStateOf(false)
    }
    val popupWarasArtisans = remember(
        isChildMode,
        previewChildArtisan,
        childArtisanProfile,
        artisansState,
        seenWarasPopupRecord
    ) {
        val todaysWarasCelebrants = BirthdayWishEngine.resolveStartupWarasCelebrants(
            isChildMode = isChildMode,
            childArtisan = previewChildArtisan ?: childArtisanProfile,
            teamArtisans = (artisansState as? UiState.Success)?.data
        )
        BirthdayWishEngine.filterUnseenCelebrants(
            celebrants = todaysWarasCelebrants,
            seenRecord = seenWarasPopupRecord,
            todayDateKey = DispatchCalendarEngine.formatLocalDateKey()
        )
    }
    val showWarasPopup = isActivated &&
        isUnlocked &&
        !showBirthdayPopup &&
        !warasPopupDismissed &&
        popupWarasArtisans.isNotEmpty() &&
        !showSignOutDialog

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkPinSessionOnResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    CrochetCraftTheme(themeMode = themeMode, colorPalette = colorPalette) {
        CompositionLocalProvider(LocalShowRecordedBy provides showRecordedBy) {
        val firebaseUser = Firebase.auth.currentUser
        when (val sessionState = activationSessionState) {
            is ActivationSessionState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.testTag("activation_loading_indicator"))
                }
            }

            is ActivationSessionState.Unactivated -> {
                ActivationScreen(
                    userDisplayName = firebaseUser?.displayName.orEmpty(),
                    userEmail = firebaseUser?.email.orEmpty(),
                    statusError = sessionState.statusError,
                    activationError = activationError,
                    lockoutState = activationLockoutState,
                    isSubmitting = isActivatingCode,
                    onSubmitCode = viewModel::submitActivationCode,
                    onClearError = viewModel::clearActivationError,
                    onSignOutRequested = { showSignOutDialog = true }
                )
            }

            is ActivationSessionState.ActivatedMother,
            is ActivationSessionState.ActivatedArtisan -> AnimatedContent(
                targetState = isUnlocked,
                transitionSpec = {
                    if (targetState) {
                        (fadeIn(tween(durationMillis = 260, delayMillis = 50)) +
                            scaleIn(initialScale = 0.975f, animationSpec = tween(260)))
                            .togetherWith(
                                fadeOut(tween(durationMillis = 200)) +
                                    scaleOut(targetScale = 1.03f, animationSpec = tween(200))
                            )
                    } else {
                        (fadeIn(tween(durationMillis = 220)) +
                            scaleIn(initialScale = 0.985f, animationSpec = tween(220)))
                            .togetherWith(fadeOut(tween(durationMillis = 160)))
                    }
                },
                label = "pin_unlock_transition"
            ) { unlockedNow ->
                if (!unlockedNow) {
                    val lockRoleLabel = when {
                        isChildMode -> "Artisan Child"
                        else -> effectiveRole.displayName
                    }
                    PinLockScreen(
                        pinState = pinSecurityState,
                        userDisplayName = userProfile?.displayName?.ifBlank { null }
                            ?: firebaseUser?.displayName.orEmpty(),
                        userEmail = userProfile?.email?.ifBlank { null }
                            ?: firebaseUser?.email.orEmpty(),
                        roleLabel = lockRoleLabel,
                        isProcessing = isPinBusy,
                        onSetupPin = viewModel::setupPin,
                        onVerifyPin = viewModel::verifyPin,
                        onForgotPinVerifyGoogle = { onComplete ->
                            reauthenticateCurrentUserWithGoogle(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onReauthSuccess = {
                                    viewModel.resetPinAfterGoogleReauth()
                                    onComplete(true, null)
                                },
                                onReauthError = { msg ->
                                    onComplete(false, msg)
                                }
                            )
                        },
                        onSignOutRequested = { showSignOutDialog = true }
                    )
                } else {
                    BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(viewModel) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                viewModel.refreshPinSessionActivity()
                            }
                        }
                    }
            ) {
                val useRail = maxWidth >= 600.dp
                val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        CrochetTopBar(
                            title = when {
                                isChildMode -> previewChildArtisan?.artisanName
                                    ?: activeChildSession?.artisanName
                                    ?: "Artisan Portal"
                                currentTab == AppTab.DASHBOARD -> "Crochet Craft"
                                else -> currentTab.label
                            },
                            isOnline = isOnline,
                            effectiveRole = effectiveRole,
                            themeMode = themeMode,
                            isChildMode = isChildMode,
                            onOpenMaterialCalc = { currentTab = AppTab.MATERIAL_CALC },
                            onOpenSettings = { currentTab = AppTab.SETTINGS },
                            onLockAppNow = viewModel::lockAppNow,
                            onCycleThemeMode = {
                                val next = when (themeMode) {
                                    ThemeMode.SYSTEM -> ThemeMode.LIGHT
                                    ThemeMode.LIGHT -> ThemeMode.DARK
                                    ThemeMode.DARK -> ThemeMode.SYSTEM
                                }
                                viewModel.setThemeMode(next)
                            },
                            onSignOutRequested = { showSignOutDialog = true }
                        )
                    },
                bottomBar = {
                    if (!useRail && !isChildMode && !isImeVisible) {
                        val bottomTabs = remember(effectiveRole) {
                            allowedBottomBarTabsForRole(effectiveRole)
                        }
                        NavigationBar {
                            bottomTabs.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 2,
                                            softWrap = true,
                                            overflow = TextOverflow.Visible,
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                lineHeight = 12.sp,
                                                letterSpacing = 0.sp
                                            )
                                        )
                                    },
                                    alwaysShowLabel = true,
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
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
                        .consumeWindowInsets(innerPadding)
                        .imePadding()
                ) {
                    if (useRail && !isChildMode) {
                        val railTabs = remember(effectiveRole) {
                            allowedRailTabsForRole(effectiveRole)
                        }
                        NavigationRail {
                            railTabs.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 2,
                                            softWrap = true,
                                            overflow = TextOverflow.Visible,
                                            textAlign = TextAlign.Center
                                        )
                                    },
                                    modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        if (isInitialLoading) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        } else if (isChildMode) {
                            val targetArtisanId = previewChildArtisan?.id ?: activeChildSession?.artisanId.orEmpty()
                            val targetArtisanName = previewChildArtisan?.artisanName ?: activeChildSession?.artisanName.orEmpty()
                            val targetMotherUid = if (isPreviewChild) {
                                previewChildArtisan?.userId?.ifBlank { workspaceOwnerUid } ?: workspaceOwnerUid
                            } else {
                                activeChildSession?.motherUid.orEmpty()
                            }
                            val previewTargetAccNorm = com.example.model.HtOfficePaymentUtils.normalizeAccountNo(
                                previewChildArtisan?.accountNo.orEmpty()
                            )
                            val portalHtOfficePayments = if (isPreviewChild) {
                                htOfficePayments.filter {
                                    it.artisanId == targetArtisanId ||
                                        (previewTargetAccNorm.isNotBlank() && it.accountNoNormalized == previewTargetAccNorm)
                                }
                            } else {
                                childHtOfficePayments
                            }
                            ArtisanChildPortalScreen(
                                artisanId = targetArtisanId,
                                artisanName = targetArtisanName,
                                artisanProfile = previewChildArtisan ?: childArtisanProfile,
                                adminName = com.example.model.BirthdayWishEngine.resolveAdminDisplayName(
                                    userProfile = userProfile,
                                    usersById = usersById,
                                    artisan = previewChildArtisan ?: childArtisanProfile
                                ),
                                fellowBirthdayArtisans = if (isPreviewChild) artisans else childTeamBirthdayDirectory,
                                linkCode = previewChildArtisan?.activeLinkCode ?: activeChildSession?.linkCode.orEmpty(),
                                isPreviewMode = isPreviewChild,
                                isOnline = isOnline,
                                isSubmitting = isSubmitting,
                                toys = if (isPreviewChild) toys else childToys,
                                assignments = if (isPreviewChild) assignments.filter { it.artisanId == targetArtisanId } else childAssignments,
                                collections = if (isPreviewChild) collections.filter { it.artisanId == targetArtisanId } else childCollections,
                                progressEvents = if (isPreviewChild) progressEvents.filter { it.artisanId == targetArtisanId } else childProgressEvents,
                                dispatchReminders = if (isPreviewChild) dispatchReminders.filter { it.artisanId == targetArtisanId } else childDispatchReminders,
                                htOfficePayments = portalHtOfficePayments,
                                seenHtOfficePaymentKeys = seenHtOfficePaymentKeys,
                                suppressHtOfficePopup = showBirthdayPopup || showWarasPopup || (activeReminderPopup != null) || showSignOutDialog,
                                onMarkHtOfficePaymentsSeen = viewModel::markHtOfficePaymentsSeen,
                                ordersById = if (isPreviewChild) orders.associateBy { it.id } else emptyMap(),
                                scheduleConfig = artisanScheduleConfig,
                                shownPopupSlotsToday = shownPopupSlotsToday,
                                onSubmitCollection = { asg, amt, dateMillis, mode, remarks, onDone ->
                                    viewModel.submitChildCollection(
                                        motherUid = targetMotherUid,
                                        artisanId = targetArtisanId,
                                        artisanName = targetArtisanName,
                                        assignment = asg,
                                        amount = amt,
                                        collectionDateMillis = dateMillis,
                                        paymentMode = mode,
                                        remarks = remarks,
                                        onSuccess = onDone
                                    )
                                },
                                onSubmitProgress = { asg, qtyDelta, note, onDone ->
                                    viewModel.submitChildProgressEvent(
                                        motherUid = targetMotherUid,
                                        artisanId = targetArtisanId,
                                        artisanName = targetArtisanName,
                                        assignment = asg,
                                        qtyCompletedDelta = qtyDelta,
                                        note = note,
                                        onSuccess = onDone
                                    )
                                },
                                onDisconnectOrExitPreview = {
                                    if (isPreviewChild) {
                                        viewModel.setPreviewChildArtisan(null)
                                    } else {
                                        viewModel.unpairChildDevice()
                                    }
                                }
                            )
                        } else {
                            when (currentTab) {
                                AppTab.DASHBOARD -> DashboardScreen(
                                    userProfile = userProfile,
                                    effectiveRole = effectiveRole,
                                    toys = toys,
                                    artisans = artisans,
                                    orders = orders,
                                    assignments = assignments,
                                    dispatches = dispatches,
                                    collections = collections,
                                    progressEvents = progressEvents,
                                    usersById = usersById,
                                    isSubmitting = isSubmitting,
                                    onVerifyCollection = viewModel::verifyArtisanCollection,
                                    onVerifyProgress = viewModel::verifyProgressEvent,
                                    onNavigateTab = { targetTab ->
                                        if (targetTab in allowedTabsForRole(effectiveRole)) {
                                            currentTab = targetTab
                                        }
                                    }
                                )

                                AppTab.TOYS -> ToysAndMaterialsScreen(
                                    effectiveRole = effectiveRole,
                                    toys = toys,
                                    materials = materials,
                                    categories = categories,
                                    usersById = usersById,
                                    isSubmitting = isSubmitting,
                                    onSaveToy = viewModel::saveToy,
                                    onDeleteToy = viewModel::deleteToy,
                                    onSaveMaterial = viewModel::saveMaterial,
                                    onDeleteMaterial = viewModel::deleteMaterial,
                                    onAddCategory = viewModel::addCategory,
                                    onDeleteCategory = viewModel::deleteCategory,
                                    onOpenMaterialCalc = { currentTab = AppTab.MATERIAL_CALC }
                                )

                                AppTab.MATERIAL_CALC -> MaterialCalculationScreen(
                                    effectiveRole = effectiveRole,
                                    toys = toys,
                                    savedCalculations = savedCalculations,
                                    usersById = usersById,
                                    isSubmitting = isSubmitting,
                                    onSaveCalculation = viewModel::saveMaterialCalculation,
                                    onDeleteCalculation = viewModel::deleteMaterialCalculation,
                                    onNavigateToToys = { currentTab = AppTab.TOYS }
                                )

                                AppTab.ARTISANS -> ArtisansScreen(
                                    effectiveRole = effectiveRole,
                                    artisans = artisans,
                                    toys = toys,
                                    assignments = assignments,
                                    collections = collections,
                                    progressEvents = progressEvents,
                                    childSessions = childSessions,
                                    userProfile = userProfile,
                                    usersById = usersById,
                                    isSubmitting = isSubmitting,
                                    onSaveArtisan = viewModel::saveArtisan,
                                    onToggleArtisanActive = viewModel::setArtisanActive,
                                    onDeleteArtisan = viewModel::deleteArtisan,
                                    onRecordCollection = viewModel::recordArtisanCollection,
                                    onDeleteCollection = viewModel::deleteArtisanCollection,
                                    onDeleteProgress = viewModel::deleteProgressEvent,
                                    onVerifyCollection = viewModel::verifyArtisanCollection,
                                    onVerifyProgress = viewModel::verifyProgressEvent,
                                    onGenerateLinkCode = { artisan -> viewModel.generateArtisanLinkCode(artisan) },
                                    onRevokeChildLink = viewModel::revokeChildDeviceLink,
                                    onPreviewChildPortal = if (effectiveRole.isFullAdmin()) {
                                        { artisan -> viewModel.setPreviewChildArtisan(artisan) }
                                    } else null
                                )

                                AppTab.ORDERS -> OrdersScreen(
                                    effectiveRole = effectiveRole,
                                    toys = toys,
                                    artisans = artisans,
                                    orders = orders,
                                    assignments = assignments,
                                    dispatches = dispatches,
                                    collections = collections,
                                    usersById = usersById,
                                    isSubmitting = isSubmitting,
                                    defaultLeadTimeDays = artisanScheduleConfig.defaultLeadTimeDays,
                                    onCreateOrder = viewModel::createOrder,
                                    onUpdateOrder = viewModel::updateOrder,
                                    onDeleteOrder = viewModel::deleteOrder,
                                    onPlaceOrderToArtisans = viewModel::placeOrderToArtisans,
                                    onDeleteAssignment = viewModel::deleteAssignment
                                )

                                AppTab.DISPATCH -> DispatchScreen(
                                    userProfile = userProfile,
                                    effectiveRole = effectiveRole,
                                    assignments = assignments,
                                    progressEvents = progressEvents,
                                    dispatches = dispatches,
                                    usersById = usersById,
                                    isSubmitting = isSubmitting,
                                    onCreateDispatch = viewModel::createDispatch,
                                    onDeleteDispatch = viewModel::deleteDispatch,
                                    onNavigateToOrders = { currentTab = AppTab.ORDERS }
                                )

                                AppTab.REPORTS -> ReportsScreen(
                                    effectiveRole = effectiveRole,
                                    summary = reportSummary,
                                    filters = reportFilters,
                                    onSelectPeriod = viewModel::updateReportPeriod,
                                    onSelectGroupBy = viewModel::updateReportGroupBy,
                                    onSelectCustomRange = viewModel::updateCustomDateRange,
                                    onFeedback = viewModel::showFeedback
                                )

                                AppTab.HT_OFFICE_PAYMENTS -> HtOfficePaymentsScreen(
                                    effectiveRole = effectiveRole,
                                    artisans = artisans,
                                    savedPayments = htOfficePayments,
                                    pdfImportState = pdfImportState,
                                    isSubmitting = isSubmitting,
                                    onPickPdf = viewModel::loadPaymentPdf,
                                    onReparseDateOrder = viewModel::reparseLastPaymentPdfDateOrder,
                                    onToggleRowSelection = viewModel::togglePdfPaymentRowSelection,
                                    onSelectAllNewRows = viewModel::selectAllValidNewPdfPaymentRows,
                                    onSaveSelectedRows = { rows -> viewModel.saveSelectedPdfPaymentRows(rows) },
                                    onClearImport = viewModel::clearPdfPaymentImport,
                                    onDeleteSavedPayment = viewModel::deleteHtOfficePayment,
                                    onBackToDashboard = { currentTab = AppTab.DASHBOARD }
                                )

                                AppTab.SETTINGS -> SettingsScreen(
                                    currentUserId = currentUserId,
                                    userProfile = userProfile,
                                    actualRole = actualRole,
                                    effectiveRole = effectiveRole,
                                    allUsers = allUsers,
                                    childSessions = childSessions,
                                    collections = collections,
                                    progressEvents = progressEvents,
                                    themeMode = themeMode,
                                    colorPalette = colorPalette,
                                    showRecordedBy = showRecordedBy,
                                    scheduleConfig = artisanScheduleConfig,
                                    isOnline = isOnline,
                                    isSubmitting = isSubmitting,
                                    pinSecurityState = pinSecurityState,
                                    isPinBusy = isPinBusy,
                                    workspaceRecordCount = categories.size + materials.size + toys.size +
                                        artisans.size + orders.size + assignments.size +
                                        dispatchReminders.size + collections.size + progressEvents.size +
                                        dispatches.size + savedCalculations.size,
                                    backupOperationState = backupOperationState,
                                    pendingRestorePreview = pendingRestorePreview,
                                    lastBackupStatusMessage = lastBackupStatusMessage,
                                    defaultBackupFileNameProvider = viewModel::defaultBackupFileName,
                                    onExportBackupToUri = viewModel::exportBackupToUri,
                                    onShareBackupArchive = viewModel::shareBackupArchive,
                                    onInspectBackupUri = viewModel::inspectBackupFileForRestore,
                                    onConfirmRestoreBackup = viewModel::confirmRestoreBackup,
                                    onDismissRestorePreview = viewModel::dismissRestorePreview,
                                    onChangePin = viewModel::changePin,
                                    onLockAppNow = viewModel::lockAppNow,
                                    onUpdateDisplayName = viewModel::updateDisplayName,
                                    onUpdateMemberRole = viewModel::updateMemberRole,
                                    onUnregisterMember = viewModel::unregisterTeamMember,
                                    onChangeThemeMode = viewModel::setThemeMode,
                                    onChangeColorPalette = viewModel::setColorPalette,
                                    onChangeShowRecordedBy = viewModel::setShowRecordedBy,
                                    onChangeActiveHours = viewModel::setArtisanActiveHours,
                                    onChangeDefaultLeadTimeDays = viewModel::setDefaultLeadTimeDays,
                                    onOpenArtisansTab = {
                                        if (AppTab.ARTISANS in allowedTabsForRole(effectiveRole)) {
                                            currentTab = AppTab.ARTISANS
                                        }
                                    },
                                    onSignOutRequested = { showSignOutDialog = true }
                                )

                                AppTab.ACTIVATION_CODES -> ActivationCodesScreen(
                                    effectiveRole = effectiveRole,
                                    roleActivationCodes = roleActivationCodes,
                                    localPlaintextCodes = localPlaintextCodes,
                                    lastGeneratedCodeResult = lastGeneratedCodeResult,
                                    isSubmitting = isSubmitting,
                                    onGenerateActivationCode = { role, expDays, note ->
                                        viewModel.generateActivationCode(role, expDays, note)
                                    },
                                    onRevokeActivationCode = viewModel::revokeActivationCode,
                                    onRegenerateActivationCode = viewModel::regenerateActivationCode,
                                    onUpdateActivationCodeNote = viewModel::updateActivationCodeNote,
                                    onDeleteActivationCode = viewModel::deleteActivationCode,
                                    onClearGeneratedCodeBanner = viewModel::clearGeneratedCodeBanner,
                                    onCopyFeedback = viewModel::showFeedback,
                                    onOpenArtisansModule = {
                                        if (AppTab.ARTISANS in allowedTabsForRole(effectiveRole)) {
                                            currentTab = AppTab.ARTISANS
                                        }
                                    },
                                    onBackToDashboard = { currentTab = AppTab.DASHBOARD }
                                )
                            }
                        }
                    }
                }
            }
            }
            }
            }
        }

        if (showBirthdayPopup) {
            BirthdayCelebrationPopupDialog(
                birthdayArtisans = popupBirthdayArtisans,
                adminName = BirthdayWishEngine.resolveAdminDisplayName(
                    userProfile = userProfile,
                    usersById = usersById,
                    artisan = popupBirthdayArtisans.firstOrNull()
                ),
                onContinueToApp = {
                    viewModel.markBirthdayPopupSeen(popupBirthdayArtisans.map { it.id })
                    birthdayPopupDismissed = true
                },
                onDismiss = { birthdayPopupDismissed = true }
            )
        }

        if (showWarasPopup) {
            WarasCelebrationPopupDialog(
                warasArtisans = popupWarasArtisans,
                adminName = BirthdayWishEngine.resolveAdminDisplayName(
                    userProfile = userProfile,
                    usersById = usersById,
                    artisan = popupWarasArtisans.firstOrNull()
                ),
                onContinueToApp = {
                    viewModel.markWarasPopupSeen(popupWarasArtisans.map { it.id })
                    warasPopupDismissed = true
                },
                onDismiss = { warasPopupDismissed = true }
            )
        }

        if (isUnlocked && activeReminderPopup != null && !showBirthdayPopup && !showWarasPopup) {
            DispatchReminderPopupDialog(
                prompt = activeReminderPopup!!,
                onDismiss = viewModel::dismissReminderPopup
            )
        }

        if (showSignOutDialog) {
            ConfirmationDialog(
                title = "Sign Out",
                message = "Sign out of Crochet Craft? Offline cached data remains synced with your Google account.",
                confirmLabel = "Sign Out",
                onConfirm = {
                    showSignOutDialog = false
                    signOutUser(credentialManager, scope)
                },
                onDismiss = { showSignOutDialog = false }
            )
        }

        }
    }
}

private fun allowedTabsForRole(role: UserRole): Set<AppTab> = when (role) {
    UserRole.ADMIN -> AppTab.entries.toSet()
    UserRole.ORDER_MANAGER -> AppTab.entries.filter { it != AppTab.ACTIVATION_CODES }.toSet()
    UserRole.DISPATCHER -> setOf(AppTab.DASHBOARD, AppTab.DISPATCH, AppTab.REPORTS, AppTab.SETTINGS)
}

private fun allowedBottomBarTabsForRole(role: UserRole): List<AppTab> =
    allowedTabsForRole(role).filter {
        it != AppTab.SETTINGS &&
            it != AppTab.MATERIAL_CALC &&
            it != AppTab.HT_OFFICE_PAYMENTS &&
            it != AppTab.ACTIVATION_CODES
    }

private fun allowedRailTabsForRole(role: UserRole): List<AppTab> =
    allowedTabsForRole(role).filter { it != AppTab.SETTINGS }

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.DASHBOARD -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
    AppTab.TOYS -> if (selected) Icons.Filled.Inventory2 else Icons.Outlined.Inventory2
    AppTab.MATERIAL_CALC -> if (selected) Icons.Filled.Calculate else Icons.Outlined.Calculate
    AppTab.ARTISANS -> if (selected) Icons.Filled.Groups else Icons.Outlined.Groups
    AppTab.ORDERS -> if (selected) Icons.Filled.ShoppingBag else Icons.Outlined.ShoppingBag
    AppTab.DISPATCH -> if (selected) Icons.Filled.LocalShipping else Icons.Outlined.LocalShipping
    AppTab.REPORTS -> if (selected) Icons.Filled.Assessment else Icons.Outlined.Assessment
    AppTab.HT_OFFICE_PAYMENTS -> if (selected) Icons.Filled.Assessment else Icons.Outlined.Assessment
    AppTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
    AppTab.ACTIVATION_CODES -> if (selected) Icons.Filled.VpnKey else Icons.Outlined.VpnKey
}
