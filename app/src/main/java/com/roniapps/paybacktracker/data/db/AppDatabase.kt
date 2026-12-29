package com.roniapps.paybacktracker.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.roniapps.paybacktracker.domain.matcher.DefaultSeedData
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File

@Database(
    entities = [
        EntryEntity::class,
        AccountEntity::class,
        PlatformEntity::class,
        CategoryEntity::class,
        IgnoredSmsHashEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun entryDao(): EntryDao
    abstract fun accountDao(): AccountDao
    abstract fun platformDao(): PlatformDao
    abstract fun categoryDao(): CategoryDao
    abstract fun ignoredSmsDao(): IgnoredSmsDao

    suspend fun ensureDefaultSeedData() {
        if (categoryDao().count() == 0) {
            categoryDao().insertAllIgnore(
                DefaultSeedData.defaultCategories.map {
                    CategoryEntity(name = it.name, isCustom = false)
                }
            )
        }
        if (platformDao().count() == 0) {
            platformDao().insertAllIgnore(
                DefaultSeedData.defaultPlatforms.map {
                    PlatformEntity(name = it.name, groupName = it.groupName, isCustom = false)
                }
            )
        }
    }

    companion object {
        const val DATABASE_NAME = "payback_tracker_encrypted.db"

        fun createEncrypted(context: Context, passphrase: ByteArray): AppDatabase {
            // Required by net.zetetic:sqlcipher-android prior to initializing SupportOpenHelperFactory
            System.loadLibrary("sqlcipher")
            val factory = SupportOpenHelperFactory(passphrase)
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .openHelperFactory(factory)
                .fallbackToDestructiveMigrationOnDowngrade()
                .build()
        }

        fun deleteDatabaseFiles(context: Context) {
            context.deleteDatabase(DATABASE_NAME)
            val dbFile = context.getDatabasePath(DATABASE_NAME)
            listOf(
                dbFile,
                File("${dbFile.path}-wal"),
                File("${dbFile.path}-shm"),
                File("${dbFile.path}-journal")
            ).forEach { if (it.exists()) it.delete() }
        }
    }
}
