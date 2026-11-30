package com.julesmeister.tipid.feature.grocery

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.data.local.photo.MealPhotoEntity
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import java.io.File

/** Photo gallery for one meal: add from the picker, paste from the clipboard, edit and delete. */
@Composable
internal fun MealPhotosPage(
    recipe: PantryRecipe,
    viewModel: MealPhotosViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var viewing by rememberSaveable(recipe.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(recipe.id) { viewModel.open(recipe.id) }
    BackHandler(onBack = onBack)
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(12)
    ) { uris -> viewModel.add(uris) }
    val pickPhotos: () -> Unit = {
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    val pastePhoto: () -> Unit = {
        val uris = clipboardImageUris(context)
        if (uris.isEmpty()) {
            viewModel.notify("No image on the clipboard. Copy an image first, then tap Paste image.")
        } else {
            viewModel.add(uris)
        }
    }
    val copyPrompt: () -> Unit = {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        manager?.setPrimaryClip(
            ClipData.newPlainText("Tipid meal prompt", buildMealPhotoPrompt(recipe))
        )
        viewModel.notify(
            "AI prompt copied. Paste it into an image generator, " +
                "then copy the image and tap Paste image."
        )
    }
    val cover = photos.firstOrNull { it.isCover } ?: photos.firstOrNull()
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PhotoHero(
            recipe = recipe,
            coverFile = cover?.let { viewModel.fileFor(it) },
            version = cover?.updatedAtEpochMillis ?: 0L,
            count = photos.size,
            onBack = onBack
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PhotoActionTile(
                "Add photos", "From your gallery", "+", true, !busy,
                Modifier.weight(1f), pickPhotos
            )
            PhotoActionTile(
                "Paste image", "Copied from any app", "\u2398", false, !busy,
                Modifier.weight(1f), pastePhoto
            )
        }
        PhotoActionTile(
            "Copy AI prompt", "Includes the full recipe for a more accurate image", "\u2726",
            false, !busy, Modifier.fillMaxWidth(), copyPrompt
        )
        if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(CircleShape))
        message?.let { NextGroceryNotice(message = it, onDismiss = viewModel::clearMessage) }
        if (photos.isEmpty()) {
            EmptyPhotos(seed = recipe.artworkSeed)
        } else {
            PhotoGrid(photos = photos, fileFor = viewModel::fileFor, onOpen = { viewing = it.id })
        }
        Text(
            text = "Saved on this device and available offline. Long-press any meal to come back here.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    val current = photos.firstOrNull { it.id == viewing }
    if (current != null) {
        MealPhotoViewer(
            photo = current,
            photos = photos,
            fileFor = viewModel::fileFor,
            onSelect = { viewing = it.id },
            onCover = { viewModel.setCover(current) },
            onCaption = { viewModel.updateCaption(current, it) },
            onMove = { viewModel.move(current, it) },
            onDelete = {
                viewModel.delete(current)
                viewing = null
            },
            onDismiss = { viewing = null }
        )
    }
}

private fun clipboardImageUris(context: Context): List<Uri> {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        ?: return emptyList()
    val clip = manager.primaryClip ?: return emptyList()
    val found = mutableListOf<Uri>()
    for (index in 0 until clip.itemCount) {
        clip.getItemAt(index).uri?.let { found.add(it) }
    }
    return found
}

private fun photoCountLabel(count: Int): String = when (count) {
    0 -> "No photos yet"
    1 -> "1 photo"
    else -> count.toString() + " photos"
}

@Composable
private fun PhotoHero(
    recipe: PantryRecipe,
    coverFile: File?,
    version: Long,
    count: Int,
    onBack: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth().height(260.dp).clip(MaterialTheme.shapes.extraLarge)) {
        if (coverFile != null) {
            MealPhotoImage(coverFile, version, Modifier.fillMaxSize(), 1200, description = recipe.name)
        } else {
            TipidArtwork(modifier = Modifier.fillMaxSize(), seed = recipe.artworkSeed)
        }
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.45f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.72f)
                )
            )
        )
        Text(
            text = "\u2190 Back",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.38f))
                .clickable(role = Role.Button, onClick = onBack)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "MEAL PHOTOS",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.4.sp,
                color = Color.White.copy(alpha = 0.75f)
            )
            Text(
                text = recipe.name,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = photoCountLabel(count) + " \u00B7 " + recipe.category,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun PhotoActionTile(
    title: String,
    subtitle: String,
    symbol: String,
    dark: Boolean,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val ink = if (dark) colors.background else colors.onSurface
    Surface(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.5f)
            .clip(MaterialTheme.shapes.large)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = if (dark) colors.onBackground else colors.surface,
        border = if (dark) null else BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(ink.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = symbol, style = MaterialTheme.typography.titleMedium, color = ink)
            }
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = ink)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = ink.copy(alpha = 0.7f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun EmptyPhotos(seed: Int) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.size(84.dp).clip(CircleShape)) {
                TipidArtwork(modifier = Modifier.fillMaxSize(), seed = seed)
            }
            Text(text = "No photos yet", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Add your own shots, or copy an image from another AI app and tap Paste image.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PhotoGrid(
    photos: List<MealPhotoEntity>,
    fileFor: (MealPhotoEntity) -> File,
    onOpen: (MealPhotoEntity) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 840.dp -> 4
            maxWidth >= 560.dp -> 3
            else -> 2
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            photos.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { photo ->
                        PhotoTile(photo, fileFor(photo), Modifier.weight(1f)) { onOpen(photo) }
                    }
                    repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun PhotoTile(photo: MealPhotoEntity, file: File, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        MealPhotoImage(file, photo.updatedAtEpochMillis, Modifier.fillMaxSize(), 600)
        if (photo.caption.isNotBlank()) {
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.6f))
                )
            )
            Text(
                text = photo.caption,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
            )
        }
        if (photo.isCover) {
            Text(
                text = "Cover",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF27231E),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF7F2E8))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MealPhotoViewer(
    photo: MealPhotoEntity,
    photos: List<MealPhotoEntity>,
    fileFor: (MealPhotoEntity) -> File,
    onSelect: (MealPhotoEntity) -> Unit,
    onCover: () -> Unit,
    onCaption: (String) -> Unit,
    onMove: (Int) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val index = photos.indexOfFirst { it.id == photo.id }
    var caption by remember(photo.id) { mutableStateOf(photo.caption) }
    var confirmDelete by remember(photo.id) { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = 720.dp,
        containerColor = colors.background,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    TipidEyebrow(text = "Photo " + (index + 1) + " of " + photos.size)
                    Text(
                        text = if (photo.isCover) "Cover photo" else "Meal photo",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                TextButton(onClick = onDismiss) { Text("Done") }
            }
            Box(modifier = Modifier.fillMaxWidth().height(360.dp).clip(MaterialTheme.shapes.large)) {
                MealPhotoImage(
                    file = fileFor(photo),
                    version = photo.updatedAtEpochMillis,
                    modifier = Modifier.fillMaxSize(),
                    maxEdge = 1600,
                    contentScale = ContentScale.Fit,
                    placeholder = Color(0xFF151311)
                )
                if (index > 0) {
                    ArrowDot("\u2039", Modifier.align(Alignment.CenterStart)) { onSelect(photos[index - 1]) }
                }
                if (index < photos.lastIndex) {
                    ArrowDot("\u203A", Modifier.align(Alignment.CenterEnd)) { onSelect(photos[index + 1]) }
                }
            }
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(120) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Caption") },
                singleLine = true
            )
            if (caption.trim() != photo.caption) {
                TipidPrimaryButton(text = "Save caption", onClick = { onCaption(caption) })
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PhotoPill("Set as cover", !photo.isCover, onCover)
                PhotoPill("\u2190 Move", index > 0) { onMove(-1) }
                PhotoPill("Move \u2192", index < photos.lastIndex) { onMove(1) }
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable(role = Role.Button, onClick = {
                        if (confirmDelete) onDelete() else confirmDelete = true
                    }),
                shape = MaterialTheme.shapes.large,
                color = if (confirmDelete) colors.errorContainer else colors.surface,
                border = BorderStroke(1.dp, if (confirmDelete) colors.error else colors.outlineVariant)
            ) {
                Text(
                    text = if (confirmDelete) "Tap again to delete" else "Delete photo",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (confirmDelete) colors.onErrorContainer else colors.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun ArrowDot(symbol: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .padding(10.dp)
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = symbol, style = MaterialTheme.typography.titleLarge, color = Color.White)
    }
}

@Composable
private fun PhotoPill(label: String, enabled: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    )
}
