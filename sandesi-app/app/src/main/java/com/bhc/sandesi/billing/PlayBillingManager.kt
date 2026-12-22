package com.bhc.sandesi.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.bhc.sandesi.BuildConfig
import com.bhc.sandesi.domain.entitlement.EntitlementStore
import com.bhc.sandesi.domain.entitlement.Plan
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Google Play Billing for the one-time "Sandesi Pro" purchase. Exposes the result as a [Plan] so the
 * rest of the app never touches billing classes.
 *
 * Needs a Play Console product with id [PRO_PRODUCT_ID] (see docs/PLAY-COMPLIANCE.md). Debug builds
 * are always Pro so every feature can be tested without a store listing.
 */
@Singleton
class PlayBillingManager @Inject constructor(
    @ApplicationContext private val context: Context,
) : EntitlementStore, PurchasesUpdatedListener {

    private val _plan = MutableStateFlow(if (BuildConfig.DEBUG) Plan.PRO else Plan.FREE)
    override val plan: Flow<Plan> = _plan.asStateFlow()

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    /** Connects to Play and checks what the user already owns. Call once at app start. */
    fun connectAndRefresh() {
        if (BuildConfig.DEBUG) return
        connect { refreshPurchases() }
    }

    /** Opens Google's purchase sheet. [onError] receives a message to show the user. */
    fun launchUpgrade(activity: Activity, onError: (String) -> Unit) {
        connect {
            val product = QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRO_PRODUCT_ID)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
            client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build()) { result, details ->
                val detail = details.firstOrNull()
                if (result.responseCode != BillingClient.BillingResponseCode.OK || detail == null) {
                    onError("Upgrade is not available right now.")
                    return@queryProductDetailsAsync
                }
                val flow = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(
                        listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(detail).build()),
                    )
                    .build()
                client.launchBillingFlow(activity, flow)
            }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) handle(purchases)
    }

    private fun connect(onReady: () -> Unit) {
        if (client.isReady) return onReady()
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) onReady()
            }

            override fun onBillingServiceDisconnected() {} // reconnected on the next call
        })
    }

    private fun refreshPurchases() {
        client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()) { _, purchases ->
            handle(purchases)
        }
    }

    private fun handle(purchases: List<Purchase>) {
        val owned = purchases.filter { PRO_PRODUCT_ID in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED }
        if (owned.isEmpty()) return
        _plan.value = Plan.PRO
        // Google refunds purchases that are not acknowledged within 3 days.
        owned.filterNot { it.isAcknowledged }.forEach {
            client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(it.purchaseToken).build()) {}
        }
    }

    companion object {
        const val PRO_PRODUCT_ID = "sandesi_pro"
    }
}
