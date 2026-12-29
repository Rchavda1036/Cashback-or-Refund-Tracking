package com.roniapps.paybacktracker.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.roniapps.paybacktracker.domain.model.AccountType
import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.domain.model.EntryType

@Entity(
    tableName = "entries",
    indices = [
        Index(value = ["status"]),
        Index(value = ["type"]),
        Index(value = ["category"]),
        Index(value = ["entryDate"]),
        Index(value = ["dueDate"]),
        Index(value = ["receivedDate"]),
        Index(value = ["platformOrPerson"])
    ]
)
data class EntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val type: EntryType,
    val platformOrPerson: String,
    val category: String,
    val expectedAmount: Double,
    val actualAmount: Double?,
    @ColumnInfo(name = "receiveInAccountEncrypted")
    val receiveInAccountEncrypted: String?,
    val referenceId: String?,
    val supportId: String?,
    val entryDate: Long,
    val dueDate: Long?,
    val receivedDate: Long?,
    val expiryDate: Long?,
    val status: EntryStatus,
    val notes: String?,
    val attachmentPath: String?,
    val matchedSmsHash: String?
)

@Entity(
    tableName = "accounts",
    indices = [Index(value = ["nickname"])]
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val nickname: String,
    val accountType: AccountType,
    @ColumnInfo(name = "cardLast4Encrypted")
    val cardLast4Encrypted: String?,
    val createdAt: Long
)

@Entity(
    tableName = "platforms",
    indices = [Index(value = ["name"], unique = true)]
)
data class PlatformEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val groupName: String,
    val isCustom: Boolean
)

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val isCustom: Boolean
)

@Entity(tableName = "ignored_sms_hashes")
data class IgnoredSmsHashEntity(
    @PrimaryKey
    val smsHash: String,
    val createdAt: Long
)
