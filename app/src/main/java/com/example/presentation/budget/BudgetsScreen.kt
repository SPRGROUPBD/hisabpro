package com.example.presentation.budget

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.core.util.DateUtils
import com.example.core.util.MoneyUtils
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.BudgetStatus
import com.example.presentation.HisabUiState
import com.example.presentation.components.EmptyStateCard
import com.example.presentation.components.MonthSelectorBar
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    state: HisabUiState,
    onBack: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSaveBudget: (existingId: String?, categoryId: String?, limitPoisha: Long, year: Int, month: Int) -> Unit,
    onDeleteBudget: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalStrings.current
    val currency = state.settings.currency
    val language = state.settings.language
    var showAdd by remember { mutableStateOf(false) }

    val monthBudgets = remember(state.budgets, state.selectedYear, state.selectedMonth) {
        state.budgets.filter { it.year == state.selectedYear && it.month == state.selectedMonth }
    }
    val historyBudgets = remember(state.budgets, state.selectedYear, state.selectedMonth) {
        state.budgets.filter { it.year != state.selectedYear || it.month != state.selectedMonth }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.budgets, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                Icon(Icons.Outlined.Add, contentDescription = strings.setBudget)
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
            item {
                MonthSelectorBar(
                    year = state.selectedYear,
                    month = state.selectedMonth,
                    onPrev = onPrevMonth,
                    onNext = onNextMonth
                )
            }
            if (monthBudgets.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.PieChart,
                        title = strings.noDataYet,
                        subtitle = strings.noBudgetHint,
                        actionLabel = strings.setBudget,
                        onAction = { showAdd = true }
                    )
                }
            } else {
                items(monthBudgets, key = { it.id }) { budget ->
                    val used = AccountingCalculator.expenseForCategoryInMonth(
                        state.transactions,
                        budget.categoryId,
                        budget.year,
                        budget.month
                    )
                    val status = BudgetStatus(budget.id, budget.categoryId, budget.limitPoisha, used, budget.year, budget.month)
                    val barColor = when {
                        status.ratio >= 1f -> ExpenseRed
                        status.ratio >= 0.9f -> Color(0xFFEA580C)
                        status.ratio >= 0.7f -> WarningAmber
                        else -> TealPrimary
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = budget.categoryId?.let { strings.categoryName(it) } ?: strings.overallMonthlyBudget,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { onDeleteBudget(budget.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = ExpenseRed)
                                }
                            }
                            LinearProgressIndicator(
                                progress = { status.ratio.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "${strings.usedBudget}: ${MoneyUtils.formatPoisha(used, currency, language)} (${MoneyUtils.formatPercent(status.ratio, language)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = barColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "${strings.remainingBudget}: ${MoneyUtils.formatPoisha(status.remainingPoisha, currency, language)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            status.triggeredThreshold?.let { t ->
                                val warnText = when (t) {
                                    100 -> strings.budgetWarning100
                                    90 -> strings.budgetWarning90
                                    else -> strings.budgetWarning70
                                }
                                Text(warnText, style = MaterialTheme.typography.labelMedium, color = barColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            if (historyBudgets.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(strings.budgetHistory, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(historyBudgets.take(10), key = { "hist_${it.id}" }) { b ->
                    val used = AccountingCalculator.expenseForCategoryInMonth(state.transactions, b.categoryId, b.year, b.month)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    b.categoryId?.let { strings.categoryName(it) } ?: strings.overallMonthlyBudget,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    DateUtils.formatMonthYear(b.year, b.month, strings),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "${MoneyUtils.formatPoisha(used, currency, language)} / ${MoneyUtils.formatPoisha(b.limitPoisha, currency, language)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showAdd) {
        var selectedCat by remember { mutableStateOf<String?>(null) }
        var limitText by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        val expenseCats = state.categories.filter { it.type == "EXPENSE" }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(strings.setBudget, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.category, style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCat == null,
                                onClick = { selectedCat = null },
                                label = { Text(strings.overallMonthlyBudget) }
                            )
                        }
                        items(expenseCats, key = { it.id }) { cat ->
                            FilterChip(
                                selected = selectedCat == cat.id,
                                onClick = { selectedCat = cat.id },
                                label = { Text(strings.categoryName(cat.id)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it; err = null },
                        label = { Text("${strings.amount} (${currency.symbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err ?: "", color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val poisha = MoneyUtils.parseToPoisha(limitText)
                    if (poisha == null || poisha <= 0L) {
                        err = strings.invalidAmount
                    } else {
                        onSaveBudget(null, selectedCat, poisha, state.selectedYear, state.selectedMonth)
                        showAdd = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(strings.cancel) } }
        )
    }
}
