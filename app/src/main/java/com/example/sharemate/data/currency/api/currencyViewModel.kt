package com.example.sharemate.data.currency.api
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sharemate.data.currency.data.CountryResponseItem

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import android.util.Log
class CurrencyViewModel : ViewModel() {

    private val repository = CurrencyRepository()

    private val _countries = MutableStateFlow<List<CountryResponseItem>>(emptyList())
    val countries: StateFlow<List<CountryResponseItem>> = _countries.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        Log.d("CurrencyViewModel", "Init Called")
        loadCountries()
    }

    private fun loadCountries() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val response = repository.getAllCountries()
                _countries.value = response


                Log.d("CurrencyViewModel", "Total countries: ${response.size}")
                response.take(5).forEach { country ->
                    val currencyInfo = country.currencies?.entries?.firstOrNull()
                    Log.d(
                        "CurrencyViewModel",
                        "Country: ${country.name.common}, " +
                                "Code: ${country.countryCode}, " +
                                "Currency: ${currencyInfo?.key ?: "N/A"} - ${currencyInfo?.value?.name ?: "N/A"} " +
                                "(${currencyInfo?.value?.symbol ?: "?"})"
                    )
                }

            } catch (e: Exception) {
                Log.e("CurrencyViewModel", "Error fetching countries", e)
            } finally {
                _isLoading.value = false
            }
        }
    }
}
