package com.julesmeister.tipid.domain.model

enum class PantryCategory(
    val displayName: String
) {
    PROTEIN("Protein"),
    GRAIN("Grain"),
    VEGETABLE("Vegetable"),
    FRUIT("Fruit"),
    DAIRY("Dairy"),
    SPICE("Spice"),
    CONDIMENT("Condiment"),
    CANNED_GOODS("Canned goods"),
    FROZEN("Frozen"),
    OTHER("Other")
}