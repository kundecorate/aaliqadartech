package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AssignmentPlacementDraft
import com.example.data.BackupArchive
import com.example.data.BackupRestoreCodec
import com.example.data.BackupRestoreRepository
import com.example.data.ChildSyncRepository
import com.example.data.CrochetCraftRepository
import com.example.data.DispatchEntryDraft
import com.example.data.ExtractedPdfPaymentDocument
import com.example.data.ExtractedPdfPaymentRow
import com.example.data.HtOfficePaymentDraft
import com.example.data.NetworkStatusObserver
import com.example.data.PdfBoxPaymentExtractor
import com.example.data.PhotoSyncCodec
import com.example.data.RestoreMode
import com.example.data.ThemePreferences
import com.example.model.AppColorPalette
import com.example.model.Artisan
import com.example.model.ArtisanAssignment
import com.example.model.ArtisanChildSession
import com.example.model.ArtisanPaymentCollection
import com.example.model.ArtisanProgressEvent
import com.example.model.ArtisanScheduleConfig
import com.example.model.CollectionVerificationStatus
import com.example.model.DispatchCalendarEngine
import com.example.model.DispatchReminder
import com.example.model.HtOfficePayment
import com.example.model.HtOfficePaymentUtils
import com.example.model.MaterialCalculationLineItem
import com.example.model.MaterialCalculationRecord
import com.example.model.MaterialItem
import com.example.model.OrderDispatch
import com.example.model.OrderStatus
import com.example.model.PaymentMode
import com.example.model.ProgressEventStatus
import com.example.model.ReminderPopupPrompt
import com.example.model.ReportAggregator
import com.example.model.ReportGroupBy
import com.example.model.ReportPeriodFilter
import com.example.model.ReportSummary
import com.example.model.ThemeMode
import com.example.model.Toy
import com.example.model.ToyCategory
import com.example.model.ToyMaterialEntry
import com.example.model.ToyOrder
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.Validators
import com.example.model.formatInr
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import com.example.data.GeneratedActivationCodeResult
import com.example.model.RoleActivationCode
import com.example.security.ActivationCodeCrypto
import com.example.security.ActivationCodeRoute
import com.example.security.ActivationLockoutSnapshot
import com.example.security.ActivationRateLimiter
import com.example.security.AdminIssuedCodeCache
import com.example.notifications.SubmissionNotificationHelper
import com.example.notifications.SubmissionNotificationTracker
import com.example.security.PinActionResult
import com.example.security.PinSecurityCoordinator
import com.example.security.PinSecurityState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface ActivationSessionState {
    data object Loading : ActivationSessionState
    data class Unactivated(val statusError: String? = null) : ActivationSessionState
    data class ActivatedMother(val profile: UserProfile) : ActivationSessionState
    data class ActivatedArtisan(val session: ArtisanChildSession) : ActivationSessionState
}

sealed interface BackupOperationState {
    data object Idle : BackupOperationState
    data object Exporting : BackupOperationState
    data object ParsingBackup : BackupOperationState
    data class Restoring(
        val stage: String,
        val processed: Int,
        val total: Int
    ) : BackupOperationState
}

data class ReportFilterState(
    val periodFilter: ReportPeriodFilter = ReportPeriodFilter.MONTH,
    val groupBy: ReportGroupBy = ReportGroupBy.CATEGORY,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null
)

