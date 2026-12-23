package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalStrings
import com.example.core.i18n.stringsFor
import com.example.core.util.BiometricHelper
import com.example.domain.model.ThemeMode
import com.example.presentation.HisabProViewModel
import com.example.presentation.auth.AuthScreen
import com.example.presentation.components.PinLockOverlay
import com.example.presentation.navigation.HisabProAppShell
import com.example.ui.theme.HisabProTheme

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HisabProApplication

        setContent {
            val viewModel: HisabProViewModel = viewModel(
                factory = viewModelFactory {
                    addInitializer(HisabProViewModel::class) {
                        HisabProViewModel(app.container.repository)
                    }
                }
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (uiState.settings.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val strings = stringsFor(uiState.settings.language)

            CompositionLocalProvider(LocalStrings provides strings) {
                HisabProTheme(darkTheme = darkTheme) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        when {
                            !uiState.isInitialized -> {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                            uiState.settings.activeUserId == null || uiState.user == null -> {
                                AuthScreen(
                                    currentLanguage = uiState.settings.language,
                                    events = viewModel.events,
                                    onToggleLanguage = {
                                        val next = if (uiState.settings.language == AppLanguage.BENGALI) {
                                            AppLanguage.ENGLISH
                                        } else AppLanguage.BENGALI
                                        viewModel.setLanguage(next)
                                    },
                                    onLogin = viewModel::login,
                                    onRegister = viewModel::register,
                                    onResetPassword = viewModel::resetPassword
                                )
                            }
                            uiState.isLocked -> {
                                PinLockOverlay(
                                    biometricEnabled = uiState.settings.biometricEnabled &&
                                        BiometricHelper.isBiometricAvailable(this@MainActivity),
                                    onVerifyPin = viewModel::verifyPin,
                                    onRequestBiometric = {
                                        BiometricHelper.authenticate(
                                            activity = this@MainActivity,
                                            title = strings.appName,
                                            subtitle = strings.unlockWithBiometric,
                                            negativeButton = strings.cancel,
                                            onSuccess = { viewModel.unlockApp() },
                                            onError = {}
                                        )
                                    }
                                )
                            }
                            else -> {
                                HisabProAppShell(state = uiState, viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}
