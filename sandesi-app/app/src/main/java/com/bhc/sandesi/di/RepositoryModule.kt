package com.bhc.sandesi.di

import com.bhc.sandesi.data.preferences.DataStoreSyncStateStore
import com.bhc.sandesi.data.sms.TelephonySmsRepository
import com.bhc.sandesi.data.repository.RoomScheduledPaymentRepository
import com.bhc.sandesi.data.repository.RoomTransactionRepository
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import com.bhc.sandesi.domain.repository.SmsRepository
import com.bhc.sandesi.domain.repository.SyncStateStore
import com.bhc.sandesi.domain.repository.TransactionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Binds each domain interface to its implementation. Anything asking Hilt for a
 * `ScheduledPaymentRepository` receives the Room version; tests can bind a fake instead.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds abstract fun scheduledPayments(impl: RoomScheduledPaymentRepository): ScheduledPaymentRepository

    @Binds abstract fun transactions(impl: RoomTransactionRepository): TransactionRepository

    @Binds abstract fun syncState(impl: DataStoreSyncStateStore): SyncStateStore

    @Binds abstract fun sms(impl: TelephonySmsRepository): SmsRepository
}
