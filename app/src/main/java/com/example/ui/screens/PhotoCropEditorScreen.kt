package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AvatarImageStore
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import kotlin.math.min
import kotlinx.coroutines.launch

/**
 * Full-screen circular avatar crop editor rendered in Sway's active theme.
 * Supports drag-to-pan, pinch or slider zoom, 90° rotate, and reset.
 * Decodes EXIF-normalized images and writes a temporary preview JPEG off the main thread.
 */
@Composable
fun PhotoCropEditorScreen(
    photoUri: Uri,
    contentPadding: PaddingValues,
    onCancel: () -> Unit,
    onDone: (tempPreviewPath: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { AvatarImageStore(context.applicationContext) }
    val uriKey = photoUri.toString()

    var loadedBitmap by remember(uriKey) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(uriKey) { mutableStateOf(true) }
    var isSaving by remember(uriKey) { mutableStateOf(false) }
    var loadError by remember(uriKey) { mutableStateOf<String?>(null) }

    var rotationDeg by rememberSaveable(uriKey) { mutableIntStateOf(0) }
    var zoom by rememberSaveable(uriKey) { mutableFloatStateOf(1f) }
    var panXNorm by rememberSaveable(uriKey) { mutableFloatStateOf(0f) }
    var panYNorm by rememberSaveable(uriKey) { mutableFloatStateOf(0f) }

    val defaultError = stringResource(R.string.photo_editor_error)

    LaunchedEffect(uriKey) {
        isLoading = true
        loadError = null
        runCatching { store.decodeForCropEditor(photoUri) }
            .onSuccess { bmp ->
                loadedBitmap = bmp
                val (cx, cy) = PhotoCropMath.clampPan(panXNorm, panYNorm, bmp.width, bmp.height, rotationDeg, zoom)
                panXNorm = cx
                panYNorm = cy
            }
            .onFailure {
                loadError = defaultError
            }
        isLoading = false
    }

    DisposableEffect(loadedBitmap) {
        val bmp = loadedBitmap
        onDispose {
            if (bmp != null && !bmp.isRecycled) {
                bmp.recycle()
            }
        }
    }

    BackHandler(enabled = !isSaving) {
        onCancel()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .padding(
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding(),
            ),
    ) {
        // Top bar: Cancel | Adjust Photo | Done
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(
                enabled = !isSaving,
                onClick = onCancel,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("photo_editor_cancel"),
            ) {
                Text(
                    text = stringResource(R.string.cancel),
                    style = SwayTextStyles.labelLg,
                    color = colors.onSurfaceMuted,
                )
            }
            Text(
                text = stringResource(R.string.photo_editor_title),
                style = SwayTextStyles.titleLg,
                color = colors.onSurface,
            )
            TextButton(
                enabled = loadedBitmap != null && !isLoading && !isSaving,
                onClick = {
                    val bmp = loadedBitmap ?: return@TextButton
                    if (isSaving) return@TextButton
                    isSaving = true
                    scope.launch {
                        runCatching {
                            store.saveCroppedTempPreview(
                                source = bmp,
                                rotationDeg = rotationDeg,
                                zoom = zoom,
                                panXNorm = panXNorm,
                                panYNorm = panYNorm,
                            )
                        }.onSuccess { tempPath ->
                            isSaving = false
                            onDone(tempPath)
                        }.onFailure {
                            isSaving = false
                            loadError = defaultError
                        }
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("photo_editor_done"),
            ) {
                Text(
                    text = stringResource(R.string.done),
                    style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.SemiBold),
                    color = if (loadedBitmap != null && !isLoading && !isSaving) {
                        colors.primary
                    } else {
                        colors.onSurfaceMuted.copy(alpha = 0.5f)
                    },
                )
            }
        }

        // Crop viewport
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(if (colors.isDark) Color(0xFF070411) else Color(0xFF1A1426)),
            contentAlignment = Alignment.Center,
        ) {
            val viewW = with(density) { maxWidth.toPx() }
            val viewH = with(density) { maxHeight.toPx() }
            val circleDiameterPx = (min(viewW, viewH) * 0.78f).coerceAtLeast(1f)
            val bmp = loadedBitmap

            when {
                isLoading -> CircularProgressIndicator(
                    color = colors.brandPurple,
                    modifier = Modifier.size(40.dp),
                )
                loadError != null || bmp == null -> Text(
                    text = loadError ?: defaultError,
                    style = SwayTextStyles.bodyMd,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp),
                )
                else -> {
                    val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                    val scrimColor = Color.Black.copy(alpha = 0.62f)
                    val ringColor = Color.White.copy(alpha = 0.88f)
                    val strokePx = with(density) { 2.dp.toPx() }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(bmp, circleDiameterPx) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    val nextZoom = (zoom * gestureZoom).coerceIn(
                                        PhotoCropMath.MIN_ZOOM,
                                        PhotoCropMath.MAX_ZOOM,
                                    )
                                    val (cx, cy) = PhotoCropMath.clampPan(
                                        panXNorm = panXNorm + (pan.x / circleDiameterPx),
                                        panYNorm = panYNorm + (pan.y / circleDiameterPx),
                                        srcWidth = bmp.width,
                                        srcHeight = bmp.height,
                                        rotationDeg = rotationDeg,
                                        zoom = nextZoom,
                                    )
                                    zoom = nextZoom
                                    panXNorm = cx
                                    panYNorm = cy
                                }
                            },
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
                        ) {
                            val centerX = size.width / 2f
                            val centerY = size.height / 2f
                            val d = circleDiameterPx
                            val scale = PhotoCropMath.unitCoverScale(bmp.width, bmp.height, rotationDeg) * zoom * d

                            withTransform({
                                translate(
                                    left = centerX + panXNorm * d,
                                    top = centerY + panYNorm * d,
                                )
                                rotate(degrees = rotationDeg.toFloat(), pivot = Offset.Zero)
                                scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
                                translate(left = -bmp.width / 2f, top = -bmp.height / 2f)
                            }) {
                                drawImage(image = imageBitmap)
                            }

                            // Dimmed outside scrim with crisp circular cutout
                            val outer = Path().apply {
                                addRect(Rect(0f, 0f, size.width, size.height))
                            }
                            val hole = Path().apply {
                                addOval(
                                    Rect(
                                        left = centerX - d / 2f,
                                        top = centerY - d / 2f,
                                        right = centerX + d / 2f,
                                        bottom = centerY + d / 2f,
                                    ),
                                )
                            }
                            val mask = Path.combine(PathOperation.Difference, outer, hole)
                            drawPath(path = mask, color = scrimColor, blendMode = BlendMode.SrcOver)
                            drawCircle(
                                color = ringColor,
                                radius = d / 2f,
                                center = Offset(centerX, centerY),
                                style = Stroke(width = strokePx),
                            )
                        }

                        if (isSaving) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(40.dp))
                            }
                        }
                    }
                }
            }
        }

        // Bottom controls panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceCard)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.photo_editor_hint),
                    style = SwayTextStyles.bodySm,
                    color = colors.onSurfaceMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.photo_editor_zoom),
                        style = SwayTextStyles.labelMd,
                        color = colors.onSurface,
                    )
                    Slider(
                        value = zoom,
                        onValueChange = { next ->
                            val bmp = loadedBitmap
                            zoom = next.coerceIn(PhotoCropMath.MIN_ZOOM, PhotoCropMath.MAX_ZOOM)
                            if (bmp != null) {
                                val (cx, cy) = PhotoCropMath.clampPan(
                                    panXNorm = panXNorm,
                                    panYNorm = panYNorm,
                                    srcWidth = bmp.width,
                                    srcHeight = bmp.height,
                                    rotationDeg = rotationDeg,
                                    zoom = zoom,
                                )
                                panXNorm = cx
                                panYNorm = cy
                            }
                        },
                        valueRange = PhotoCropMath.MIN_ZOOM..PhotoCropMath.MAX_ZOOM,
                        enabled = loadedBitmap != null && !isSaving,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.primary,
                            activeTrackColor = colors.primary,
                            inactiveTrackColor = colors.borderSubtle,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("photo_editor_zoom_slider"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TextButton(
                        enabled = loadedBitmap != null && !isSaving,
                        onClick = {
                            val bmp = loadedBitmap ?: return@TextButton
                            val next = PhotoCropMath.rotateClockwise90(
                                current = PhotoCropMath.CropState(rotationDeg, zoom, panXNorm, panYNorm),
                                srcWidth = bmp.width,
                                srcHeight = bmp.height,
                            )
                            rotationDeg = next.rotationDeg
                            panXNorm = next.panXNorm
                            panYNorm = next.panYNorm
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(colors.cardLavender)
                            .testTag("photo_editor_rotate"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                                contentDescription = null,
                                tint = if (colors.isDark) colors.brandPurple else colors.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.photo_editor_rotate),
                                style = SwayTextStyles.labelLg,
                                color = colors.onSurface,
                            )
                        }
                    }

                    TextButton(
                        enabled = loadedBitmap != null && !isSaving,
                        onClick = {
                            rotationDeg = 0
                            zoom = 1f
                            panXNorm = 0f
                            panYNorm = 0f
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .border(1.dp, colors.borderSubtle, CircleShape)
                            .testTag("photo_editor_reset"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = colors.onSurfaceMuted,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.photo_editor_reset),
                                style = SwayTextStyles.labelLg,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}
