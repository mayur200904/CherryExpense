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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.cherryexpense.app.ui.VoiceExpenseSheet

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
    var addSheetInitialType by remember { mutableStateOf<TxType?>(null) }
    var showVoiceSheet by remember { mutableStateOf(false) }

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
                            onClick = { showVoiceSheet = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.KeyboardVoice,
                                contentDescription = "Voice Expense Tracker",
                                tint = colors.accent
                            )
                        }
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
                onClick = { addSheetInitialType = TxType.EXPENSE },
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
                    onQuickPreset = { amount, category, payee, type ->
                        val defaultAccountId = state.accounts.firstOrNull()?.id ?: 1L
                        repository.addTransaction(
                            TransactionItem(
                                amount = amount,
                                type = type,
                                category = category,
                                payee = payee,
                                accountId = defaultAccountId
                            )
                        )
                        val verb = if (type == TxType.SAVING) "Saved to" else "Logged"
                        Toast.makeText(context, "$verb $payee!", Toast.LENGTH_SHORT).show()
                    },
                    onAddAccount = { name, type, balance ->
                        repository.addAccount(name, type, balance)
                    },
                    onOpenVoiceChecklist = { showVoiceSheet = true },
                    onOpenAddSaving = { addSheetInitialType = TxType.SAVING },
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

    val initialType = addSheetInitialType
    if (initialType != null) {
        AddTransactionSheet(
            accounts = state.accounts,
            initialType = initialType,
            onDismiss = { addSheetInitialType = null },
            onSave = { tx ->
                repository.addTransaction(tx)
                addSheetInitialType = null
            }
        )
    }

    if (showVoiceSheet) {
        VoiceExpenseSheet(
            accounts = state.accounts,
            onDismiss = { showVoiceSheet = false },
            onApproveBatch = { batch ->
                repository.addTransactionsBatch(batch)
                showVoiceSheet = false
                Toast.makeText(
                    context,
                    "Recorded ${batch.size} item${if (batch.size == 1) "" else "s"}!",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }
}
