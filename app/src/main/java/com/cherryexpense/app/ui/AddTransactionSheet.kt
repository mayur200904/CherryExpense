package com.cherryexpense.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
    initialType: TxType = TxType.EXPENSE,
    onDismiss: () -> Unit,
    onSave: (TransactionItem) -> Unit
) {
    val colors = LocalCherryColors.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var txType by remember { mutableStateOf(initialType) }
    var amountText by remember { mutableStateOf("") }
    var payee by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AppCategories.forType(initialType).first()) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id ?: 1L) }
    var toAccountId by remember { mutableStateOf(accounts.getOrNull(1)?.id ?: accounts.firstOrNull()?.id ?: 1L) }
    var excludeFromBudget by remember { mutableStateOf(false) }
    var parseBanner by remember { mutableStateOf<String?>(null) }

    val categories = AppCategories.forType(txType)
    val primaryAccent = if (txType == TxType.SAVING) colors.saving else colors.accent
    val primaryAccentSoft = if (txType == TxType.SAVING) colors.savingSoft else colors.accentSoft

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (txType == TxType.SAVING) "Record Saving" else "Log Transaction",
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

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TxType.entries) { t ->
                    val active = txType == t
                    val activeColor = if (t == TxType.SAVING) colors.saving else colors.accent
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) activeColor else colors.surfaceSubtle,
                        border = BorderStroke(
                            1.dp,
                            if (active) activeColor else colors.hairline
                        ),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                txType = t
                                selectedCategory = AppCategories.forType(t).first()
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = t.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (txType == TxType.SAVING) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.savingSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Deducts from your selected account balance and builds your Savings & Investments total without counting as monthly expense.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.saving,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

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
                    focusedBorderColor = primaryAccent,
                    unfocusedBorderColor = colors.hairline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = payee,
                onValueChange = { payee = it },
                label = {
                    Text(
                        if (txType == TxType.SAVING) {
                            "Fund / Asset Name (e.g. Nifty 50 SIP, Digital Gold)"
                        } else {
                            "Payee / Merchant (optional)"
                        }
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = primaryAccent,
                    unfocusedBorderColor = colors.hairline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (txType != TxType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (txType == TxType.SAVING) "Saving Bucket" else "Category",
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
                                color = if (selected) primaryAccentSoft else colors.surfaceSubtle,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) primaryAccent else Color.Transparent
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
                                        tint = if (selected) primaryAccent else colors.textMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) primaryAccent else colors.textPrimary,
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
                    text = when (txType) {
                        TxType.TRANSFER -> "From Account"
                        TxType.SAVING -> "Funded From Account"
                        else -> "Account"
                    },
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
                            color = if (selected) primaryAccentSoft else colors.surfaceSubtle,
                            border = BorderStroke(
                                1.dp,
                                if (selected) primaryAccent else Color.Transparent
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
                                    color = if (selected) primaryAccent else colors.textPrimary,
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
                                color = if (selected) primaryAccentSoft else colors.surfaceSubtle,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) primaryAccent else Color.Transparent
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
                                        color = if (selected) primaryAccent else colors.textPrimary,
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
                    focusedBorderColor = primaryAccent,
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
                                excludeFromBudget = if (txType == TxType.SAVING) false else excludeFromBudget
                            )
                        )
                    }
                },
                enabled = canSave,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (txType == TxType.SAVING) "Save to Savings" else "Save Transaction",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
