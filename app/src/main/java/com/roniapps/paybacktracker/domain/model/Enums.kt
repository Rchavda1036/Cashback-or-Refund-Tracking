package com.roniapps.paybacktracker.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class EntryType(val label: String) {
    CASHBACK("Cashback"),
    REFUND("Refund"),
    MONEY_LENT("Money Lent"),
    REWARD_VOUCHER("Reward / Voucher")
}

@Serializable
enum class EntryStatus(val label: String) {
    PENDING("Pending"),
    PROCESSING("Processing"),
    RECEIVED("Received"),
    PARTIALLY_RECEIVED("Partially Received"),
    DISPUTED("Disputed"),
    OVERDUE("Overdue"),
    EXPIRED_CLOSED("Expired / Closed");

    val isOpen: Boolean
        get() = this != RECEIVED && this != EXPIRED_CLOSED

    val isClosed: Boolean
        get() = this == RECEIVED || this == EXPIRED_CLOSED
}

@Serializable
enum class AccountType(val label: String) {
    BANK_ACCOUNT("Bank Account"),
    CARD("Card"),
    WALLET("Wallet"),
    UPI("UPI"),
    CASH("Cash")
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("Follow System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Serializable
enum class AccentColor(val label: String) {
    TEAL("Teal"),
    INDIGO("Indigo"),
    OCEAN("Ocean"),
    EMERALD("Emerald"),
    VIOLET("Violet"),
    AMBER("Amber"),
    ROSE("Rose"),
    MONO("Graphite")
}

enum class SortColumn(val label: String) {
    PLATFORM("Platform / Person"),
    ID("ID"),
    TYPE("Type"),
    STATUS("Status"),
    EXPECTED("Expected"),
    ACTUAL("Received"),
    VARIANCE("Variance"),
    ACCOUNT("Receive In"),
    CATEGORY("Category"),
    REFERENCE_ID("Ref / PNR"),
    SUPPORT_ID("Support ID"),
    ENTRY_DATE("Date"),
    DUE_DATE("Due Date"),
    RECEIVED_DATE("Received Date"),
    EXPIRY_DATE("Expiry Date")
}

enum class SortDirection {
    ASC, DESC;

    fun toggle(): SortDirection = if (this == ASC) DESC else ASC
}

enum class ViewMode {
    TABLE, CARD
}

enum class MatchConfidence(val label: String, val rank: Int) {
    HIGH("High", 3),
    MEDIUM("Medium", 2),
    LOW("Low", 1)
}
