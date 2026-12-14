package com.mmbazaar.admin.ui

/**
 * Navigation boundary implemented by the application shell.
 * Feature screens request destinations without depending on MainActivity
 * or constructing another feature's Fragment.
 */
interface AdminNavigator {
    fun openOrders(backStackName: String)
    fun openOrdersWithFilter(status: String, backStackName: String)
    fun openOrdersSearch(query: String, backStackName: String)
    fun openProducts(backStackName: String)
    fun openProductsSearch(query: String, backStackName: String)
    fun openOwnProducts(backStackName: String)
    fun openFinance(backStackName: String)
    fun openSupplierDashboard(supplierId: String, backStackName: String)
    fun openManagement(key: String, backStackName: String)
    fun openSection(key: String)
    fun openMessages()
    fun doLogout()
}
