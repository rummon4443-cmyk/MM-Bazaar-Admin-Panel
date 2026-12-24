package com.mmbazaar.admin.ui.orders

/** Presentation state for supplier synchronization badges on order cards. */
data class SupplierFulfillmentUiState(
    val status: String = "not_ordered",
    val supplierOrderId: String = "",
    val courier: String = "",
    val trackingId: String = "",
    val updatedAt: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)
