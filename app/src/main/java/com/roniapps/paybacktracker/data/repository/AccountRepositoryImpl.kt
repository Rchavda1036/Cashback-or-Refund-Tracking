package com.roniapps.paybacktracker.data.repository

import com.roniapps.paybacktracker.data.crypto.FieldEncryptor
import com.roniapps.paybacktracker.data.db.AccountEntity
import com.roniapps.paybacktracker.data.db.AppDatabase
import com.roniapps.paybacktracker.domain.model.AccountItem
import com.roniapps.paybacktracker.domain.repository.AccountRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class AccountRepositoryImpl(
    private val databaseFlow: StateFlow<AppDatabase>,
    private val fieldEncryptor: FieldEncryptor
) : AccountRepository {

    private val db: AppDatabase get() = databaseFlow.value

    override fun observeAccounts(): Flow<List<AccountItem>> {
        return databaseFlow
            .flatMapLatest { database -> database.accountDao().observeAll() }
            .map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getAllAccountsOnce(): List<AccountItem> = withContext(Dispatchers.IO) {
        db.accountDao().getAllOnce().map { it.toDomain() }
    }

    override suspend fun upsertAccount(account: AccountItem): Long = withContext(Dispatchers.IO) {
        // Enforce storing at most 4 numeric digits — never full card numbers, CVVs, or PINs.
        val sanitizedLast4 = account.last4
            ?.filter { it.isDigit() }
            ?.takeIf { it.isNotEmpty() }
            ?.also {
                require(it.length == 4) { "Enter exactly 4 digits for the card/account ending." }
            }
        val sanitizedNickname = account.nickname.trim()
        require(sanitizedNickname.isNotEmpty()) { "Account nickname cannot be empty." }

        db.accountDao().insert(
            AccountEntity(
                id = account.id,
                nickname = sanitizedNickname,
                accountType = account.accountType,
                cardLast4Encrypted = fieldEncryptor.encrypt(sanitizedLast4),
                createdAt = account.createdAt
            )
        )
    }

    override suspend fun deleteAccount(id: Long) = withContext(Dispatchers.IO) {
        db.accountDao().deleteById(id)
    }

    private fun AccountEntity.toDomain(): AccountItem = AccountItem(
        id = id,
        nickname = nickname,
        accountType = accountType,
        last4 = fieldEncryptor.decrypt(cardLast4Encrypted),
        createdAt = createdAt
    )
}
