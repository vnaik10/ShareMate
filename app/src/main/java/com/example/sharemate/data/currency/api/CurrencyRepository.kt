package com.example.sharemate.data.currency.api

import com.example.sharemate.data.currency.data.CountryResponseItem

class CurrencyRepository {
    suspend fun getAllCountries(): List<CountryResponseItem> {
        return try {
            val response = RetrofitClient.countriesApi.getAllCountries()
            if (response.isEmpty()) {
                com.example.sharemate.data.currency.data.FallbackCurrencies.list
            } else {
                response
            }
        } catch (e: Exception) {
            com.example.sharemate.data.currency.data.FallbackCurrencies.list
        }
    }

}
