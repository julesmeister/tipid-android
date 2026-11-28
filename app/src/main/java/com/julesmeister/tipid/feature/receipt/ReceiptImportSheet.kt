package com.julesmeister.tipid.feature.receipt
import com.julesmeister.tipid.ui.components.TipidSwitch
import com.julesmeister.tipid.ui.components.TipidSummaryStrip
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidListBadge
import java.math.BigDecimal
import androidx.compose.ui.draw.rotate
import androidx.compose.animation.core.animateFloatAsState

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.pantry.PantryDatePickerSheet
import com.julesmeister.tipid.feature.pantry.PantryLogic
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.icons.TipidIcons
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptImportSheet(
    onDismiss: () -> Unit,
    onImported: (Int) -> Unit,
    onCamera: (() -> Unit)? = null,
    viewModel: ReceiptImportViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val saving by rememberUpdatedState(state.isSaving)
    var showPurchaseDatePicker by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { next -> next != SheetValue.Hidden || !saving }
    )
    val close: () -> Unit = {
        if (!saving) {
            viewModel.reset()
            onDismiss()
        }
    }

    LaunchedEffect(state.importedCount) {
        state.importedCount?.let { count ->
            viewModel.reset()
            onImported(count)
        }
    }

    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline)
                )
            }
        }
    ) {
        AnimatedContent(
            targetState = state.step,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                (slideInHorizontally(tween(260)) { width -> if (forward) width / 8 else -width / 8 } +
                    fadeIn(tween(220, delayMillis = 60))) togetherWith fadeOut(tween(120))
            },
            label = "receiptStep"
        ) { step ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SheetHeader(
                    step = step,
                    enabled = !state.isSaving,
                    onBack = viewModel::back,
                    onClose = close
                )

                when (step) {
                    ReceiptImportStep.CHOOSE -> ChooseStep(onPaste = viewModel::choosePaste, onCamera = onCamera, onManual = viewModel::chooseManual)
                    ReceiptImportStep.PASTE -> PasteStep(state = state, viewModel = viewModel)
                    ReceiptImportStep.REVIEW -> ReviewStep(
                        state = state,
                        viewModel = viewModel,
                        onEditPurchaseDate = {
                            showPurchaseDatePicker = true
                        }
                    )
                }
            }
        }
    }

    if (showPurchaseDatePicker && state.step == ReceiptImportStep.REVIEW) {
        PantryDatePickerSheet(
            title = "When was this purchased?",
            initial = state.purchaseDate ?: state.draft?.date,
            today = LocalDate.now(),
            latest = LocalDate.now(),
            onDismiss = {
                showPurchaseDatePicker = false
            },
            onConfirm = { selectedDate ->
                viewModel.setPurchaseDate(selectedDate)
                showPurchaseDatePicker = false
            }
        )
    }
}

@Composable
private fun SheetHeader(
    step: ReceiptImportStep,
    enabled: Boolean,
    onBack: () -> Unit,
    onClose: () -> Unit
) {
    val title = when (step) {
        ReceiptImportStep.CHOOSE -> "Add a purchase"
        ReceiptImportStep.PASTE -> "Read it your way"
        ReceiptImportStep.REVIEW -> "Review purchase"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                TipidEyebrow(text = "Receipt")
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (step != ReceiptImportStep.CHOOSE) {
                TextButton(onClick = onBack, enabled = enabled) { Text("Back") }
            } else {
                TextButton(onClick = onClose, enabled = enabled) { Text("Cancel") }
            }
        }
        StepDots(current = step.ordinal, total = ReceiptImportStep.entries.size)
    }
}

@Composable
private fun StepDots(current: Int, total: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(total) { index ->
            val width by animateDpAsState(
                targetValue = if (index == current) 22.dp else 6.dp,
                animationSpec = tween(240),
                label = "receiptStepDot"
            )
            val color by animateColorAsState(
                targetValue = if (index <= current) MaterialTheme.colorScheme.onBackground
                else MaterialTheme.colorScheme.outlineVariant,
                animationSpec = tween(240),
                label = "receiptStepDotColor"
            )
            Box(
                modifier = Modifier
                    .width(width)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun ChooseStep(onPaste: () -> Unit, onCamera: (() -> Unit)? = null, onManual: (() -> Unit)? = null) {
    Text(
        text = "Choose how Tipid should read your receipt. Nothing reaches your pantry until you review it.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    OptionCard(
        icon = TipidIcons.Receipt,
        title = "Scan with camera",
        subtitle = "Take a photo, then review it",
        enabled = onCamera != null,
        onClick = { onCamera?.invoke() }
    )

    OptionCard(
        icon = TipidIcons.Add,
        title = "Paste an AI summary",
        subtitle = "Let any AI app read the photo, or type it yourself",
        enabled = true,
        onClick = onPaste
    )

    OptionCard(
        icon = TipidIcons.Pantry,
        title = "Enter manually",
        subtitle = "Type the store, items, and prices yourself",
        enabled = onManual != null,
        onClick = { onManual?.invoke() }
    )
}

@Composable
private fun OptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (enabled) colors.onBackground else colors.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) colors.background else colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (enabled) colors.onSurface else colors.onSurfaceVariant
                )
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            if (enabled) {
                Icon(
                    imageVector = TipidIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.outline,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Pill(text = "Soon", enabled = false, onClick = null)
            }
        }
    }
}

