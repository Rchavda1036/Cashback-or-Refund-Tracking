package com.roniapps.paybacktracker.data.repository

import com.roniapps.paybacktracker.data.crypto.FieldEncryptor
import com.roniapps.paybacktracker.data.db.AppDatabase
import com.roniapps.paybacktracker.data.db.CategoryEntity
import com.roniapps.paybacktracker.data.db.EntryEntity
import com.roniapps.paybacktracker.data.db.IgnoredSmsHashEntity
import com.roniapps.paybacktracker.data.db.PlatformEntity
import com.roniapps.paybacktracker.domain.model.CategoryItem
import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.domain.model.PlatformSuggestion
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import com.roniapps.paybacktracker.domain.repository.AttachmentStorage
import com.roniapps.paybacktracker.domain.repository.TrackerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class TrackerRepositoryImpl(
    private val databaseFlow: StateFlow<AppDatabase?>,
    private val fieldEncryptor: FieldEncryptor,
    private val attachmentStorage: AttachmentStorage
) : TrackerRepository {

    private suspend fun requireDb(): AppDatabase = databaseFlow.filterNotNull().first()

    override fun observeEntries(): Flow<List<TrackerEntry>> {
        return databaseFlow
            .filterNotNull()
            .flatMapLatest { database -> database.entryDao().observeAll() }
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
    }

    override suspend fun getAllEntriesOnce(): List<TrackerEntry> = withContext(Dispatchers.IO) {
        requireDb().entryDao().getAllOnce().map { it.toDomain() }
    }

    override suspend fun getOpenEntriesOnce(): List<TrackerEntry> = withContext(Dispatchers.IO) {
        requireDb().entryDao().getOpenOnce().map { it.toDomain() }
    }

    override suspend fun getEntryById(id: Long): TrackerEntry? = withContext(Dispatchers.IO) {
        requireDb().entryDao().getById(id)?.toDomain()
    }

    override suspend fun upsertEntry(entry: TrackerEntry): Long = withContext(Dispatchers.IO) {
        val db = requireDb()
        val cleanName = entry.platformOrPerson.trim()
        val cleanCategory = entry.category.trim()
        if (cleanName.isNotEmpty()) {
            db.platformDao().insertIgnore(
                PlatformEntity(name = cleanName, groupName = "Custom", isCustom = true)
            )
        }
        if (cleanCategory.isNotEmpty()) {
            db.categoryDao().insertIgnore(
                CategoryEntity(name = cleanCategory, isCustom = true)
            )
        }

        val entity = entry.copy(
            platformOrPerson = cleanName,
            category = cleanCategory,
            referenceId = entry.referenceId?.trim()?.takeIf { it.isNotEmpty() },
            supportId = entry.supportId?.trim()?.takeIf { it.isNotEmpty() },
            notes = entry.notes?.trim()?.takeIf { it.isNotEmpty() },
            receiveInAccount = entry.receiveInAccount?.trim()?.takeIf { it.isNotEmpty() }
        ).toEntity()

        db.entryDao().insert(entity)
    }

    override suspend fun deleteEntry(id: Long) = withContext(Dispatchers.IO) {
        val db = requireDb()
        val existing = db.entryDao().getById(id)
        db.entryDao().deleteById(id)
        attachmentStorage.deleteAttachment(existing?.attachmentPath)
    }

    override suspend fun markReceived(
        entryId: Long,
        actualAmount: Double,
        receivedDateMs: Long,
        matchedSmsHash: String?
    ) = withContext(Dispatchers.IO) {
        val db = requireDb()
        val existing = db.entryDao().getById(entryId) ?: return@withContext
        val newStatus = if (actualAmount + 0.01 >= existing.expectedAmount) {
            EntryStatus.RECEIVED
        } else {
            EntryStatus.PARTIALLY_RECEIVED
        }
        db.entryDao().update(
            existing.copy(
                actualAmount = actualAmount,
                receivedDate = receivedDateMs,
                status = newStatus,
                matchedSmsHash = matchedSmsHash ?: existing.matchedSmsHash
            )
        )
    }

    override fun observePlatforms(): Flow<List<PlatformSuggestion>> {
        return databaseFlow
            .filterNotNull()
            .flatMapLatest { database -> database.platformDao().observeAll() }
            .map { list ->
                list.map {
                    PlatformSuggestion(
                        id = it.id,
                        name = it.name,
                        groupName = it.groupName,
                        isCustom = it.isCustom
                    )
                }
            }
            .flowOn(Dispatchers.Default)
    }

    override suspend fun addCustomPlatformIfMissing(name: String) = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isEmpty()) return@withContext
        requireDb().platformDao().insertIgnore(
            PlatformEntity(name = clean, groupName = "Custom", isCustom = true)
        )
    }

    override fun observeCategories(): Flow<List<CategoryItem>> {
        return databaseFlow
            .filterNotNull()
            .flatMapLatest { database -> database.categoryDao().observeAll() }
            .map { list ->
                list.map {
                    CategoryItem(id = it.id, name = it.name, isCustom = it.isCustom)
                }
            }
            .flowOn(Dispatchers.Default)
    }

    override suspend fun addCustomCategoryIfMissing(name: String) = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isEmpty()) return@withContext
        requireDb().categoryDao().insertIgnore(
            CategoryEntity(name = clean, isCustom = true)
        )
    }

    override suspend fun getIgnoredSmsHashes(): Set<String> = withContext(Dispatchers.IO) {
        requireDb().ignoredSmsDao().getAllHashes().toSet()
    }

    override suspend fun ignoreSmsHash(hash: String) = withContext(Dispatchers.IO) {
        if (hash.isBlank()) return@withContext
        requireDb().ignoredSmsDao().insertIgnore(
            IgnoredSmsHashEntity(smsHash = hash, createdAt = System.currentTimeMillis())
        )
    }

    private fun EntryEntity.toDomain(): TrackerEntry = TrackerEntry(
        id = id,
        type = type,
        platformOrPerson = platformOrPerson,
        category = category,
        expectedAmount = expectedAmount,
        actualAmount = actualAmount,
        receiveInAccount = fieldEncryptor.decrypt(receiveInAccountEncrypted),
        referenceId = referenceId,
        supportId = supportId,
        entryDate = entryDate,
        dueDate = dueDate,
        receivedDate = receivedDate,
        expiryDate = expiryDate,
        status = status,
        notes = notes,
        attachmentPath = attachmentPath,
        matchedSmsHash = matchedSmsHash
    )

    private fun TrackerEntry.toEntity(): EntryEntity = EntryEntity(
        id = id,
        type = type,
        platformOrPerson = platformOrPerson,
        category = category,
        expectedAmount = expectedAmount,
        actualAmount = actualAmount,
        receiveInAccountEncrypted = fieldEncryptor.encrypt(receiveInAccount),
        referenceId = referenceId,
        supportId = supportId,
        entryDate = entryDate,
        dueDate = dueDate,
        receivedDate = receivedDate,
        expiryDate = expiryDate,
        status = status,
        notes = notes,
        attachmentPath = attachmentPath,
        matchedSmsHash = matchedSmsHash
    )
}
