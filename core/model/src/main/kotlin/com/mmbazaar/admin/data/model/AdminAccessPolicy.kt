package com.mmbazaar.admin.data.model

/**
 * Central, UI-independent access rules for admin feature keys.
 *
 * Keep this policy free of Android and Fragment dependencies so each feature
 * can check access without depending on the MainActivity or AdminViewModel.
 */
object AdminAccessPolicy {

    fun isAllowed(role: AdminRole, featureKey: String): Boolean = when (role) {
        AdminRole.ADMIN -> true
        AdminRole.MANAGER -> featureKey !in MANAGER_RESTRICTED_FEATURES
        AdminRole.ORDER_MANAGER -> featureKey in ORDER_MANAGER_FEATURES
        AdminRole.PRODUCT_MANAGER -> featureKey in PRODUCT_MANAGER_FEATURES
    }

    private val MANAGER_RESTRICTED_FEATURES = setOf("activity", "settings", "staff")
    private val ORDER_MANAGER_FEATURES = setOf("orders", "refunds", "users", "reviews", "chats")
    private val PRODUCT_MANAGER_FEATURES = setOf(
        "dropship", "ownproducts", "products", "bundles",
        "categories", "banners", "ads", "coupons"
    )
}
