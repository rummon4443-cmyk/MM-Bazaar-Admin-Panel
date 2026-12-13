package com.mmbazaar.admin.ui

import com.mmbazaar.admin.domain.customer.CustomerRepository
import com.mmbazaar.admin.domain.finance.FinanceRepository

/** Application composition contract for feature-owned repositories. */
interface FeatureRepositoryOwner {
    val financeRepository: FinanceRepository
    val customerRepository: CustomerRepository
}
