package com.example.sharemate

import AppNavigation
import com.example.sharemate.data.repo.ExpenseRepository
import ShareMateTheme
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sharemate.data.viewmodel.AuthViewModel
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.data.viewmodel.ExpenseViewModelFactory

import android.content.Intent
import android.app.Activity
import androidx.compose.ui.platform.LocalContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = ExpenseRepository()
        val viewModelFactory = ExpenseViewModelFactory(repository)
        setContent {
            ShareMateTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val viewModel: ExpenseViewModel = viewModel(factory = viewModelFactory)
                    val authViewModel: AuthViewModel = viewModel()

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
            }
        }
    }
}
