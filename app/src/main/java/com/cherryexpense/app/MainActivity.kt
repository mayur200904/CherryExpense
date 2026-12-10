package com.cherryexpense.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.cherryexpense.app.data.ExpenseRepository
import com.cherryexpense.app.data.TransactionItem
import com.cherryexpense.app.data.TxType
import com.cherryexpense.app.ui.AddTransactionSheet
import com.cherryexpense.app.ui.BudgetsAndMandatesScreen
import com.cherryexpense.app.ui.CherryExpenseTheme
import com.cherryexpense.app.ui.DashboardScreen
import com.cherryexpense.app.ui.TealPrimary
import com.cherryexpense.app.ui.TransactionsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = ExpenseRepository(applicationContext)

        setContent {
            CherryExpenseTheme {
                CherryExpenseApp(repository)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CherryExpenseApp(repository: ExpenseRepository) {
    val context = LocalContext.current
    val state by repository.state.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddSheet by remember { mutableStateOf(false) }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(repository.exportCsv().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                Toast.makeText(context, "Exported CSV successfully", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (selectedTab) {
                            0 -> "CherryExpense"
                            1 -> "Transactions"
                            else -> "Budgets & Mandates"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = TealPrimary
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Transaction", tint = androidx.compose.ui.graphics.Color.White)
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Filled.ReceiptLong, contentDescription = null) },
                    label = { Text("History") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Filled.PieChart, contentDescription = null) },
                    label = { Text("Budgets") }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> DashboardScreen(
                    state = state,
                    onQuickPreset = { amount, category, payee ->
                        val defaultAccountId = state.accounts.firstOrNull()?.id ?: 1L
                        repository.addTransaction(
                            TransactionItem(
                                amount = amount,
                                type = TxType.EXPENSE,
                                category = category,
                                payee = payee,
                                accountId = defaultAccountId
                            )
                        )
                        Toast.makeText(context, "Logged $payee!", Toast.LENGTH_SHORT).show()
                    },
                    onAddAccount = { name, type, balance ->
                        repository.addAccount(name, type, balance)
                    },
                    onExportCsv = {
                        csvExportLauncher.launch("cherry_expense_export.csv")
                    }
                )
                1 -> TransactionsScreen(
                    state = state,
                    onDelete = { repository.deleteTransaction(it) }
                )
                2 -> BudgetsAndMandatesScreen(
                    state = state,
                    onUpsertBudget = { cat, limit -> repository.upsertBudget(cat, limit) },
                    onDeleteBudget = { repository.deleteBudget(it) },
                    onAddMandate = { title, amt, day, isYearly, cat ->
                        repository.addMandate(title, amt, day, isYearly, cat)
                    },
                    onDeleteMandate = { repository.deleteMandate(it) }
                )
            }
        }
    }

    if (showAddSheet) {
        AddTransactionSheet(
            accounts = state.accounts,
            onDismiss = { showAddSheet = false },
            onSave = { tx ->
                repository.addTransaction(tx)
                showAddSheet = false
            }
        )
    }
}
