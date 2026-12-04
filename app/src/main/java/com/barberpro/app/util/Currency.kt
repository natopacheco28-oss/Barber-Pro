package com.barberpro.app.util

import java.text.NumberFormat
import java.util.Locale

object CurrencyFmt {
    fun format(amount: Double, currency: String = "MXN"): String {
        val nf = NumberFormat.getCurrencyInstance(Locale("es", "MX"))
        nf.currency = java.util.Currency.getInstance(currency)
        return nf.format(amount)
    }
}