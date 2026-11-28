package com.julesmeister.tipid.feature.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.feature.home.PantryRecipeIngredient
import com.julesmeister.tipid.ui.components.TipidListDot
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidSheetHandle
import com.julesmeister.tipid.ui.components.TipidSheetTitle
import com.julesmeister.tipid.ui.components.TipidSummaryStrip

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
    onQuantityChange: (String, String) -> Unit,
    onComplete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val saving by rememberUpdatedState(editor.isSaving)
    val shortCount = editor.ingredients.count { cookingIsShort(it) }
    val count = editor.ingredients.size

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { next -> next != SheetValue.Hidden || !saving }
        ),
        containerColor = colors.background,
        tonalElevation = 0.dp,
        dragHandle = { TipidSheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TipidSheetTitle(
                eyebrow = "Cook meal",
                title = editor.recipeName,
                actionLabel = "Cancel",
                onAction = onDismiss,
                actionEnabled = !editor.isSaving
            )

            TipidSummaryStrip(
                metrics = listOf(
                    editor.servings.toString() to (if (editor.servings == 1) "serving" else "servings"),
                    count.toString() to (if (count == 1) "ingredient" else "ingredients"),
                    shortCount.toString() to "short"
                )
            )

            TipidListGroup(
                title = "Ingredients used",
                count = count,
                footer = "Adjust what you really used. Your Pantry is reduced when you complete cooking."
            ) {
                editor.ingredients.forEachIndexed { index, row ->
                    CookingIngredientRow(
                        row = row,
                        enabled = !editor.isSaving,
                        showDivider = index < editor.ingredients.lastIndex,
                        onQuantityChange = { onQuantityChange(row.ingredient.productKey, it) }
                    )
                }
            }

            if (shortCount > 0) {
                Text(
                    text = "$shortCount ingredient(s) use more than your Pantry has. " +
                        "Adjust them to match what you really used.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onTertiaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(colors.tertiaryContainer)
                        .padding(12.dp)
                )
            }

            editor.error?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onErrorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(colors.errorContainer)
                        .padding(12.dp)
                )
            }

            TipidPrimaryButton(
                text = if (editor.isSaving) "Completing..." else "Complete cooking",
                onClick = onComplete,
                enabled = !editor.isSaving
            )
        }
    }
}

@Composable
private fun CookingIngredientRow(
    row: CookingIngredientEditor,
    enabled: Boolean,
    showDivider: Boolean,
    onQuantityChange: (String) -> Unit
) {
    val unit = row.ingredient.unit.abbreviation
    val short = cookingIsShort(row)
    val bad = row.error != null || short
    val tone = if (bad) TipidListTone.Critical else TipidListTone.Positive
    val available = formatCookingQuantity(row.availableQuantity) + " " + unit
    TipidListItem(
        title = row.ingredient.displayName,
        overline = if (row.ingredient.optional) "Optional" else null,
        supporting = row.error ?: (if (short) "Only $available in Pantry" else "Available: $available"),
        accent = if (bad) TipidListTone.Critical else null,
        leading = { TipidListDot(tone = tone) },
        trailing = {
            CookingQuantityField(
                value = row.quantityText,
                unit = unit,
                enabled = enabled,
                isError = bad,
                onValueChange = onQuantityChange
            )
        },
        showDivider = showDivider
    )
}

@Composable
private fun CookingQuantityField(
    value: String,
    unit: String,
    enabled: Boolean,
    isError: Boolean,
    onValueChange: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .width(108.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(if (isError) colors.errorContainer else colors.surfaceContainer)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = MaterialTheme.typography.titleSmall.copy(
                color = colors.onSurface,
                textAlign = TextAlign.End
            ),
            cursorBrush = SolidColor(colors.onBackground),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = unit,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
            maxLines = 1
        )
    }
}

private fun cookingIsShort(row: CookingIngredientEditor): Boolean {
    val used = row.quantityText.trim().replace(",", ".").toDoubleOrNull() ?: return false
    return used > row.availableQuantity + 0.0001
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
