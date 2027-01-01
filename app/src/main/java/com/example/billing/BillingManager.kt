package com.example.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.data.Course
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class BillingUiState {
    data object Idle : BillingUiState()
    data object Connecting : BillingUiState()
    data object Processing : BillingUiState()
    data class Success(
        val course: Course,
        val purchaseToken: String,
        val productId: String,
        val priceLabel: String
    ) : BillingUiState()
    data class Pending(val message: String) : BillingUiState()
    data class Unavailable(val message: String) : BillingUiState()
    data class Error(val message: String) : BillingUiState()
}

/**
 * Lifecycle-aware Google Play Billing Library 9.2.1 wrapper for one-time course purchases.
 * Never bypasses paid entitlements when Google Play Billing is unavailable on device.
 */
class BillingManager(context: Context) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _productsMap = MutableStateFlow<Map<String, ProductDetails>>(emptyMap())
    val productsMap: StateFlow<Map<String, ProductDetails>> = _productsMap.asStateFlow()

    private val _billingState = MutableStateFlow<BillingUiState>(BillingUiState.Idle)
    val billingState: StateFlow<BillingUiState> = _billingState.asStateFlow()

    private var pendingCourse: Course? = null

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun startConnection(onConnected: () -> Unit = {}) {
        if (billingClient.isReady) {
            _isReady.value = true
            onConnected()
            return
        }
        _billingState.value = BillingUiState.Connecting
        try {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        _isReady.value = true
                        if (_billingState.value is BillingUiState.Connecting) {
                            _billingState.value = BillingUiState.Idle
                        }
                        onConnected()
                    } else {
                        _isReady.value = false
                        _billingState.value = BillingUiState.Unavailable(
                            "Google Play Billing is unavailable on this device. Use a device with Google Play Store to purchase paid courses."
                        )
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _isReady.value = false
                }
            })
        } catch (_: Exception) {
            _isReady.value = false
            _billingState.value = BillingUiState.Unavailable(
                "Google Play Billing could not connect on this device."
            )
        }
    }

    fun clearState() {
        _billingState.value = BillingUiState.Idle
    }

    fun queryProducts(productIds: Collection<String>) {
        val cleanIds = productIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) return
        if (!billingClient.isReady) {
            startConnection { queryProducts(cleanIds) }
            return
        }
        val products = cleanIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        billingClient.queryProductDetailsAsync(params) { result, queryResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val map = queryResult.productDetailsList.associateBy { it.productId }
                _productsMap.value = _productsMap.value + map
            }
        }
    }

    fun formattedPriceFor(course: Course): String {
        val product = _productsMap.value[course.playProductId]
        val playFormatted = product?.oneTimePurchaseOfferDetails?.formattedPrice
        return when {
            !playFormatted.isNullOrBlank() -> playFormatted
            course.priceLabel.isNotBlank() -> course.priceLabel
            else -> "Paid"
        }
    }

    fun launchPurchase(activity: Activity, course: Course) {
        val productId = course.playProductId.trim()
        if (productId.isBlank()) {
            _billingState.value = BillingUiState.Error(
                "This paid course does not have a Google Play Product ID configured yet."
            )
            return
        }
        if (!billingClient.isReady) {
            _billingState.value = BillingUiState.Unavailable(
                "Google Play Store billing is not ready on this device. Check your Google Play account and try again."
            )
            return
        }

        val cachedDetails = _productsMap.value[productId]
        if (cachedDetails != null) {
            startFlow(activity, course, cachedDetails)
        } else {
            _billingState.value = BillingUiState.Processing
            val params = QueryProductDetailsParams.newBuilder()
                .setProductList(
                    listOf(
                        QueryProductDetailsParams.Product.newBuilder()
                            .setProductId(productId)
                            .setProductType(BillingClient.ProductType.INAPP)
                            .build()
                    )
                )
                .build()
            billingClient.queryProductDetailsAsync(params) { result, queryResult ->
                val details = queryResult.productDetailsList.firstOrNull { it.productId == productId }
                if (result.responseCode == BillingClient.BillingResponseCode.OK && details != null) {
                    _productsMap.value = _productsMap.value + (details.productId to details)
                    startFlow(activity, course, details)
                } else {
                    _billingState.value = BillingUiState.Unavailable(
                        "Product \"$productId\" is not available in Google Play Console yet. Add it as a one-time in-app product to test checkout."
                    )
                }
            }
        }
    }

    private fun startFlow(activity: Activity, course: Course, details: ProductDetails) {
        pendingCourse = course
        _billingState.value = BillingUiState.Processing
        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()
        val launchResult = billingClient.launchBillingFlow(activity, flowParams)
        if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
            _billingState.value = BillingUiState.Error(
                launchResult.debugMessage.ifBlank { "Unable to launch Google Play checkout." }
            )
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val course = pendingCourse ?: return
                val matching = purchases.orEmpty().firstOrNull { p ->
                    p.products.contains(course.playProductId)
                } ?: purchases.orEmpty().firstOrNull()
                if (matching != null) {
                    handlePurchase(course, matching)
                } else {
                    _billingState.value = BillingUiState.Error("Purchase completed without order details.")
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _billingState.value = BillingUiState.Idle
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                val course = pendingCourse ?: return
                restorePurchases { owned ->
                    val hit = owned.firstOrNull { it.products.contains(course.playProductId) }
                    if (hit != null) {
                        handlePurchase(course, hit)
                    } else {
                        _billingState.value = BillingUiState.Error("You already own this course, please refresh.")
                    }
                }
            }
            else -> {
                _billingState.value = BillingUiState.Error(
                    result.debugMessage.ifBlank { "Google Play purchase failed. Please try again." }
                )
            }
        }
    }

    private fun handlePurchase(course: Course, purchase: Purchase) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                val productId = purchase.products.firstOrNull() ?: course.playProductId
                val priceLabel = formattedPriceFor(course)
                if (!purchase.isAcknowledged) {
                    val ackParams = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()
                    billingClient.acknowledgePurchase(ackParams) { ackResult ->
                        if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            _billingState.value = BillingUiState.Success(
                                course = course,
                                purchaseToken = purchase.purchaseToken,
                                productId = productId,
                                priceLabel = priceLabel
                            )
                        } else {
                            _billingState.value = BillingUiState.Error(
                                "Purchase received, waiting to confirm with Google Play."
                            )
                        }
                    }
                } else {
                    _billingState.value = BillingUiState.Success(
                        course = course,
                        purchaseToken = purchase.purchaseToken,
                        productId = productId,
                        priceLabel = priceLabel
                    )
                }
            }
            Purchase.PurchaseState.PENDING -> {
                _billingState.value = BillingUiState.Pending(
                    "Payment is pending in Google Play. Your course will unlock automatically once confirmed."
                )
            }
            else -> {
                _billingState.value = BillingUiState.Idle
            }
        }
    }

    fun restorePurchases(onFound: (List<Purchase>) -> Unit) {
        if (!billingClient.isReady) {
            onFound(emptyList())
            return
        }
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                onFound(purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED })
            } else {
                onFound(emptyList())
            }
        }
    }

    fun endConnection() {
        try {
            billingClient.endConnection()
        } catch (_: Exception) {
            // Safe cleanup on dispose
        }
    }
}
