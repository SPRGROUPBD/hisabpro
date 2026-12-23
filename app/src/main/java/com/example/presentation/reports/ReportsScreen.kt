package com.example.presentation.reports

import android.app.DatePickerDialog
import android.widget.Toast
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalStrings
import com.example.core.util.DateUtils
import com.example.core.util.ExportHelper
import com.example.core.util.MoneyUtils
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.MonthlyChartPoint
import com.example.domain.model.ReportPeriod
import com.example.presentation.HisabUiState
import com.example.presentation.components.CategoryDonutChart
import com.example.presentation.components.IncomeExpenseBarChart
import com.example.presentation.components.TrendLineChart
import com.example.presentation.components.WalletBalanceBarChart
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.SavingsPurple
import com.example.ui.theme.TealPrimary
import java.util.Calendar

@Composable
fun ReportsScreen(state: HisabUiState) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val currency = state.settings.currency
    val language = state.settings.language

    var period by remember { mutableStateOf(ReportPeriod.MONTHLY) }
    var customStart by remember { mutableLongStateOf(DateUtils.monthRangeMillis(state.selectedYear, state.selectedMonth).first) }
    var customEnd by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val (rangeStart, rangeEnd) = remember(period, state.selectedYear, state.selectedMonth, customStart, customEnd) {
        when (period) {
            ReportPeriod.DAILY -> DateUtils.dayRangeMillis(System.currentTimeMillis())
            ReportPeriod.WEEKLY -> DateUtils.weekRangeMillis(System.currentTimeMillis())
            ReportPeriod.MONTHLY -> DateUtils.monthRangeMillis(state.selectedYear, state.selectedMonth)
            ReportPeriod.YEARLY -> DateUtils.yearRangeMillis(state.selectedYear)
            ReportPeriod.CUSTOM -> minOf(customStart, customEnd) to maxOf(customStart, customEnd)
        }
    }

    val periodTxs = remember(state.transactions, rangeStart, rangeEnd) {
        state.transactions.filter { it.timestamp in rangeStart..rangeEnd }
    }
    val income = remember(periodTxs) { AccountingCalculator.totalIncome(periodTxs) }
    val expense = remember(periodTxs) { AccountingCalculator.netExpense(periodTxs) }
    val net = income - expense
    val breakdown = remember(periodTxs) { AccountingCalculator.expenseBreakdown(periodTxs) }

    val trendMonths = remember(state.transactions, state.selectedYear, state.selectedMonth) {
        DateUtils.lastNMonths(state.selectedYear, state.selectedMonth, 6).map { (y, m) ->
            val (s, e) = DateUtils.monthRangeMillis(y, m)
            val list = state.transactions.filter { it.timestamp in s..e }
            val inc = AccountingCalculator.totalIncome(list)
            val exp = AccountingCalculator.netExpense(list)
            MonthlyChartPoint(y, m, inc, exp, inc - exp)
        }
    }
    val walletBalances = remember(state.wallets, state.transactions) {
        state.wallets.map { w ->
            Triple(w.name, AccountingCalculator.walletBalance(w, state.transactions), Color(w.colorHex))
        }
    }
    val periodLabel = "${DateUtils.formatDate(rangeStart, strings)} — ${DateUtils.formatDate(rangeEnd, strings)}"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.reportsAndAnalytics, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val options = listOf(
                    ReportPeriod.DAILY to strings.dailyReport,
                    ReportPeriod.WEEKLY to strings.weeklyReport,
                    ReportPeriod.MONTHLY to strings.monthlyReport,
                    ReportPeriod.YEARLY to strings.yearlyReport,
                    ReportPeriod.CUSTOM to strings.customRange
                )
                items(options) { (p, label) ->
                    FilterChip(selected = period == p, onClick = { period = p }, label = { Text(label) })
                }
            }
        }
        if (period == ReportPeriod.CUSTOM) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = customStart }
                        DatePickerDialog(context, { _, y, m, d ->
                            cal.set(y, m, d); customStart = cal.timeInMillis
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                    }, modifier = Modifier.weight(1f)) {
                        Text("${strings.startLabel}: ${DateUtils.formatDate(customStart, strings)}", maxLines = 1)
                    }
                    OutlinedButton(onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = customEnd }
                        DatePickerDialog(context, { _, y, m, d ->
                            cal.set(y, m, d); customEnd = cal.timeInMillis
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                    }, modifier = Modifier.weight(1f)) {
                        Text("${strings.endLabel}: ${DateUtils.formatDate(customEnd, strings)}", maxLines = 1)
                    }
                }
            }
        }
        item {
            Text(periodLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // KPI Summary Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(strings.income, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(MoneyUtils.formatPoisha(income, currency, language), color = IncomeGreen, fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text(strings.expense, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(MoneyUtils.formatPoisha(expense, currency, language), color = ExpenseRed, fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text(strings.netBalance, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(MoneyUtils.formatPoisha(net, currency, language, showSign = true), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Export Buttons (PDF, CSV, Excel)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        try {
                            val file = ExportHelper.exportPdf(
                                context, "HisabPro_${period.key}", periodLabel, periodTxs, state.wallets, currency, strings
                            )
                            ExportHelper.shareFile(context, file, "application/pdf", strings.exportPdf)
                            Toast.makeText(context, strings.exportSuccess, Toast.LENGTH_SHORT).show()
                        } catch (_: Exception) {
                            Toast.makeText(context, strings.exportError, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.exportPdf, maxLines = 1)
                }
                Button(
                    onClick = {
                        try {
                            val file = ExportHelper.exportCsv(
                                context, "HisabPro_${period.key}", periodTxs, state.wallets, currency, strings
                            )
                            ExportHelper.shareFile(context, file, "text/csv", strings.exportCsv)
                            Toast.makeText(context, strings.exportSuccess, Toast.LENGTH_SHORT).show()
                        } catch (_: Exception) {
                            Toast.makeText(context, strings.exportError, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Icon(Icons.Outlined.Description, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.exportCsv, maxLines = 1)
                }
                Button(
                    onClick = {
                        try {
                            val file = ExportHelper.exportExcel(
                                context, "HisabPro_${period.key}", periodTxs, state.wallets, currency, strings
                            )
                            ExportHelper.shareFile(
                                context,
                                file,
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                strings.exportExcel
                            )
                            Toast.makeText(context, strings.exportSuccess, Toast.LENGTH_SHORT).show()
                        } catch (_: Exception) {
                            Toast.makeText(context, strings.exportError, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen)
                ) {
                    Icon(Icons.Outlined.TableChart, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.exportExcel, maxLines = 1)
                }
            }
        }

        // Chart 1: Income vs Expense Bar Chart
        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(strings.incomeVsExpense, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    IncomeExpenseBarChart(trendMonths)
                }
            }
        }

        // Chart 2: Category Expense Pie/Donut
        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(strings.expenseBreakdown, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    if (breakdown.isEmpty()) Text(strings.noDataYet, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else CategoryDonutChart(breakdown, currency)
                }
            }
        }

        // Chart 3: Monthly Expense Trend
        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(strings.expenseTrend, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    TrendLineChart(
                        labels = trendMonths.map { strings.monthNamesShort.getOrElse(it.month - 1) { "" } },
                        values = trendMonths.map { it.expensePoisha },
                        lineColor = ExpenseRed
                    )
                }
            }
        }

        // Chart 4: Savings Trend
        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(strings.savingsTrend, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    TrendLineChart(
                        labels = trendMonths.map { strings.monthNamesShort.getOrElse(it.month - 1) { "" } },
                        values = trendMonths.map { it.savingsPoisha },
                        lineColor = SavingsPurple
                    )
                }
            }
        }

        // Chart 5: Wallet Balances
        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(strings.walletBalances, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    WalletBalanceBarChart(walletBalances, currency)
                }
            }
        }
    }
}
