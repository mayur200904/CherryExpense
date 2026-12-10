package com.cherryexpense.app

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import com.cherryexpense.app.data.ExpenseRepository
import com.cherryexpense.app.data.TransactionItem
import com.cherryexpense.app.data.TxType
import com.cherryexpense.app.ui.AddTransactionSheet
import com.cherryexpense.app.ui.BudgetsAndMandatesScreen
import com.cherryexpense.app.ui.CherryExpenseTheme
import com.cherryexpense.app.ui.DashboardScreen
import com.cherryexpense.app.ui.LocalCherryColors
import com.cherryexpense.app.ui.TransactionsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = ExpenseRepository(applicationContext)
        val prefs = getSharedPreferences("cherry_prefs", Context.MODE_PRIVATE)

        setContent {
            val systemDark = isSystemInDarkTheme()
            var isDark by remember {
                mutableStateOf(
                    if (prefs.contains("dark_mode")) {
                        prefs.getBoolean("dark_mode", systemDark)
                    } else {
                        systemDark
                    }
                )
            }

            CherryExpenseTheme(darkTheme = isDark) {
                CherryExpenseApp(
                    repository = repository,
                    isDark = isDark,
                    onToggleTheme = {
                        isDark = !isDark
                        prefs.edit().putBoolean("dark_mode", isDark).apply()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CherryExpenseApp(
    repository: ExpenseRepository,
    isDark: Boolean,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalCherryColors.current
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
        containerColor = colors.canvas,
        topBar = {
            androidx.compose.foundation.layout.Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.surfaceCard,
                        titleContentColor = colors.textPrimary
                    ),
                    title = {
                        Text(
                            text = when (selectedTab) {
                                0 -> "CherryExpense"
                                1 -> "Transactions"
                                else -> "Budgets & Mandates"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = if (isDark) "Switch to Light Mode" else "Switch to Dark Mode",
                                tint = colors.textSecondary
                            )
                        }
                    }
                )
                HorizontalDivider(thickness = 1.dp, color = colors.hairline)
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddSheet = true },
                shape = RoundedCornerShape(16.dp),
                containerColor = colors.accent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null
                    )
                },
                text = {
                    Text(
                        text = "Log",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            )
        },
        bottomBar = {
            androidx.compose.foundation.layout.Column {
                HorizontalDivider(thickness = 1.dp, color = colors.hairline)
                NavigationBar(
                    containerColor = colors.surfaceCard,
                    tonalElevation = 0.dp
                ) {
                    val navColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.accent,
                        selectedTextColor = colors.accent,
                        indicatorColor = colors.accentSoft,
                        unselectedIconColor = colors.textMuted,
                        unselectedTextColor = colors.textMuted
                    )
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        colors = navColors,
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 0) Icons.Filled.Home else Icons.Outlined.Home,
                                contentDescription = null
                            )
                        },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        colors = navColors,
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 1) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong,
                                contentDescription = null
                            )
                        },
                        label = { Text("History") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        colors = navColors,
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 2) Icons.Filled.PieChart else Icons.Outlined.PieChart,
                                contentDescription = null
                            )
                        },
                        label = { Text("Budgets") }
                    )
                }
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
