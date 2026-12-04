package com.example.data.model

/** Reference pricing metadata. Values are USD per one million tokens when present. */
data class AiModelPricing(
    val inputUsdPerMillion: Double? = null,
    val outputUsdPerMillion: Double? = null,
    val sourceAvailable: Boolean = false
) {
    val status: Status
        get() = when {
            !sourceAvailable || inputUsdPerMillion == null || outputUsdPerMillion == null -> Status.UNKNOWN
            inputUsdPerMillion == 0.0 && outputUsdPerMillion == 0.0 -> Status.FREE
            else -> Status.PAID
        }

    enum class Status { FREE, PAID, UNKNOWN }

    fun displayPrice(): String {
        if (status != Status.PAID) return ""
        return "إدخال ${format(inputUsdPerMillion!!)}$ · إخراج ${format(outputUsdPerMillion!!)}$ / 1M"
    }

    private fun format(value: Double): String =
        java.text.DecimalFormat("0.####", java.text.DecimalFormatSymbols(java.util.Locale.US)).format(value)
}
