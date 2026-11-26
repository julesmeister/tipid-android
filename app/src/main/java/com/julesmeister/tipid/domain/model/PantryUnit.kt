package com.julesmeister.tipid.domain.model

enum class PantryUnit(
    val displayName: String,
    val abbreviation: String
) {
    PIECE(
        displayName = "Piece",
        abbreviation = "pcs"
    ),
    GRAM(
        displayName = "Gram",
        abbreviation = "g"
    ),
    KILOGRAM(
        displayName = "Kilogram",
        abbreviation = "kg"
    ),
    MILLILITER(
        displayName = "Milliliter",
        abbreviation = "ml"
    ),
    LITER(
        displayName = "Liter",
        abbreviation = "L"
    ),
    PACK(
        displayName = "Pack",
        abbreviation = "pack"
    ),
    CAN(
        displayName = "Can",
        abbreviation = "can"
    ),
    BOTTLE(
        displayName = "Bottle",
        abbreviation = "bottle"
    )
}