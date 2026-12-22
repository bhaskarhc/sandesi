package com.bhc.sandesi.domain.entitlement

import kotlinx.coroutines.flow.Flow

/** Where the current [Plan] comes from (Google Play Billing in the app; a fake in tests). */
interface EntitlementStore {
    val plan: Flow<Plan>
}
