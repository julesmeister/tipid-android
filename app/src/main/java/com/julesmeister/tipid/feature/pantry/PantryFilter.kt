package com.julesmeister.tipid.feature.pantry

enum class PantryFilter(
    val displayName: String
) {
    ALL("All"),
    EXPIRING("Expiring"),
    FROZEN("Frozen")
}