package com.julesmeister.tipid.feature.grocery

enum class GroceryFilter(
    val displayName: String
) {
    ALL("All"),
    REMAINING("Remaining"),
    PURCHASED("Purchased")
}