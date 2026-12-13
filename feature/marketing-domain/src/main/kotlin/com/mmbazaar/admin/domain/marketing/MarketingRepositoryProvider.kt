package com.mmbazaar.admin.domain.marketing

/** Application composition boundary for the Marketing feature. */
interface MarketingRepositoryProvider {
    val marketingRepository: MarketingRepository
}
