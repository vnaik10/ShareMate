package com.example.sharemate.data.currency.api

import com.example.sharemate.data.currency.data.CountryResponse
import retrofit2.http.GET

interface CountriesApiService {

    @GET("independent?status=true&fields=name,flags,cca2,currencies")
    suspend fun getAllCountries() : CountryResponse
}