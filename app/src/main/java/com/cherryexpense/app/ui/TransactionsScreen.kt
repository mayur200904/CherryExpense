package com.cherryexpense.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cherryexpense.app.data.ExpenseUiState
import com.cherryexpense.app.data.TxType
import com.cherryexpense.app.data.formatInr
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun TransactionsScreen(
    state: ExpenseUiState,
    onDelete: (Long) -> Unit
) {
    val colors = LocalCherryColors.current
    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<TxType?>(null) }
    val accountMap = remember(state.accounts) { state.accounts.associateBy { it.id } }
    val timeFmt = remember { DateTimeFormatter.ofPattern("hh:mm a") }
    val dayFmt = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }
    val today = remember { LocalDate.now() }

    val filtered = state.transactions.filter { tx ->
        val matchesType = selectedType == null || tx.type == selectedType
        val matchesQuery = query.isBlank() ||
            tx.payee.contains(query, ignoreCase = true) ||
            tx.category.contains(query, ignoreCase = true) ||
            tx.note.contains(query, ignoreCase = true)
        matchesType && matchesQuery
    }

    val groupedByDay = remember(filtered) {
        filtered.groupBy { tx ->
            Instant.ofEpochMilli(tx.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        }.entries.sortedByDescending { it.key }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = colors.textMuted
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear search",
                            tint = colors.textMuted
                        )
                    }
                }
            },
            placeholder = {
                Text(
                    text = "Search merchant, category, note...",
                    color = colors.textMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceCard,
                unfocusedContainerColor = colors.surfaceCard,
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.hairline
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterSegmentButton(
                    label = "All",
                    selected = selectedType == null,
                    onClick = { selectedType = null }
                )
            }
            items(TxType.entries) { type ->
                FilterSegmentButton(
                    label = type.label,
                    selected = selectedType == type,
                    onClick = { selectedType = if (selectedType == type) null else type }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (groupedByDay.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (state.transactions.isEmpty()) "No transactions yet" else "No matching transactions",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (state.transactions.isEmpty()) {
                            "Tap + Log to add an expense, income, or paste a bank/UPI SMS."
                        } else {
                            "Try clearing your search or switching the filter."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 92.dp)
            ) {
                items(groupedByDay, key = { it.key.toString() }) { (date, dayTxs) ->
                    val headerText = when (date) {
                        today -> "Today"
                        today.minusDays(1) -> "Yesterday"
                        else -> date.format(dayFmt)
                    }
                    val dayNetSpend = dayTxs
                        .filter { !it.excludeFromBudget && it.type == TxType.EXPENSE }
                        .sumOf { it.amount }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = headerText,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary
                            )
                            if (dayNetSpend > 0) {
                                Text(
                                    text = "-${formatInr(dayNetSpend)}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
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
                            Column(modifier = Modifier.fillMaxWidth()) {
                                dayTxs.forEachIndexed { idx, tx ->
                                    val timeStr = Instant.ofEpochMilli(tx.timestamp)
                                        .atZone(ZoneId.systemDefault())
                                        .format(timeFmt)
                                    val accName = accountMap[tx.accountId]?.name ?: "Account"
                                    val toAccName = tx.toAccountId?.let { accountMap[it]?.name }
                                    val accLabel = if (toAccName != null) "$accName → $toAccName" else accName
                                    val excludedSuffix = if (tx.excludeFromBudget) " · Excluded" else ""

                                    val visual = CategoryVisuals.forCategory(tx.category)
                                    val iconTint = if (colors.isDark) visual.tintDark else visual.tintLight
                                    val iconBg = if (colors.isDark) visual.bgDark else visual.bgLight

                                    val amountColor = when (tx.type) {
                                        TxType.EXPENSE -> colors.expense
                                        TxType.INCOME, TxType.REFUND -> colors.income
                                        TxType.TRANSFER -> colors.transfer
                                    }
                                    val prefix = when (tx.type) {
                                        TxType.EXPENSE -> "-"
                                        TxType.INCOME, TxType.REFUND -> "+"
                                        TxType.TRANSFER -> ""
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 66.dp)
                                            .padding(start = 14.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(iconBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = visual.icon,
                                                contentDescription = null,
                                                tint = iconTint,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Spacer(Modifier.width(12.dp))

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = if (tx.payee.isNotBlank()) tx.payee else tx.category,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val categoryPrefix = if (tx.payee.isNotBlank()) "${tx.category} · " else ""
                                            Text(
                                                text = "$categoryPrefix$accLabel · $timeStr$excludedSuffix",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (tx.note.isNotBlank()) {
                                                Text(
                                                    text = tx.note,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Spacer(Modifier.width(8.dp))

                                        Text(
                                            text = "$prefix${formatInr(tx.amount)}",
                                            color = amountColor,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1
                                        )

                                        IconButton(
                                            onClick = { onDelete(tx.id) },
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete transaction",
                                                tint = colors.textMuted,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    if (idx < dayTxs.lastIndex) {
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
        }
    }
}

@Composable
private fun FilterSegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalCherryColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.accent else colors.surfaceCard,
        border = BorderStroke(1.dp, if (selected) colors.accent else colors.hairline),
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else colors.textSecondary,
                maxLines = 1
            )
        }
    }
}
