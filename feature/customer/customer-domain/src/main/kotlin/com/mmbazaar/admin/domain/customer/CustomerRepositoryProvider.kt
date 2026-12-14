package com.mmbazaar.admin.domain.customer

/** Application composition boundary for the Customer feature. */
interface CustomerRepositoryProvider {
    val customerRepository: CustomerRepository
}
