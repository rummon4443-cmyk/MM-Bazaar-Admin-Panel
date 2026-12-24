package com.mmbazaar.admin.ui

/**
 * Navigation boundary implemented by the application shell.
 * Feature screens request destinations without depending on MainActivity
 * or constructing another feature's Fragment.
 */
interface AdminNavigator {
    val adminDisplayName: String
    val adminRoleLabel: String
    fun isSectionAllowed(key: String): Boolean
    fun showMessage(message: String, isError: Boolean = false)
    fun openOrders(backStackName: String)
    fun openOrdersWithFilter(status: String, backStackName: String)
    fun openOrdersSearch(query: String, backStackName: String)
    fun openOrderWorkflow(workflow: String, backStackName: String)
    fun openOrderDetails(orderId: String, backStackName: String)
    fun openProducts(backStackName: String)
    fun openProductList(backStackName: String, filter: String? = null)
    fun openProductCreate(backStackName: String)
    fun openProductEdit(productId: String, backStackName: String)
    fun openProductDetails(productId: String, backStackName: String)
    fun openProductTool(tool: String, backStackName: String)
    fun openProductsSearch(query: String, backStackName: String)
    fun openOwnProducts(backStackName: String, query: String? = null)
    fun openSupplierProducts(backStackName: String, query: String? = null)
    fun openFinance(backStackName: String)
    fun openSupplierDashboard(supplierId: String, backStackName: String)
    fun openManagement(key: String, backStackName: String)
    fun openSection(key: String)
    fun openMessages()
    fun doLogout()
}
