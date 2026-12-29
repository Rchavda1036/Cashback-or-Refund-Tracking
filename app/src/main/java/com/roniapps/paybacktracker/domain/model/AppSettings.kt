package com.roniapps.paybacktracker.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class AppSettings(
    val showFinancialAccounts: Boolean = true,
    val showPersonalLending: Boolean = true,
    val showReferenceId: Boolean = true,
    val showSupportId: Boolean = false,
    val showAttachments: Boolean = true,
    val showExpiryDate: Boolean = false,
    val smsAutoCheckEnabled: Boolean = false,
    val smsCheckOnResume: Boolean = false,
    val contactsPickerEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val currencySymbol: String = "₹",
    val currencyCode: String = "INR",
    val appLockEnabled: Boolean = false,
    val preferredViewMode: String = "TABLE"
)

object SupportedCurrencies {
    val all: List<CurrencyOption> = listOf(
        CurrencyOption("INR", "₹", "Indian Rupee (₹)"),
        CurrencyOption("USD", "$", "US Dollar ($)"),
        CurrencyOption("EUR", "€", "Euro (€)"),
        CurrencyOption("GBP", "£", "British Pound (£)"),
        CurrencyOption("JPY", "¥", "Japanese Yen (¥)"),
        CurrencyOption("AED", "AED", "UAE Dirham (AED)"),
        CurrencyOption("SGD", "S$", "Singapore Dollar (S$)"),
        CurrencyOption("AUD", "A$", "Australian Dollar (A$)"),
        CurrencyOption("CAD", "C$", "Canadian Dollar (C$)")
    )
}
