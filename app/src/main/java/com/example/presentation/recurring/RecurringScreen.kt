package com.example.presentation.recurring

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalStrings
import com.example.core.util.DateUtils
import com.example.core.util.MoneyUtils
import com.example.domain.model.PaymentMethod
import com.example.domain.model.RecurrenceFrequency
import com.example.presentation.HisabUiState
import com.example.presentation.components.CategoryIconBadge
import com.example.presentation.components.EmptyStateCard
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TealPrimary
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringScreen(
    state: HisabUiState,
    onBack: () -> Unit,
    onSaveRule: (
        type: String,
        amountPoisha: Long,
        categoryId: String,
        walletId: String,
        paymentMethod: String,
        description: String,
        frequency: String,
        startDateMillis: Long,
        endDateMillis: Long?,
        isActive: Boolean
    ) -> Unit,
    onToggleActive: (String) -> Unit,
    onDeleteRule: (String) -> Unit,
    onProcessDueNow: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalStrings.current
    val currency = state.settings.currency
    val language = state.settings.language
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.recurringTransactions, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onProcessDueNow) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = strings.processDueNow)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = TealPrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Outlined.Add, contentDescription = strings.addRecurring)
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
            if (state.recurringRules.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Repeat,
                        title = strings.noDataYet,
                        subtitle = strings.noRecurringHint,
                        actionLabel = strings.addRecurring,
                        onAction = { showAdd = true }
                    )
                }
            } else {
                items(state.recurringRules, key = { it.id }) { rule ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryIconBadge(rule.categoryId)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rule.description.ifBlank { strings.categoryName(rule.categoryId) }, fontWeight = FontWeight.Bold)
                                Text(
                                    "${strings.frequencyName(rule.frequency)} • ${strings.nextDueDate}: ${DateUtils.formatDate(rule.nextDueDateMillis, strings)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    MoneyUtils.formatPoisha(rule.amountPoisha, currency, language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (rule.type == "INCOME") IncomeGreen else ExpenseRed
                                )
                            }
                            Switch(checked = rule.isActive, onCheckedChange = { onToggleActive(rule.id) })
                            IconButton(onClick = { onDeleteRule(rule.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = ExpenseRed)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showAdd) {
        val context = LocalContext.current
        var type by remember { mutableStateOf("EXPENSE") }
        var amount by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var frequency by remember { mutableStateOf(RecurrenceFrequency.MONTHLY.key) }
        val cats = remember(state.categories, type) { state.categories.filter { it.type == type } }
        var selectedCat by remember(type) { mutableStateOf(cats.firstOrNull()?.id ?: "exp_rent") }
        var selectedWallet by remember { mutableStateOf(state.wallets.firstOrNull()?.id ?: "") }
        var startDate by remember { mutableLongStateOf(System.currentTimeMillis()) }
        var endDate by remember { mutableStateOf<Long?>(null) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(strings.addRecurring, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "EXPENSE", onClick = { type = "EXPENSE" }, label = { Text(strings.expense) })
                        FilterChip(selected = type == "INCOME", onClick = { type = "INCOME" }, label = { Text(strings.income) })
                    }
                    OutlinedTextField(amount, { amount = it; err = null }, label = { Text("${strings.amount} (${currency.symbol})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(desc, { desc = it }, label = { Text(strings.description) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(RecurrenceFrequency.entries) { f ->
                            FilterChip(selected = frequency == f.key, onClick = { frequency = f.key }, label = { Text(strings.frequencyName(f.key)) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(cats, key = { it.id }) { c ->
                            FilterChip(selected = selectedCat == c.id, onClick = { selectedCat = c.id }, label = { Text(strings.categoryName(c.id)) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.wallets, key = { it.id }) { w ->
                            FilterChip(selected = selectedWallet == w.id, onClick = { selectedWallet = w.id }, label = { Text(w.name) })
                        }
                    }
                    OutlinedButton(onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = startDate }
                        DatePickerDialog(context, { _, y, m, d ->
                            cal.set(y, m, d); startDate = cal.timeInMillis
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("${strings.startDate}: ${DateUtils.formatDate(startDate, strings)}")
                    }
                    OutlinedButton(onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = endDate ?: (startDate + 365L * 86_400_000L) }
                        DatePickerDialog(context, { _, y, m, d ->
                            cal.set(y, m, d); endDate = cal.timeInMillis
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("${strings.endDateOptional}: ${endDate?.let { DateUtils.formatDate(it, strings) } ?: "-"}")
                    }
                    if (err != null) Text(err ?: "", color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val poisha = MoneyUtils.parseToPoisha(amount)
                    if (poisha == null || poisha <= 0L) err = strings.invalidAmount
                    else {
                        onSaveRule(
                            type, poisha, selectedCat, selectedWallet, PaymentMethod.BANK_TRANSFER.key,
                            desc.ifBlank { strings.categoryName(selectedCat) }, frequency, startDate, endDate, true
                        )
                        showAdd = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(strings.cancel) } }
        )
    }
}
