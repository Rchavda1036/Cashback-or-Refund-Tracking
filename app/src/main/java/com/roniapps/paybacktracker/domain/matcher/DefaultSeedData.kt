package com.roniapps.paybacktracker.domain.matcher

import com.roniapps.paybacktracker.domain.model.CategoryItem
import com.roniapps.paybacktracker.domain.model.PlatformSuggestion

object DefaultSeedData {

    val defaultCategories: List<CategoryItem> = listOf(
        "Travel",
        "Shopping",
        "Food",
        "Bills",
        "Electronics",
        "Personal"
    ).map { CategoryItem(name = it, isCustom = false) }

    val defaultPlatforms: List<PlatformSuggestion> = buildList {
        // Rail & Travel
        listOf(
            "RailOne", "IRCTC", "redBus", "AbhiBus", "MakeMyTrip", "Goibibo",
            "Cleartrip", "Ixigo", "OYO", "Airbnb", "Agoda", "Uber",
            "Ola", "Rapido", "IndiGo", "Air India"
        ).forEach { add(PlatformSuggestion(name = it, groupName = "Rail & Travel", isCustom = false)) }

        // Shopping
        listOf(
            "Amazon", "Flipkart", "Myntra", "Ajio", "Meesho", "Nykaa",
            "Tata Cliq", "Croma", "Reliance Digital", "Apple", "Samsung"
        ).forEach { add(PlatformSuggestion(name = it, groupName = "Shopping", isCustom = false)) }

        // Food & Grocery
        listOf(
            "Swiggy", "Zomato", "Blinkit", "Zepto", "Instamart",
            "BigBasket", "JioMart", "Domino's"
        ).forEach { add(PlatformSuggestion(name = it, groupName = "Food & Grocery", isCustom = false)) }

        // Payments & Cashback
        listOf(
            "PhonePe", "Google Pay", "Paytm", "CRED", "CashKaro",
            "HDFC SmartBuy", "Amazon Pay", "BHIM"
        ).forEach { add(PlatformSuggestion(name = it, groupName = "Payments & Cashback", isCustom = false)) }
    }
}
