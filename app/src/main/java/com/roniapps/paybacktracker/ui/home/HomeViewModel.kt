package com.roniapps.paybacktracker.ui.home

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roniapps.paybacktracker.data.source.ContactsHelper
import com.roniapps.paybacktracker.data.storage.EncryptedAttachmentStorage
import com.roniapps.paybacktracker.domain.matcher.IncomingMessageSource
import com.roniapps.paybacktracker.domain.matcher.TransactionMatcherEngine
import com.roniapps.paybacktracker.domain.model.AccountItem
import com.roniapps.paybacktracker.domain.model.AppSettings
import com.roniapps.paybacktracker.domain.model.CategoryItem
import com.roniapps.paybacktracker.domain.model.DashboardSummary
import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.domain.model.EntryType
import com.roniapps.paybacktracker.domain.model.PlatformSuggestion
import com.roniapps.paybacktracker.domain.model.SmsMatchCandidate
import com.roniapps.paybacktracker.domain.model.SortColumn
import com.roniapps.paybacktracker.domain.model.SortDirection
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import com.roniapps.paybacktracker.domain.model.ViewMode
import com.roniapps.paybacktracker.domain.repository.AccountRepository
import com.roniapps.paybacktracker.domain.repository.SettingsRepository
import com.roniapps.paybacktracker.domain.repository.TrackerRepository
import com.roniapps.paybacktracker.ui.components.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.concurrent.TimeUnit

data class FilterState(
    val selectedType: EntryType? = null,
    val selectedStatus: EntryStatus? = null,
    val selectedCategory: String? = null,
    val sortColumn: SortColumn = SortColumn.ENTRY_DATE,
    val sortDirection: SortDirection = SortDirection.DESC
) {
    val hasActiveFilter: Boolean
        get() = selectedType != null || selectedStatus != null || selectedCategory != null
}

data class HomeUiState(
    val settings: AppSettings = AppSettings(),
    val entries: List<TrackerEntry> = emptyList(),
    val totalEntriesCount: Int = 0,
    val summary: DashboardSummary = DashboardSummary(),
    val platforms: List<PlatformSuggestion> = emptyList(),
    val categories: List<CategoryItem> = emptyList(),
    val accounts: List<AccountItem> = emptyList(),
    val searchQuery: String = "",
    val filters: FilterState = FilterState(),
    val viewMode: ViewMode = ViewMode.TABLE,
    val isCheckingSms: Boolean = false,
    val smsMatches: List<SmsMatchCandidate> = emptyList(),
    val showSmsReviewSheet: Boolean = false,
    val isLoading: Boolean = true
)

