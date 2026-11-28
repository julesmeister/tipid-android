package com.julesmeister.tipid.feature.receipt
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.AnimatedContent

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ReceiptCaptureFileProvider : FileProvider()

private class ReceiptTakePicture : ActivityResultContracts.TakePicture() {
    override fun createIntent(context: Context, input: Uri): Intent =
        super.createIntent(context, input).apply {
            clipData = ClipData.newRawUri("Receipt photo", input)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
}

/**
 * Receipt entry point: the existing receipt bottom sheet with the camera
 * option enabled, followed by a matching photo review sheet after capture.
 */
@Composable
internal fun ReceiptCaptureFlow(onDismiss: () -> Unit, onImported: () -> Unit) {
    val context = LocalContext.current
    val importViewModel: ReceiptImportViewModel = hiltViewModel()
    val directory = remember(context) { File(context.cacheDir, "receipt_capture") }
    val declaresCamera = remember(context) { declaresCameraPermission(context) }
    var pendingName by rememberSaveable { mutableStateOf<String?>(null) }
    var photoName by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by rememberSaveable { mutableStateOf(false) }
    var showPaste by rememberSaveable { mutableStateOf(false) }

    fun fileFor(name: String): File = File(directory, name)

    fun clearFiles() {
        pendingName?.let { fileFor(it).delete() }
        photoName?.let { fileFor(it).delete() }
        pendingName = null
        photoName = null
        selected = false
    }

    fun notify(text: String) {
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    }

    val contract = remember { ReceiptTakePicture() }
    val camera = rememberLauncherForActivityResult(contract) { captured ->
        val name = pendingName
        pendingName = null
        val file = name?.let { fileFor(it) }
        if (captured && name != null && file != null && file.length() > 0L) {
            photoName?.let { fileFor(it).delete() }
            photoName = name
            selected = false
            showPaste = false
        } else {
            file?.delete()
            if (captured) notify("No photo was saved. Try again.")
        }
    }

    fun launchCamera() {
        if (pendingName != null) return
        var target: File? = null
        fun fail(text: String) {
            target?.delete()
            pendingName = null
            notify(text)
        }
        try {
            if (!directory.isDirectory && !directory.mkdirs()) {
                throw IOException("Receipt capture cache is unavailable")
            }
            val file = File.createTempFile("receipt_", ".jpg", directory)
            target = file
            val authority = context.packageName + ".tipid.receipt.capture"
            val uri = FileProvider.getUriForFile(context, authority, file)
            pendingName = file.name
            camera.launch(uri)
        } catch (_: ActivityNotFoundException) {
            fail("No camera app is available. You can still paste an AI summary.")
        } catch (_: SecurityException) {
            fail("Camera access is unavailable. You can still paste an AI summary.")
        } catch (_: IOException) {
            fail("Tipid could not save the photo. Try again or paste an AI summary.")
        } catch (_: IllegalArgumentException) {
            fail("Tipid could not open the photo destination. You can still paste an AI summary.")
        }
    }

    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
        else notify("Camera permission was not granted. You can still paste an AI summary.")
    }

