package com.example.sharemate

import AppNavigation
import ExpenseRepository
import ShareMateTheme
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sharemate.data.AppDatabase
import com.example.sharemate.data.currency.api.CurrencyViewModel
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.data.viewmodel.ExpenseViewModelFactory


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getDatabase(applicationContext)
        val repository = ExpenseRepository(
            spaceDao = database.spaceDao(),
            memberDao = database.memberDao(),
            expenseDao = database.expenseDao(),
            paymentTransactionDao = database.paymentTransactionDao()
        )
        val viewModelFactory = ExpenseViewModelFactory(repository)
        setContent {
            ShareMateTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val viewModel: ExpenseViewModel = viewModel(factory = viewModelFactory)
                    AppNavigation(viewModel = viewModel)
                }
            }
        }
    }
}

