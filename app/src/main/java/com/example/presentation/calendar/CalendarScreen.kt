package com.example.presentation.calendar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.LocalStrings
import com.example.core.util.DateUtils
import com.example.core.util.MoneyUtils
import com.example.domain.model.AccountingCalculator
import com.example.presentation.HisabUiState
import com.example.presentation.components.MonthSelectorBar
import com.example.presentation.components.TransactionRow
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TealPrimary
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    state: HisabUiState,
    onBack: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalStrings.current
    val currency = state.settings.currency
    val language = state.settings.language
    val daysInMonth = remember(state.selectedYear, state.selectedMonth) {
        DateUtils.daysInMonth(state.selectedYear, state.selectedMonth)
    }
    val offset = remember(state.selectedYear, state.selectedMonth) {
        DateUtils.firstDayOfWeekOffset(state.selectedYear, state.selectedMonth)
    }
    var selectedDay by remember(state.selectedYear, state.selectedMonth) {
        val cal = Calendar.getInstance()
        val d = if (cal.get(Calendar.YEAR) == state.selectedYear && cal.get(Calendar.MONTH) + 1 == state.selectedMonth) {
            cal.get(Calendar.DAY_OF_MONTH)
        } else 1
        mutableIntStateOf(d)
    }
    val dailyMap = remember(state.transactions) { AccountingCalculator.dailyTotalsMap(state.transactions) }
    val selectedDayKey = remember(state.selectedYear, state.selectedMonth, selectedDay) {
        DateUtils.dayKey(DateUtils.timestampForDay(state.selectedYear, state.selectedMonth, selectedDay))
    }
    val selectedTotals = dailyMap[selectedDayKey]
    val dayTxs = remember(state.transactions, selectedDayKey) {
        state.transactions.filter { DateUtils.dayKey(it.timestamp) == selectedDayKey }
    }
    val walletMap = remember(state.wallets) { state.wallets.associateBy { it.id } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.calendarView, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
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
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            strings.weekDayShort.forEach { dayName ->
                                Text(
                                    text = dayName,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        val totalCells = offset + daysInMonth
                        val rows = (totalCells + 6) / 7
                        for (r in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                for (c in 0 until 7) {
                                    val cellIdx = r * 7 + c
                                    val dayNum = cellIdx - offset + 1
                                    if (dayNum < 1 || dayNum > daysInMonth) {
                                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                    } else {
                                        val key = DateUtils.dayKey(
                                            DateUtils.timestampForDay(state.selectedYear, state.selectedMonth, dayNum)
                                        )
                                        val totals = dailyMap[key]
                                        val isSelected = dayNum == selectedDay
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(0.95f)
                                                .padding(2.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isSelected) TealPrimary.copy(alpha = 0.16f)
                                                    else Color.Transparent
                                                )
                                                .border(
                                                    width = if (isSelected) 1.5.dp else 0.dp,
                                                    color = if (isSelected) TealPrimary else Color.Transparent,
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .clickable { selectedDay = dayNum },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = MoneyUtils.localizeDigits(dayNum.toString(), language),
                                                    fontSize = 13.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) TealPrimary else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (totals != null) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        if (totals.incomePoisha > 0L) {
                                                            Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(IncomeGreen))
                                                        }
                                                        if (totals.expensePoisha > 0L) {
                                                            Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(ExpenseRed))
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
                }
            }
            // Selected Day Summary
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(strings.income, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                MoneyUtils.formatPoisha(selectedTotals?.incomePoisha ?: 0L, currency, language),
                                color = IncomeGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(strings.expense, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                MoneyUtils.formatPoisha(selectedTotals?.expensePoisha ?: 0L, currency, language),
                                color = ExpenseRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(strings.netBalance, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                MoneyUtils.formatPoisha(selectedTotals?.netPoisha ?: 0L, currency, language, showSign = true),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            item {
                Text(strings.transactionsOnDate, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (dayTxs.isEmpty()) {
                item {
                    Text(strings.noDataYet, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                items(dayTxs, key = { it.id }) { tx ->
                    TransactionRow(tx, walletMap[tx.walletId]?.name ?: "", currency, onClick = {})
                }
            }
        }
    }
}
