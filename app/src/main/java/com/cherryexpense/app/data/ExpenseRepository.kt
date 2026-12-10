package com.cherryexpense.app.data

import android.content.ContentValues
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class ExpenseUiState(
    val accounts: List<Account> = emptyList(),
    val transactions: List<TransactionItem> = emptyList(),
    val budgets: List<CategoryBudget> = emptyList(),
    val mandates: List<RecurringMandate> = emptyList()
)

class ExpenseRepository(context: Context) {
    private val dbHelper = ExpenseDbHelper(context.applicationContext)
    private val _state = MutableStateFlow(ExpenseUiState())
    val state: StateFlow<ExpenseUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val db = dbHelper.readableDatabase
        val transactions = loadTransactions(db)
        val rawAccounts = loadAccounts(db)
        val accounts = rawAccounts.map { acc ->
            var balance = acc.openingBalance
            transactions.forEach { tx ->
                when (tx.type) {
                    TxType.EXPENSE, TxType.SAVING -> if (tx.accountId == acc.id) balance -= tx.amount
                    TxType.INCOME, TxType.REFUND -> if (tx.accountId == acc.id) balance += tx.amount
                    TxType.TRANSFER -> {
                        if (tx.accountId == acc.id) balance -= tx.amount
                        if (tx.toAccountId == acc.id) balance += tx.amount
                    }
                }
            }
            acc.copy(currentBalance = balance)
        }
        val budgets = loadBudgets(db)
        val mandates = loadMandates(db)
        _state.value = ExpenseUiState(
            accounts = accounts,
            transactions = transactions,
            budgets = budgets,
            mandates = mandates
        )
    }

    fun addTransaction(tx: TransactionItem) {
        val db = dbHelper.writableDatabase
        insertTx(db, tx)
        refresh()
    }

    fun addTransactionsBatch(items: List<TransactionItem>) {
        if (items.isEmpty()) return
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            items.forEach { tx -> insertTx(db, tx) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        refresh()
    }

    private fun insertTx(db: android.database.sqlite.SQLiteDatabase, tx: TransactionItem) {
        val cv = ContentValues().apply {
            put("amount", tx.amount)
            put("type", tx.type.name)
            put("category", tx.category)
            put("payee", tx.payee)
            put("account_id", tx.accountId)
            if (tx.toAccountId != null) put("to_account_id", tx.toAccountId) else putNull("to_account_id")
            put("note", tx.note)
            put("timestamp", tx.timestamp)
            put("exclude_from_budget", if (tx.excludeFromBudget) 1 else 0)
        }
        db.insert("transactions", null, cv)
    }

    fun deleteTransaction(id: Long) {
        dbHelper.writableDatabase.delete("transactions", "id = ?", arrayOf(id.toString()))
        refresh()
    }

    fun addAccount(name: String, type: AccountType, openingBalance: Double) {
        val cv = ContentValues().apply {
            put("name", name.trim())
            put("type", type.name)
            put("opening_balance", openingBalance)
        }
        dbHelper.writableDatabase.insert("accounts", null, cv)
        refresh()
    }

    fun upsertBudget(category: String, monthlyLimit: Double) {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("category", category)
            put("monthly_limit", monthlyLimit)
        }
        val updated = db.update("budgets", cv, "category = ?", arrayOf(category))
        if (updated == 0) {
            db.insert("budgets", null, cv)
        }
        refresh()
    }

    fun deleteBudget(id: Long) {
        dbHelper.writableDatabase.delete("budgets", "id = ?", arrayOf(id.toString()))
        refresh()
    }

    fun addMandate(title: String, amount: Double, billingDay: Int, isYearly: Boolean, category: String) {
        val cv = ContentValues().apply {
            put("title", title.trim())
            put("amount", amount)
            put("billing_day", billingDay.coerceIn(1, 31))
            put("is_yearly", if (isYearly) 1 else 0)
            put("category", category)
        }
        dbHelper.writableDatabase.insert("mandates", null, cv)
        refresh()
    }

    fun deleteMandate(id: Long) {
        dbHelper.writableDatabase.delete("mandates", "id = ?", arrayOf(id.toString()))
        refresh()
    }

    fun exportCsv(): String {
        val current = _state.value
        val accMap = current.accounts.associateBy { it.id }
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        val sb = StringBuilder()
        sb.appendLine("Date,Type,Category,Payee,Account,ToAccount,Amount,ExcludedFromBudget,Note")
        current.transactions.forEach { tx ->
            val date = Instant.ofEpochMilli(tx.timestamp).atZone(ZoneId.systemDefault()).format(fmt)
            val fromName = accMap[tx.accountId]?.name ?: "Unknown"
            val toName = tx.toAccountId?.let { accMap[it]?.name } ?: ""
            sb.appendLine(
                listOf(
                    csvEscape(date),
                    csvEscape(tx.type.label),
                    csvEscape(tx.category),
                    csvEscape(tx.payee),
                    csvEscape(fromName),
                    csvEscape(toName),
                    tx.amount.toString(),
                    tx.excludeFromBudget.toString(),
                    csvEscape(tx.note)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun loadAccounts(db: android.database.sqlite.SQLiteDatabase): List<Account> {
        val list = mutableListOf<Account>()
        db.rawQuery("SELECT id, name, type, opening_balance FROM accounts ORDER BY id ASC", null).use { c ->
            while (c.moveToNext()) {
                val typeStr = c.getString(2)
                val type = AccountType.entries.firstOrNull { it.name == typeStr } ?: AccountType.BANK
                list.add(
                    Account(
                        id = c.getLong(0),
                        name = c.getString(1),
                        type = type,
                        openingBalance = c.getDouble(3)
                    )
                )
            }
        }
        return list
    }

    private fun loadTransactions(db: android.database.sqlite.SQLiteDatabase): List<TransactionItem> {
        val list = mutableListOf<TransactionItem>()
        db.rawQuery(
            "SELECT id, amount, type, category, payee, account_id, to_account_id, note, timestamp, exclude_from_budget FROM transactions ORDER BY timestamp DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val typeStr = c.getString(2)
                val type = TxType.entries.firstOrNull { it.name == typeStr } ?: TxType.EXPENSE
                list.add(
                    TransactionItem(
                        id = c.getLong(0),
                        amount = c.getDouble(1),
                        type = type,
                        category = c.getString(3),
                        payee = c.getString(4),
                        accountId = c.getLong(5),
                        toAccountId = if (c.isNull(6)) null else c.getLong(6),
                        note = c.getString(7),
                        timestamp = c.getLong(8),
                        excludeFromBudget = c.getInt(9) == 1
                    )
                )
            }
        }
        return list
    }

    private fun loadBudgets(db: android.database.sqlite.SQLiteDatabase): List<CategoryBudget> {
        val list = mutableListOf<CategoryBudget>()
        db.rawQuery("SELECT id, category, monthly_limit FROM budgets ORDER BY category ASC", null).use { c ->
            while (c.moveToNext()) {
                list.add(
                    CategoryBudget(
                        id = c.getLong(0),
                        category = c.getString(1),
                        monthlyLimit = c.getDouble(2)
                    )
                )
            }
        }
        return list
    }

    private fun loadMandates(db: android.database.sqlite.SQLiteDatabase): List<RecurringMandate> {
        val list = mutableListOf<RecurringMandate>()
        db.rawQuery("SELECT id, title, amount, billing_day, is_yearly, category FROM mandates ORDER BY billing_day ASC", null).use { c ->
            while (c.moveToNext()) {
                list.add(
                    RecurringMandate(
                        id = c.getLong(0),
                        title = c.getString(1),
                        amount = c.getDouble(2),
                        billingDay = c.getInt(3),
                        isYearly = c.getInt(4) == 1,
                        category = c.getString(5)
                    )
                )
            }
        }
        return list
    }
}