@OptIn(FlowPreview::class)
class HomeViewModel(
    private val trackerRepository: TrackerRepository,
    private val accountRepository: AccountRepository,
    private val settingsRepository: SettingsRepository,
    private val attachmentStorage: EncryptedAttachmentStorage,
    private val messageSource: IncomingMessageSource,
    private val matcherEngine: TransactionMatcherEngine,
    private val contactsHelper: ContactsHelper
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _filters = MutableStateFlow(FilterState())
    private val _isCheckingSms = MutableStateFlow(false)
    private val _smsMatches = MutableStateFlow<List<SmsMatchCandidate>>(emptyList())
    private val _showSmsReviewSheet = MutableStateFlow(false)
    private val _contactSuggestions = MutableStateFlow<List<String>>(emptyList())
    val contactSuggestions: StateFlow<List<String>> = _contactSuggestions.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var hasRunResumeCheck = false

    private val debouncedQuery = _searchQuery.debounce(120)

    private val processedDataFlow = combine(
        trackerRepository.observeEntries(),
        settingsRepository.settings,
        debouncedQuery,
        _filters
    ) { allEntries, settings, query, filters ->
        val nowMs = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault()
        val currentMonth = YearMonth.now(zoneId)

        // Summary reflects all visible entries (respecting Personal Lending toggle)
        val visibleBase = if (settings.showPersonalLending) {
            allEntries
        } else {
            allEntries.filter { it.type != EntryType.MONEY_LENT }
        }

        var totalPending = 0.0
        var pendingCount = 0
        var overdueCount = 0
        var receivedThisMonth = 0.0

        for (entry in visibleBase) {
            val effStatus = entry.effectiveStatus(nowMs, zoneId)
            if (effStatus.isOpen) {
                totalPending += entry.remainingAmount
                pendingCount++
                if (effStatus == EntryStatus.OVERDUE) {
                    overdueCount++
                }
            }
            val actual = entry.actualAmount
            if (actual != null && actual > 0.0 && (entry.status == EntryStatus.RECEIVED || entry.status == EntryStatus.PARTIALLY_RECEIVED)) {
                val dateToCheck = entry.receivedDate ?: entry.entryDate
                val ym = YearMonth.from(Instant.ofEpochMilli(dateToCheck).atZone(zoneId))
                if (ym == currentMonth) {
                    receivedThisMonth += actual
                }
            }
        }

        val summary = DashboardSummary(
            totalPending = totalPending,
            pendingCount = pendingCount,
            overdueCount = overdueCount,
            totalReceivedThisMonth = receivedThisMonth
        )

        val trimmed = query.trim().lowercase()
        val filtered = visibleBase.filter { entry ->
            val effStatus = entry.effectiveStatus(nowMs, zoneId)
            if (filters.selectedType != null && entry.type != filters.selectedType) return@filter false
            if (filters.selectedStatus != null && effStatus != filters.selectedStatus) return@filter false
            if (filters.selectedCategory != null && !entry.category.equals(filters.selectedCategory, ignoreCase = true)) {
                return@filter false
            }
            if (trimmed.isNotEmpty()) {
                val matches = entry.platformOrPerson.lowercase().contains(trimmed) ||
                    entry.formattedId.lowercase().contains(trimmed) ||
                    entry.category.lowercase().contains(trimmed) ||
                    entry.referenceId?.lowercase()?.contains(trimmed) == true ||
                    entry.supportId?.lowercase()?.contains(trimmed) == true ||
                    entry.receiveInAccount?.lowercase()?.contains(trimmed) == true ||
                    entry.notes?.lowercase()?.contains(trimmed) == true
                if (!matches) return@filter false
            }
            true
        }

        val sorted = sortEntries(filtered, filters.sortColumn, filters.sortDirection, nowMs, zoneId)
        Triple(sorted, visibleBase.size, summary)
    }.flowOn(Dispatchers.Default)

    private val referenceDataFlow = combine(
        trackerRepository.observePlatforms(),
        trackerRepository.observeCategories(),
        accountRepository.observeAccounts()
    ) { platforms, categories, accounts ->
        Triple(platforms, categories, accounts)
    }

    private val smsUiFlow = combine(
        _isCheckingSms,
        _smsMatches,
        _showSmsReviewSheet
    ) { checking, matches, show ->
        Triple(checking, matches, show)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        processedDataFlow,
        referenceDataFlow,
        settingsRepository.settings,
        _searchQuery,
        _filters,
        smsUiFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val data = values[0] as Triple<List<TrackerEntry>, Int, DashboardSummary>
        @Suppress("UNCHECKED_CAST")
        val refs = values[1] as Triple<List<PlatformSuggestion>, List<CategoryItem>, List<AccountItem>>
        val settings = values[2] as AppSettings
        val query = values[3] as String
        val filters = values[4] as FilterState
        @Suppress("UNCHECKED_CAST")
        val sms = values[5] as Triple<Boolean, List<SmsMatchCandidate>, Boolean>

        val viewMode = if (settings.preferredViewMode == ViewMode.CARD.name) ViewMode.CARD else ViewMode.TABLE
        HomeUiState(
            settings = settings,
            entries = data.first,
            totalEntriesCount = data.second,
            summary = data.third,
            platforms = refs.first,
            categories = refs.second,
            accounts = refs.third,
            searchQuery = query,
            filters = filters,
            viewMode = viewMode,
            isCheckingSms = sms.first,
            smsMatches = sms.second,
            showSmsReviewSheet = sms.third,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onTypeFilterSelected(type: EntryType?) {
        _filters.value = _filters.value.copy(
            selectedType = if (_filters.value.selectedType == type) null else type
        )
    }

    fun onStatusFilterSelected(status: EntryStatus?) {
        _filters.value = _filters.value.copy(
            selectedStatus = if (_filters.value.selectedStatus == status) null else status
        )
    }

    fun onCategoryFilterSelected(category: String?) {
        _filters.value = _filters.value.copy(
            selectedCategory = if (_filters.value.selectedCategory == category) null else category
        )
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _filters.value = _filters.value.copy(
            selectedType = null,
            selectedStatus = null,
            selectedCategory = null
        )
    }

    fun onSortColumnClicked(column: SortColumn) {
        val current = _filters.value
        val nextDirection = if (current.sortColumn == column) {
            current.sortDirection.toggle()
        } else {
            if (column == SortColumn.ENTRY_DATE || column == SortColumn.EXPECTED || column == SortColumn.ACTUAL || column == SortColumn.ID) {
                SortDirection.DESC
            } else {
                SortDirection.ASC
            }
        }
        _filters.value = current.copy(sortColumn = column, sortDirection = nextDirection)
    }

    fun toggleViewMode() {
        viewModelScope.launch {
            settingsRepository.updateSettings { current ->
                val next = if (current.preferredViewMode == ViewMode.TABLE.name) {
                    ViewMode.CARD.name
                } else {
                    ViewMode.TABLE.name
                }
                current.copy(preferredViewMode = next)
            }
        }
    }

    fun saveEntry(entry: TrackerEntry) {
        viewModelScope.launch {
            val normalized = if (entry.status == EntryStatus.RECEIVED) {
                entry.copy(
                    receivedDate = entry.receivedDate ?: Formatters.todayStartEpochMs(),
                    actualAmount = entry.actualAmount ?: entry.expectedAmount
                )
            } else {
                entry
            }
            trackerRepository.upsertEntry(normalized)
            _events.emit(if (entry.id == 0L) "Entry added" else "Entry updated")
        }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch {
            trackerRepository.deleteEntry(id)
            _events.emit("Entry deleted")
        }
    }

    fun markReceived(entry: TrackerEntry, customAmount: Double? = null) {
        viewModelScope.launch {
            val receivedAmt = customAmount ?: entry.actualAmount ?: entry.expectedAmount
            trackerRepository.markReceived(
                entryId = entry.id,
                actualAmount = receivedAmt,
                receivedDateMs = Formatters.todayStartEpochMs()
            )
            _events.emit("Marked as Received")
        }
    }

    fun addCustomCategory(name: String) {
        viewModelScope.launch {
            trackerRepository.addCustomCategoryIfMissing(name)
        }
    }

    fun loadContactSuggestions(query: String = "") {
        viewModelScope.launch {
            val settings = settingsRepository.currentSettings()
            if (settings.contactsPickerEnabled && contactsHelper.hasPermission()) {
                _contactSuggestions.value = contactsHelper.loadContactNames(query)
            } else {
                _contactSuggestions.value = emptyList()
            }
        }
    }

    fun canReadSms(): Boolean = messageSource.isAvailable()

    fun canReadContacts(): Boolean = contactsHelper.hasPermission()

    fun maybeCheckSmsOnResume() {
        if (hasRunResumeCheck) return
        viewModelScope.launch {
            val settings = settingsRepository.currentSettings()
            if (settings.smsAutoCheckEnabled && settings.smsCheckOnResume && messageSource.isAvailable()) {
                hasRunResumeCheck = true
                runSmsCheck(silentIfEmpty = true)
            }
        }
    }

    fun runSmsCheck(silentIfEmpty: Boolean = false) {
        if (_isCheckingSms.value) return
        viewModelScope.launch {
            if (!messageSource.isAvailable()) {
                _events.emit("SMS permission is required to scan messages.")
                return@launch
            }
            _isCheckingSms.value = true
            try {
                val matches = withContext(Dispatchers.IO) {
                    val openEntries = trackerRepository.getOpenEntriesOnce()
                    if (openEntries.isEmpty()) return@withContext emptyList()
                    val earliestEntry = openEntries.minOf { it.entryDate }
                    val lookbackFloor = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(180)
                    val sinceMs = minOf(earliestEntry - TimeUnit.DAYS.toMillis(2), System.currentTimeMillis())
                        .coerceAtLeast(lookbackFloor)

                    val messages = messageSource.fetchRecentMessages(sinceEpochMs = sinceMs, maxCount = 500)
                    val ignored = trackerRepository.getIgnoredSmsHashes()
                    matcherEngine.findMatches(messages, openEntries, ignored)
                }

                _smsMatches.value = matches
                if (matches.isNotEmpty()) {
                    _showSmsReviewSheet.value = true
                } else if (!silentIfEmpty) {
                    _events.emit("No new refund or cashback matches found.")
                }
            } finally {
                _isCheckingSms.value = false
            }
        }
    }

    fun confirmSmsMatch(candidate: SmsMatchCandidate) {
        viewModelScope.launch {
            val amount = candidate.extractedAmount ?: candidate.entry.expectedAmount
            trackerRepository.markReceived(
                entryId = candidate.entry.id,
                actualAmount = amount,
                receivedDateMs = candidate.messageTimestampMs,
                matchedSmsHash = candidate.smsHash
            )
            removeSmsCandidate(candidate.smsHash)
            _events.emit("Updated ${candidate.entry.formattedId} from SMS match")
        }
    }

    fun ignoreSmsMatch(candidate: SmsMatchCandidate) {
        viewModelScope.launch {
            trackerRepository.ignoreSmsHash(candidate.smsHash)
            removeSmsCandidate(candidate.smsHash)
        }
    }

    fun dismissSmsMatchAfterEdit(smsHash: String) {
        removeSmsCandidate(smsHash)
    }

    fun dismissSmsReviewSheet() {
        _showSmsReviewSheet.value = false
    }

    private fun removeSmsCandidate(smsHash: String) {
        val remaining = _smsMatches.value.filterNot { it.smsHash == smsHash }
        _smsMatches.value = remaining
        if (remaining.isEmpty()) {
            _showSmsReviewSheet.value = false
        }
    }

    suspend fun importAttachment(uri: Uri): Result<String> = runCatching {
        attachmentStorage.importFromUri(uri)
    }

    suspend fun readDecryptedAttachment(path: String): ByteArray? {
        return attachmentStorage.readDecryptedAttachment(path)
    }

    suspend fun deleteAttachment(path: String?) {
        attachmentStorage.deleteAttachment(path)
    }

    suspend fun createTempPreviewFile(path: String): Pair<File, String>? {
        return attachmentStorage.createTempPreviewFile(path)
    }

    fun isImageAttachment(path: String?): Boolean {
        return attachmentStorage.isImageAttachment(path)
    }

    private fun sortEntries(
        list: List<TrackerEntry>,
        column: SortColumn,
        direction: SortDirection,
        nowMs: Long,
        zoneId: ZoneId
    ): List<TrackerEntry> {
        val comparator: Comparator<TrackerEntry> = when (column) {
            SortColumn.PLATFORM -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.platformOrPerson }
            SortColumn.ID -> compareBy { it.id }
            SortColumn.TYPE -> compareBy { it.type.label }
            SortColumn.STATUS -> compareBy { it.effectiveStatus(nowMs, zoneId).ordinal }
            SortColumn.EXPECTED -> compareBy { it.expectedAmount }
            SortColumn.ACTUAL -> compareBy { it.actualAmount ?: -1.0 }
            SortColumn.VARIANCE -> compareBy { it.variance ?: Double.MIN_VALUE }
            SortColumn.ACCOUNT -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.receiveInAccount.orEmpty() }
            SortColumn.CATEGORY -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.category }
            SortColumn.REFERENCE_ID -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.referenceId.orEmpty() }
            SortColumn.SUPPORT_ID -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.supportId.orEmpty() }
            SortColumn.ENTRY_DATE -> compareBy<TrackerEntry> { it.entryDate }.thenBy { it.id }
            SortColumn.DUE_DATE -> compareBy { it.dueDate ?: Long.MAX_VALUE }
            SortColumn.RECEIVED_DATE -> compareBy { it.receivedDate ?: 0L }
            SortColumn.EXPIRY_DATE -> compareBy { it.expiryDate ?: Long.MAX_VALUE }
        }
        return if (direction == SortDirection.ASC) {
            list.sortedWith(comparator)
        } else {
            list.sortedWith(comparator.reversed())
        }
    }
}
