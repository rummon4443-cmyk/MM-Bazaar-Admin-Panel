package com.mmbazaar.admin.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AdminRoleTest {

    @Test
    fun mapsEveryKnownRoleKey() {
        assertEquals(AdminRole.ADMIN, AdminRole.from("admin"))
        assertEquals(AdminRole.MANAGER, AdminRole.from("manager"))
        assertEquals(AdminRole.ORDER_MANAGER, AdminRole.from("order_manager"))
        assertEquals(AdminRole.PRODUCT_MANAGER, AdminRole.from("product_manager"))
    }

    @Test
    fun fallsBackToManagerForNullOrUnknownRole() {
        assertEquals(AdminRole.MANAGER, AdminRole.from(null))
        assertEquals(AdminRole.MANAGER, AdminRole.from("unknown_role"))
    }
}
