package com.bhc.sandesi.ui.banking

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhc.sandesi.domain.banking.AccountSummary
import com.bhc.sandesi.domain.banking.AccountsBuilder
import com.bhc.sandesi.domain.model.ParsedTransaction
import com.bhc.sandesi.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class AccountDetailUiState(
    val account: AccountSummary? = null,
    val transactions: List<ParsedTransaction> = emptyList(),
)

/** One account's header and its transactions, found by the account key passed through navigation. */
@HiltViewModel
class AccountDetailViewModel @Inject constructor(
    transactions: TransactionRepository,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val key: String = checkNotNull(savedState[ARG_ACCOUNT_KEY])

    val state: StateFlow<AccountDetailUiState> = transactions.observeAll()
        .map { list ->
            AccountDetailUiState(
                account = AccountsBuilder.build(list, System.currentTimeMillis(), ZoneId.systemDefault()).firstOrNull { it.key == key },
                transactions = AccountsBuilder.transactionsOf(key, list),
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccountDetailUiState())

    companion object {
        const val ARG_ACCOUNT_KEY = "accountKey"
    }
}
