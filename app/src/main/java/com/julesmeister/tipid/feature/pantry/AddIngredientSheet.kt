package com.julesmeister.tipid.feature.pantry

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.DiscoverLogic
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.theme.TipidThemeTokens
import java.math.BigDecimal
import java.time.LocalDate

/**
 * Create and update share one form. Pass [initial] to edit an existing item;
 * its current expiry date is kept unless a new expiry option is chosen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddIngredientSheet(
    today: LocalDate,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (String, Double, PantryUnit, PantryCategory, LocalDate?, Boolean) -> Unit,
    initial: PantryItem? = null
) {
    val spacing = TipidThemeTokens.spacing
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initial != null
    val keptExpiry = initial?.expiryDate

    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var quantityText by rememberSaveable {
        mutableStateOf(initial?.let { editableQuantity(it.quantity) } ?: "1")
    }
    var unit by rememberSaveable { mutableStateOf(initial?.unit ?: PantryUnit.entries.first()) }
    var category by rememberSaveable {
        mutableStateOf(
            initial?.category
                ?: PantryCategory.entries.firstOrNull { it.name == "OTHER" }
                ?: PantryCategory.entries.first()
        )
    }
    var expiry by rememberSaveable {
        mutableStateOf<ExpiryOption?>(if (keptExpiry != null) null else ExpiryOption.NONE)
    }
    var frozen by rememberSaveable { mutableStateOf(initial?.isFrozen ?: false) }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    val step = PantryFormLogic.stepFor(unit.name)
    val expiryOptions: List<ExpiryOption?> =
        if (keptExpiry != null) listOf<ExpiryOption?>(null) + ExpiryOption.entries else ExpiryOption.entries

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        dragHandle = { SheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.large),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    TipidEyebrow(text = "Pantry")
                    Text(
                        text = if (isEditing) "Edit ingredient" else "New ingredient",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }

            PantrySoftField(
                value = name,
                onValueChange = {
                    name = it
                    localError = null
                },
                label = "Ingredient",
                placeholder = "e.g. Tomatoes",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                )
            )

            PantryQuantityStepper(
                value = quantityText,
                onValueChange = {
                    quantityText = PantryFormLogic.sanitizeQuantityInput(it)
                    localError = null
                },
                unitLabel = DiscoverLogic.formatUnit(unit.name),
                onDecrement = {
                    quantityText = PantryFormLogic.adjust(quantityText, -step)
                    localError = null
                },
                onIncrement = {
                    quantityText = PantryFormLogic.adjust(quantityText, step)
                    localError = null
                }
            )

            PantryOptionGroup(
                title = "Unit",
                options = PantryUnit.entries,
                selected = unit,
                label = { DiscoverLogic.formatUnit(it.name) },
                onSelect = { unit = it }
            )

            PantryOptionGroup(
                title = "Category",
                options = PantryCategory.entries,
                selected = category,
                label = { it.displayName },
                onSelect = { category = it }
            )

            PantryOptionGroup<ExpiryOption?>(
                title = "Expires in",
                options = expiryOptions,
                selected = expiry,
                label = { option ->
                    option?.label ?: ("Keep " + PantryLogic.formatDate(keptExpiry ?: today))
                },
                onSelect = { expiry = it }
            )

            FrozenInlineToggle(
                checked = frozen,
                onCheckedChange = { frozen = it }
            )

            (localError ?: errorMessage)?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            TipidPrimaryButton(
                text = if (isEditing) "Save changes" else "Add to pantry",
                onClick = {
                    val quantity = PantryLogic.parseQuantity(quantityText)
                    val option = expiry
                    val resolvedExpiry =
                        if (option == null) keptExpiry else PantryLogic.expiryDate(today, option)
                    when {
                        name.isBlank() -> localError = "Enter an ingredient name."
                        quantity == null -> localError = "Enter a quantity greater than zero."
                        else -> onSave(name.trim(), quantity, unit, category, resolvedExpiry, frozen)
                    }
                }
            )
        }
    }
}

private fun editableQuantity(value: Double): String =
    if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
    }

@Composable
private fun SheetHandle() {
    Box(
        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outline)
        )
    }
}
