package com.mmbazaar.admin.domain.inventory

/** Application composition boundary for the Inventory feature. */
interface InventoryRepositoryProvider {
    val inventoryRepository: InventoryRepository
}
