package com.bhc.sandesi.di

import com.bhc.sandesi.billing.PlayBillingManager
import com.bhc.sandesi.domain.entitlement.EntitlementStore
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Binds the domain's [EntitlementStore] to Google Play Billing. */
@Module
@InstallIn(SingletonComponent::class)
abstract class BillingModule {
    @Binds abstract fun entitlementStore(impl: PlayBillingManager): EntitlementStore
}
