package com.bhc.sandesi.di

import android.content.Context
import androidx.room.Room
import com.bhc.sandesi.data.local.AppDatabase
import com.bhc.sandesi.data.local.Migrations
import com.bhc.sandesi.data.local.dao.ScheduledPaymentDao
import com.bhc.sandesi.data.local.dao.TransactionDao
import com.bhc.sandesi.data.local.security.DatabaseKeyProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/**
 * Hilt "recipe book" for the database. `@Provides` functions tell Hilt how to build objects
 * it cannot construct itself. `SingletonComponent` = one instance for the whole app lifetime.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        keyProvider: DatabaseKeyProvider,
    ): AppDatabase {
        System.loadLibrary("sqlcipher") // load SQLCipher's native encryption library once
        val factory = SupportOpenHelperFactory(keyProvider.getOrCreatePassphrase())
        return Room.databaseBuilder(context, AppDatabase::class.java, "sandesi.db")
            .openHelperFactory(factory) // makes Room use the encrypted SQLite engine
            .addMigrations(*Migrations.ALL) // `*` spreads the array into separate arguments
            .build()
    }

    @Provides
    fun provideScheduledPaymentDao(db: AppDatabase): ScheduledPaymentDao = db.scheduledPaymentDao()

    @Provides
    fun provideTransactionDao(db: AppDatabase): TransactionDao = db.transactionDao()
}
