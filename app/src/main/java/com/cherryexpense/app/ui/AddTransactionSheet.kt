package com.cherryexpense.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cherryexpense.app.data.Account
import com.cherryexpense.app.data.AppCategories
import com.cherryexpense.app.data.SmsParser
import com.cherryexpense.app.data.TransactionItem
import com.cherryexpense.app.data.TxType

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionSheet(
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onSave: (TransactionItem) -> Unit
) {
    val clipboard = LocalClipboardManager.current

    var txType by remember { mutableStateOf(TxType.EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var payee by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Food") }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id ?: 1L) }
    var toAccountId by remember { mutableStateOf(accounts.getOrNull(1)?.id ?: accounts.firstOrNull()?.id ?: 1L) }
    var excludeFromBudget by remember { mutableStateOf(false) }
    var parseBanner by remember { mutableStateOf<String?>(null) }

    val categories = when (txType) {
        TxType.INCOME -> AppCategories.incomeCategories
        TxType.TRANSFER -> listOf("Transfer")
        else -> AppCategories.expenseCategories
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Log Transaction",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = {
                        val clipText = clipboard.getText()?.text.orEmpty()
                        if (clipText.isNotBlank()) {
                            val parsed = SmsParser.parse(clipText)
                            if (parsed.amount != null) amountText = parsed.amount.toString()
                            txType = parsed.type
                            if (parsed.payee.isNotBlank()) payee = parsed.payee
                            selectedCategory = parsed.category
                            parsed.preferredAccountType?.let { prefType ->
                                accounts.firstOrNull { it.type == prefType }?.let {
                                    selectedAccountId = it.id
                                }
                            }
                            parseBanner = "Auto-filled from clipboard SMS"
                        } else {
                            parseBanner = "Copy a bank/UPI SMS first, then tap Paste SMS"
                        }
                    }
                ) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Paste SMS")
                }
            }

            if (parseBanner != null) {
                Text(
                    text = parseBanner!!,
                    style = MaterialTheme.typography.labelMedium,
                    color = TealPrimary
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TxType.entries.forEach { t ->
                    FilterChip(
                        selected = txType == t,
                        onClick = {
                            txType = t
                            selectedCategory = when (t) {
                                TxType.INCOME -> AppCategories.incomeCategories.first()
                                TxType.TRANSFER -> "Transfer"
                                else -> AppCategories.expenseCategories.first()
                            }
                        },
                        label = { Text(t.label) }
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = payee,
                onValueChange = { payee = it },
                label = { Text("Payee / Merchant (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (txType != TxType.TRANSFER) {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            Text(
                text = if (txType == TxType.TRANSFER) "From Account" else "Account",
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                accounts.forEach { acc ->
                    FilterChip(
                        selected = selectedAccountId == acc.id,
                        onClick = { selectedAccountId = acc.id },
                        label = { Text(acc.name) }
                    )
                }
            }

            if (txType == TxType.TRANSFER && accounts.size > 1) {
                Text("To Account", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = toAccountId == acc.id,
                            onClick = { toAccountId = acc.id },
                            label = { Text(acc.name) }
                        )
                    }
                }
            }

            if (txType == TxType.EXPENSE || txType == TxType.REFUND) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = excludeFromBudget,
                        onCheckedChange = { excludeFromBudget = it }
                    )
                    Text(
                        text = "Exclude from monthly spend (e.g. split bill)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (amt != null && amt > 0.0) {
                        onSave(
                            TransactionItem(
                                amount = amt,
                                type = txType,
                                category = selectedCategory,
                                payee = payee.trim(),
                                accountId = selectedAccountId,
                                toAccountId = if (txType == TxType.TRANSFER) toAccountId else null,
                                note = note.trim(),
                                excludeFromBudget = excludeFromBudget
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Transaction")
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
