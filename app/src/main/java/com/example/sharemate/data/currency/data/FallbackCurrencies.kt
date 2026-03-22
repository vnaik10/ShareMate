package com.example.sharemate.data.currency.data

object FallbackCurrencies {
    val list = listOf(
        createCountry("United States", "US", "USD", "$", "https://flagcdn.com/w320/us.png"),
        createCountry("India", "IN", "INR", "₹", "https://flagcdn.com/w320/in.png"),
        createCountry("United Kingdom", "GB", "GBP", "£", "https://flagcdn.com/w320/gb.png"),
        createCountry("European Union", "EU", "EUR", "€", "https://flagcdn.com/w320/eu.png"),
        createCountry("Japan", "JP", "JPY", "¥", "https://flagcdn.com/w320/jp.png"),
        createCountry("Canada", "CA", "CAD", "$", "https://flagcdn.com/w320/ca.png"),
        createCountry("Australia", "AU", "AUD", "$", "https://flagcdn.com/w320/au.png"),
        createCountry("Switzerland", "CH", "CHF", "Fr", "https://flagcdn.com/w320/ch.png"),
        createCountry("China", "CN", "CNY", "¥", "https://flagcdn.com/w320/cn.png"),
        createCountry("Singapore", "SG", "SGD", "$", "https://flagcdn.com/w320/sg.png"),
        createCountry("United Arab Emirates", "AE", "AED", "dh", "https://flagcdn.com/w320/ae.png"),
        createCountry("Saudi Arabia", "SA", "SAR", "﷼", "https://flagcdn.com/w320/sa.png"),
        createCountry("Brazil", "BR", "BRL", "R$", "https://flagcdn.com/w320/br.png"),
        createCountry("Russia", "RU", "RUB", "₽", "https://flagcdn.com/w320/ru.png"),
        createCountry("South Korea", "KR", "KRW", "₩", "https://flagcdn.com/w320/kr.png"),
        createCountry("Mexico", "MX", "MXN", "$", "https://flagcdn.com/w320/mx.png"),
        createCountry("South Africa", "ZA", "ZAR", "R", "https://flagcdn.com/w320/za.png"),
        createCountry("Turkey", "TR", "TRY", "₺", "https://flagcdn.com/w320/tr.png"),
        createCountry("Thailand", "TH", "THB", "฿", "https://flagcdn.com/w320/th.png"),
        createCountry("Indonesia", "ID", "IDR", "Rp", "https://flagcdn.com/w320/id.png"),
        createCountry("Malaysia", "MY", "MYR", "RM", "https://flagcdn.com/w320/my.png"),
        createCountry("Vietnam", "VN", "VND", "₫", "https://flagcdn.com/w320/vn.png"),
        createCountry("Philippines", "PH", "PHP", "₱", "https://flagcdn.com/w320/ph.png"),
        createCountry("New Zealand", "NZ", "NZD", "$", "https://flagcdn.com/w320/nz.png"),
        createCountry("Sweden", "SE", "SEK", "kr", "https://flagcdn.com/w320/se.png"),
        createCountry("Norway", "NO", "NOK", "kr", "https://flagcdn.com/w320/no.png"),
        createCountry("Denmark", "DK", "DKK", "kr", "https://flagcdn.com/w320/dk.png"),
        createCountry("Poland", "PL", "PLN", "zł", "https://flagcdn.com/w320/pl.png"),
        createCountry("Pakistan", "PK", "PKR", "₨", "https://flagcdn.com/w320/pk.png"),
        createCountry("Bangladesh", "BD", "BDT", "৳", "https://flagcdn.com/w320/bd.png")
    )

    private fun createCountry(
        name: String,
        code: String,
        currencyCode: String,
        currencySymbol: String,
        flagUrl: String
    ): CountryResponseItem {
        return CountryResponseItem(
            countryCode = code,
            currencies = mapOf(currencyCode to CurrencyInfo(name = currencyCode, symbol = currencySymbol)),
            flags = Flags(png = flagUrl, svg = "", alt = null),
            name = Name(common = name, official = name)
        )
    }
}
