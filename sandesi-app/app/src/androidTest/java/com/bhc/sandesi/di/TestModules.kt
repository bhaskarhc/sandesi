package com.bhc.sandesi.di

import android.content.Context
import androidx.room.Room
import com.bhc.sandesi.data.local.AppDatabase
import com.bhc.sandesi.data.local.dao.ScheduledPaymentDao
import com.bhc.sandesi.data.local.dao.TransactionDao
import com.bhc.sandesi.data.preferences.DataStoreSyncStateStore
import com.bhc.sandesi.data.repository.RoomScheduledPaymentRepository
import com.bhc.sandesi.data.repository.RoomTransactionRepository
import com.bhc.sandesi.domain.entitlement.EntitlementStore
import com.bhc.sandesi.domain.reminder.ReminderScheduler
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import com.bhc.sandesi.domain.repository.SmsRepository
import com.bhc.sandesi.domain.repository.SyncStateStore
import com.bhc.sandesi.domain.repository.TransactionRepository
import com.bhc.sandesi.testing.FakeEntitlementStore
import com.bhc.sandesi.testing.FakeSmsRepository
import com.bhc.sandesi.testing.RecordingReminderScheduler
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/*
 * Hilt test modules. `@TestInstallIn(replaces = ...)` swaps a production module for these during tests:
 *  - the encrypted on-disk database becomes an in-memory one (no key, no leftover data between tests);
 *  - real SMS access, Play Billing and AlarmManager become controllable fakes.
 */

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object TestDatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase =
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()

    @Provides fun scheduledPaymentDao(db: AppDatabase): ScheduledPaymentDao = db.scheduledPaymentDao()

    @Provides fun transactionDao(db: AppDatabase): TransactionDao = db.transactionDao()
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [RepositoryModule::class])
abstract class TestRepositoryModule {
    @Binds abstract fun scheduledPayments(impl: RoomScheduledPaymentRepository): ScheduledPaymentRepository

    @Binds abstract fun transactions(impl: RoomTransactionRepository): TransactionRepository

    @Binds abstract fun syncState(impl: DataStoreSyncStateStore): SyncStateStore

    @Binds abstract fun sms(impl: FakeSmsRepository): SmsRepository
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [BillingModule::class])
abstract class TestBillingModule {
    @Binds abstract fun entitlements(impl: FakeEntitlementStore): EntitlementStore
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [ReminderModule::class])
abstract class TestReminderModule {
    @Binds abstract fun reminders(impl: RecordingReminderScheduler): ReminderScheduler
}
