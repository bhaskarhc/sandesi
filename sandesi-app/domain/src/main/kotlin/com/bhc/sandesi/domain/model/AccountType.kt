package com.bhc.sandesi.domain.model

/** What kind of account a bank message talks about. */
enum class AccountType(val title: String) {
    ACCOUNT("Account"),
    CREDIT_CARD("Credit card"),
    DEBIT_CARD("Debit card"),
}
