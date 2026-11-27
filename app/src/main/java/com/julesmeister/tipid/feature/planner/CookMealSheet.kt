package com.julesmeister.tipid.feature.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.feature.home.PantryRecipeIngredient
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidPrimaryButton

data class CookingIngredientEditor(
    val ingredient: PantryRecipeIngredient,
    val quantityText: String,
    val availableQuantity: Double,
    val error: String? = null
)

data class CookMealEditor(
    val mealId: String,
    val recipeId: String,
    val recipeName: String,
    val servings: Int,
    val ingredients: List<CookingIngredientEditor>,
    val isSaving: Boolean = false,
    val error: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CookMealSheet(
    editor: CookMealEditor,
    onQuantityChange: (
        String,
        String
    ) -> Unit,
    onComplete: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState =
            rememberModalBottomSheetState(
                skipPartiallyExpanded = true
            ),
        containerColor =
            MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(
                    rememberScrollState()
                )
                .padding(
                    horizontal = 20.dp,
                    vertical = 12.dp
                ),
            verticalArrangement =
                Arrangement.spacedBy(14.dp)
        ) {
            TipidEyebrow(text = "Cook meal")

            Text(
                text = editor.recipeName,
                style =
                    MaterialTheme.typography
                        .headlineSmall
            )

            Text(
                text =
                    "${editor.servings} servings",
                style =
                    MaterialTheme.typography
                        .bodySmall,
                color =
                    MaterialTheme.colorScheme
                        .onSurfaceVariant
            )

            editor.ingredients.forEach { row ->
                OutlinedTextField(
                    value = row.quantityText,
                    onValueChange = {
                        onQuantityChange(
                            row.ingredient
                                .productKey,
                            it
                        )
                    },
                    modifier =
                        Modifier.fillMaxWidth(),
                    label = {
                        Text(
                            row.ingredient
                                .displayName
                        )
                    },
                    suffix = {
                        Text(
                            row.ingredient.unit
                                .abbreviation
                        )
                    },
                    supportingText = {
                        Text(
                            row.error
                                ?: (
                                    "Available: " +
                                        formatCookingQuantity(
                                            row.availableQuantity
                                        ) +
                                        " " +
                                        row.ingredient.unit
                                            .abbreviation
                                    )
                        )
                    },
                    isError =
                        row.error != null
                )
            }

            editor.error?.let {
                Text(
                    text = it,
                    style =
                        MaterialTheme.typography
                            .bodySmall,
                    color =
                        MaterialTheme.colorScheme
                            .error
                )
            }

            TipidPrimaryButton(
                text =
                    if (editor.isSaving) {
                        "Completing..."
                    } else {
                        "Complete cooking"
                    },
                onClick = onComplete
            )
        }
    }
}

internal fun formatCookingQuantity(
    value: Double
): String =
    if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        java.math.BigDecimal.valueOf(value)
            .stripTrailingZeros()
            .toPlainString()
    }
