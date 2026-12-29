package com.roniapps.paybacktracker.data.db

import androidx.room.TypeConverter
import com.roniapps.paybacktracker.domain.model.AccountType
import com.roniapps.paybacktracker.domain.model.EntryStatus
import com.roniapps.paybacktracker.domain.model.EntryType

class Converters {
    @TypeConverter
    fun fromEntryType(value: EntryType): String = value.name

    @TypeConverter
    fun toEntryType(value: String): EntryType = runCatching { EntryType.valueOf(value) }
        .getOrDefault(EntryType.REFUND)

    @TypeConverter
    fun fromEntryStatus(value: EntryStatus): String = value.name

    @TypeConverter
    fun toEntryStatus(value: String): EntryStatus = runCatching { EntryStatus.valueOf(value) }
        .getOrDefault(EntryStatus.PENDING)

    @TypeConverter
    fun fromAccountType(value: AccountType): String = value.name

    @TypeConverter
    fun toAccountType(value: String): AccountType = runCatching { AccountType.valueOf(value) }
        .getOrDefault(AccountType.BANK_ACCOUNT)
}