sealed interface PdfImportUiState {
    data object Idle : PdfImportUiState
    data class Parsing(val fileName: String) : PdfImportUiState
    data class Loaded(
        val document: ExtractedPdfPaymentDocument,
        val selectedRowIds: Set<String>,
        val preferDayFirstDate: Boolean = true,
        val isSaving: Boolean = false,
        val lastSaveSummary: String? = null
    ) : PdfImportUiState
    data class Error(val message: String) : PdfImportUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: CrochetCraftRepository,
    private val childSyncRepository: ChildSyncRepository,
    private val themePreferences: ThemePreferences,
    networkObserver: NetworkStatusObserver,
    private val currentUserId: String,
    private val pinSecurityCoordinator: PinSecurityCoordinator,
    private val activationRateLimiter: ActivationRateLimiter,
    private val adminIssuedCodeCache: AdminIssuedCodeCache? = null,
    private val appContext: Context? = null,
    private val backupRestoreRepository: BackupRestoreRepository? = null
) : ViewModel() {

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private val submissionNotificationTracker = SubmissionNotificationTracker()
    private val submissionNotificationHelper = appContext?.let { SubmissionNotificationHelper(it) }
    private val pdfExtractor: PdfBoxPaymentExtractor? by lazy {
        appContext?.let { PdfBoxPaymentExtractor(it) }
    }
    private var lastLoadedPdfUri: Uri? = null

    val pinSecurityState: StateFlow<PinSecurityState> = pinSecurityCoordinator.state
    val activationLockoutState: StateFlow<ActivationLockoutSnapshot> = activationRateLimiter.state

    private val _isPinBusy = MutableStateFlow(false)
    val isPinBusy: StateFlow<Boolean> = _isPinBusy.asStateFlow()

    private val _bootstrapComplete = MutableStateFlow(false)
    private val _bootstrapError = MutableStateFlow<String?>(null)
    private val _activationError = MutableStateFlow<String?>(null)
    val activationError: StateFlow<String?> = _activationError.asStateFlow()

    private val _isActivatingCode = MutableStateFlow(false)
    val isActivatingCode: StateFlow<Boolean> = _isActivatingCode.asStateFlow()

    private val _lastGeneratedCodeResult = MutableStateFlow<GeneratedActivationCodeResult?>(null)
    val lastGeneratedCodeResult: StateFlow<GeneratedActivationCodeResult?> = _lastGeneratedCodeResult.asStateFlow()

    private val _localPlaintextCodes = MutableStateFlow<Map<String, String>>(emptyMap())
    val localPlaintextCodes: StateFlow<Map<String, String>> = _localPlaintextCodes.asStateFlow()

    private fun currentFirebaseUserOrNull() =
        try {
            Firebase.auth.currentUser
        } catch (_: IllegalStateException) {
            null
        }

    private val attemptedToyPhotoSyncKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    private fun syncPendingLocalToyPhotos(
        toys: List<Toy>,
        role: UserRole = effectiveRole.value
    ) {
        val ctx = appContext ?: return
        if (!role.canManageMasterData()) return
        val pending = toys.filter { toy ->
            PhotoSyncCodec.isLocalDeviceUri(toy.photoUri) &&
                attemptedToyPhotoSyncKeys.add("${toy.userId}:${toy.id}")
        }
        if (pending.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            pending.forEach { toy ->
                val key = "${toy.userId}:${toy.id}"
                val encoded = PhotoSyncCodec.encodeIfLocalReadable(ctx, toy.photoUri)
                if (encoded != null) {
                    val result = repository.syncToyPhoto(
                        toyId = toy.id,
                        ownerUid = toy.userId,
                        encodedPhotoDataUri = encoded
                    )
                    if (result.isFailure) {
                        attemptedToyPhotoSyncKeys.remove(key)
                    }
                }
            }
        }
    }

    private fun <T> Flow<T>.retryOnTransientFirestoreError(maxRetries: Int = 3): Flow<T> =
        this.retryWhen { error, attempt ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            val isTransient = firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                firestoreError?.code == FirebaseFirestoreException.Code.UNAVAILABLE
            if (isTransient && attempt < maxRetries && currentFirebaseUserOrNull() != null) {
                delay(350L * (attempt + 1))
                true
            } else {
                false
            }
        }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.retryOnTransientFirestoreError()
            .map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val isBootstrappedAdmin: Boolean =
        currentFirebaseUserOrNull()?.let {
            it.email.equals("kundecorate@gmail.com", ignoreCase = true) && it.isEmailVerified
        } == true

    private sealed interface MotherAccessMode {
        data object WaitingForProfile : MotherAccessMode
        data object ChildDevice : MotherAccessMode
        data object AdminOrgWide : MotherAccessMode
        data class TeamWorkspace(val workspaceUid: String) : MotherAccessMode
    }

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow("profile")

    private val activeChildSessionState: StateFlow<UiState<ArtisanChildSession?>> =
        childSyncRepository.observeActiveChildSession(currentUserId)
            .toUiStateFlow("child_session")

    val activeChildSession: StateFlow<ArtisanChildSession?> = combine(
        activeChildSessionState,
        _isActivatingCode
    ) { childUi, activating ->
        if (activating) null else (childUi as? UiState.Success)?.data
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val activationSessionState: StateFlow<ActivationSessionState> = combine(
        userProfileState,
        activeChildSessionState,
        _bootstrapComplete,
        _bootstrapError,
        _isActivatingCode
    ) { profileUi, childUi, bootstrapped, bootErr, activating ->
        val childSession = (childUi as? UiState.Success)?.data
        val profile = (profileUi as? UiState.Success)?.data
        when {
            activating -> ActivationSessionState.Unactivated(null)
            !bootstrapped && isBootstrappedAdmin -> ActivationSessionState.Loading
            childUi is UiState.Loading || profileUi is UiState.Loading -> ActivationSessionState.Loading
            childSession != null -> ActivationSessionState.ActivatedArtisan(childSession)
            profile != null -> ActivationSessionState.ActivatedMother(profile)
            profileUi is UiState.Error -> ActivationSessionState.Unactivated(profileUi.message)
            isBootstrappedAdmin && bootErr != null -> ActivationSessionState.Unactivated(bootErr)
            else -> ActivationSessionState.Unactivated(null)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ActivationSessionState.Loading)

    private val resolvedWorkspaceOwnerUid: Flow<String?> = combine(
        userProfileState,
        _isActivatingCode
    ) { profileUi, activating ->
        profileUi to activating
    }.flatMapLatest { (profileUi, activating) ->
        if (activating) {
            flowOf(null)
        } else {
            val profile = (profileUi as? UiState.Success)?.data
            if (isBootstrappedAdmin || profile != null) {
                repository.observeWorkspaceOwnerUid(currentUserId)
                    .map<String, String?> { it }
                    .catch { emit(currentUserId) }
            } else {
                flowOf(null)
            }
        }
    }

    val workspaceOwnerUid: StateFlow<String> = resolvedWorkspaceOwnerUid
        .map { it?.takeIf { uid -> uid.isNotBlank() } ?: currentUserId }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), currentUserId)

    private val motherAccessMode: Flow<MotherAccessMode> = combine(
        userProfileState,
        activeChildSessionState,
        resolvedWorkspaceOwnerUid,
        _isActivatingCode
    ) { profileUi, childUi, workspaceUid, activating ->
        val childSession = (childUi as? UiState.Success)?.data
        when {
            activating -> MotherAccessMode.WaitingForProfile
            childUi is UiState.Loading -> MotherAccessMode.WaitingForProfile
            childSession != null -> MotherAccessMode.ChildDevice
            isBootstrappedAdmin -> MotherAccessMode.AdminOrgWide
            profileUi is UiState.Loading -> MotherAccessMode.WaitingForProfile
            profileUi is UiState.Success -> {
                val profile = profileUi.data
                when {
                    profile == null -> MotherAccessMode.WaitingForProfile
                    profile.roleEnum == UserRole.ADMIN -> MotherAccessMode.AdminOrgWide
                    workspaceUid.isNullOrBlank() -> MotherAccessMode.WaitingForProfile
                    else -> MotherAccessMode.TeamWorkspace(workspaceUid)
                }
            }
            else -> MotherAccessMode.WaitingForProfile
        }
    }

    private fun <T> observeMotherScopedList(
        label: String,
        adminFlow: () -> Flow<List<T>>,
        workspaceFlow: (String) -> Flow<List<T>>
    ): StateFlow<UiState<List<T>>> =
        motherAccessMode
            .flatMapLatest { mode ->
                when (mode) {
                    MotherAccessMode.WaitingForProfile -> emptyFlow()
                    MotherAccessMode.ChildDevice -> flowOf(emptyList())
                    MotherAccessMode.AdminOrgWide -> adminFlow()
                    is MotherAccessMode.TeamWorkspace -> workspaceFlow(mode.workspaceUid)
                }
            }
            .toUiStateFlow(label)

    val categoriesState: StateFlow<UiState<List<ToyCategory>>> =
        observeMotherScopedList("categories", repository::observeAllCategories, repository::observeCategories)

    val materialsState: StateFlow<UiState<List<MaterialItem>>> =
        observeMotherScopedList("materials", repository::observeAllMaterials, repository::observeMaterials)

    private fun mergeToysPreferringSyncedPhotos(primary: List<Toy>, secondary: List<Toy>): List<Toy> {
        val merged = linkedMapOf<String, Toy>()
        (primary + secondary).forEach { candidate ->
            val key = "${candidate.userId}:${candidate.id}"
            val existing = merged[key]
            if (existing == null) {
                merged[key] = candidate
            } else {
                val existingSynced = PhotoSyncCodec.isSyncedDataUri(existing.photoUri)
                val candidateSynced = PhotoSyncCodec.isSyncedDataUri(candidate.photoUri)
                val existingHasPhoto = !existing.photoUri.isNullOrBlank()
                val candidateHasPhoto = !candidate.photoUri.isNullOrBlank()
                if ((!existingSynced && candidateSynced) || (!existingHasPhoto && candidateHasPhoto)) {
                    merged[key] = candidate
                }
            }
        }
        return merged.values.sortedBy { it.toyName.lowercase() }
    }

    val toysState: StateFlow<UiState<List<Toy>>> =
        observeMotherScopedList("toys", repository::observeAllToys) { workspaceUid ->
            combine(
                repository.observeToys(workspaceUid).catch { emit(emptyList()) },
                repository.observeAllToys().catch { emit(emptyList()) }
            ) { workspaceToys, allToys ->
                mergeToysPreferringSyncedPhotos(workspaceToys, allToys)
            }
        }

    val artisansState: StateFlow<UiState<List<Artisan>>> =
        observeMotherScopedList("artisans", repository::observeAllArtisans, repository::observeArtisans)

    val ordersState: StateFlow<UiState<List<ToyOrder>>> =
        observeMotherScopedList("orders", repository::observeAllOrders, repository::observeOrders)

    val assignmentsState: StateFlow<UiState<List<ArtisanAssignment>>> =
        observeMotherScopedList("assignments", repository::observeAllAssignments, repository::observeAssignments)

    val collectionsState: StateFlow<UiState<List<ArtisanPaymentCollection>>> =
        observeMotherScopedList("artisan_collections", repository::observeAllArtisanCollections, repository::observeArtisanCollections)

    val dispatchesState: StateFlow<UiState<List<OrderDispatch>>> =
        observeMotherScopedList("dispatches", repository::observeAllDispatches, repository::observeDispatches)

    val dispatchRemindersState: StateFlow<UiState<List<DispatchReminder>>> =
        observeMotherScopedList("dispatch_reminders", repository::observeAllDispatchReminders, repository::observeDispatchReminders)

    val materialCalculationsState: StateFlow<UiState<List<MaterialCalculationRecord>>> =
        observeMotherScopedList("material_calculations", repository::observeAllMaterialCalculations, repository::observeMaterialCalculations)

    val htOfficePaymentsState: StateFlow<UiState<List<HtOfficePayment>>> =
        observeMotherScopedList("ht_office_payments", repository::observeAllHtOfficePayments, repository::observeHtOfficePayments)

    val childSessionsState: StateFlow<UiState<List<ArtisanChildSession>>> =
        observeMotherScopedList("child_sessions", childSyncRepository::observeAllChildSessions, childSyncRepository::observeMotherChildSessions)

    val progressEventsState: StateFlow<UiState<List<ArtisanProgressEvent>>> =
        observeMotherScopedList("progress_events", childSyncRepository::observeAllProgressEvents, childSyncRepository::observeMotherProgressEvents)

    val childArtisanProfile: StateFlow<Artisan?> = activeChildSession
        .flatMapLatest { session ->
            if (session == null) flowOf(null)
            else childSyncRepository.observeChildArtisanProfile(session.motherUid, session.artisanId)
                .retryOnTransientFirestoreError()
                .catch { emit(null) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val childToys: StateFlow<List<Toy>> = activeChildSession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList())
            else combine(
                childSyncRepository.observeChildToys(session.motherUid)
                    .retryOnTransientFirestoreError()
                    .catch { emit(emptyList()) },
                childSyncRepository.observeAllChildToys()
                    .retryOnTransientFirestoreError()
                    .catch { emit(emptyList()) }
            ) { directToys, allToys ->
                mergeToysPreferringSyncedPhotos(directToys, allToys)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val childTeamBirthdayDirectory: StateFlow<List<Artisan>> = activeChildSession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList())
            else childSyncRepository.observeAllTeamArtisanBirthdays()
                .map { list -> list.map { it.asCelebrationArtisan } }
                .retryOnTransientFirestoreError()
                .catch {
                    emitAllFallbackTeamBirthdays(session.motherUid)
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private suspend fun kotlinx.coroutines.flow.FlowCollector<List<Artisan>>.emitAllFallbackTeamBirthdays(motherUid: String) {
        childSyncRepository.observeTeamArtisanBirthdays(motherUid)
            .map { list -> list.map { it.asCelebrationArtisan } }
            .retryOnTransientFirestoreError()
            .catch { emit(emptyList()) }
            .collect { emit(it) }
    }

    val childAssignments: StateFlow<List<ArtisanAssignment>> = activeChildSession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList())
            else childSyncRepository.observeChildAssignments(session.motherUid, session.artisanId)
                .retryOnTransientFirestoreError()
                .catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val childCollections: StateFlow<List<ArtisanPaymentCollection>> = activeChildSession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList())
            else childSyncRepository.observeChildCollections(session.motherUid, session.artisanId)
                .retryOnTransientFirestoreError()
                .catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val childProgressEvents: StateFlow<List<ArtisanProgressEvent>> = activeChildSession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList())
            else childSyncRepository.observeChildProgressEvents(session.motherUid, session.artisanId)
                .retryOnTransientFirestoreError()
                .catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val childDispatchReminders: StateFlow<List<DispatchReminder>> = activeChildSession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList())
            else childSyncRepository.observeChildDispatchReminders(session.motherUid, session.artisanId)
                .retryOnTransientFirestoreError()
                .catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val childHtOfficePayments: StateFlow<List<HtOfficePayment>> = activeChildSession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList())
            else childSyncRepository.observeChildHtOfficePayments(session.motherUid, session.artisanId)
                .retryOnTransientFirestoreError()
                .catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private val _previewChildArtisan = MutableStateFlow<Artisan?>(null)
    val previewChildArtisan: StateFlow<Artisan?> = _previewChildArtisan.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkObserver.observeIsOnline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), true)

    val themeMode: StateFlow<ThemeMode> = themePreferences.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ThemeMode.SYSTEM)

    val colorPalette: StateFlow<AppColorPalette> = themePreferences.colorPalette
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AppColorPalette.ARTISAN_TEAL)

    val showRecordedBy: StateFlow<Boolean> = themePreferences.showRecordedBy
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), true)

    val artisanScheduleConfig: StateFlow<ArtisanScheduleConfig> = themePreferences.artisanScheduleConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ArtisanScheduleConfig())

    val shownPopupSlotsToday: StateFlow<Set<Int>> = combine(activeChildSession, _previewChildArtisan) { session, preview ->
        preview?.id ?: session?.artisanId.orEmpty()
    }.flatMapLatest { artisanId ->
        if (artisanId.isBlank()) flowOf(emptySet())
        else themePreferences.observeShownPopupSlots(artisanId, DispatchCalendarEngine.formatLocalDateKey())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    private val birthdayPopupScopeKey: Flow<String> = combine(activeChildSession, _previewChildArtisan) { session, preview ->
        val childId = preview?.id ?: session?.artisanId
        if (!childId.isNullOrBlank()) {
            "child_$childId"
        } else {
            "user_${currentUserId.ifBlank { "default" }}"
        }
    }.distinctUntilChanged()

    val seenBirthdayPopupRecord: StateFlow<Pair<String, Set<String>>?> = birthdayPopupScopeKey
        .flatMapLatest { scopeKey ->
            themePreferences.observeSeenBirthdayRecord(scopeKey)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val seenWarasPopupRecord: StateFlow<Pair<String, Set<String>>?> = birthdayPopupScopeKey
        .flatMapLatest { scopeKey ->
            themePreferences.observeSeenWarasRecord(scopeKey)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val seenHtOfficePaymentKeys: StateFlow<Set<String>?> = combine(activeChildSession, _previewChildArtisan) { session, preview ->
        preview?.id ?: session?.artisanId.orEmpty()
    }.distinctUntilChanged().flatMapLatest { artisanId ->
        if (artisanId.isBlank()) flowOf(null)
        else themePreferences.observeSeenHtOfficePaymentKeys("child_$artisanId")
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    private val _activeReminderPopup = MutableStateFlow<ReminderPopupPrompt?>(null)
    val activeReminderPopup: StateFlow<ReminderPopupPrompt?> = _activeReminderPopup.asStateFlow()

    val effectiveRole: StateFlow<UserRole> = userProfileState.map { profileUi ->
        val fallback = if (isBootstrappedAdmin) UserRole.ADMIN else UserRole.DISPATCHER
        (profileUi as? UiState.Success)?.data?.roleEnum ?: fallback
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        if (isBootstrappedAdmin) UserRole.ADMIN else UserRole.DISPATCHER
    )

    val allUsersState: StateFlow<UiState<List<UserProfile>>> = combine(
        userProfileState,
        _isActivatingCode
    ) { profileUi, activating ->
        profileUi to activating
    }.flatMapLatest { (profileUi, activating) ->
        if (activating) {
            flowOf(UiState.Success(emptyList()))
        } else {
            val actual = (profileUi as? UiState.Success)?.data?.roleEnum
            if (isBootstrappedAdmin || actual == UserRole.ADMIN) {
                repository.observeAllUserProfiles()
                    .retryOnTransientFirestoreError()
                    .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                    .catch { err ->
                        val fsErr = generateSequence(err) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && err is CancellationException) throw err
                        emit(UiState.Success(emptyList()))
                    }
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val roleActivationCodesState: StateFlow<UiState<List<RoleActivationCode>>> = combine(
        userProfileState,
        _isActivatingCode
    ) { profileUi, activating ->
        profileUi to activating
    }.flatMapLatest { (profileUi, activating) ->
        if (activating) {
            flowOf(UiState.Success(emptyList()))
        } else {
            val actual = (profileUi as? UiState.Success)?.data?.roleEnum
            if (isBootstrappedAdmin || actual == UserRole.ADMIN) {
                repository.observeRoleActivationCodes()
                    .retryOnTransientFirestoreError()
                    .map<List<RoleActivationCode>, UiState<List<RoleActivationCode>>> { codes ->
                        if (adminIssuedCodeCache != null && codes.isNotEmpty()) {
                            _localPlaintextCodes.value = adminIssuedCodeCache.getAllForHashes(
                                codes.mapNotNull { it.codeHash.takeIf { h -> h.isNotBlank() } }
                            )
                        }
                        UiState.Success(codes)
                    }
                    .catch { err ->
                        val fsErr = generateSequence(err) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && err is CancellationException) throw err
                        emit(UiState.Error(err.localizedMessage ?: "Failed to load activation codes"))
                    }
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    private val _reportFilters = MutableStateFlow(ReportFilterState())
    val reportFilters: StateFlow<ReportFilterState> = _reportFilters.asStateFlow()

    val reportSummary: StateFlow<ReportSummary> = combine(
        ordersState,
        assignmentsState,
        dispatchesState,
        toysState,
        _reportFilters
    ) { ordersUi, assignmentsUi, dispatchesUi, toysUi, filters ->
        val orders = (ordersUi as? UiState.Success)?.data.orEmpty()
        val assignments = (assignmentsUi as? UiState.Success)?.data.orEmpty()
        val dispatches = (dispatchesUi as? UiState.Success)?.data.orEmpty()
        val toys = (toysUi as? UiState.Success)?.data.orEmpty()
        ReportAggregator.aggregate(
            orders = orders,
            assignments = assignments,
            dispatches = dispatches,
            toys = toys,
            periodFilter = filters.periodFilter,
            groupBy = filters.groupBy,
            customStartMillis = filters.customStartMillis,
            customEndMillis = filters.customEndMillis
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ReportAggregator.aggregate(
            emptyList(), emptyList(), emptyList(), emptyList(),
            ReportPeriodFilter.MONTH, ReportGroupBy.CATEGORY, null, null
        )
    )

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _backupOperationState = MutableStateFlow<BackupOperationState>(BackupOperationState.Idle)
    val backupOperationState: StateFlow<BackupOperationState> = _backupOperationState.asStateFlow()

    private val _pendingRestorePreview = MutableStateFlow<BackupArchive?>(null)
    val pendingRestorePreview: StateFlow<BackupArchive?> = _pendingRestorePreview.asStateFlow()

    private val _lastBackupStatusMessage = MutableStateFlow<String?>(null)
    val lastBackupStatusMessage: StateFlow<String?> = _lastBackupStatusMessage.asStateFlow()

    private val _pdfImportState = MutableStateFlow<PdfImportUiState>(PdfImportUiState.Idle)
    val pdfImportState: StateFlow<PdfImportUiState> = _pdfImportState.asStateFlow()

    init {
        val currentUser = currentFirebaseUserOrNull()
        if (currentUser != null) {
            viewModelScope.launch {
                val res = repository.ensureBootstrappedAdminProfile(currentUser)
                if (res.isFailure && isBootstrappedAdmin) {
                    _bootstrapError.value = res.exceptionOrNull()?.localizedMessage
                        ?: "Failed to initialize Admin session"
                }
                _bootstrapComplete.value = true
            }
        } else {
            _bootstrapComplete.value = true
        }
        viewModelScope.launch {
            activationRateLimiter.initialize()
            repository.getActivationAttemptState(currentUserId)?.let { backendState ->
                activationRateLimiter.syncFromBackend(
                    failedAttempts = backendState.failedAttempts,
                    lockoutTier = backendState.lockoutTier,
                    lockedUntilWallMs = backendState.lockedUntilMillis
                )
            }
        }
        viewModelScope.launch {
            pinSecurityCoordinator.initialize()
            var popupEvalCounter = 0
            while (isActive) {
                delay(1000L)
                pinSecurityCoordinator.evaluateTickAndSession()
                activationRateLimiter.evaluateTick()
                if (popupEvalCounter % 15 == 0) {
                    evaluateArtisanReminderPopup()
                }
                popupEvalCounter++
            }
        }
        viewModelScope.launch {
            combine(toysState, effectiveRole) { uiState, role ->
                uiState to role
            }.collect { (uiState, role) ->
                if (!role.canManageMasterData()) return@collect
                val toys = (uiState as? UiState.Success)?.data ?: return@collect
                syncPendingLocalToyPhotos(toys, role)
            }
        }
        viewModelScope.launch {
            var lastBirthdayDigest = ""
            combine(artisansState, effectiveRole) { uiState, role ->
                uiState to role
            }.collect { (uiState, role) ->
                if (!role.canManageMasterData()) return@collect
                val artisans = (uiState as? UiState.Success)?.data ?: return@collect
                val digest = artisans
                    .filter { it.id.isNotBlank() && (it.dobMillis != null || it.warasMillis != null) }
                    .joinToString("|") { "${it.id}:${it.dobMillis}:${it.warasMillis}:${it.artisanName}:${it.active}" }
                if (digest.isNotEmpty() && digest != lastBirthdayDigest) {
                    val result = repository.syncArtisanBirthdays(artisans)
                    if (result.isSuccess) {
                        lastBirthdayDigest = digest
                    }
                }
            }
        }
        if (submissionNotificationHelper != null) {
            viewModelScope.launch {
                combine(collectionsState, motherAccessMode) { colUi, mode ->
                    colUi to (mode is MotherAccessMode.AdminOrgWide || mode is MotherAccessMode.TeamWorkspace)
                }.collect { (colUi, isMotherMode) ->
                    if (!isMotherMode) {
                        submissionNotificationTracker.resetMotherCollectionsTracking()
                        return@collect
                    }
                    val items = (colUi as? UiState.Success)?.data ?: return@collect
                    submissionNotificationTracker
                        .onMotherCollectionsUpdated(items, currentUserId)
                        .forEach { submissionNotificationHelper.showNotification(it) }
                }
            }
            viewModelScope.launch {
                combine(progressEventsState, motherAccessMode) { progUi, mode ->
                    progUi to (mode is MotherAccessMode.AdminOrgWide || mode is MotherAccessMode.TeamWorkspace)
                }.collect { (progUi, isMotherMode) ->
                    if (!isMotherMode) {
                        submissionNotificationTracker.resetMotherProgressTracking()
                        return@collect
                    }
                    val items = (progUi as? UiState.Success)?.data ?: return@collect
                    submissionNotificationTracker
                        .onMotherProgressUpdated(items, currentUserId)
                        .forEach { submissionNotificationHelper.showNotification(it) }
                }
            }
            viewModelScope.launch {
                combine(childCollections, activeChildSession) { items, session ->
                    items to session
                }.collect { (items, session) ->
                    if (session == null) {
                        submissionNotificationTracker.resetChildCollectionsTracking()
                        return@collect
                    }
                    submissionNotificationTracker
                        .onChildCollectionsUpdated(items)
                        .forEach { submissionNotificationHelper.showNotification(it) }
                }
            }
            viewModelScope.launch {
                combine(childProgressEvents, activeChildSession) { items, session ->
                    items to session
                }.collect { (items, session) ->
                    if (session == null) {
                        submissionNotificationTracker.resetChildProgressTracking()
                        return@collect
                    }
                    submissionNotificationTracker
                        .onChildProgressUpdated(items)
                        .forEach { submissionNotificationHelper.showNotification(it) }
                }
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showFeedback(message: String) {
        _feedbackMessage.value = message
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            themePreferences.setThemeMode(mode)
        }
    }

    fun setColorPalette(palette: AppColorPalette) {
        viewModelScope.launch {
            themePreferences.setColorPalette(palette)
        }
    }

    fun setShowRecordedBy(visible: Boolean) {
        viewModelScope.launch {
            themePreferences.setShowRecordedBy(visible)
        }
    }

    fun clearActivationError() {
        _activationError.value = null
    }

    fun clearGeneratedCodeBanner() {
        _lastGeneratedCodeResult.value = null
    }

    fun submitActivationCode(rawCode: String) {
        val currentLock = activationLockoutState.value
        if (currentLock.isLockedOut) {
            _activationError.value = "Too many failed attempts. Try again in ${currentLock.remainingLockSeconds}s."
            return
        }
        val cleanTrimmed = rawCode.trim()
        if (cleanTrimmed.isEmpty()) {
            _activationError.value = "Please enter your Activation Code to continue."
            return
        }

        viewModelScope.launch {
            _isActivatingCode.value = true
            _activationError.value = null
            when (val route = ActivationCodeCrypto.classifyCode(cleanTrimmed)) {
                is ActivationCodeRoute.Invalid -> {
                    val nextLock = activationRateLimiter.recordFailure()
                    repository.recordFailedActivationAttempt(
                        uid = currentUserId,
                        failedAttempts = nextLock.failedAttempts,
                        lockoutTier = nextLock.lockoutTier,
                        lockedUntilMillis = nextLock.lockUntilWallMs
                    )
                    val rem = ActivationRateLimiter.MAX_FAILED_ATTEMPTS - nextLock.failedAttempts
                    _activationError.value = if (nextLock.isLockedOut) {
                        "Too many failed attempts. Please wait ${nextLock.remainingLockSeconds}s before trying again."
                    } else {
                        "${route.message} ($rem attempts remaining before cooldown)"
                    }
                }
                is ActivationCodeRoute.ArtisanLink -> {
                    // Reuse existing Artisan verification & pairing workflow without creating duplicate Artisan records
                    val res = childSyncRepository.pairChildDeviceWithCode(route.normalizedCode)
                    res.fold(
                        onSuccess = { session ->
                            activationRateLimiter.resetOnSuccess()
                            _feedbackMessage.value = "Activated as Artisan: ${session.artisanName}"
                        },
                        onFailure = { err ->
                            handleActivationFailure(err, "Invalid or inactive Artisan activation code.")
                        }
                    )
                }
                is ActivationCodeRoute.RoleActivation -> {
                    val res = repository.redeemRoleActivationCode(route.normalizedCode)
                    res.fold(
                        onSuccess = { profile ->
                            activationRateLimiter.resetOnSuccess()
                            _feedbackMessage.value = "Welcome! Activated as ${profile.roleEnum.displayName}"
                        },
                        onFailure = { err ->
                            handleActivationFailure(err, "Invalid or expired activation code.")
                        }
                    )
                }
            }
            _isActivatingCode.value = false
        }
    }

    private suspend fun handleActivationFailure(err: Throwable, fallbackMessage: String) {
        val baseMessage = err.localizedMessage?.takeIf { it.isNotBlank() } ?: fallbackMessage
        val isOfflineOrConnectivityError = generateSequence(err) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .any { it.code == FirebaseFirestoreException.Code.UNAVAILABLE } ||
            baseMessage.contains("Internet connection required", ignoreCase = true)
        if (isOfflineOrConnectivityError) {
            _activationError.value = baseMessage
            return
        }
        val nextLock = activationRateLimiter.recordFailure()
        repository.recordFailedActivationAttempt(
            uid = currentUserId,
            failedAttempts = nextLock.failedAttempts,
            lockoutTier = nextLock.lockoutTier,
            lockedUntilMillis = nextLock.lockUntilWallMs
        )
        _activationError.value = if (nextLock.isLockedOut) {
            "$baseMessage Too many failed attempts — locked for ${nextLock.remainingLockSeconds}s."
        } else {
            val remaining = (ActivationRateLimiter.MAX_FAILED_ATTEMPTS - nextLock.failedAttempts).coerceAtLeast(1)
            "$baseMessage ($remaining attempts remaining)"
        }
    }

    fun generateActivationCode(
        role: UserRole,
        expiresInDays: Int?,
        note: String,
        onGenerated: (GeneratedActivationCodeResult) -> Unit = {}
    ) {
        if (!effectiveRole.value.isFullAdmin()) {
            _feedbackMessage.value = "Only an Admin can generate activation codes"
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.generateRoleActivationCode(role, expiresInDays, note)
            _isSubmitting.value = false
            res.fold(
                onSuccess = { generated ->
                    adminIssuedCodeCache?.put(generated.record.codeHash, generated.plaintextCode)
                    _localPlaintextCodes.value = _localPlaintextCodes.value + (generated.record.codeHash to generated.plaintextCode)
                    _lastGeneratedCodeResult.value = generated
                    _feedbackMessage.value = "${role.displayName} activation code ready to share"
                    onGenerated(generated)
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Failed to generate activation code"
                }
            )
        }
    }

    fun revokeActivationCode(codeHash: String) {
        if (!effectiveRole.value.isFullAdmin()) {
            _feedbackMessage.value = "Only an Admin can revoke activation codes"
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.revokeRoleActivationCode(codeHash)
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Activation code revoked" },
                onFailure = { it.localizedMessage ?: "Failed to revoke activation code" }
            )
        }
    }

    fun regenerateActivationCode(
        oldCode: RoleActivationCode,
        expiresInDays: Int? = 30
    ) {
        if (!effectiveRole.value.isFullAdmin()) {
            _feedbackMessage.value = "Only an Admin can regenerate activation codes"
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.regenerateRoleActivationCode(
                oldCodeHash = oldCode.codeHash,
                role = oldCode.roleEnum,
                expiresInDays = expiresInDays,
                note = oldCode.note
            )
            _isSubmitting.value = false
            res.fold(
                onSuccess = { generated ->
                    adminIssuedCodeCache?.put(generated.record.codeHash, generated.plaintextCode)
                    _localPlaintextCodes.value = _localPlaintextCodes.value + (generated.record.codeHash to generated.plaintextCode)
                    _lastGeneratedCodeResult.value = generated
                    _feedbackMessage.value = "Fresh ${oldCode.roleEnum.displayName} code generated (previous code revoked)"
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Failed to regenerate activation code"
                }
            )
        }
    }

    fun updateActivationCodeNote(
        codeHash: String,
        note: String,
        onSuccess: () -> Unit = {}
    ) {
        if (!effectiveRole.value.isFullAdmin()) {
            _feedbackMessage.value = "Only an Admin can update code notes"
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.updateRoleActivationCodeNote(codeHash, note)
            _isSubmitting.value = false
            res.fold(
                onSuccess = {
                    _feedbackMessage.value = "Activation code note updated"
                    onSuccess()
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Failed to update note"
                }
            )
        }
    }

    fun deleteActivationCode(codeHash: String) {
        if (!effectiveRole.value.isFullAdmin()) {
            _feedbackMessage.value = "Only an Admin can delete activation codes"
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.deleteRoleActivationCode(codeHash)
            _isSubmitting.value = false
            res.fold(
                onSuccess = {
                    adminIssuedCodeCache?.remove(codeHash)
                    _localPlaintextCodes.value = _localPlaintextCodes.value - codeHash
                    if (_lastGeneratedCodeResult.value?.record?.codeHash == codeHash) {
                        _lastGeneratedCodeResult.value = null
                    }
                    _feedbackMessage.value = "Unused activation code deleted"
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Failed to delete activation code"
                }
            )
        }
    }

    fun setPreviewChildArtisan(artisan: Artisan?) {
        _previewChildArtisan.value = artisan
        if (artisan == null && activeChildSession.value == null) {
            _activeReminderPopup.value = null
        } else {
            viewModelScope.launch { evaluateArtisanReminderPopup() }
        }
    }

    fun setArtisanActiveHours(startMinute: Int, endMinute: Int) {
        viewModelScope.launch {
            themePreferences.setArtisanActiveHours(startMinute, endMinute)
            _feedbackMessage.value = "Artisan reminder hours updated (${DispatchCalendarEngine.formatMinuteOfDay(startMinute)} – ${DispatchCalendarEngine.formatMinuteOfDay(endMinute)})"
            evaluateArtisanReminderPopup()
        }
    }

    fun setDefaultLeadTimeDays(days: Int) {
        viewModelScope.launch {
            themePreferences.setDefaultLeadTimeDays(days)
            _feedbackMessage.value = "Default order processing lead time set to ${days.coerceIn(1, 90)} day(s)"
        }
    }

    fun evaluateArtisanReminderPopup(nowMillis: Long = System.currentTimeMillis()) {
        if (pinSecurityState.value !is PinSecurityState.Unlocked) {
            _activeReminderPopup.value = null
            return
        }
        val preview = _previewChildArtisan.value
        val session = activeChildSession.value
        val isPreview = session == null && preview != null
        val targetArtisanId = preview?.id ?: session?.artisanId.orEmpty()
        val targetArtisanName = preview?.artisanName ?: session?.artisanName.orEmpty()
        if (targetArtisanId.isBlank()) {
            _activeReminderPopup.value = null
            return
        }

        val targetAssignments = if (isPreview) {
            (assignmentsState.value as? UiState.Success)?.data.orEmpty().filter { it.artisanId == targetArtisanId }
        } else {
            childAssignments.value
        }
        val targetReminders = if (isPreview) {
            (dispatchRemindersState.value as? UiState.Success)?.data.orEmpty().filter { it.artisanId == targetArtisanId }
        } else {
            childDispatchReminders.value
        }
        val ordersById = if (isPreview) {
            (ordersState.value as? UiState.Success)?.data.orEmpty().associateBy { it.id }
        } else {
            emptyMap()
        }

        val schedule = artisanScheduleConfig.value
        val activeReminders = DispatchCalendarEngine.buildActiveReminders(
            assignments = targetAssignments,
            reminders = targetReminders,
            ordersById = ordersById,
            defaultLeadTimeDays = schedule.defaultLeadTimeDays,
            nowMillis = nowMillis
        )
        if (activeReminders.isEmpty()) {
            _activeReminderPopup.value = null
            return
        }

        val dateKey = DispatchCalendarEngine.formatLocalDateKey(nowMillis)
        val nowMinute = DispatchCalendarEngine.currentLocalMinuteOfDay(nowMillis)
        val slots = schedule.dailySlots

        viewModelScope.launch {
            val shown = themePreferences.getShownPopupSlots(targetArtisanId, dateKey)
            val slotToShow = DispatchCalendarEngine.determinePopupSlotToShow(
                nowMinute = nowMinute,
                slots = slots,
                shownSlotsToday = shown,
                hasActiveReminders = true
            ) ?: return@launch

            val existing = _activeReminderPopup.value
            if (existing != null &&
                existing.artisanId == targetArtisanId &&
                existing.dateKey == dateKey &&
                existing.slotIndex == slotToShow
            ) {
                return@launch
            }

            _activeReminderPopup.value = ReminderPopupPrompt(
                artisanId = targetArtisanId,
                artisanName = targetArtisanName,
                dateKey = dateKey,
                slotIndex = slotToShow,
                scheduledMinute = slots[slotToShow],
                allSlotMinutes = slots,
                reminders = activeReminders
            )
        }
    }

    fun dismissReminderPopup() {
        val current = _activeReminderPopup.value ?: return
        _activeReminderPopup.value = null
        viewModelScope.launch {
            themePreferences.markPopupSlotShown(current.artisanId, current.dateKey, current.slotIndex)
        }
    }

    fun markBirthdayPopupSeen(celebrantIds: List<String>) {
        val cleanIds = celebrantIds.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanIds.isEmpty()) return
        val childId = _previewChildArtisan.value?.id ?: activeChildSession.value?.artisanId
        val scopeKey = if (!childId.isNullOrBlank()) {
            "child_$childId"
        } else {
            "user_${currentUserId.ifBlank { "default" }}"
        }
        val dateKey = DispatchCalendarEngine.formatLocalDateKey()
        viewModelScope.launch {
            themePreferences.markBirthdayCelebrantsSeen(
                scopeKey = scopeKey,
                dateKey = dateKey,
                artisanIds = cleanIds
            )
        }
    }

    fun markWarasPopupSeen(celebrantIds: List<String>) {
        val cleanIds = celebrantIds.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanIds.isEmpty()) return
        val childId = _previewChildArtisan.value?.id ?: activeChildSession.value?.artisanId
        val scopeKey = if (!childId.isNullOrBlank()) {
            "child_$childId"
        } else {
            "user_${currentUserId.ifBlank { "default" }}"
        }
        val dateKey = DispatchCalendarEngine.formatLocalDateKey()
        viewModelScope.launch {
            themePreferences.markWarasCelebrantsSeen(
                scopeKey = scopeKey,
                dateKey = dateKey,
                artisanIds = cleanIds
            )
        }
    }

    fun markHtOfficePaymentsSeen(paymentKeys: List<String>) {
        val cleanKeys = paymentKeys.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanKeys.isEmpty()) return
        val childId = _previewChildArtisan.value?.id ?: activeChildSession.value?.artisanId
        if (childId.isNullOrBlank()) return
        viewModelScope.launch {
            themePreferences.markHtOfficePaymentsSeen(
                scopeKey = "child_$childId",
                paymentKeys = cleanKeys
            )
        }
    }

    // --- 4-Digit PIN Security System ---
    fun setupPin(pin: String, confirmPin: String, onResult: (PinActionResult) -> Unit) {
        viewModelScope.launch {
            _isPinBusy.value = true
            val result = pinSecurityCoordinator.setupPin(pin, confirmPin)
            _isPinBusy.value = false
            if (result is PinActionResult.Success) {
                _feedbackMessage.value = "4-digit security PIN enabled"
            }
            onResult(result)
        }
    }

    fun verifyPin(pin: String, onResult: (PinActionResult) -> Unit) {
        viewModelScope.launch {
            _isPinBusy.value = true
            val result = pinSecurityCoordinator.verifyPin(pin)
            _isPinBusy.value = false
            onResult(result)
        }
    }

    fun changePin(
        currentPin: String,
        newPin: String,
        confirmPin: String,
        onResult: (PinActionResult) -> Unit
    ) {
        viewModelScope.launch {
            _isPinBusy.value = true
            val result = pinSecurityCoordinator.changePin(currentPin, newPin, confirmPin)
            _isPinBusy.value = false
            if (result is PinActionResult.Success) {
                _feedbackMessage.value = "4-digit security PIN updated"
            }
            onResult(result)
        }
    }

    fun lockAppNow() {
        viewModelScope.launch {
            pinSecurityCoordinator.lockNow()
        }
    }

    fun refreshPinSessionActivity(force: Boolean = false) {
        viewModelScope.launch {
            pinSecurityCoordinator.touchSessionActivity(force = force)
        }
    }

    fun checkPinSessionOnResume() {
        viewModelScope.launch {
            pinSecurityCoordinator.evaluateTickAndSession()
        }
    }

    fun resetPinAfterGoogleReauth() {
        viewModelScope.launch {
            _isPinBusy.value = true
            pinSecurityCoordinator.resetPinAfterReauthentication()
            _isPinBusy.value = false
            _feedbackMessage.value = "Identity verified. Create a new 4-digit PIN."
        }
    }

    fun updateUserRole(newRole: UserRole) {
        updateMemberRole(currentUserId, newRole)
    }

    fun updateMemberRole(targetUid: String, newRole: UserRole) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.updateUserRole(targetUid, newRole)
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Role updated to ${newRole.displayName}" },
                onFailure = { it.localizedMessage ?: "Failed to update role" }
            )
        }
    }

    fun unregisterTeamMember(targetUid: String) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.unregisterTeamMember(targetUid)
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Member unregistered and all associated records removed" },
                onFailure = { it.localizedMessage ?: "Failed to unregister member" }
            )
        }
    }

    fun updateDisplayName(newName: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.updateDisplayName(currentUserId, newName)
            _isSubmitting.value = false
            res.fold(
                onSuccess = {
                    _feedbackMessage.value = "Display name updated"
                    onSuccess()
                },
                onFailure = {
                    _feedbackMessage.value = it.localizedMessage ?: "Failed to update display name"
                }
            )
        }
    }

    fun updateReportPeriod(period: ReportPeriodFilter) {
        _reportFilters.value = _reportFilters.value.copy(periodFilter = period)
    }

    fun updateReportGroupBy(groupBy: ReportGroupBy) {
        _reportFilters.value = _reportFilters.value.copy(groupBy = groupBy)
    }

    fun updateCustomDateRange(startMillis: Long, endMillis: Long) {
        _reportFilters.value = _reportFilters.value.copy(
            periodFilter = ReportPeriodFilter.CUSTOM,
            customStartMillis = startMillis,
            customEndMillis = endMillis
        )
    }

    // --- Categories ---
    fun addCategory(name: String, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.addCategory(name)
            _isSubmitting.value = false
            res.fold(
                onSuccess = { id ->
                    _feedbackMessage.value = "Category '$name' added"
                    onCreated(id)
                },
                onFailure = { _feedbackMessage.value = it.localizedMessage ?: "Failed to add category" }
            )
        }
    }

    fun deleteCategory(categoryId: String) {
        val ownerUid = (categoriesState.value as? UiState.Success)?.data
            ?.firstOrNull { it.id == categoryId }?.userId.orEmpty()
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.deleteCategory(categoryId, ownerUid = ownerUid)
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Category deleted" },
                onFailure = { it.localizedMessage ?: "Failed to delete category" }
            )
        }
    }

    // --- Materials ---
    fun saveMaterial(
        editingId: String?,
        colourName: String,
        colourCode: String,
        gramsUsed: Double,
        amountPerGram: Double,
        onSuccess: () -> Unit = {}
    ) {
        val ownerUid = editingId?.let { id ->
            (materialsState.value as? UiState.Success)?.data?.firstOrNull { it.id == id }?.userId
        }.orEmpty()
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.saveMaterial(
                editingId, colourName, colourCode, gramsUsed, amountPerGram, ownerUid = ownerUid
            )
            _isSubmitting.value = false
            res.fold(
                onSuccess = {
                    _feedbackMessage.value = if (editingId == null) "Material added" else "Material updated"
                    onSuccess()
                },
                onFailure = { _feedbackMessage.value = it.localizedMessage ?: "Failed to save material" }
            )
        }
    }

    fun deleteMaterial(materialId: String) {
        val ownerUid = (materialsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.id == materialId }?.userId.orEmpty()
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.deleteMaterial(materialId, ownerUid = ownerUid)
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Material deleted" },
                onFailure = { it.localizedMessage ?: "Failed to delete material" }
            )
        }
    }

    // --- Toys ---
    fun saveToy(
        editingId: String?,
        toyName: String,
        toyCode: String,
        price: Double,
        photoUri: String?,
        height: Double,
        heightUnit: String,
        width: Double,
        widthUnit: String,
        categoryId: String,
        categoryName: String,
        materialsUsed: List<ToyMaterialEntry>,
        onSuccess: () -> Unit = {}
    ) {
        val ownerUid = editingId?.let { id ->
            (toysState.value as? UiState.Success)?.data?.firstOrNull { it.id == id }?.userId
        }.orEmpty()
        viewModelScope.launch {
            _isSubmitting.value = true
            val syncedPhoto = if (appContext != null && !photoUri.isNullOrBlank()) {
                withContext(Dispatchers.IO) {
                    PhotoSyncCodec.encodeForFirestoreSync(appContext, photoUri) ?: photoUri
                }
            } else {
                photoUri
            }
            val res = repository.saveToy(
                editingId, toyName, toyCode, price, syncedPhoto,
                height, heightUnit, width, widthUnit,
                categoryId, categoryName, materialsUsed,
                ownerUid = ownerUid
            )
            _isSubmitting.value = false
            res.fold(
                onSuccess = {
                    _feedbackMessage.value = if (editingId == null) "Toy '$toyCode' created" else "Toy '$toyCode' updated"
                    onSuccess()
                },
                onFailure = { _feedbackMessage.value = it.localizedMessage ?: "Failed to save toy" }
            )
        }
    }

    fun deleteToy(toyId: String) {
        val ownerUid = (toysState.value as? UiState.Success)?.data
            ?.firstOrNull { it.id == toyId }?.userId.orEmpty()
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.deleteToy(toyId, ownerUid = ownerUid)
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Toy deleted" },
                onFailure = { it.localizedMessage ?: "Failed to delete toy" }
            )
        }
    }

    // --- Artisans ---
    fun saveArtisan(
        editingId: String?,
        photoUri: String?,
        artisanName: String,
        mobileNo: String,
        itsNo: String,
        panNo: String,
        aadharNumber: String,
        accountHolderName: String,
        bankName: String,
        accountNo: String,
        branch: String,
        ifscCode: String,
        backupContactName: String,
        backupContactNumber: String,
        artisanEmail: String = "",
        dobMillis: Long? = null,
        warasMillis: Long? = null,
        active: Boolean = true,
        onSuccess: () -> Unit = {}
    ) {
        val ownerUid = editingId?.let { id ->
            (artisansState.value as? UiState.Success)?.data?.firstOrNull { it.id == id }?.userId
        }.orEmpty()
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.saveArtisan(
                editingId, photoUri, artisanName, mobileNo, itsNo, panNo, aadharNumber,
                accountHolderName, bankName, accountNo, branch, ifscCode,
                backupContactName, backupContactNumber, artisanEmail, dobMillis, warasMillis, active,
                ownerUid = ownerUid
            )
            _isSubmitting.value = false
            res.fold(
                onSuccess = {
                    _feedbackMessage.value = if (editingId == null) "Artisan '$artisanName' added" else "Artisan updated"
                    onSuccess()
                },
                onFailure = { _feedbackMessage.value = it.localizedMessage ?: "Failed to save artisan" }
            )
        }
    }

    fun setArtisanActive(artisan: Artisan, active: Boolean) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.setArtisanActive(artisan.id, active, ownerUid = artisan.userId)
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = {
                    "${artisan.artisanName} marked ${if (active) "Active" else "Inactive"}"
                },
                onFailure = { it.localizedMessage ?: "Failed to update artisan status" }
            )
        }
    }

    fun deleteArtisan(artisanId: String) {
        val ownerUid = (artisansState.value as? UiState.Success)?.data
            ?.firstOrNull { it.id == artisanId }?.userId.orEmpty()
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.deleteArtisan(artisanId, ownerUid = ownerUid)
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Artisan removed" },
                onFailure = { it.localizedMessage ?: "Failed to remove artisan" }
            )
        }
    }

    // --- Orders ---
    fun createOrder(
        orderDateMillis: Long,
        toy: Toy,
        quantity: Long,
        desiredDispatchDateMillis: Long,
        onSuccess: (String) -> Unit = {}
    ) {
        val currentOrders = (ordersState.value as? UiState.Success)?.data.orEmpty()
        val orderCode = Validators.generateUniqueOrderCode(orderDateMillis, currentOrders)
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.createOrder(orderCode, orderDateMillis, toy, quantity, desiredDispatchDateMillis)
            _isSubmitting.value = false
            res.fold(
                onSuccess = { code ->
                    _feedbackMessage.value = "Order $code generated"
                    onSuccess(code)
                },
                onFailure = { _feedbackMessage.value = it.localizedMessage ?: "Failed to create order" }
            )
        }
    }

    fun updateOrder(order: ToyOrder, onSuccess: () -> Unit = {}) {
        val role = effectiveRole.value
        if (!role.canEditOrders()) {
            _feedbackMessage.value = "Admin or Order Manager role required to edit orders"
            return
        }
        val existingOrder = (ordersState.value as? UiState.Success)?.data?.firstOrNull { it.id == order.id }
        if (existingOrder?.statusEnum == OrderStatus.DISPATCHED && !role.canOverrideDispatchedOrders()) {
            _feedbackMessage.value = "Only Admin can edit an already Dispatched order"
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.updateOrder(order)
            _isSubmitting.value = false
            res.fold(
                onSuccess = {
                    _feedbackMessage.value = "Order ${order.orderCode} updated & reminders synced"
                    onSuccess()
                },
                onFailure = { _feedbackMessage.value = it.localizedMessage ?: "Failed to update order" }
            )
        }
    }

    fun deleteOrder(orderId: String) {
        val role = effectiveRole.value
        if (!role.canDeleteOrders()) {
            _feedbackMessage.value = "Admin or Order Manager role required to delete orders"
            return
        }
        val existingOrder = (ordersState.value as? UiState.Success)?.data?.firstOrNull { it.id == orderId }
        if (existingOrder != null &&
            (existingOrder.statusEnum == OrderStatus.DISPATCHED || existingOrder.dispatchedQty > 0L) &&
            !role.canOverrideDispatchedOrders()
        ) {
            _feedbackMessage.value = "Only Admin can delete an order with recorded dispatches"
            return
        }
        val extraAssignmentOwnerUids = (assignmentsState.value as? UiState.Success)?.data.orEmpty()
            .filter { it.orderId == orderId && it.userId.isNotBlank() }
            .map { it.userId }
            .distinct()
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.deleteOrder(
                orderId = orderId,
                ownerUid = existingOrder?.userId.orEmpty(),
                extraAssignmentOwnerUids = extraAssignmentOwnerUids
            )
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Order and dispatch reminders deleted" },
                onFailure = { it.localizedMessage ?: "Failed to delete order" }
            )
        }
    }

    // --- Placement to Artisans ---
    fun placeOrderToArtisans(
        order: ToyOrder,
        artisanOrderDateMillis: Long,
        drafts: List<AssignmentPlacementDraft>,
        onSuccess: () -> Unit = {}
    ) {
        val leadDays = artisanScheduleConfig.value.defaultLeadTimeDays
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.placeOrderToArtisans(order, artisanOrderDateMillis, drafts, leadDays)
            _isSubmitting.value = false
            res.fold(
                onSuccess = {
                    _feedbackMessage.value = "Assigned ${drafts.sumOf { it.qtyAssigned }} pcs of ${order.orderCode} to ${drafts.size} artisan(s)"
                    onSuccess()
                },
                onFailure = { _feedbackMessage.value = it.localizedMessage ?: "Failed to assign order" }
            )
        }
    }

    fun deleteAssignment(assignmentId: String) {
        val role = effectiveRole.value
        if (!role.canDeleteOrders()) {
            _feedbackMessage.value = "Admin or Order Manager role required to delete assignments"
            return
        }
        val existingAssignment = (assignmentsState.value as? UiState.Success)?.data?.firstOrNull { it.id == assignmentId }
        if (existingAssignment != null && existingAssignment.completedQty > 0L && !role.canOverrideDispatchedOrders()) {
            _feedbackMessage.value = "Only Admin can delete an assignment with completed dispatches"
            return
        }
        val orderOwnerUid = existingAssignment?.let { asg ->
            (ordersState.value as? UiState.Success)?.data?.firstOrNull { it.id == asg.orderId }?.userId
        }.orEmpty()
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.deleteAssignment(
                assignmentId = assignmentId,
                ownerUid = existingAssignment?.userId.orEmpty(),
                orderOwnerUid = orderOwnerUid
            )
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Assignment removed and order balance updated" },
                onFailure = { it.localizedMessage ?: "Failed to remove assignment" }
            )
        }
    }

    // --- Artisan Payment Collections ---
    fun recordArtisanCollection(
        artisan: Artisan,
        assignment: ArtisanAssignment,
        amount: Double,
        collectionDateMillis: Long,
        paymentMode: PaymentMode,
        remarks: String,
        currentPaidAmount: Double,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.recordArtisanCollection(
                artisan = artisan,
                assignment = assignment,
                amount = amount,
                collectionDateMillis = collectionDateMillis,
                paymentMode = paymentMode,
                remarks = remarks,
                currentPaidAmount = currentPaidAmount
            )
            _isSubmitting.value = false
            res.fold(
                onSuccess = {
                    _feedbackMessage.value = "Collected ${com.example.model.formatInr(amount)} from ${artisan.artisanName} (${assignment.orderCode})"
                    submissionNotificationHelper?.showNotification(
                        submissionNotificationTracker.buildSelfPaymentNotification(
                            recordId = "",
                            artisanName = artisan.artisanName,
                            amount = amount,
                            orderCode = assignment.orderCode,
                            paymentMode = paymentMode,
                            requiresVerification = false
                        )
                    )
                    onSuccess()
                },
                onFailure = { _feedbackMessage.value = it.localizedMessage ?: "Failed to record collection" }
            )
        }
    }

    fun deleteArtisanCollection(collectionId: String) {
        val ownerUid = (collectionsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.id == collectionId }?.userId.orEmpty()
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.deleteArtisanCollection(collectionId, ownerUid = ownerUid)
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Collection entry removed" },
                onFailure = { it.localizedMessage ?: "Failed to remove collection entry" }
            )
        }
    }

    // --- Mother-Child Sync, Pairing & Admin Verification ---
    fun generateArtisanLinkCode(artisan: Artisan, onGenerated: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = childSyncRepository.generateArtisanLinkCode(artisan)
            _isSubmitting.value = false
            res.fold(
                onSuccess = { code ->
                    _feedbackMessage.value = "Link code $code ready for ${artisan.artisanName}"
                    onGenerated(code)
                },
                onFailure = { _feedbackMessage.value = it.localizedMessage ?: "Failed to generate link code" }
            )
        }
    }

    fun revokeChildDeviceLink(artisan: Artisan) {
        val sessions = (childSessionsState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = childSyncRepository.revokeChildDeviceLink(artisan, sessions)
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Revoked Child device link for ${artisan.artisanName}" },
                onFailure = { it.localizedMessage ?: "Failed to revoke Child link" }
            )
        }
    }

    fun pairChildDevice(linkCode: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = childSyncRepository.pairChildDeviceWithCode(linkCode)
            _isSubmitting.value = false
            res.fold(
                onSuccess = { session ->
                    _feedbackMessage.value = "Paired as ${session.artisanName}"
                    onSuccess()
                },
                onFailure = { _feedbackMessage.value = it.localizedMessage ?: "Failed to pair device" }
            )
        }
    }

    fun unpairChildDevice() {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = childSyncRepository.unpairChildDevice()
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Disconnected from Artisan Child mode" },
                onFailure = { it.localizedMessage ?: "Failed to disconnect Child device" }
            )
        }
    }

    fun verifyArtisanCollection(
        collection: ArtisanPaymentCollection,
        approve: Boolean,
        note: String,
        onDone: () -> Unit = {}
    ) {
        if (!effectiveRole.value.canVerifyCollections()) {
            _feedbackMessage.value = "Only an Admin can verify Artisan payment submissions"
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = childSyncRepository.verifyArtisanCollection(collection, approve, note)
            _isSubmitting.value = false
            res.fold(
                onSuccess = {
                    val label = if (approve) "Verified" else "Rejected"
                    _feedbackMessage.value = "$label ${formatInr(collection.amount)} (${collection.orderCode})"
                    onDone()
                },
                onFailure = { _feedbackMessage.value = it.localizedMessage ?: "Verification update failed" }
            )
        }
    }

    fun submitChildCollection(
        motherUid: String,
        artisanId: String,
        artisanName: String,
        assignment: ArtisanAssignment,
        amount: Double,
        collectionDateMillis: Long,
        paymentMode: PaymentMode,
        remarks: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = childSyncRepository.submitChildCollection(
                motherUid = motherUid,
                artisanId = artisanId,
                artisanName = artisanName,
                assignment = assignment,
                amount = amount,
                collectionDateMillis = collectionDateMillis,
                paymentMode = paymentMode,
                remarks = remarks
            )
            _isSubmitting.value = false
            res.fold(
                onSuccess = { collectionId ->
                    submissionNotificationTracker.markSelfSubmittedCollection(collectionId)
                    submissionNotificationHelper?.showNotification(
                        submissionNotificationTracker.buildSelfPaymentNotification(
                            recordId = collectionId,
                            artisanName = artisanName,
                            amount = amount,
                            orderCode = assignment.orderCode,
                            paymentMode = paymentMode,
                            requiresVerification = true
                        )
                    )
                    _feedbackMessage.value = "Submitted ${formatInr(amount)} for Admin verification"
                    onSuccess()
                },
                onFailure = { _feedbackMessage.value = it.localizedMessage ?: "Failed to submit payment" }
            )
        }
    }

    fun submitChildProgressEvent(
        motherUid: String,
        artisanId: String,
        artisanName: String,
        assignment: ArtisanAssignment,
        qtyCompletedDelta: Long,
        note: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = childSyncRepository.submitChildProgressEvent(
                motherUid = motherUid,
                artisanId = artisanId,
                artisanName = artisanName,
                assignment = assignment,
                qtyCompletedDelta = qtyCompletedDelta,
                note = note
            )
            _isSubmitting.value = false
            res.fold(
                onSuccess = { eventId ->
                    submissionNotificationTracker.markSelfSubmittedProgress(eventId)
                    submissionNotificationHelper?.showNotification(
                        submissionNotificationTracker.buildSelfProgressNotification(
                            recordId = eventId,
                            qtyDelta = qtyCompletedDelta,
                            orderCode = assignment.orderCode,
                            toyName = assignment.toyName
                        )
                    )
                    _feedbackMessage.value = "Progress update queued (+${qtyCompletedDelta} pcs)"
                    onSuccess()
                },
                onFailure = { _feedbackMessage.value = it.localizedMessage ?: "Failed to send progress" }
            )
        }
    }

    fun verifyProgressEvent(event: ArtisanProgressEvent, approve: Boolean) {
        if (!effectiveRole.value.canVerifyCollections()) {
            _feedbackMessage.value = "Only an Admin can verify Artisan progress updates"
            return
        }
        val targetStatus = if (approve) ProgressEventStatus.ACKNOWLEDGED else ProgressEventStatus.DISMISSED
        val targetMotherUid = event.userId.ifBlank { workspaceOwnerUid.value.ifBlank { currentUserId } }
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = childSyncRepository.updateProgressEventStatus(
                motherUid = targetMotherUid,
                eventId = event.id,
                status = targetStatus
            )
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = {
                    if (approve) {
                        "Verified +${event.qtyCompletedDelta} pcs progress (${event.orderCode})"
                    } else {
                        "Dismissed progress update (${event.orderCode})"
                    }
                },
                onFailure = { it.localizedMessage ?: "Failed to update progress status" }
            )
        }
    }

    fun updateProgressEventStatus(eventId: String, status: ProgressEventStatus) {
        if (!effectiveRole.value.canVerifyCollections()) {
            _feedbackMessage.value = "Only an Admin can verify Artisan progress updates"
            return
        }
        val event = (progressEventsState.value as? UiState.Success)?.data?.firstOrNull { it.id == eventId }
        val targetMotherUid = event?.userId?.ifBlank { null } ?: workspaceOwnerUid.value.ifBlank { currentUserId }
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = childSyncRepository.updateProgressEventStatus(targetMotherUid, eventId, status)
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Progress marked ${status.label}" },
                onFailure = { it.localizedMessage ?: "Failed to update progress status" }
            )
        }
    }

    fun deleteProgressEvent(eventId: String) {
        if (!effectiveRole.value.canDeleteRecords()) {
            _feedbackMessage.value = "Only an Admin can delete progress updates"
            return
        }
        val event = (progressEventsState.value as? UiState.Success)?.data?.firstOrNull { it.id == eventId }
        val targetMotherUid = event?.userId?.ifBlank { null } ?: workspaceOwnerUid.value.ifBlank { currentUserId }
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = childSyncRepository.deleteProgressEvent(
                motherUid = targetMotherUid,
                eventId = eventId
            )
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Progress update removed" },
                onFailure = { it.localizedMessage ?: "Failed to remove progress update" }
            )
        }
    }

    // --- Dispatch ---
    fun createDispatch(
        dispatchDateMillis: Long,
        dispatchCity: String,
        dispatchedBy: String,
        bundleWeightKg: Double,
        courierCharges: Double,
        bundlePhotoUri: String?,
        receiptUri: String?,
        receiptName: String?,
        entries: List<DispatchEntryDraft>,
        onSuccess: (String) -> Unit = {}
    ) {
        val currentDispatches = (dispatchesState.value as? UiState.Success)?.data.orEmpty()
        val currentOrders = (ordersState.value as? UiState.Success)?.data.orEmpty()
        val dispatchCode = Validators.generateDispatchCode(dispatchDateMillis, currentDispatches)
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.createDispatch(
                dispatchCode = dispatchCode,
                dispatchDateMillis = dispatchDateMillis,
                dispatchCity = dispatchCity,
                dispatchedBy = dispatchedBy,
                bundleWeightKg = bundleWeightKg,
                courierCharges = courierCharges,
                bundlePhotoUri = bundlePhotoUri,
                receiptUri = receiptUri,
                receiptName = receiptName,
                entries = entries,
                allOrders = currentOrders
            )
            _isSubmitting.value = false
            res.fold(
                onSuccess = { code ->
                    _feedbackMessage.value = "Dispatch $code recorded (${entries.sumOf { it.completedNowQty }} pcs)"
                    onSuccess(code)
                },
                onFailure = { _feedbackMessage.value = it.localizedMessage ?: "Failed to record dispatch" }
            )
        }
    }

    fun deleteDispatch(dispatchId: String) {
        val dispatch = (dispatchesState.value as? UiState.Success)?.data?.firstOrNull { it.id == dispatchId }
        val ownerUid = dispatch?.userId.orEmpty()
        val orderOwnerUids = (ordersState.value as? UiState.Success)?.data.orEmpty()
            .filter { it.id.isNotBlank() && it.userId.isNotBlank() }
            .associate { it.id to it.userId }
        val assignmentOwnerUids = (assignmentsState.value as? UiState.Success)?.data.orEmpty()
            .filter { it.id.isNotBlank() && it.userId.isNotBlank() }
            .associate { it.id to it.userId }
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.deleteDispatch(
                dispatchId = dispatchId,
                ownerUid = ownerUid,
                orderOwnerUids = orderOwnerUids,
                assignmentOwnerUids = assignmentOwnerUids
            )
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Dispatch deleted and pending balances restored" },
                onFailure = { it.localizedMessage ?: "Failed to delete dispatch" }
            )
        }
    }

    // --- Material Calculations ---
    fun saveMaterialCalculation(
        toy: Toy,
        toyQuantity: Long,
        items: List<MaterialCalculationLineItem>,
        onSuccess: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.saveMaterialCalculation(
                toy = toy,
                toyQuantity = toyQuantity,
                items = items
            )
            _isSubmitting.value = false
            res.fold(
                onSuccess = { recordId ->
                    _feedbackMessage.value = "Material calculation saved for ${toy.toyName} ($toyQuantity pcs)"
                    onSuccess(recordId)
                },
                onFailure = {
                    _feedbackMessage.value = it.localizedMessage ?: "Failed to save material calculation"
                }
            )
        }
    }

    fun deleteMaterialCalculation(record: MaterialCalculationRecord) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.deleteMaterialCalculation(
                calculationId = record.id,
                ownerUid = record.userId
            )
            _isSubmitting.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Saved calculation deleted" },
                onFailure = { it.localizedMessage ?: "Failed to delete calculation" }
            )
        }
    }

    // --- Backup & Restore (Admin Only) ---
    private fun resolvedBackupRepo(): BackupRestoreRepository? =
        backupRestoreRepository ?: appContext?.let { BackupRestoreRepository(it) }

    fun defaultBackupFileName(): String =
        resolvedBackupRepo()?.defaultBackupFileName() ?: "crochet_craft_backup.json"

    fun exportBackupToUri(destinationUri: Uri, includePreferences: Boolean = true) {
        if (!effectiveRole.value.isFullAdmin()) {
            _feedbackMessage.value = "Only an Admin can export workspace backups."
            return
        }
        val repo = resolvedBackupRepo() ?: run {
            _feedbackMessage.value = "Backup service unavailable."
            return
        }
        if (_backupOperationState.value != BackupOperationState.Idle) return

        viewModelScope.launch {
            _backupOperationState.value = BackupOperationState.Exporting
            val result = withContext(Dispatchers.IO) {
                repo.exportBackupArchive(includePreferences = includePreferences).mapCatching { archive ->
                    val json = BackupRestoreCodec.encode(archive, pretty = true)
                    repo.writeBackupToDocumentUri(destinationUri, json).getOrThrow()
                    archive
                }
            }
            _backupOperationState.value = BackupOperationState.Idle
            result.fold(
                onSuccess = { archive ->
                    val msg = "Backup saved (${archive.totalRecords} records exported)."
                    _lastBackupStatusMessage.value = msg
                    _feedbackMessage.value = msg
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Backup export failed."
                    _lastBackupStatusMessage.value = msg
                    _feedbackMessage.value = msg
                }
            )
        }
    }

    fun shareBackupArchive(
        includePreferences: Boolean = true,
        onUriReady: (Uri, String) -> Unit
    ) {
        if (!effectiveRole.value.isFullAdmin()) {
            _feedbackMessage.value = "Only an Admin can share workspace backups."
            return
        }
        val repo = resolvedBackupRepo() ?: run {
            _feedbackMessage.value = "Backup service unavailable."
            return
        }
        if (_backupOperationState.value != BackupOperationState.Idle) return

        viewModelScope.launch {
            _backupOperationState.value = BackupOperationState.Exporting
            val fileName = repo.defaultBackupFileName()
            val result = withContext(Dispatchers.IO) {
                repo.exportBackupArchive(includePreferences = includePreferences).mapCatching { archive ->
                    val json = BackupRestoreCodec.encode(archive, pretty = true)
                    val uri = repo.writeBackupToShareableCache(fileName, json).getOrThrow()
                    archive to uri
                }
            }
            _backupOperationState.value = BackupOperationState.Idle
            result.fold(
                onSuccess = { (archive, uri) ->
                    _lastBackupStatusMessage.value = "Backup prepared for sharing (${archive.totalRecords} records)."
                    onUriReady(uri, fileName)
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Could not prepare backup for sharing."
                    _lastBackupStatusMessage.value = msg
                    _feedbackMessage.value = msg
                }
            )
        }
    }

    fun inspectBackupFileForRestore(sourceUri: Uri) {
        if (!effectiveRole.value.isFullAdmin()) {
            _feedbackMessage.value = "Only an Admin can restore workspace backups."
            return
        }
        val repo = resolvedBackupRepo() ?: run {
            _feedbackMessage.value = "Backup service unavailable."
            return
        }
        if (_backupOperationState.value != BackupOperationState.Idle) return

        viewModelScope.launch {
            _backupOperationState.value = BackupOperationState.ParsingBackup
            val result = withContext(Dispatchers.IO) {
                repo.readBackupFromDocumentUri(sourceUri)
            }
            _backupOperationState.value = BackupOperationState.Idle
            result.fold(
                onSuccess = { archive ->
                    _pendingRestorePreview.value = archive
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Selected file is not a valid Crochet Craft backup."
                    _lastBackupStatusMessage.value = msg
                    _feedbackMessage.value = msg
                }
            )
        }
    }

    fun dismissRestorePreview() {
        _pendingRestorePreview.value = null
    }

    fun confirmRestoreBackup(mode: RestoreMode, restorePreferences: Boolean) {
        if (!effectiveRole.value.isFullAdmin()) {
            _pendingRestorePreview.value = null
            _feedbackMessage.value = "Only an Admin can restore workspace backups."
            return
        }
        val archive = _pendingRestorePreview.value ?: return
        val repo = resolvedBackupRepo() ?: run {
            _feedbackMessage.value = "Backup service unavailable."
            return
        }
        _pendingRestorePreview.value = null

        viewModelScope.launch {
            _backupOperationState.value = BackupOperationState.Restoring(
                stage = "Preparing restore...",
                processed = 0,
                total = archive.totalRecords.coerceAtLeast(1)
            )
            val result = withContext(Dispatchers.IO) {
                repo.restoreBackupArchive(
                    archive = archive,
                    mode = mode,
                    restorePreferences = restorePreferences
                ) { progress ->
                    _backupOperationState.value = BackupOperationState.Restoring(
                        stage = progress.stage,
                        processed = progress.processedOps,
                        total = progress.totalOps
                    )
                }
            }
            _backupOperationState.value = BackupOperationState.Idle
            result.fold(
                onSuccess = { summary ->
                    val parts = buildList {
                        if (summary.createdCount > 0) add("${summary.createdCount} added")
                        if (summary.updatedCount > 0) add("${summary.updatedCount} updated")
                        if (summary.deletedCount > 0) add("${summary.deletedCount} cleared")
                        if (summary.skippedCount > 0) add("${summary.skippedCount} skipped")
                        if (summary.restoredPreferences) add("settings restored")
                    }
                    val detail = if (parts.isEmpty()) "no changes needed" else parts.joinToString(", ")
                    val msg = "Restore complete: $detail."
                    _lastBackupStatusMessage.value = msg
                    _feedbackMessage.value = msg
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Restore failed. Verify Admin access and connection."
                    _lastBackupStatusMessage.value = msg
                    _feedbackMessage.value = msg
                }
            )
        }
    }

    // --- HT Office Payment PDF Import & Persistence ---

    fun loadPaymentPdf(uri: Uri, preferDayFirstDate: Boolean = true) {
        if (!effectiveRole.value.canManageMasterData()) {
            _feedbackMessage.value = "Only Admin or Order Manager can import HT Office payment PDFs."
            return
        }
        val extractor = pdfExtractor ?: run {
            _pdfImportState.value = PdfImportUiState.Error("PDF reader is unavailable on this device.")
            return
        }
        lastLoadedPdfUri = uri
        viewModelScope.launch {
            _pdfImportState.value = PdfImportUiState.Parsing(uri.lastPathSegment ?: "payment_report.pdf")
            val result = extractor.extractFromUri(uri = uri, preferDayFirstDate = preferDayFirstDate)
            result.fold(
                onSuccess = { doc ->
                    val existingKeys = ((htOfficePaymentsState.value as? UiState.Success)?.data.orEmpty())
                        .map { HtOfficePaymentUtils.dedupKey(it.refId, it.accountNo) }
                        .toSet()
                    val seenPdfKeys = mutableSetOf<String>()
                    val defaultSelectedIds = buildSet {
                        for (row in doc.rows) {
                            if (!row.isValid) continue
                            val key = HtOfficePaymentUtils.dedupKey(row.refId, row.accountNo)
                            if (key !in existingKeys && seenPdfKeys.add(key)) {
                                add(row.rowId)
                            }
                        }
                    }
                    _pdfImportState.value = PdfImportUiState.Loaded(
                        document = doc,
                        selectedRowIds = defaultSelectedIds,
                        preferDayFirstDate = preferDayFirstDate
                    )
                    if (doc.rows.isEmpty()) {
                        _feedbackMessage.value = "No table rows matching Ref ID, Name, A/C Number, Date, and Amount were found in ${doc.fileName}."
                    }
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Failed to read PDF document."
                    _pdfImportState.value = PdfImportUiState.Error(msg)
                    _feedbackMessage.value = msg
                }
            )
        }
    }

    fun reparseLastPaymentPdfDateOrder(preferDayFirstDate: Boolean) {
        val uri = lastLoadedPdfUri ?: return
        loadPaymentPdf(uri = uri, preferDayFirstDate = preferDayFirstDate)
    }

    fun togglePdfPaymentRowSelection(rowId: String, selected: Boolean) {
        val current = _pdfImportState.value as? PdfImportUiState.Loaded ?: return
        val nextIds = if (selected) {
            current.selectedRowIds + rowId
        } else {
            current.selectedRowIds - rowId
        }
        _pdfImportState.value = current.copy(selectedRowIds = nextIds)
    }

    fun selectAllValidNewPdfPaymentRows() {
        val current = _pdfImportState.value as? PdfImportUiState.Loaded ?: return
        val existingKeys = ((htOfficePaymentsState.value as? UiState.Success)?.data.orEmpty())
            .map { HtOfficePaymentUtils.dedupKey(it.refId, it.accountNo) }
            .toSet()
        val seenKeys = mutableSetOf<String>()
        val validIds = buildSet {
            for (row in current.document.rows) {
                if (!row.isValid) continue
                val key = HtOfficePaymentUtils.dedupKey(row.refId, row.accountNo)
                if (key !in existingKeys && seenKeys.add(key)) {
                    add(row.rowId)
                }
            }
        }
        _pdfImportState.value = current.copy(selectedRowIds = validIds)
    }

    fun saveSelectedPdfPaymentRows(
        rowsToSave: List<ExtractedPdfPaymentRow>,
        onDone: () -> Unit = {}
    ) {
        if (!effectiveRole.value.canManageMasterData()) {
            _feedbackMessage.value = "Insufficient permission to save payment records."
            return
        }
        val loaded = _pdfImportState.value as? PdfImportUiState.Loaded
        val validRows = rowsToSave.filter { it.isValid }
        if (validRows.isEmpty()) {
            _feedbackMessage.value = "Select at least one valid, non-duplicate record to save."
            return
        }
        val artisansList = (artisansState.value as? UiState.Success)?.data.orEmpty()
        val mouze = loaded?.document?.mouze.orEmpty()
        val drafts = validRows.map { row ->
            HtOfficePaymentDraft(
                mouze = mouze,
                refId = row.refId,
                artisanName = row.artisanName,
                accountNo = row.accountNo,
                paymentDateText = row.paymentDateText,
                paymentDateMillis = row.paymentDateMillis,
                amount = row.amount
            )
        }

        viewModelScope.launch {
            _isSubmitting.value = true
            if (loaded != null) {
                _pdfImportState.value = loaded.copy(isSaving = true)
            }
            val result = repository.saveHtOfficePayments(drafts, artisansList)
            _isSubmitting.value = false
            result.fold(
                onSuccess = { summary ->
                    val summaryMsg = when {
                        summary.savedCount > 0 && summary.duplicateSkippedCount > 0 ->
                            "Saved ${summary.savedCount} record(s); skipped ${summary.duplicateSkippedCount} duplicate record(s)."
                        summary.savedCount > 0 ->
                            "Saved ${summary.savedCount} HT Office payment record(s)."
                        else ->
                            "All ${summary.duplicateSkippedCount} record(s) already exist — duplicate save prevented."
                    }
                    _feedbackMessage.value = summaryMsg
                    val latest = _pdfImportState.value as? PdfImportUiState.Loaded
                    if (latest != null) {
                        _pdfImportState.value = latest.copy(
                            isSaving = false,
                            selectedRowIds = emptySet(),
                            lastSaveSummary = summaryMsg
                        )
                    }
                    onDone()
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Failed to save payment records."
                    _feedbackMessage.value = msg
                    val latest = _pdfImportState.value as? PdfImportUiState.Loaded
                    if (latest != null) {
                        _pdfImportState.value = latest.copy(isSaving = false)
                    }
                }
            )
        }
    }

    fun clearPdfPaymentImport() {
        lastLoadedPdfUri = null
        _pdfImportState.value = PdfImportUiState.Idle
    }

    fun deleteHtOfficePayment(paymentId: String, ownerUid: String = "") {
        if (!effectiveRole.value.isFullAdmin()) {
            _feedbackMessage.value = "Only an Admin can delete saved payment records."
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.deleteHtOfficePayment(paymentId, ownerUid)
            _isSubmitting.value = false
            result.fold(
                onSuccess = { _feedbackMessage.value = "Payment record deleted." },
                onFailure = { err -> _feedbackMessage.value = err.localizedMessage ?: "Could not delete payment record." }
            )
        }
    }
}
