package com.mmbazaar.admin.domain.customer

import com.mmbazaar.admin.core.model.Order
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CustomerInsightsMapperTest {
    @Test fun groupsGuestOrdersByPhoneAndFindsRepeatCustomer() {
        val result = CustomerInsightsMapper.map(
            listOf(
                Order(id = "1", user_id = "guest", phone = "017", customer_name = "A", status = "delivered", total_amount = 100.0),
                Order(id = "2", user_id = "guest", phone = "017", customer_name = "A", status = "completed", total_amount = 150.0),
                Order(id = "3", user_id = "u2", phone = "018", customer_name = "B", status = "pending", total_amount = 900.0)
            ),
            knownCustomerCount = 3
        )
        assertEquals(3, result.totalCustomers)
        assertEquals(1, result.repeatCustomers)
        assertNotNull(result.topCustomer)
        assertEquals("A", result.topCustomer?.name)
        assertEquals(250.0, result.topCustomer?.spend ?: 0.0, 0.0)
    }

    @Test fun excludesApprovedRefundsAndPendingOrders() {
        val result = CustomerInsightsMapper.map(
            listOf(
                Order(id = "1", user_id = "u1", status = "delivered", refund_status = "approved", total_amount = 500.0),
                Order(id = "2", user_id = "u2", status = "pending", total_amount = 300.0)
            ),
            knownCustomerCount = 0
        )
        assertEquals(0, result.totalCustomers)
        assertEquals(0, result.repeatCustomers)
        assertNull(result.topCustomer)
    }
}
