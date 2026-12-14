package com.mmbazaar.admin.data.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminAccessPolicyTest {

    @Test
    fun adminCanAccessEveryFeature() {
        listOf("dashboard", "orders", "products", "settings", "staff", "activity")
            .forEach { assertTrue("$it should be available to admin", AdminAccessPolicy.isAllowed(AdminRole.ADMIN, it)) }
    }

    @Test
    fun managerRestrictionsRemainUnchanged() {
        assertFalse(AdminAccessPolicy.isAllowed(AdminRole.MANAGER, "activity"))
        assertFalse(AdminAccessPolicy.isAllowed(AdminRole.MANAGER, "settings"))
        assertFalse(AdminAccessPolicy.isAllowed(AdminRole.MANAGER, "staff"))
        assertTrue(AdminAccessPolicy.isAllowed(AdminRole.MANAGER, "orders"))
        assertTrue(AdminAccessPolicy.isAllowed(AdminRole.MANAGER, "products"))
    }

    @Test
    fun orderManagerOnlyGetsOrderRelatedFeatures() {
        listOf("orders", "refunds", "users", "reviews", "chats")
            .forEach { assertTrue("$it should be available", AdminAccessPolicy.isAllowed(AdminRole.ORDER_MANAGER, it)) }
        assertFalse(AdminAccessPolicy.isAllowed(AdminRole.ORDER_MANAGER, "products"))
        assertFalse(AdminAccessPolicy.isAllowed(AdminRole.ORDER_MANAGER, "settings"))
    }

    @Test
    fun financeAndOwnInventoryAccessFollowRolePolicy() {
        assertTrue(AdminAccessPolicy.isAllowed(AdminRole.ADMIN, "finance"))
        assertTrue(AdminAccessPolicy.isAllowed(AdminRole.MANAGER, "finance"))
        assertFalse(AdminAccessPolicy.isAllowed(AdminRole.ORDER_MANAGER, "finance"))
        assertFalse(AdminAccessPolicy.isAllowed(AdminRole.PRODUCT_MANAGER, "finance"))

        assertFalse(AdminAccessPolicy.isAllowed(AdminRole.ORDER_MANAGER, "ownproducts"))
        assertTrue(AdminAccessPolicy.isAllowed(AdminRole.PRODUCT_MANAGER, "ownproducts"))
    }

    @Test
    fun productManagerOnlyGetsProductRelatedFeatures() {
        listOf("dropship", "ownproducts", "products", "bundles", "categories", "banners", "ads", "coupons")
            .forEach { assertTrue("$it should be available", AdminAccessPolicy.isAllowed(AdminRole.PRODUCT_MANAGER, it)) }
        assertFalse(AdminAccessPolicy.isAllowed(AdminRole.PRODUCT_MANAGER, "orders"))
        assertFalse(AdminAccessPolicy.isAllowed(AdminRole.PRODUCT_MANAGER, "settings"))
    }
}
