package com.cherryexpense.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val colors = LocalCherryColors.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row with Paste SMS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Log Transaction",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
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
                            parseBanner = "Copy a bank or UPI SMS first, then tap Paste SMS"
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.hairline),
                    modifier = Modifier.heightIn(min = 40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentPaste,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Paste SMS",
                        color = colors.accent,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (parseBanner != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.accentSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = parseBanner!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Segmented Transaction Type Track
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceSubtle,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TxType.entries.forEach { t ->
                        val active = txType == t
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) colors.surfaceCard else Color.Transparent,
                            border = if (active) BorderStroke(1.dp, colors.hairline) else null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    txType = t
                                    selectedCategory = when (t) {
                                        TxType.INCOME -> AppCategories.incomeCategories.first()
                                        TxType.TRANSFER -> "Transfer"
                                        else -> AppCategories.expenseCategories.first()
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = t.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) colors.textPrimary else colors.textMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Prominent Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount (₹)") },
                prefix = {
                    Text(
                        text = "₹ ",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textMuted
                    )
                },
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    color = colors.textPrimary,
                    fontFeatureSettings = "tnum"
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.hairline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = payee,
                onValueChange = { payee = it },
                label = { Text("Payee / Merchant (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.hairline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (txType != TxType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            val selected = selectedCategory == cat
                            val visual = CategoryVisuals.forCategory(cat)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) colors.accentSoft else colors.surfaceSubtle,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) colors.accent else Color.Transparent
                                ),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedCategory = cat }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = visual.icon,
                                        contentDescription = null,
                                        tint = if (selected) colors.accent else colors.textMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) colors.accent else colors.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (txType == TxType.TRANSFER) "From Account" else "Account",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    accounts.forEach { acc ->
                        val selected = selectedAccountId == acc.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) colors.accentSoft else colors.surfaceSubtle,
                            border = BorderStroke(
                                1.dp,
                                if (selected) colors.accent else Color.Transparent
                            ),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedAccountId = acc.id }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = acc.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) colors.accent else colors.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (txType == TxType.TRANSFER && accounts.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "To Account",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        accounts.forEach { acc ->
                            val selected = toAccountId == acc.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) colors.accentSoft else colors.surfaceSubtle,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) colors.accent else Color.Transparent
                                ),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { toAccountId = acc.id }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) colors.accent else colors.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (txType == TxType.EXPENSE || txType == TxType.REFUND) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceSubtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Exclude from monthly spend",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Useful for split bills or reimbursements",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = excludeFromBudget,
                            onCheckedChange = { excludeFromBudget = it }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.hairline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            val parsedAmt = amountText.toDoubleOrNull()
            val canSave = parsedAmt != null && parsedAmt > 0.0

            Button(
                onClick = {
                    if (canSave && parsedAmt != null) {
                        onSave(
                            TransactionItem(
                                amount = parsedAmt,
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
                enabled = canSave,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "Save Transaction",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
