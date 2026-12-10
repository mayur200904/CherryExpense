package com.cherryexpense.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.KeyboardVoice
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cherryexpense.app.data.AccountType
import com.cherryexpense.app.data.ExpenseUiState
import com.cherryexpense.app.data.TxType
import com.cherryexpense.app.data.formatInr
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private data class QuickPreset(
    val title: String,
    val amount: Double,
    val category: String,
    val payee: String,
    val type: TxType = TxType.EXPENSE
)

@Composable
fun DashboardScreen(
    state: ExpenseUiState,
    onQuickPreset: (amount: Double, category: String, payee: String, type: TxType) -> Unit,
    onAddAccount: (name: String, type: AccountType, openingBalance: Double) -> Unit,
    onOpenVoiceChecklist: () -> Unit,
    onOpenAddSaving: () -> Unit,
    onExportCsv: () -> Unit
) {
    val colors = LocalCherryColors.current
    var showAddAccountDialog by remember { mutableStateOf(false) }

    val currentMonth = YearMonth.now()
    val monthLabel = remember(currentMonth) {
        currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
    }

    val monthTxs = state.transactions.filter { tx ->
        val ym = Instant.ofEpochMilli(tx.timestamp).atZone(ZoneId.systemDefault()).let {
            YearMonth.of(it.year, it.month)
        }
        ym == currentMonth
    }

    val netExpense = monthTxs
        .filter { !it.excludeFromBudget }
        .sumOf { tx ->
            when (tx.type) {
                TxType.EXPENSE -> tx.amount
                TxType.REFUND -> -tx.amount
                else -> 0.0
            }
        }.coerceAtLeast(0.0)

    val monthSaved = monthTxs
        .filter { it.type == TxType.SAVING }
        .sumOf { it.amount }

    val totalAllTimeSaved = state.transactions
        .filter { it.type == TxType.SAVING }
        .sumOf { it.amount }

    val savingsBreakdown = state.transactions
        .filter { it.type == TxType.SAVING }
        .groupBy { it.category }
        .mapValues { (_, list) -> list.sumOf { it.amount } }
        .filter { it.value > 0.0 }
        .entries
        .sortedByDescending { it.value }

    val monthIncome = monthTxs
        .filter { it.type == TxType.INCOME }
        .sumOf { it.amount }

    val totalBalance = state.accounts.sumOf { it.currentBalance }

    val categoryBreakdown = monthTxs
        .filter { !it.excludeFromBudget && (it.type == TxType.EXPENSE || it.type == TxType.REFUND) }
        .groupBy { it.category }
        .mapValues { (_, list) ->
            list.sumOf { if (it.type == TxType.EXPENSE) it.amount else -it.amount }.coerceAtLeast(0.0)
        }
        .filter { it.value > 0.0 }
        .entries
        .sortedByDescending { it.value }

    val presets = remember {
        listOf(
            QuickPreset("Chai", 20.0, "Food", "Chai", TxType.EXPENSE),
            QuickPreset("Auto", 50.0, "Transport", "Auto", TxType.EXPENSE),
            QuickPreset("Lunch", 150.0, "Food", "Lunch", TxType.EXPENSE),
            QuickPreset("SIP", 1000.0, "SIP", "SIP", TxType.SAVING),
            QuickPreset("Gold", 500.0, "Gold", "Gold", TxType.SAVING)
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(HeroDarkStart, HeroDarkMid, HeroDarkEnd)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total Balance",
                                color = Color.White.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "$monthLabel · ${state.accounts.size} accounts",
                                color = Color.White.copy(alpha = 0.56f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f)
                        ) {
                            IconButton(
                                onClick = onExportCsv,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = "Export CSV",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = formatInr(totalBalance),
                        color = Color.White,
                        style = MaterialTheme.typography.displaySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.14f),
                        thickness = 1.dp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Net Spend",
                                color = Color.White.copy(alpha = 0.68f),
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                text = formatInr(netExpense),
                                color = Color(0xFFFCA5A5),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Saved",
                                color = Color.White.copy(alpha = 0.68f),
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                text = formatInr(monthSaved),
                                color = Color(0xFFC7D2FE),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "Income",
                                color = Color.White.copy(alpha = 0.68f),
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                text = formatInr(monthIncome),
                                color = Color(0xFF6EE7B7),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.hairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenVoiceChecklist)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.KeyboardVoice,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Voice Expense Tracker",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Tap mic, speak naturally & approve your checklist",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Quick Log",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(presets) { preset ->
                        val visual = CategoryVisuals.forCategory(preset.category)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.hairline),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onQuickPreset(
                                        preset.amount,
                                        preset.category,
                                        preset.payee,
                                        preset.type
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (colors.isDark) visual.bgDark else visual.bgLight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = visual.icon,
                                        contentDescription = null,
                                        tint = if (colors.isDark) visual.tintDark else visual.tintLight,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = preset.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.textPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (preset.type == TxType.SAVING) {
                                            "Save · ${formatInr(preset.amount)}"
                                        } else {
                                            formatInr(preset.amount)
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (preset.type == TxType.SAVING) colors.saving else colors.textMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Accounts",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    TextButton(
                        onClick = { showAddAccountDialog = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = colors.accent
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Add Account",
                            color = colors.accent,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.accounts, key = { it.id }) { acc ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.hairline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(156.dp)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.accentSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = CategoryVisuals.forAccountType(acc.type),
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Text(
                                        text = acc.type.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatInr(acc.currentBalance),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (acc.currentBalance < 0) colors.expense else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Savings & Investments",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Total ${formatInr(totalAllTimeSaved)} · ${formatInr(monthSaved)} this month",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.saving
                        )
                    }
                    TextButton(
                        onClick = onOpenAddSaving,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = colors.saving
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Add Saving",
                            color = colors.saving,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (savingsBreakdown.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Track your SIPs, Gold, FDs & Emergency Fund",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Record savings as account outflows without inflating monthly spend.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            savingsBreakdown.forEachIndexed { index, (bucket, savedAmt) ->
                                val ratio = if (totalAllTimeSaved > 0) {
                                    (savedAmt / totalAllTimeSaved).toFloat().coerceIn(0f, 1f)
                                } else 0f
                                val pct = (ratio * 100f).roundToInt()
                                val visual = CategoryVisuals.forCategory(bucket)
                                val tint = if (colors.isDark) visual.tintDark else visual.tintLight
                                val bg = if (colors.isDark) visual.bgDark else visual.bgLight

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = visual.icon,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "$bucket · $pct%",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = formatInr(savedAmt),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = colors.saving,
                                                maxLines = 1
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { ratio },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = tint,
                                            trackColor = colors.surfaceSubtle,
                                            strokeCap = StrokeCap.Round
                                        )
                                    }
                                }

                                if (index < savingsBreakdown.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 66.dp, end = 16.dp),
                                        thickness = 1.dp,
                                        color = colors.hairline
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Monthly Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    if (categoryBreakdown.isNotEmpty()) {
                        Text(
                            text = "${categoryBreakdown.size} categories",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (categoryBreakdown.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "No expenses logged this month",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Tap + Log, tap the mic, or pick a 1-tap preset above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            categoryBreakdown.forEachIndexed { index, (category, spent) ->
                                val ratio = if (netExpense > 0) (spent / netExpense).toFloat().coerceIn(0f, 1f) else 0f
                                val pct = (ratio * 100f).roundToInt()
                                val visual = CategoryVisuals.forCategory(category)
                                val tint = if (colors.isDark) visual.tintDark else visual.tintLight
                                val bg = if (colors.isDark) visual.bgDark else visual.bgLight

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = visual.icon,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "$category · $pct%",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = formatInr(spent),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = colors.textPrimary,
                                                maxLines = 1
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { ratio },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = tint,
                                            trackColor = colors.surfaceSubtle,
                                            strokeCap = StrokeCap.Round
                                        )
                                    }
                                }

                                if (index < categoryBreakdown.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 66.dp, end = 16.dp),
                                        thickness = 1.dp,
                                        color = colors.hairline
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }

    if (showAddAccountDialog) {
        AddAccountDialog(
            onDismiss = { showAddAccountDialog = false },
            onSave = { name, type, balance ->
                onAddAccount(name, type, balance)
                showAddAccountDialog = false
            }
        )
    }
}

@Composable
private fun AddAccountDialog(
    onDismiss: () -> Unit,
    onSave: (String, AccountType, Double) -> Unit
) {
    val colors = LocalCherryColors.current
    var name by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf("0") }
    var selectedType by remember { mutableStateOf(AccountType.BANK) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        title = {
            Text(
                text = "Add Account",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Account Name (e.g. HDFC UPI)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = balance,
                    onValueChange = { balance = it },
                    label = { Text("Opening Balance (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Account Type",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AccountType.entries.forEach { t ->
                        val active = selectedType == t
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) colors.accentSoft else colors.surfaceSubtle,
                            border = BorderStroke(
                                1.dp,
                                if (active) colors.accent else Color.Transparent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedType = t }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = if (t == AccountType.CARD) "Card" else t.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) colors.accent else colors.textSecondary,
                                    maxLines = 1,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name.trim(), selectedType, balance.toDoubleOrNull() ?: 0.0)
                    }
                },
                shape = RoundedCornerShape(12.dp)
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
