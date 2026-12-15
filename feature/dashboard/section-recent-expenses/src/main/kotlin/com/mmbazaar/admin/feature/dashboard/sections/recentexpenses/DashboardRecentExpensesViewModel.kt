package com.mmbazaar.admin.feature.dashboard.sections.recentexpenses

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.Expense
import com.mmbazaar.admin.domain.dashboard.DashboardRepositoryProvider
import com.mmbazaar.admin.domain.dashboard.DashboardRealtimeEventsProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class DashboardRecentExpensesUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val hasMore: Boolean = false,
    val isLoadingMore: Boolean = false
)

/** Owns the Recent Expenses section state and its independent server pagination. */
class DashboardRecentExpensesViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? DashboardRepositoryProvider)?.dashboardRepository
        ?: error("Application must provide DashboardRepository")
    private val refreshEvents = (app as? DashboardRealtimeEventsProvider)?.dashboardRealtimeEvents?.events
        ?: error("Application must provide DashboardRealtimeEvents")

    private val _expenses = MutableStateFlow<List<Expense>>(emptyList())
    val expenses = _expenses.asStateFlow()
    private val _uiState = MutableStateFlow(DashboardRecentExpensesUiState())
    val uiState = _uiState.asStateFlow()
    private val _hasMore = MutableStateFlow(false)
    val hasMore = _hasMore.asStateFlow()
    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore = _isLoadingMore.asStateFlow()

    private var loaded = false
    private var offset = 0
    private val pagingMutex = Mutex()

    init {
        viewModelScope.launch {
            refreshEvents.filter { it == "expenses" }.collectLatest {
                delay(200)
                refreshExpenses()
            }
        }
    }

    fun bindPaging(isLoading: Boolean, error: String?, hasMore: Boolean, isLoadingMore: Boolean) {
        _uiState.value = DashboardRecentExpensesUiState(isLoading, error, hasMore, isLoadingMore)
    }

    suspend fun ensureExpensesLoaded() {
        if (!loaded) refreshExpenses()
    }

    suspend fun refreshExpenses() {
        pagingMutex.withLock {
            _isLoadingMore.value = false
            _hasMore.value = false
            _uiState.value = DashboardRecentExpensesUiState(isLoading = true)
            offset = 0
            try {
                val page = repository.fetchExpensesPage(0, PAGE_SIZE + 1)
                val visible = page.take(PAGE_SIZE)
                _expenses.value = visible
                offset = visible.size
                _hasMore.value = page.size > PAGE_SIZE
                loaded = true
                _uiState.value = DashboardRecentExpensesUiState(hasMore = _hasMore.value)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.value = DashboardRecentExpensesUiState(error = error.message ?: "Unable to load expenses")
            } finally {
                if (_uiState.value.isLoading) {
                    _uiState.value = _uiState.value.copy(isLoading = false)
                }
            }
        }
    }

    fun loadMoreExpenses() {
        if (_uiState.value.isLoading || _isLoadingMore.value || !_hasMore.value) return
        viewModelScope.launch {
            pagingMutex.withLock {
                if (_uiState.value.isLoading || _isLoadingMore.value || !_hasMore.value) return@withLock
                _isLoadingMore.value = true
                bindPaging(_uiState.value.isLoading, _uiState.value.error, _hasMore.value, true)
                try {
                    val page = repository.fetchExpensesPage(offset, PAGE_SIZE + 1)
                    val visible = page.take(PAGE_SIZE)
                    _expenses.value = _expenses.value + visible
                    offset += visible.size
                    _hasMore.value = page.size > PAGE_SIZE
                    _uiState.value = DashboardRecentExpensesUiState(hasMore = _hasMore.value)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    _uiState.value = _uiState.value.copy(error = error.message ?: "Unable to load more expenses")
                } finally {
                    _isLoadingMore.value = false
                    bindPaging(_uiState.value.isLoading, _uiState.value.error, _hasMore.value, false)
                }
            }
        }
    }

    companion object {
        private const val PAGE_SIZE = 5
    }
}