@Composable
private fun PasteStep(state: ReceiptImportUiState, viewModel: ReceiptImportViewModel) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    var showFormat by rememberSaveable { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            InstructionRow(number = 1, title = "Copy the Tipid prompt", body = "It tells the AI exactly how to write your receipt.") {
                Pill(
                    text = if (copied) "Copied" else "Copy",
                    enabled = true,
                    emphasized = !copied,
                    onClick = {
                        context.getSystemService(ClipboardManager::class.java)?.let { clipboard ->
                            clipboard.setPrimaryClip(ClipData.newPlainText("Tipid receipt prompt", ReceiptTextFormat.prompt()))
                            copied = true
                        }
                    }
                )
            }
            InstructionRow(number = 2, title = "Attach your receipt photo", body = "Paste the prompt into any AI chat together with the picture.") {}
            InstructionRow(number = 3, title = "Paste the answer below", body = "Or type the receipt yourself in the same format.") {}
        }
    }

    Text(
        text = "Cover personal or payment details before sharing a photo with another app.",
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { showFormat = !showFormat }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TipidEyebrow(text = "Accepted format", modifier = Modifier.weight(1f))
        Text(
            text = if (showFormat) "Hide" else "Show",
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurfaceVariant
        )
    }

    AnimatedVisibility(
        visible = showFormat,
        enter = fadeIn(tween(200)) + expandVertically(tween(240)),
        exit = fadeOut(tween(120)) + shrinkVertically(tween(200))
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectionContainer {
                Text(
                    text = ReceiptTextFormat.example(),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = colors.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(colors.surfaceContainer)
                        .padding(12.dp)
                )
            }
            Text(
                text = "Columns: name | quantity | unit | price | category | estimated shelf life in days\n" +
                    "Units: ${ReceiptTextFormat.unitNames()}\n" +
                    "Categories: ${ReceiptTextFormat.categoryNames()}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.surfaceContainer)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TipidEyebrow(text = "Receipt text", modifier = Modifier.weight(1f))
            if (state.rawText.isNotEmpty()) {
                Text(
                    text = "${state.rawText.lines().count { it.contains('|') }} item lines",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
        BasicTextField(
            value = state.rawText,
            onValueChange = {
                notice = null
                viewModel.updateRawText(it)
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 150.dp),
            textStyle = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                color = colors.onSurface
            ),
            cursorBrush = SolidColor(colors.onBackground),
            decorationBox = { inner ->
                Box {
                    if (state.rawText.isEmpty()) {
                        Text(
                            text = "TIPID RECEIPT v1\nSTORE: ...\nITEMS:\nEggs | 12 | PIECE | 126.00 | PROTEIN |",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = colors.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                    inner()
                }
            }
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill(
            text = "Paste clipboard",
            enabled = true,
            onClick = {
                val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip
                val text = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).text?.toString() else null
                if (text.isNullOrBlank()) {
                    notice = "No plain text on the clipboard."
                } else {
                    notice = null
                    viewModel.updateRawText(text)
                }
            }
        )
        Pill(
            text = "Try example",
            enabled = true,
            onClick = {
                notice = null
                viewModel.updateRawText(ReceiptTextFormat.example())
            }
        )
        if (state.rawText.isNotEmpty()) {
            Pill(
                text = "Clear",
                enabled = true,
                onClick = {
                    notice = null
                    viewModel.updateRawText("")
                }
            )
        }
    }

    notice?.let {
        Text(text = it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }

    AnimatedVisibility(
        visible = state.issues.isNotEmpty(),
        enter = fadeIn(tween(200)) + expandVertically(tween(240)),
        exit = fadeOut(tween(120)) + shrinkVertically(tween(200))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(colors.errorContainer)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            state.issues.forEach { issue ->
                val prefix = if (issue.line > 0) "Line ${issue.line}: " else ""
                Text(
                    text = prefix + issue.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onErrorContainer
                )
            }
        }
    }

    TipidPrimaryButton(
        text = "Read receipt",
        onClick = viewModel::parse,
        enabled = state.rawText.isNotBlank()
    )
}

@Composable
private fun InstructionRow(
    number: Int,
    title: String,
    body: String,
    action: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(text = body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        action()
    }
}

@Composable
private fun ReviewStep(
    state: ReceiptImportUiState,
    viewModel: ReceiptImportViewModel,
    onEditPurchaseDate: () -> Unit
) {
    val draft = state.draft ?: return
    val colors = MaterialTheme.colorScheme
    val today = LocalDate.now()
    val purchaseDate = state.purchaseDate ?: draft.date ?: today
    val dateFormat = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US) }
    val enabled = !state.isSaving && state.importedCount == null
    val pricedSum = state.items.mapNotNull { it.price }.fold(BigDecimal.ZERO) { sum, value -> sum + value }
    val pantryCount = state.items.count { it.includeInPantry }
    val missingPrices = state.items.count { it.price == null }
    var storeText by remember(state.isManual, state.rawText) { mutableStateOf(draft.store.orEmpty()) }
    var totalText by remember(state.isManual, state.rawText) {
        mutableStateOf(draft.declaredTotal?.toPlainString().orEmpty())
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SoftInput(
                    value = storeText,
                    onValueChange = {
                        storeText = it
                        viewModel.updateStore(it)
                    },
                    label = "Store",
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                )
                SoftInput(
                    value = totalText,
                    onValueChange = {
                        totalText = it
                        viewModel.updateTotal(it)
                    },
                    label = "Receipt total",
                    enabled = enabled,
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.width(118.dp)
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onEditPurchaseDate),
                shape = MaterialTheme.shapes.medium,
                color = colors.surfaceContainer
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        TipidEyebrow(text = "Purchased")
                        Text(
                            text = purchaseDate.format(dateFormat),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface
                        )
                        Text(
                            text = when {
                                state.isManual -> "Applies to every item on this purchase"
                                draft.date != null -> "From receipt \u00B7 applies to every item"
                                else -> "Not found on receipt \u00B7 defaults to today"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Change",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (enabled) colors.onSurface else colors.onSurfaceVariant
                    )
                }
            }
        }
    }

    TipidSummaryStrip(
        metrics = listOf(
            state.items.size.toString() to if (state.items.size == 1) "item" else "items",
            pantryCount.toString() to "to pantry",
            ReceiptTextFormat.formatMoney(draft.currency, pricedSum) to "priced"
        )
    )

    val declared = draft.declaredTotal
    if (declared != null && missingPrices == 0 && state.items.isNotEmpty() &&
        (pricedSum - declared).abs() > BigDecimal("0.01")
    ) {
        Text(
            text = "Items add up to ${ReceiptTextFormat.formatMoney(draft.currency, pricedSum)}, " +
                "but the receipt total is ${ReceiptTextFormat.formatMoney(draft.currency, declared)}.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onTertiaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(colors.tertiaryContainer)
                .padding(12.dp)
        )
    }

    state.warnings.forEach { warning ->
        Text(
            text = warning,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onTertiaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(colors.tertiaryContainer)
                .padding(12.dp)
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TipidEyebrow(text = "Items", modifier = Modifier.weight(1f))
        if (missingPrices > 0) {
            TipidListBadge(text = "$missingPrices without price", tone = TipidListTone.Warning)
        }
    }

    Column(
        modifier = Modifier.animateContentSize(tween(220)),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        state.items.forEach { item ->
            key(item.key) {
                ReviewItemCard(
                    item = item,
                    currency = draft.currency,
                    purchaseDate = purchaseDate,
                    enabled = enabled,
                    viewModel = viewModel
                )
            }
        }
    }

    OutlinedButton(
        onClick = viewModel::addItem,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("+ Add another item")
    }

    Text(
        text = "Switch an item off to keep it on the purchase record without adding it to Pantry. " +
            "Estimated expiry is the purchase date plus the shelf life you choose.",
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant
    )

    state.saveError?.let { message ->
        Text(text = message, style = MaterialTheme.typography.bodySmall, color = colors.error)
    }

    TipidPrimaryButton(
        text = when {
            state.isSaving -> "Saving..."
            pantryCount == 0 -> "Confirm purchase"
            pantryCount == 1 -> "Confirm purchase \u00B7 1 to pantry"
            else -> "Confirm purchase \u00B7 $pantryCount to pantry"
        },
        onClick = { viewModel.confirm(today) },
        enabled = enabled && state.items.isNotEmpty()
    )
}

