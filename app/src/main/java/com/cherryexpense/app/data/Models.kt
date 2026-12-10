package com.cherryexpense.app.data

import java.text.NumberFormat
import java.util.Locale

enum class TxType(val label: String) {
    EXPENSE("Expense"),
    SAVING("Saving"),
    INCOME("Income"),
    TRANSFER("Transfer"),
    REFUND("Refund")
}

enum class AccountType(val label: String) {
    UPI("UPI"),
    BANK("Bank"),
    CASH("Cash"),
    CARD("Credit Card")
}

data class Account(
    val id: Long = 0,
    val name: String,
    val type: AccountType,
    val openingBalance: Double = 0.0,
    val currentBalance: Double = 0.0
)

data class TransactionItem(
    val id: Long = 0,
    val amount: Double,
    val type: TxType,
    val category: String,
    val payee: String,
    val accountId: Long,
    val toAccountId: Long? = null,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val excludeFromBudget: Boolean = false
)

data class CategoryBudget(
    val id: Long = 0,
    val category: String,
    val monthlyLimit: Double
)

data class RecurringMandate(
    val id: Long = 0,
    val title: String,
    val amount: Double,
    val billingDay: Int,
    val isYearly: Boolean = false,
    val category: String = "Bills"
) {
    val annualCost: Double
        get() = if (isYearly) amount else amount * 12.0
}

object AppCategories {
    val expenseCategories = listOf(
        "Food",
        "Groceries",
        "Transport",
        "Bills",
        "Shopping",
        "Health",
        "Rent",
        "Entertainment",
        "Subscriptions",
        "Other"
    )

    val savingCategories = listOf(
        "SIP",
        "Gold",
        "Mutual Funds",
        "FD / RD",
        "PPF / EPF",
        "Stocks",
        "Emergency Fund",
        "Other"
    )

    val incomeCategories = listOf(
        "Salary",
        "Freelance",
        "Interest",
        "Gift",
        "Other"
    )

    fun forType(type: TxType): List<String> = when (type) {
        TxType.INCOME -> incomeCategories
        TxType.SAVING -> savingCategories
        TxType.TRANSFER -> listOf("Transfer")
        else -> expenseCategories
    }
}

private val inrFormat: NumberFormat by lazy {
    NumberFormat.getCurrencyInstance(Locale.Builder().setLanguage("en").setRegion("IN").build()).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }
}

fun formatInr(amount: Double): String = inrFormat.format(amount)
