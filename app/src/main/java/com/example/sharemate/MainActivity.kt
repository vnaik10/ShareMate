package com.example.sharemate

import com.example.sharemate.data.repo.ExpenseRepository
import ShareMateTheme
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sharemate.data.viewmodel.AuthViewModel
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import android.content.Intent
import android.app.Activity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.example.sharemate.util.PreferencesManager
import androidx.compose.runtime.remember
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Sync locale from preferences
        val currentLang = PreferencesManager.getAppLanguage(this)
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(currentLang))

        // Sync theme from preferences
        val currentTheme = PreferencesManager.getThemeMode(this)
        when (currentTheme) {
            "LIGHT" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            "DARK" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }

        enableEdgeToEdge()

        setContent {
            ShareMateTheme {
                val toastController = com.example.sharemate.ui.components.rememberToastController()
                
                val defaultHaptic = LocalHapticFeedback.current
                val context = LocalContext.current
                val conditionalHaptic = remember(defaultHaptic, context) {
                    object : HapticFeedback {
                        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                            if (PreferencesManager.isHapticEnabled(context)) {
                                defaultHaptic.performHapticFeedback(hapticFeedbackType)
                            }
                        }
                    }
                }

                androidx.compose.runtime.CompositionLocalProvider(
                    com.example.sharemate.ui.components.LocalToastController provides toastController,
                    LocalHapticFeedback provides conditionalHaptic
                ) {
                    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
                        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                            val viewModel: ExpenseViewModel = androidx.hilt.navigation.compose.hiltViewModel()
                            val authViewModel: AuthViewModel = androidx.hilt.navigation.compose.hiltViewModel()

                            val activity = LocalContext.current as? Activity
                            val intent = activity?.intent
                            val importUri = if (intent?.action == Intent.ACTION_VIEW) {
                                intent.data
                            } else null

                            AppNavigation(
                                viewModel = viewModel,
                                authViewModel = authViewModel,
                                importUri = importUri
                            )
                        }
                        
                        androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxWidth()) {
                            com.example.sharemate.ui.components.ShareMateToast(controller = toastController)
                        }
                    }
                }
            }
        }
    }
}
