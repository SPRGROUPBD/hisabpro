package com.example.presentation.settings

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalStrings
import com.example.core.util.AppCurrency
import com.example.core.util.BiometricHelper
import com.example.core.util.DateUtils
import com.example.core.util.ExportHelper
import com.example.core.util.MoneyUtils
import com.example.domain.model.ThemeMode
import com.example.presentation.HisabProViewModel
import com.example.presentation.HisabUiState
import com.example.presentation.components.ConfirmationDialog
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.TealPrimary
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    state: HisabUiState,
    viewModel: HisabProViewModel
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showPinDialog by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showDeleteAccount by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                    val res = viewModel.restoreBackupJson(json)
                    res.onSuccess {
                        Toast.makeText(context, strings.restoreSuccess, Toast.LENGTH_SHORT).show()
                    }.onFailure {
                        Toast.makeText(context, strings.restoreError, Toast.LENGTH_SHORT).show()
                    }
                } catch (_: Exception) {
                    Toast.makeText(context, strings.restoreError, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.navProfile, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }

        // Profile Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.hisabpro_avatar_placeholder_1797948157122),
                        contentDescription = "Profile avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(62.dp).clip(CircleShape)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.user?.name ?: "", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(state.user?.email ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${strings.pendingQueueCount}: ${MoneyUtils.localizeDigits(state.pendingSyncCount.toString(), state.settings.language)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TealPrimary
                        )
                    }
                }
            }
        }

        // Preferences: Language, Currency, Theme
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Language, null, tint = TealPrimary)
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = state.settings.language == lang,
                                onClick = { viewModel.setLanguage(lang) },
                                label = { Text(lang.nativeLabel) }
                            )
                        }
                    }

                    Text(strings.currencyLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppCurrency.entries) { c ->
                            FilterChip(
                                selected = state.settings.currency == c,
                                onClick = { viewModel.setCurrency(c) },
                                label = { Text(c.label) }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Palette, null, tint = TealPrimary)
                        Text(strings.themeLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = state.settings.themeMode == ThemeMode.LIGHT, onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) }, label = { Text(strings.themeLight) })
                        FilterChip(selected = state.settings.themeMode == ThemeMode.DARK, onClick = { viewModel.setThemeMode(ThemeMode.DARK) }, label = { Text(strings.themeDark) })
                        FilterChip(selected = state.settings.themeMode == ThemeMode.SYSTEM, onClick = { viewModel.setThemeMode(ThemeMode.SYSTEM) }, label = { Text(strings.themeSystem) })
                    }
                }
            }
        }

        // Security
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.securitySection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    SettingsActionRow(
                        icon = Icons.Outlined.Lock,
                        title = if (state.settings.isPinEnabled) strings.changePin else strings.setPin,
                        subtitle = if (state.settings.isPinEnabled) strings.removePin else null,
                        onClick = { showPinDialog = true }
                    )
                    if (state.settings.isPinEnabled) {
                        TextButton(onClick = { viewModel.clearPin() }) {
                            Text(strings.removePin, color = ExpenseRed)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.Fingerprint, null, tint = TealPrimary)
                            Text(strings.biometricLock, style = MaterialTheme.typography.bodyLarge)
                        }
                        Switch(
                            checked = state.settings.biometricEnabled,
                            onCheckedChange = { enable ->
                                if (enable && !BiometricHelper.isBiometricAvailable(context)) {
                                    Toast.makeText(context, strings.biometricNotAvailable, Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.setBiometricEnabled(enable)
                                }
                            }
                        )
                    }
                }
            }
        }

        // Notifications
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Notifications, null, tint = TealPrimary)
                        Text(strings.notificationsSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    fun ensureNotifPermission() {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    ToggleRow(strings.notifBudgetWarnings, state.settings.notifBudget) {
                        if (it) ensureNotifPermission(); viewModel.setNotifBudget(it)
                    }
                    ToggleRow(strings.notifRecurring, state.settings.notifRecurring) {
                        if (it) ensureNotifPermission(); viewModel.setNotifRecurring(it)
                    }
                    ToggleRow(strings.notifSavingsGoal, state.settings.notifSavingsGoal) {
                        if (it) ensureNotifPermission(); viewModel.setNotifSavings(it)
                    }
                    ToggleRow(strings.notifMonthlySummary, state.settings.notifMonthlySummary) {
                        if (it) ensureNotifPermission(); viewModel.setNotifMonthly(it)
                    }
                }
            }
        }

        // Backup, Restore & Sync Info
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.dataSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(strings.cloudSyncInfo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${strings.lastSyncTime}: ${if (state.settings.lastSyncTime > 0L) DateUtils.formatDateTime(state.settings.lastSyncTime, strings) else strings.neverSynced}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    SettingsActionRow(
                        icon = Icons.Outlined.CloudSync,
                        title = strings.syncNow,
                        onClick = {
                            viewModel.checkSyncStatus { pending ->
                                Toast.makeText(
                                    context,
                                    "${strings.localModeBadge} • ${strings.pendingQueueCount}: $pending",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                    SettingsActionRow(
                        icon = Icons.Outlined.Backup,
                        title = strings.backupJson,
                        onClick = {
                            scope.launch {
                                val json = viewModel.exportBackupJson() ?: return@launch
                                val file = ExportHelper.exportJsonBackup(context, json, state.user?.uid ?: "user")
                                ExportHelper.shareFile(context, file, "application/json", strings.backupJson)
                                Toast.makeText(context, strings.backupSuccess, Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                    SettingsActionRow(
                        icon = Icons.Outlined.Restore,
                        title = strings.restoreJson,
                        onClick = { restoreLauncher.launch("application/json") }
                    )
                }
            }
        }

        // Legal & Account Actions
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsActionRow(Icons.Outlined.PrivacyTip, strings.privacyPolicy, onClick = { showPrivacy = true })
                    SettingsActionRow(Icons.Outlined.Info, strings.aboutApp, onClick = { showAbout = true })
                    SettingsActionRow(Icons.AutoMirrored.Filled.Logout, strings.logout, onClick = { viewModel.logout() })
                    SettingsActionRow(
                        icon = Icons.Outlined.DeleteForever,
                        title = strings.deleteAccount,
                        tint = ExpenseRed,
                        onClick = { showDeleteAccount = true }
                    )
                }
            }
        }
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(strings.enterNewPin, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { pin = it; err = null } },
                        label = { Text("PIN (4 digits)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err ?: "", color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pin.length != 4) err = strings.enterPin
                    else { viewModel.setPin(pin); showPinDialog = false }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showPrivacy) {
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            title = { Text(strings.privacyPolicy, fontWeight = FontWeight.Bold) },
            text = { Text(strings.privacyPolicyBody) },
            confirmButton = { TextButton(onClick = { showPrivacy = false }) { Text(strings.close) } }
        )
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text(strings.aboutApp, fontWeight = FontWeight.Bold) },
            text = { Text(strings.aboutAppBody) },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text(strings.close) } }
        )
    }

    if (showDeleteAccount) {
        ConfirmationDialog(
            title = strings.deleteAccount,
            message = strings.deleteAccountConfirm,
            confirmText = strings.delete,
            dismissText = strings.cancel,
            onConfirm = { showDeleteAccount = false; viewModel.deleteAccount() },
            onDismiss = { showDeleteAccount = false }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tint: androidx.compose.ui.graphics.Color = TealPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = if (tint == ExpenseRed) ExpenseRed else MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
