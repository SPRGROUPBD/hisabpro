package com.example.presentation.transactions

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalStrings
import com.example.core.util.DateUtils
import com.example.core.util.MoneyUtils
import com.example.data.local.TransactionEntity
import com.example.domain.model.TransactionSort
import com.example.domain.model.TransactionType
import com.example.presentation.HisabUiState
import com.example.presentation.components.ConfirmationDialog
import com.example.presentation.components.EmptyStateCard
import com.example.presentation.components.TransactionRow
import com.example.ui.theme.ExpenseRed

@Composable
fun TransactionsScreen(
    state: HisabUiState,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (String) -> Unit
) {
    val strings = LocalStrings.current
    val currency = state.settings.currency
    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<String?>(null) }
    var walletFilter by remember { mutableStateOf<String?>(null) }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    var sort by remember { mutableStateOf(TransactionSort.DATE_DESC) }
    var showSortMenu by remember { mutableStateOf(false) }
    var selectedTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var txToDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    val walletMap = remember(state.wallets) { state.wallets.associateBy { it.id } }

    val filtered = remember(state.transactions, query, typeFilter, walletFilter, categoryFilter, sort) {
        val q = query.trim().lowercase()
        val list = state.transactions.filter { tx ->
            val matchType = when (typeFilter) {
                null -> true
                "TRANSFER" -> tx.type == TransactionType.TRANSFER_IN.key || tx.type == TransactionType.TRANSFER_OUT.key
                else -> tx.type == typeFilter
            }
            val matchWallet = walletFilter == null || tx.walletId == walletFilter
            val matchCategory = categoryFilter == null || tx.categoryId == categoryFilter
            val matchQuery = q.isEmpty() ||
                tx.description.lowercase().contains(q) ||
                tx.note.lowercase().contains(q) ||
                strings.categoryName(tx.categoryId).lowercase().contains(q)
            matchType && matchWallet && matchCategory && matchQuery
        }
        when (sort) {
            TransactionSort.DATE_DESC -> list.sortedByDescending { it.timestamp }
            TransactionSort.DATE_ASC -> list.sortedBy { it.timestamp }
            TransactionSort.AMOUNT_DESC -> list.sortedByDescending { it.amountPoisha }
            TransactionSort.AMOUNT_ASC -> list.sortedBy { it.amountPoisha }
        }
    }

    val grouped = remember(filtered, sort) {
        if (sort == TransactionSort.DATE_DESC || sort == TransactionSort.DATE_ASC) {
            filtered.groupBy { DateUtils.dayKey(it.timestamp) }
        } else {
            mapOf("ALL" to filtered)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 12.dp)
    ) {
        // Header + Sort
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.navTransactions,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            androidx.compose.foundation.layout.Box {
                IconButton(onClick = { showSortMenu = true }, modifier = Modifier.testTag("tx_sort_button")) {
                    Icon(Icons.Outlined.Sort, contentDescription = strings.sort)
                }
                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(strings.sortByDateDesc) },
                        onClick = { sort = TransactionSort.DATE_DESC; showSortMenu = false }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.sortByDateAsc) },
                        onClick = { sort = TransactionSort.DATE_ASC; showSortMenu = false }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.sortByAmountDesc) },
                        onClick = { sort = TransactionSort.AMOUNT_DESC; showSortMenu = false }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.sortByAmountAsc) },
                        onClick = { sort = TransactionSort.AMOUNT_ASC; showSortMenu = false }
                    )
                }
            }
        }

        // Search Bar
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(strings.search) },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Outlined.Clear, contentDescription = strings.clear)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("tx_search_input")
        )

        // Type & Wallet Filters
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = typeFilter == null,
                    onClick = { typeFilter = null },
                    label = { Text(strings.all) }
                )
            }
            item {
                FilterChip(
                    selected = typeFilter == TransactionType.INCOME.key,
                    onClick = { typeFilter = TransactionType.INCOME.key },
                    label = { Text(strings.income) }
                )
            }
            item {
                FilterChip(
                    selected = typeFilter == TransactionType.EXPENSE.key,
                    onClick = { typeFilter = TransactionType.EXPENSE.key },
                    label = { Text(strings.expense) }
                )
            }
            item {
                FilterChip(
                    selected = typeFilter == "TRANSFER",
                    onClick = { typeFilter = "TRANSFER" },
                    label = { Text(strings.transfer) }
                )
            }
            item {
                FilterChip(
                    selected = typeFilter == TransactionType.REFUND.key,
                    onClick = { typeFilter = TransactionType.REFUND.key },
                    label = { Text(strings.refund) }
                )
            }
            items(state.wallets, key = { "wf_${it.id}" }) { w ->
                FilterChip(
                    selected = walletFilter == w.id,
                    onClick = { walletFilter = if (walletFilter == w.id) null else w.id },
                    label = { Text(w.name) }
                )
            }
        }

        // Category Filter Row
        if (state.categories.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.categories.filter { it.type != "SYSTEM" }, key = { "cf_${it.id}" }) { cat ->
                    FilterChip(
                        selected = categoryFilter == cat.id,
                        onClick = { categoryFilter = if (categoryFilter == cat.id) null else cat.id },
                        label = { Text(strings.categoryName(cat.id)) }
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.ReceiptLong,
                title = strings.noTransactionsMatch,
                subtitle = strings.addFirstTransactionHint,
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                grouped.forEach { (key, list) ->
                    if (key != "ALL") {
                        item(key = "hdr_$key") {
                            Text(
                                text = DateUtils.formatDateHeader(list.first().timestamp, strings),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                            )
                        }
                    }
                    items(list, key = { it.id }) { tx ->
                        TransactionRow(
                            tx = tx,
                            walletName = walletMap[tx.walletId]?.name ?: "",
                            currency = currency,
                            onClick = { selectedTx = tx }
                        )
                    }
                }
            }
        }
    }

    selectedTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { selectedTx = null },
            title = { Text(strings.transactionDetails, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailLine(strings.amount, MoneyUtils.formatPoisha(tx.amountPoisha, currency, strings.language))
                    DetailLine(strings.category, strings.categoryName(tx.categoryId))
                    DetailLine(strings.wallet, walletMap[tx.walletId]?.name ?: tx.walletId)
                    DetailLine(strings.paymentMethod, strings.paymentMethodName(tx.paymentMethod))
                    DetailLine(strings.date, DateUtils.formatDateTime(tx.timestamp, strings))
                    DetailLine(strings.description, tx.description)
                    if (tx.note.isNotBlank()) DetailLine(strings.noteOptional, tx.note)
                    DetailLine("Sync", "${tx.syncStatus} (v${tx.version})")
                    DetailLine("ID", tx.id.take(12))
                }
            },
            confirmButton = {
                if (!tx.type.startsWith("TRANSFER")) {
                    Button(onClick = {
                        selectedTx = null
                        onEditTransaction(tx)
                    }) {
                        Icon(Icons.Outlined.Edit, null)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.edit)
                    }
                } else {
                    TextButton(onClick = { selectedTx = null }) { Text(strings.close) }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        txToDelete = tx
                        selectedTx = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ExpenseRed)
                ) {
                    Icon(Icons.Outlined.Delete, null)
                    Spacer(Modifier.width(4.dp))
                    Text(strings.delete)
                }
            }
        )
    }

    txToDelete?.let { tx ->
        ConfirmationDialog(
            title = strings.confirmDeleteTitle,
            message = strings.confirmDeleteMessage,
            confirmText = strings.delete,
            dismissText = strings.cancel,
            onConfirm = {
                onDeleteTransaction(tx.id)
                txToDelete = null
            },
            onDismiss = { txToDelete = null }
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}