    fun takePhoto() {
        if (pendingName != null) return
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
        if (declaresCamera && granted != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.CAMERA)
        } else {
            launchCamera()
        }
    }

    val name = photoName
    if (name == null || showPaste) {
        ReceiptImportSheet(
            onDismiss = { clearFiles(); onDismiss() },
            onImported = { clearFiles(); onImported() },
            onCamera = { takePhoto() },
            viewModel = importViewModel
        )
        return
    }

    ReceiptPhotoSheet(
        file = fileFor(name),
        selected = selected,
        busy = pendingName != null,
        onUse = { selected = true },
        onRetake = { takePhoto() },
        onPaste = {
            importViewModel.choosePaste()
            showPaste = true
        },
        onDiscard = { if (pendingName == null) clearFiles() },
        onDismiss = {
            if (pendingName == null) {
                clearFiles()
                importViewModel.reset()
                onDismiss()
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReceiptPhotoSheet(
    file: File,
    selected: Boolean,
    busy: Boolean,
    onUse: () -> Unit,
    onRetake: () -> Unit,
    onPaste: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val preview by produceState<ReceiptPhotoPreview>(ReceiptPhotoPreview.Loading, file.path) {
        value = withContext(Dispatchers.IO) {
            val bitmap = runCatching { decodeReceiptPreview(file) }.getOrNull()
            if (bitmap == null) ReceiptPhotoPreview.Unavailable else ReceiptPhotoPreview.Ready(bitmap)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.outline)
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    TipidEyebrow(text = "Receipt")
                    Text(
                        text = if (selected) "Photo ready" else "Check your photo",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onBackground
                    )
                }
                TextButton(onClick = onDiscard, enabled = !busy) { Text("Discard") }
            }

            Text(
                text = "Make sure the store, items, and total are sharp and fully in frame.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainer,
                border = BorderStroke(1.dp, colors.outlineVariant),
                shadowElevation = 0.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp, max = 380.dp)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (val current = preview) {
                        ReceiptPhotoPreview.Loading -> CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.dp
                        )
                        ReceiptPhotoPreview.Unavailable -> Text(
                            text = "This photo could not be opened. Retake it to continue.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        is ReceiptPhotoPreview.Ready -> Image(
                            bitmap = current.bitmap.asImageBitmap(),
                            contentDescription = "Captured receipt preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 364.dp)
                                .clip(MaterialTheme.shapes.medium),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }

            if (selected) {
                ReceiptReadyPanel(
                    busy = busy,
                    onPaste = onPaste,
                    onRetake = onRetake,
                    onRemove = onDiscard
                )
            } else {
                TipidPrimaryButton(
                    text = "Use photo",
                    onClick = onUse,
                    enabled = !busy && preview is ReceiptPhotoPreview.Ready
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRetake,
                        enabled = !busy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Retake") }
                    OutlinedButton(
                        onClick = onPaste,
                        enabled = !busy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Paste summary") }
                }
            }
        }
    }
}

/**
 * Shown after Use photo. A short preparing stage, then an honest
 * Receipt ready state: no OCR is faked, the photo is kept for this
 * session, and Paste AI summary stays the primary way forward.
 */
@Composable
private fun ReceiptReadyPanel(
    busy: Boolean,
    onPaste: () -> Unit,
    onRetake: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var preparing by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(900)
        preparing = false
    }

    AnimatedContent(
        targetState = preparing,
        label = "receiptReadyStage"
    ) { stage ->
        if (stage) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(colors.surfaceContainer)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Preparing receipt",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface
                    )
                    Text(
                        text = "Keeping your photo for this session",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(colors.surfaceContainer)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.primary)
                        )
                        Text(
                            text = "Receipt ready",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                    }
                    Text(
                        text = "Automatic receipt reading will be connected to Tipid's server. You can keep this photo, retake it, or paste an AI summary now.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                TipidPrimaryButton(
                    text = "Paste AI summary",
                    onClick = onPaste,
                    enabled = !busy
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRetake,
                        enabled = !busy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Retake")
                    }
                    OutlinedButton(
                        onClick = onRemove,
                        enabled = !busy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = "Remove photo", color = colors.error)
                    }
                }
            }
        }
    }
}
private sealed interface ReceiptPhotoPreview {
    data object Loading : ReceiptPhotoPreview
    data object Unavailable : ReceiptPhotoPreview
    data class Ready(val bitmap: Bitmap) : ReceiptPhotoPreview
}

@Suppress("DEPRECATION")
private fun declaresCameraPermission(context: Context): Boolean =
    context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        .requestedPermissions?.contains(Manifest.permission.CAMERA) == true

private fun decodeReceiptPreview(file: File): Bitmap? {
    if (Build.VERSION.SDK_INT >= 28) {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            val longest = maxOf(info.size.width, info.size.height)
            decoder.setTargetSampleSize((longest / 1200).coerceAtLeast(1))
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val bitmap = BitmapFactory.decodeFile(file.path, options) ?: return null
    val orientation = runCatching {
        ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
    }.getOrDefault(1)
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.setRotate(90f); matrix.postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
        ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.setRotate(-90f); matrix.postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270f)
        else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}
