package com.roniapps.paybacktracker.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class BackupMetadata(
    val createdBy: String = "Created by Roniapps",
    val appName: String = "PayBack Tracker",
    val appVersion: String,
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long,
    val entryCount: Int,
    val accountCount: Int
)

@Serializable
data class BackupEntryDto(
    val id: Long,
    val type: EntryType,
    val platformOrPerson: String,
    val category: String,
    val expectedAmount: Double,
    val actualAmount: Double? = null,
    val receiveInAccount: String? = null,
    val referenceId: String? = null,
    val supportId: String? = null,
    val entryDate: Long,
    val dueDate: Long? = null,
    val receivedDate: Long? = null,
    val expiryDate: Long? = null,
    val status: EntryStatus,
    val notes: String? = null,
    val matchedSmsHash: String? = null
)

@Serializable
data class BackupAccountDto(
    val id: Long,
    val nickname: String,
    val accountType: AccountType,
    val last4: String? = null,
    val createdAt: Long
)

@Serializable
data class BackupPlatformDto(
    val name: String,
    val groupName: String,
    val isCustom: Boolean
)

@Serializable
data class BackupCategoryDto(
    val name: String,
    val isCustom: Boolean
)

@Serializable
data class EncryptedBackupPayload(
    val metadata: BackupMetadata,
    val settings: AppSettings,
    val entries: List<BackupEntryDto>,
    val accounts: List<BackupAccountDto>,
    val platforms: List<BackupPlatformDto>,
    val categories: List<BackupCategoryDto>,
    val ignoredSmsHashes: List<String> = emptyList()
)
