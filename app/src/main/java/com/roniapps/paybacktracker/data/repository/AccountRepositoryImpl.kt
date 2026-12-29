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
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class AccountRepositoryImpl(
    private val databaseFlow: StateFlow<AppDatabase?>,
    private val fieldEncryptor: FieldEncryptor
) : AccountRepository {

    private suspend fun requireDb(): AppDatabase = databaseFlow.filterNotNull().first()

    override fun observeAccounts(): Flow<List<AccountItem>> {
        return databaseFlow
            .filterNotNull()
            .flatMapLatest { database -> database.accountDao().observeAll() }
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
    }

    override suspend fun getAllAccountsOnce(): List<AccountItem> = withContext(Dispatchers.IO) {
        requireDb().accountDao().getAllOnce().map { it.toDomain() }
    }

    override suspend fun upsertAccount(account: AccountItem): Long = withContext(Dispatchers.IO) {
        val sanitizedLast4 = account.last4
            ?.filter { it.isDigit() }
            ?.takeIf { it.isNotEmpty() }
            ?.also {
                require(it.length == 4) { "Enter exactly 4 digits for the card/account ending." }
            }
        val sanitizedNickname = account.nickname.trim()
        require(sanitizedNickname.isNotEmpty()) { "Account nickname cannot be empty." }

        requireDb().accountDao().insert(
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
        requireDb().accountDao().deleteById(id)
    }

    private fun AccountEntity.toDomain(): AccountItem = AccountItem(
        id = id,
        nickname = nickname,
        accountType = accountType,
        last4 = fieldEncryptor.decrypt(cardLast4Encrypted),
        createdAt = createdAt
    )
}
