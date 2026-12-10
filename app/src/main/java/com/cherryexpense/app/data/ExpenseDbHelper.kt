package com.cherryexpense.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ExpenseDbHelper(context: Context) :
    SQLiteOpenHelper(context, "cherry_expense.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE accounts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                type TEXT NOT NULL,
                opening_balance REAL NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE transactions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                amount REAL NOT NULL,
                type TEXT NOT NULL,
                category TEXT NOT NULL,
                payee TEXT NOT NULL,
                account_id INTEGER NOT NULL,
                to_account_id INTEGER,
                note TEXT NOT NULL DEFAULT '',
                timestamp INTEGER NOT NULL,
                exclude_from_budget INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE budgets (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                category TEXT NOT NULL UNIQUE,
                monthly_limit REAL NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE mandates (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                amount REAL NOT NULL,
                billing_day INTEGER NOT NULL,
                is_yearly INTEGER NOT NULL DEFAULT 0,
                category TEXT NOT NULL DEFAULT 'Bills'
            )
            """.trimIndent()
        )

        seedDefaults(db)
    }

    private fun seedDefaults(db: SQLiteDatabase) {
        val defaultAccounts = listOf(
            Triple("UPI Wallet", AccountType.UPI.name, 0.0),
            Triple("Bank Account", AccountType.BANK.name, 0.0),
            Triple("Cash", AccountType.CASH.name, 0.0),
            Triple("Credit Card", AccountType.CARD.name, 0.0)
        )
        defaultAccounts.forEach { (name, type, bal) ->
            val cv = ContentValues().apply {
                put("name", name)
                put("type", type)
                put("opening_balance", bal)
            }
            db.insert("accounts", null, cv)
        }

        val defaultBudgets = listOf(
            "Food" to 6000.0,
            "Groceries" to 5000.0,
            "Transport" to 3000.0,
            "Shopping" to 4000.0
        )
        defaultBudgets.forEach { (cat, limit) ->
            val cv = ContentValues().apply {
                put("category", cat)
                put("monthly_limit", limit)
            }
            db.insert("budgets", null, cv)
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS transactions")
        db.execSQL("DROP TABLE IF EXISTS accounts")
        db.execSQL("DROP TABLE IF EXISTS budgets")
        db.execSQL("DROP TABLE IF EXISTS mandates")
        onCreate(db)
    }
}
