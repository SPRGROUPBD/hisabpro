package com.example.presentation.wallet

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.example.core.i18n.LocalStrings
import com.example.core.util.MoneyUtils
import com.example.data.local.WalletEntity
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.WalletType
import com.example.presentation.HisabUiState
import com.example.presentation.components.ConfirmationDialog
import com.example.presentation.components.TransactionRow
import com.example.presentation.components.walletIconFor
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.TealPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletsScreen(
    state: HisabUiState,
    onBack: () -> Unit,
    onOpenTransfer: () -> Unit,
    onSaveWallet: (existingId: String?, name: String, type: String, openingPoisha: Long, colorHex: Long) -> Unit,
    onDeleteWallet: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalStrings.current
    val currency = state.settings.currency
    val language = state.settings.language

    var showEditor by remember { mutableStateOf(false) }
    var editingWallet by remember { mutableStateOf<WalletEntity?>(null) }
    var deletingWallet by remember { mutableStateOf<WalletEntity?>(null) }
    var historyWallet by remember { mutableStateOf<WalletEntity?>(null) }
    val walletMap = remember(state.wallets) { state.wallets.associateBy { it.id } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.wallets, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onOpenTransfer) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = strings.transferBetweenWallets)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingWallet = null; showEditor = true },
                containerColor = TealPrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Outlined.Add, contentDescription = strings.addWallet)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.wallets, key = { it.id }) { wallet ->
                val balance = AccountingCalculator.walletBalance(wallet, state.transactions)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { historyWallet = wallet },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(wallet.colorHex).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = walletIconFor(wallet.type),
                                contentDescription = null,
                                tint = Color(wallet.colorHex)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(wallet.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                strings.walletTypeName(wallet.type),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                MoneyUtils.formatPoisha(balance, currency, language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (balance < 0L) ExpenseRed else TealPrimary
                            )
                        }
                        IconButton(onClick = { editingWallet = wallet; showEditor = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = strings.edit)
                        }
                        if (state.wallets.size > 1) {
                            IconButton(onClick = { deletingWallet = wallet }) {
                                Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = ExpenseRed)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showEditor) {
        var name by remember { mutableStateOf(editingWallet?.name ?: "") }
        var type by remember { mutableStateOf(editingWallet?.type ?: WalletType.CUSTOM.key) }
        var opening by remember {
            mutableStateOf(editingWallet?.let { MoneyUtils.formatPlainAmount(it.openingBalancePoisha) } ?: "0")
        }
        var err by remember { mutableStateOf<String?>(null) }
        val colorForType = when (type) {
            "CASH" -> 0xFF0D9488
            "BANK" -> 0xFF1E293B
            "BKASH" -> 0xFFD81B60
            "NAGAD" -> 0xFFEA580C
            "ROCKET" -> 0xFF7C3AED
            else -> 0xFF2563EB
        }
        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editingWallet != null) strings.editWallet else strings.addWallet, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; err = null },
                        label = { Text(strings.walletName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(strings.walletType, style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(WalletType.entries) { wt ->
                            FilterChip(
                                selected = type == wt.key,
                                onClick = { type = wt.key },
                                label = { Text(strings.walletTypeName(wt.key)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = opening,
                        onValueChange = { opening = it; err = null },
                        label = { Text("${strings.openingBalance} (${currency.symbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err ?: "", color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val poisha = MoneyUtils.parseToPoisha(opening.ifBlank { "0" })
                    if (name.isBlank()) {
                        err = strings.requiredField
                    } else if (poisha == null) {
                        err = strings.invalidAmount
                    } else {
                        onSaveWallet(editingWallet?.id, name, type, poisha, colorForType)
                        showEditor = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text(strings.cancel) } }
        )
    }

    deletingWallet?.let { w ->
        ConfirmationDialog(
            title = strings.confirmDeleteTitle,
            message = strings.confirmDeleteMessage,
            confirmText = strings.delete,
            dismissText = strings.cancel,
            onConfirm = { onDeleteWallet(w.id); deletingWallet = null },
            onDismiss = { deletingWallet = null }
        )
    }

    historyWallet?.let { w ->
        val walletTxs = state.transactions.filter { it.walletId == w.id }
        AlertDialog(
            onDismissRequest = { historyWallet = null },
            title = { Text("${w.name} — ${strings.walletHistory}", fontWeight = FontWeight.Bold) },
            text = {
                if (walletTxs.isEmpty()) {
                    Text(strings.noDataYet)
                } else {
                    LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(walletTxs, key = { it.id }) { tx ->
                            TransactionRow(tx, walletMap[tx.walletId]?.name ?: w.name, currency, onClick = {})
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { historyWallet = null }) { Text(strings.close) } }
        )
    }
}
