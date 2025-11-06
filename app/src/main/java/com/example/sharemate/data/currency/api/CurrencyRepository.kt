package com.example.sharemate.data.currency.api

import com.example.sharemate.data.currency.data.CountryResponseItem

class CurrencyRepository {
    suspend fun getAllCountries(): List<CountryResponseItem> {
        return try {
            RetrofitClient.countriesApi.getAllCountries()
        } catch (e: Exception) {
            emptyList()
        }
    }

}
