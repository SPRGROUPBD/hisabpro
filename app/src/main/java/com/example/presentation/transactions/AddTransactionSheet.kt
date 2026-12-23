package com.example.presentation.transactions

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalStrings
import com.example.core.util.AppCurrency
import com.example.core.util.DateUtils
import com.example.core.util.MoneyUtils
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.WalletEntity
import com.example.domain.model.PaymentMethod
import com.example.domain.model.TransactionType
import com.example.presentation.components.categoryColorFor
import com.example.presentation.components.categoryIconFor
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TransferBlue
import java.util.Calendar

enum class AddEntryMode { EXPENSE, INCOME, TRANSFER, REFUND }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionSheet(
    initialMode: AddEntryMode,
    editing: TransactionEntity?,
    wallets: List<WalletEntity>,
    categories: List<CategoryEntity>,
    currency: AppCurrency,
    onDismiss: () -> Unit,
    onSaveTx: (
        existingId: String?,
        type: TransactionType,
        amountPoisha: Long,
        categoryId: String,
        walletId: String,
        timestamp: Long,
        paymentMethod: String,
        description: String,
        note: String,
        linkedId: String?
    ) -> Unit,
    onSaveTransfer: (
        fromWalletId: String,
        toWalletId: String,
        amountPoisha: Long,
        timestamp: Long,
        description: String,
        note: String
    ) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var mode by remember {
        mutableStateOf(
            when (editing?.type) {
                TransactionType.INCOME.key -> AddEntryMode.INCOME
                TransactionType.EXPENSE.key -> AddEntryMode.EXPENSE
                TransactionType.REFUND.key -> AddEntryMode.REFUND
                else -> initialMode
            }
        )
    }

    val defaultCategoriesForMode = remember(categories, mode) {
        when (mode) {
            AddEntryMode.INCOME -> categories.filter { it.type == "INCOME" }
            AddEntryMode.EXPENSE, AddEntryMode.REFUND -> categories.filter { it.type == "EXPENSE" }
            AddEntryMode.TRANSFER -> emptyList()
        }
    }

    var amountText by remember {
        mutableStateOf(editing?.let { MoneyUtils.formatPlainAmount(it.amountPoisha) } ?: "")
    }
    var selectedCategoryId by remember(mode) {
        mutableStateOf(
            if (editing != null && defaultCategoriesForMode.any { it.id == editing.categoryId }) {
                editing.categoryId
            } else {
                defaultCategoriesForMode.firstOrNull()?.id ?: if (mode == AddEntryMode.INCOME) "inc_salary" else "exp_food"
            }
        )
    }
    var selectedWalletId by remember {
        mutableStateOf(editing?.walletId ?: wallets.firstOrNull()?.id ?: "")
    }
    var toWalletId by remember {
        mutableStateOf(wallets.getOrNull(1)?.id ?: wallets.firstOrNull()?.id ?: "")
    }
    var paymentMethod by remember {
        mutableStateOf(editing?.paymentMethod ?: PaymentMethod.CASH.key)
    }
    var description by remember { mutableStateOf(editing?.description ?: "") }
    var note by remember { mutableStateOf(editing?.note ?: "") }
    var linkedTxId by remember { mutableStateOf(editing?.linkedTransactionId ?: "") }
    var timestamp by remember { mutableLongStateOf(editing?.timestamp ?: System.currentTimeMillis()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editing != null) strings.editTransaction else strings.addTransaction,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            // Type segmented row (hidden when editing existing transfer leg)
            if (editing == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val items = listOf(
                        Triple(AddEntryMode.EXPENSE, strings.expense, ExpenseRed),
                        Triple(AddEntryMode.INCOME, strings.income, IncomeGreen),
                        Triple(AddEntryMode.TRANSFER, strings.transfer, TransferBlue),
                        Triple(AddEntryMode.REFUND, strings.refund, TealPrimary)
                    )
                    items.forEach { (m, label, color) ->
                        val selected = mode == m
                        Surface(
                            onClick = { mode = m; errorMsg = null },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) color else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMsg = null },
                label = { Text("${strings.amount} (${currency.symbol})") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input")
            )

            // Date & Time Pickers
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                cal.set(y, m, d)
                                timestamp = cal.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.CalendarToday, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(DateUtils.formatDate(timestamp, strings), maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
                        TimePickerDialog(
                            context,
                            { _, h, min ->
                                cal.set(Calendar.HOUR_OF_DAY, h)
                                cal.set(Calendar.MINUTE, min)
                                timestamp = cal.timeInMillis
                            },
                            cal.get(Calendar.HOUR_OF_DAY),
                            cal.get(Calendar.MINUTE),
                            false
                        ).show()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Schedule, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(DateUtils.formatTime(timestamp, strings.language), maxLines = 1)
                }
            }

            if (mode == AddEntryMode.TRANSFER) {
                Text(strings.transferNote, style = MaterialTheme.typography.bodySmall, color = TransferBlue)
                Text(strings.fromWallet, style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(wallets, key = { "from_${it.id}" }) { w ->
                        FilterChip(
                            selected = selectedWalletId == w.id,
                            onClick = { selectedWalletId = w.id },
                            label = { Text(w.name) }
                        )
                    }
                }
                Text(strings.toWallet, style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(wallets, key = { "to_${it.id}" }) { w ->
                        FilterChip(
                            selected = toWalletId == w.id,
                            onClick = { toWalletId = w.id },
                            label = { Text(w.name) }
                        )
                    }
                }
            } else {
                // Category Selector
                Text(strings.category, style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    defaultCategoriesForMode.forEach { cat ->
                        val selected = selectedCategoryId == cat.id
                        val cColor = categoryColorFor(cat.id)
                        Surface(
                            onClick = { selectedCategoryId = cat.id },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) cColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.border(
                                width = if (selected) 1.5.dp else 0.dp,
                                color = if (selected) cColor else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = categoryIconFor(cat.id),
                                    contentDescription = null,
                                    tint = cColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = strings.categoryName(cat.id),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Wallet Selector
                Text(strings.wallet, style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(wallets, key = { it.id }) { w ->
                        FilterChip(
                            selected = selectedWalletId == w.id,
                            onClick = { selectedWalletId = w.id },
                            label = { Text(w.name) }
                        )
                    }
                }

                // Payment Method
                Text(strings.paymentMethod, style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PaymentMethod.entries) { pm ->
                        FilterChip(
                            selected = paymentMethod == pm.key,
                            onClick = { paymentMethod = pm.key },
                            label = { Text(strings.paymentMethodName(pm.key)) }
                        )
                    }
                }

                if (mode == AddEntryMode.REFUND) {
                    OutlinedTextField(
                        value = linkedTxId,
                        onValueChange = { linkedTxId = it },
                        label = { Text(strings.originalTransactionId) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(strings.description) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_description_input")
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(strings.noteOptional) },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg ?: "", color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val poisha = MoneyUtils.parseToPoisha(amountText)
                    if (poisha == null || poisha <= 0L) {
                        errorMsg = strings.invalidAmount
                        return@Button
                    }
                    if (mode == AddEntryMode.TRANSFER) {
                        if (selectedWalletId == toWalletId) {
                            errorMsg = strings.sameWalletError
                            return@Button
                        }
                        onSaveTransfer(selectedWalletId, toWalletId, poisha, timestamp, description, note)
                    } else {
                        val txType = when (mode) {
                            AddEntryMode.INCOME -> TransactionType.INCOME
                            AddEntryMode.REFUND -> TransactionType.REFUND
                            else -> TransactionType.EXPENSE
                        }
                        onSaveTx(
                            editing?.id,
                            txType,
                            poisha,
                            selectedCategoryId,
                            selectedWalletId,
                            timestamp,
                            paymentMethod,
                            description.ifBlank { strings.categoryName(selectedCategoryId) },
                            note,
                            linkedTxId.ifBlank { null }
                        )
                    }
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("tx_save_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Text(strings.save, style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
        }
    }
}
