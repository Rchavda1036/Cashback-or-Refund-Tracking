package com.roniapps.paybacktracker.ui.home

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roniapps.paybacktracker.data.crypto.Hashing
import com.roniapps.paybacktracker.data.storage.EncryptedAttachmentStorage
import com.roniapps.paybacktracker.domain.matcher.ParsedMessageResult
import com.roniapps.paybacktracker.domain.matcher.SmartMessageParser
import com.roniapps.paybacktracker.domain.matcher.TransactionMatcherEngine
import com.roniapps.paybacktracker.domain.model.AccountItem
import com.roniapps.paybacktracker.domain.model.AppSettings
import com.roniapps.paybacktracker.domain.model.CategoryItem
import com.roniapps.paybacktracker.domain.model.DashboardSummary
import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.domain.model.EntryType
import com.roniapps.paybacktracker.domain.model.IncomingMessage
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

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
    val todayStartEpochMs: Long = 0L,
    val platforms: List<PlatformSuggestion> = emptyList(),
    val categories: List<CategoryItem> = emptyList(),
    val accounts: List<AccountItem> = emptyList(),
    val searchQuery: String = "",
    val filters: FilterState = FilterState(),
    val viewMode: ViewMode = ViewMode.TABLE,
    val isLoading: Boolean = true
)

data class SmartParseOutcome(
    val parsed: ParsedMessageResult,
    val matchedOpenEntry: SmsMatchCandidate?
)

@OptIn(FlowPreview::class)
class HomeViewModel(
    private val trackerRepository: TrackerRepository,
    private val accountRepository: AccountRepository,
    private val settingsRepository: SettingsRepository,
    private val attachmentStorage: EncryptedAttachmentStorage,
    private val smartMessageParser: SmartMessageParser,
    private val matcherEngine: TransactionMatcherEngine
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _filters = MutableStateFlow(FilterState())

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val debouncedQuery = _searchQuery.debounce(120)

    private data class ProcessedEntries(
        val entries: List<TrackerEntry>,
        val totalCount: Int,
        val summary: DashboardSummary,
        val todayStartEpochMs: Long
    )

    private val processedDataFlow = combine(
        trackerRepository.observeEntries(),
        settingsRepository.settings,
        debouncedQuery,
        _filters
    ) { allEntries, settings, query, filters ->
        val zoneId = ZoneId.systemDefault()
        val todayStartMs = LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val currentMonth = YearMonth.now(zoneId)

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
            val effStatus = entry.effectiveStatusAtDayStart(todayStartMs)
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
            val effStatus = entry.effectiveStatusAtDayStart(todayStartMs)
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

        val sorted = sortEntries(filtered, filters.sortColumn, filters.sortDirection, todayStartMs)
        ProcessedEntries(sorted, visibleBase.size, summary, todayStartMs)
    }.flowOn(Dispatchers.Default)

    private val referenceDataFlow = combine(
        trackerRepository.observePlatforms(),
        trackerRepository.observeCategories(),
        accountRepository.observeAccounts()
    ) { platforms, categories, accounts ->
        Triple(platforms, categories, accounts)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        processedDataFlow,
        referenceDataFlow,
        settingsRepository.settings,
        _searchQuery,
        _filters
    ) { data, refs, settings, query, filters ->
        val viewMode = if (settings.preferredViewMode == ViewMode.CARD.name) ViewMode.CARD else ViewMode.TABLE
        HomeUiState(
            settings = settings,
            entries = data.entries,
            totalEntriesCount = data.totalCount,
            summary = data.summary,
            todayStartEpochMs = data.todayStartEpochMs,
            platforms = refs.first,
            categories = refs.second,
            accounts = refs.third,
            searchQuery = query,
            filters = filters,
            viewMode = viewMode,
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

    /**
     * Parses pasted clipboard text or shared SMS/email/WhatsApp text completely offline
     * on Dispatchers.Default, and checks whether it matches an existing open entry.
     */
    suspend fun parseMessageOffline(rawText: String): SmartParseOutcome = withContext(Dispatchers.Default) {
        val state = uiState.value
        val knownPlatforms = state.platforms.map { it.name }
        val parsed = smartMessageParser.parse(
            rawText = rawText,
            knownPlatforms = knownPlatforms,
            savedAccounts = state.accounts
        ).copy(
            messageHash = Hashing.sha256Hex(rawText.trim())
        )

        val openEntries = trackerRepository.getOpenEntriesOnce()
        val matched = if (openEntries.isNotEmpty() && rawText.isNotBlank()) {
            val message = IncomingMessage(
                sender = parsed.platformOrPerson.orEmpty(),
                body = rawText,
                timestampMs = parsed.dateEpochMs ?: System.currentTimeMillis(),
                hash = parsed.messageHash.orEmpty()
            )
            matcherEngine.findMatches(listOf(message), openEntries, emptySet()).firstOrNull()
        } else {
            null
        }

        SmartParseOutcome(parsed = parsed, matchedOpenEntry = matched)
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
        todayStartMs: Long
    ): List<TrackerEntry> {
        val comparator: Comparator<TrackerEntry> = when (column) {
            SortColumn.PLATFORM -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.platformOrPerson }
            SortColumn.ID -> compareBy { it.id }
            SortColumn.TYPE -> compareBy { it.type.label }
            SortColumn.STATUS -> compareBy { it.effectiveStatusAtDayStart(todayStartMs).ordinal }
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
