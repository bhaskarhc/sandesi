package com.bhc.sandesi.ui.banking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhc.sandesi.domain.banking.AccountSummary
import com.bhc.sandesi.domain.banking.AccountsBuilder
import com.bhc.sandesi.domain.banking.MonthlyInsights
import com.bhc.sandesi.domain.banking.SpendInsights
import com.bhc.sandesi.domain.repository.TransactionRepository
import com.bhc.sandesi.domain.usecase.ImportSmsHistoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the Accounts tab shows: derived accounts, plus this month's totals across all of them. */
data class AccountsUiState(
    val accounts: List<AccountSummary> = emptyList(),
    val monthSpentPaise: Long = 0,
    val monthReceivedPaise: Long = 0,
)

/**
 * State for the Accounts and Insights tabs. Everything is derived from the stored transactions, so when a
 * new bank SMS arrives the screen updates by itself (Room re-emits, the Flow re-computes).
 * On first use it also imports the existing SMS inbox once, so the page is not empty.
 */
@HiltViewModel
class BankingViewModel @Inject constructor(
    transactions: TransactionRepository,
    private val importHistory: ImportSmsHistoryUseCase,
) : ViewModel() {
    private val zone = ZoneId.systemDefault()
    private val allTransactions = transactions.observeAll()

    val accounts: StateFlow<AccountsUiState> = allTransactions
        .map { list ->
            val accounts = AccountsBuilder.build(list, System.currentTimeMillis(), zone)
            AccountsUiState(accounts, accounts.sumOf { it.monthSpentPaise }, accounts.sumOf { it.monthReceivedPaise })
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccountsUiState())

    private val _month = MutableStateFlow(YearMonth.now(zone))
    val month: StateFlow<YearMonth> = _month

    val insights: StateFlow<MonthlyInsights> = combine(allTransactions, _month) { list, month ->
        SpendInsights.forMonth(list, month, zone)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SpendInsights.forMonth(emptyList(), YearMonth.now(zone), zone))

    private val _importing = MutableStateFlow(false)
    val importing: StateFlow<Boolean> = _importing

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice

    init {
        importFromMessages(silent = true)
    }

    fun previousMonth() = _month.update { it.minusMonths(1) }

    /** Never goes past the current month: there is nothing in the future. */
    fun nextMonth() = _month.update { if (it < YearMonth.now(zone)) it.plusMonths(1) else it }

    fun importFromMessages(silent: Boolean = false) {
        if (_importing.value) return
        viewModelScope.launch {
            _importing.value = true
            try {
                val added = importHistory()
                if (!silent) _notice.value = if (added == 0) "No new bank transactions found" else "Imported $added transactions"
            } catch (e: SecurityException) {
                // Reading SMS needs the default-SMS role; without it we simply have nothing to import.
                if (!silent) _notice.value = "Allow Sandesi to read messages first"
            } finally {
                _importing.value = false
            }
        }
    }

    fun noticeShown() {
        _notice.value = null
    }
}
