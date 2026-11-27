package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.PantryUnit

/**
 * Typed development catalog used until the GraphQL recipe contract is live.
 *
 * Unlike Community demo cards, every ingredient has a stable normalized key,
 * numeric quantity and PantryUnit. The matching engine can therefore be kept
 * when this catalog is replaced by backend recipes.
 */
object DevelopmentRecipeCatalog {

    val recipes: List<PantryRecipe> =
        listOf(
            PantryRecipe(
                id = "chicken-adobo",
                name = "Chicken adobo",
                category = "Weeknight favorite",
                servings = 4,
                artworkSeed = 31,
                ingredients = listOf(
                    ingredient(
                        key = "chicken",
                        name = "Chicken",
                        quantity = 750.0,
                        unit = PantryUnit.GRAM
                    ),
                    ingredient(
                        key = "soy sauce",
                        name = "Soy sauce",
                        quantity = 80.0,
                        unit = PantryUnit.MILLILITER
                    ),
                    ingredient(
                        key = "vinegar",
                        name = "Vinegar",
                        quantity = 60.0,
                        unit = PantryUnit.MILLILITER
                    ),
                    ingredient(
                        key = "garlic",
                        name = "Garlic",
                        quantity = 6.0,
                        unit = PantryUnit.PIECE
                    ),
                    ingredient(
                        key = "bay leaves",
                        name = "Bay leaves",
                        quantity = 3.0,
                        unit = PantryUnit.PIECE,
                        optional = true
                    )
                ),
                steps = listOf(
                    "Brown the chicken lightly in a wide pan.",
                    "Add garlic, soy sauce, vinegar and bay leaves.",
                    "Simmer until the chicken is tender.",
                    "Reduce the sauce until glossy."
                )
            ),
            PantryRecipe(
                id = "tomato-egg-omelette",
                name = "Tomato egg omelette",
                category = "Quick breakfast",
                servings = 2,
                artworkSeed = 79,
                ingredients = listOf(
                    ingredient(
                        key = "eggs",
                        name = "Eggs",
                        quantity = 4.0,
                        unit = PantryUnit.PIECE
                    ),
                    ingredient(
                        key = "tomatoes",
                        name = "Tomatoes",
                        quantity = 2.0,
                        unit = PantryUnit.PIECE
                    ),
                    ingredient(
                        key = "onion",
                        name = "Onion",
                        quantity = 0.5,
                        unit = PantryUnit.PIECE
                    ),
                    ingredient(
                        key = "cooking oil",
                        name = "Cooking oil",
                        quantity = 15.0,
                        unit = PantryUnit.MILLILITER
                    )
                ),
                steps = listOf(
                    "Whisk the eggs with a pinch of salt.",
                    "Soften the onion and tomatoes.",
                    "Pour in the eggs and cook over medium heat.",
                    "Fold when the center is almost set."
                )
            ),
            PantryRecipe(
                id = "garlic-fried-rice",
                name = "Garlic fried rice",
                category = "Pantry staple",
                servings = 3,
                artworkSeed = 97,
                ingredients = listOf(
                    ingredient(
                        key = "rice",
                        name = "Rice",
                        quantity = 500.0,
                        unit = PantryUnit.GRAM
                    ),
                    ingredient(
                        key = "garlic",
                        name = "Garlic",
                        quantity = 5.0,
                        unit = PantryUnit.PIECE
                    ),
                    ingredient(
                        key = "cooking oil",
                        name = "Cooking oil",
                        quantity = 30.0,
                        unit = PantryUnit.MILLILITER
                    ),
                    ingredient(
                        key = "eggs",
                        name = "Eggs",
                        quantity = 2.0,
                        unit = PantryUnit.PIECE,
                        optional = true
                    )
                ),
                steps = listOf(
                    "Break up cold cooked rice.",
                    "Toast garlic slowly in cooking oil.",
                    "Add rice and toss until hot.",
                    "Season and serve immediately."
                )
            ),
            PantryRecipe(
                id = "vegetable-stir-fry",
                name = "Vegetable stir-fry",
                category = "Use-it-up meal",
                servings = 3,
                artworkSeed = 63,
                ingredients = listOf(
                    ingredient(
                        key = "carrots",
                        name = "Carrots",
                        quantity = 2.0,
                        unit = PantryUnit.PIECE
                    ),
                    ingredient(
                        key = "cabbage",
                        name = "Cabbage",
                        quantity = 500.0,
                        unit = PantryUnit.GRAM
                    ),
                    ingredient(
                        key = "bell pepper",
                        name = "Bell pepper",
                        quantity = 1.0,
                        unit = PantryUnit.PIECE
                    ),
                    ingredient(
                        key = "garlic",
                        name = "Garlic",
                        quantity = 4.0,
                        unit = PantryUnit.PIECE
                    ),
                    ingredient(
                        key = "soy sauce",
                        name = "Soy sauce",
                        quantity = 30.0,
                        unit = PantryUnit.MILLILITER
                    )
                ),
                steps = listOf(
                    "Slice the vegetables into similar sizes.",
                    "Cook garlic briefly in a hot pan.",
                    "Add firm vegetables before tender vegetables.",
                    "Season and toss until crisp-tender."
                )
            ),
            PantryRecipe(
                id = "chicken-tinola",
                name = "Chicken tinola",
                category = "Comfort meal",
                servings = 4,
                artworkSeed = 113,
                ingredients = listOf(
                    ingredient(
                        key = "chicken",
                        name = "Chicken",
                        quantity = 750.0,
                        unit = PantryUnit.GRAM
                    ),
                    ingredient(
                        key = "ginger",
                        name = "Ginger",
                        quantity = 40.0,
                        unit = PantryUnit.GRAM
                    ),
                    ingredient(
                        key = "green papaya",
                        name = "Green papaya",
                        quantity = 500.0,
                        unit = PantryUnit.GRAM
                    ),
                    ingredient(
                        key = "garlic",
                        name = "Garlic",
                        quantity = 4.0,
                        unit = PantryUnit.PIECE
                    ),
                    ingredient(
                        key = "onion",
                        name = "Onion",
                        quantity = 1.0,
                        unit = PantryUnit.PIECE
                    )
                ),
                steps = listOf(
                    "Sauté ginger, garlic and onion.",
                    "Add chicken and cook until lightly browned.",
                    "Add water and simmer until tender.",
                    "Add papaya and cook until soft."
                )
            )
        )

    private fun ingredient(
        key: String,
        name: String,
        quantity: Double,
        unit: PantryUnit,
        optional: Boolean = false
    ): PantryRecipeIngredient =
        PantryRecipeIngredient(
            productKey = key,
            displayName = name,
            quantity = quantity,
            unit = unit,
            optional = optional
        )
}
