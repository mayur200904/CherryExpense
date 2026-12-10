package com.cherryexpense.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cherryexpense.app.data.AppCategories
import com.cherryexpense.app.data.ExpenseUiState
import com.cherryexpense.app.data.TxType
import com.cherryexpense.app.data.formatInr
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@Composable
fun BudgetsAndMandatesScreen(
    state: ExpenseUiState,
    onUpsertBudget: (String, Double) -> Unit,
    onDeleteBudget: (Long) -> Unit,
    onAddMandate: (title: String, amount: Double, day: Int, isYearly: Boolean, category: String) -> Unit,
    onDeleteMandate: (Long) -> Unit
) {
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showMandateDialog by remember { mutableStateOf(false) }

    val now = LocalDate.now()
    val currentMonth = YearMonth.from(now)
    val daysPassed = now.dayOfMonth.coerceAtLeast(1)
    val totalDaysInMonth = currentMonth.lengthOfMonth()

    val spentByCategory = state.transactions
        .filter { tx ->
            val ym = Instant.ofEpochMilli(tx.timestamp).atZone(ZoneId.systemDefault()).let {
                YearMonth.of(it.year, it.month)
            }
            ym == currentMonth && !tx.excludeFromBudget && (tx.type == TxType.EXPENSE || tx.type == TxType.REFUND)
        }
        .groupBy { it.category }
        .mapValues { (_, list) ->
            list.sumOf { if (it.type == TxType.EXPENSE) it.amount else -it.amount }.coerceAtLeast(0.0)
        }

    val totalAnnualMandates = state.mandates.sumOf { it.annualCost }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Monthly Budgets & Pace",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { showBudgetDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text("Set Budget")
                }
            }
        }

        items(state.budgets, key = { "b_${it.id}" }) { budget ->
            val spent = spentByCategory[budget.category] ?: 0.0
            val progress = if (budget.monthlyLimit > 0) (spent / budget.monthlyLimit).toFloat().coerceIn(0f, 1f) else 0f
            val projected = (spent / daysPassed) * totalDaysInMonth
            val barColor = when {
                spent >= budget.monthlyLimit -> CoralExpense
                projected > budget.monthlyLimit -> AmberWarn
                else -> EmeraldIncome
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(budget.category, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${formatInr(spent)} of ${formatInr(budget.monthlyLimit)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        }
                        IconButton(onClick = { onDeleteBudget(budget.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete Budget", tint = Color.Gray)
                        }
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = barColor
                    )
                    if (projected > budget.monthlyLimit && spent < budget.monthlyLimit) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Pace alert: Projected ${formatInr(projected)} this month",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberWarn
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Subscriptions & UPI Mandates",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Annual commitment: ${formatInr(totalAnnualMandates)} / yr",
                        style = MaterialTheme.typography.bodySmall,
                        color = TealPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(onClick = { showMandateDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text("Add")
                }
            }
        }

        if (state.mandates.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Text(
                        text = "Track Netflix, iCloud, SIPs, or UPI AutoPay mandates here to see the true ×12 yearly impact.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }
            }
        } else {
            items(state.mandates, key = { "m_${it.id}" }) { m ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.title, fontWeight = FontWeight.SemiBold)
                            val cycle = if (m.isYearly) "Yearly" else "Monthly (Day ${m.billingDay})"
                            Text(
                                text = "$cycle • Yearly: ${formatInr(m.annualCost)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        }
                        Text(
                            text = formatInr(m.amount),
                            fontWeight = FontWeight.Bold,
                            color = TealPrimary
                        )
                        IconButton(onClick = { onDeleteMandate(m.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete Mandate", tint = Color.Gray)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    if (showBudgetDialog) {
        BudgetDialog(
            onDismiss = { showBudgetDialog = false },
            onSave = { cat, limit ->
                onUpsertBudget(cat, limit)
                showBudgetDialog = false
            }
        )
    }

    if (showMandateDialog) {
        MandateDialog(
            onDismiss = { showMandateDialog = false },
            onSave = { title, amount, day, isYearly ->
                onAddMandate(title, amount, day, isYearly, "Subscriptions")
                showMandateDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BudgetDialog(
    onDismiss: () -> Unit,
    onSave: (String, Double) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf(AppCategories.expenseCategories.first()) }
    var limit by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Monthly Category Budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        AppCategories.expenseCategories.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item) },
                                onClick = {
                                    category = item
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = limit,
                    onValueChange = { limit = it },
                    label = { Text("Monthly Limit (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = limit.toDoubleOrNull()
                if (amt != null && amt > 0) onSave(category, amt)
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun MandateDialog(
    onDismiss: () -> Unit,
    onSave: (String, Double, Int, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var day by remember { mutableStateOf("1") }
    var isYearly by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Subscription / UPI Mandate") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Name (e.g. JioFiber, Netflix)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = day,
                    onValueChange = { day = it },
                    label = { Text("Billing Day (1-31)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isYearly, onCheckedChange = { isYearly = it })
                    Text("Billed Yearly (instead of Monthly)")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amount.toDoubleOrNull()
                if (title.isNotBlank() && amt != null && amt > 0) {
                    onSave(title, amt, day.toIntOrNull() ?: 1, isYearly)
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
