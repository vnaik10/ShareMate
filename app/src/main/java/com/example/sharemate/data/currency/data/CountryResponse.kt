package com.example.sharemate.data.currency.data

import com.google.gson.annotations.SerializedName

typealias CountryResponse = List<CountryResponseItem>

data class CountryResponseItem(
    @SerializedName("cca2") val countryCode: String,
    @SerializedName("currencies") val currencies: Map<String, CurrencyInfo>?,
    @SerializedName("flags") val flags: Flags,
    @SerializedName("name") val name: Name
)

data class CurrencyInfo(
    @SerializedName("name") val name: String,
    @SerializedName("symbol") val symbol: String
)

data class Flags(
    @SerializedName("png") val png: String,
    @SerializedName("svg") val svg: String,
    @SerializedName("alt") val alt: String?
)

data class Name(
    @SerializedName("common") val common: String,
    @SerializedName("official") val official: String,

)