@Composable
private fun ReviewItemCard(
    item: ReceiptReviewItem,
    currency: String,
    purchaseDate: LocalDate,
    enabled: Boolean,
    viewModel: ReceiptImportViewModel
) {
    val colors = MaterialTheme.colorScheme
    var expanded by rememberSaveable(item.key) { mutableStateOf(item.name.isBlank()) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) -90f else 90f,
        animationSpec = tween(200),
        label = "reviewItemChevron"
    )
    var priceText by remember(item.key) { mutableStateOf(item.price?.toPlainString().orEmpty()) }
    val expiryDate = item.expiresInDays?.let(purchaseDate::plusDays)
    val missingCategory = item.category == ReceiptTextParser.fallbackCategory()
    val unitLabel = item.unit.name.lowercase(Locale.US).replace('_', ' ')
    val expiryOptions = listOf(
        null to "No expiry",
        3L to "3 days",
        7L to "1 week",
        14L to "2 weeks",
        30L to "1 month"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (item.includeInPantry) colors.surface else colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.animateContentSize(tween(200))) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(role = Role.Button) { expanded = !expanded },
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = item.name.ifBlank { "New item" },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (item.name.isBlank()) colors.onSurfaceVariant else colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.quantityText.ifBlank { "?" }} $unitLabel \u00B7 ${item.category.displayName}" +
                            (item.price?.let { " \u00B7 " + ReceiptTextFormat.formatMoney(currency, it) } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.name.isBlank() || item.price == null || missingCategory || !item.includeInPantry) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (item.name.isBlank()) TipidListBadge(text = "Needs name", tone = TipidListTone.Critical)
                            if (item.price == null) TipidListBadge(text = "No price", tone = TipidListTone.Warning)
                            if (missingCategory) TipidListBadge(text = "Check category", tone = TipidListTone.Warning)
                            if (!item.includeInPantry) TipidListBadge(text = "Purchase only")
                        }
                    }
                }

                TipidSwitch(
                    checked = item.includeInPantry,
                    onCheckedChange = { viewModel.setIncludeInPantry(item.key, it) },
                    enabled = enabled,
                    tone = TipidListTone.Positive
                )

                Icon(
                    imageVector = TipidIcons.ChevronRight,
                    contentDescription = if (expanded) "Collapse item" else "Edit item",
                    tint = colors.outline,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { expanded = !expanded }
                        .padding(6.dp)
                        .rotate(rotation)
                )
            }

            if (expanded) {
                Column(
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SoftInput(
                        value = item.name,
                        onValueChange = { viewModel.updateName(item.key, it) },
                        label = "Item",
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SoftInput(
                            value = item.quantityText,
                            onValueChange = { viewModel.updateQuantity(item.key, it) },
                            label = "Quantity",
                            enabled = enabled,
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                        SoftInput(
                            value = priceText,
                            onValueChange = {
                                priceText = it
                                viewModel.updatePrice(item.key, it)
                            },
                            label = "Line price",
                            enabled = enabled,
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChoicePill(
                            selected = item.unit,
                            values = PantryUnit.entries,
                            label = { it.name.lowercase(Locale.US).replace('_', ' ') },
                            enabled = enabled,
                            onSelect = { viewModel.setUnit(item.key, it) }
                        )
                        ChoicePill(
                            selected = item.category,
                            values = PantryCategory.entries,
                            label = { it.displayName },
                            enabled = enabled,
                            onSelect = { viewModel.setCategory(item.key, it) }
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(colors.surfaceContainer)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                TipidEyebrow(text = "Freshness")
                                Text(
                                    text = expiryDate?.let { "Estimated expiry ${PantryLogic.formatDate(it)}" }
                                        ?: "No expiry set",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.onSurface
                                )
                            }
                            Text(
                                text = item.expiresInDays?.let { if (it == 1L) "1 day" else "$it days" } ?: "None",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            expiryOptions.forEach { option ->
                                Pill(
                                    text = option.second,
                                    enabled = enabled,
                                    emphasized = item.expiresInDays == option.first,
                                    onClick = { viewModel.updateExpiry(key = item.key, expiresInDays = option.first) }
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (item.includeInPantry) "Will be added to Pantry" else "Kept on the purchase only",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Remove",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.error,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(enabled = enabled, role = Role.Button) { viewModel.removeItem(item.key) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun SoftInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        TipidEyebrow(text = label)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun <T> ChoicePill(
    selected: T,
    values: List<T>,
    label: (T) -> String,
    enabled: Boolean,
    onSelect: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Pill(text = label(selected) + " \u25BE", enabled = enabled, onClick = { expanded = true })
        DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
            values.forEach { value ->
                DropdownMenuItem(
                    text = { Text(label(value)) },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    }
                )
            }
        }
    }
}

@Composable
private fun Pill(
    text: String,
    enabled: Boolean,
    onClick: (() -> Unit)?,
    emphasized: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (emphasized) colors.onBackground else colors.surfaceContainer,
        animationSpec = tween(200),
        label = "receiptPill"
    )
    val content = if (emphasized) colors.background else colors.onSurface
    val base = Modifier
        .clip(CircleShape)
        .background(container)
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = if (enabled) content else colors.onSurfaceVariant,
        maxLines = 1,
        modifier = (if (onClick != null) base.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else base)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    )
}
