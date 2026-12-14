package com.mmbazaar.admin.domain.operations

/** Application composition boundary for the Operations feature. */
interface OperationsRepositoryProvider {
    val operationsRepository: OperationsRepository
}
