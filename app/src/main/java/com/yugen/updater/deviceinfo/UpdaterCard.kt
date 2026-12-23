/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.yugen.updater.deviceinfo

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.zIndex
import com.android.settingslib.spa.debug.UiModePreviews
import com.android.settingslib.spa.framework.theme.SettingsDimension
import com.android.settingslib.spa.framework.theme.SettingsShape.CornerExtraLarge1
import com.android.settingslib.spa.framework.theme.SettingsSpace
import com.android.settingslib.spa.framework.theme.SettingsTheme
import com.yugen.updater.R
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Keep the logo prominent alongside the version string.
private const val MARK_X_HEIGHT_RATIO = 1.25f

// Derive width from height to keep the vertical Yugen logo proportions (703:1720).
private const val MARK_WIDTH_MULTIPLIER = 0.409f

// Brand guide: "higher numbers' lower edges". Scale the gap from the mark, not a fixed dp.
private const val VERSION_MARK_SPACING_RATIO = 0.10f

private val CardHeight = 244.dp

@Composable
fun UpdaterCard(
    buildVersion: String,
    androidVersion: String,
    buildDate: String,
    securityPatch: String,
    modifier: Modifier = Modifier,
    shape: Shape = CornerExtraLarge1,
) {
    val brandColor = colorResource(R.color.brand_primary)
    val onBrandColor = colorResource(R.color.on_brand_surface)
    val density = LocalDensity.current
    val displayLarge = MaterialTheme.typography.displayLarge
    val wallpaper = rememberWallpaperBitmap()

    val versionStyle = remember(displayLarge) {
        /*
         * Brand guide: "Roboto Light version text, spaced in 8%".
         */
        displayLarge.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Light,
            letterSpacing = (-0.08).em,
            lineHeight = displayLarge.fontSize,
        )
    }

    val markHeight = remember(versionStyle, density) {
        with(density) { (versionStyle.fontSize.toPx() * MARK_X_HEIGHT_RATIO).toDp() }
    }
    val markWidth = markHeight * MARK_WIDTH_MULTIPLIER

    var isFlipped by rememberSaveable { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "updaterCardFlip",
    )
    var dragAccum by remember { mutableFloatStateOf(0f) }
    val flipThreshold = with(density) { 48.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(CardHeight)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccum += dragAmount
                    },
                    onDragEnd = {
                        if (abs(dragAccum) > flipThreshold) {
                            isFlipped = !isFlipped
                        }
                        dragAccum = 0f
                    },
                    onDragCancel = { dragAccum = 0f },
                )
            }
            .clickable { isFlipped = !isFlipped },
    ) {
        // Front face: blurred current wallpaper with the Yugen hero branding.
        Card(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(if (isFlipped) 0f else 1f)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 16f * density.density
                    alpha = if (rotation <= 90f) 1f else 0f
                },
            shape = shape,
            colors = CardDefaults.cardColors(
                containerColor = brandColor,
                contentColor = onBrandColor,
            ),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                wallpaper?.let { bitmap ->
                    Image(
                        bitmap = remember(bitmap) { bitmap.asImageBitmap() },
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 1.15f
                                scaleY = 1.15f
                            }
                            .blur(28.dp),
                        contentScale = ContentScale.Crop,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    brandColor.copy(alpha = if (wallpaper != null) 0.48f else 1f),
                                    brandColor.copy(alpha = if (wallpaper != null) 0.68f else 1f),
                                )
                            )
                        )
                )

                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(SettingsDimension.paddingLarge),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.yugen_logo),
                            contentDescription = stringResource(R.string.brand_name),
                            modifier = Modifier
                                .width(markWidth)
                                .alignBy { it.measuredHeight },
                            contentScale = ContentScale.FillWidth,
                            // Brand guide: "Use white when on dark backgrounds".
                            colorFilter = ColorFilter.tint(onBrandColor),
                        )

                        Spacer(modifier = Modifier.width(markWidth * VERSION_MARK_SPACING_RATIO))

                        Text(
                            text = buildVersion,
                            style = versionStyle,
                            modifier = Modifier.alignByBaseline(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = SettingsDimension.paddingLarge,
                                vertical = SettingsDimension.paddingLarge,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(SettingsDimension.paddingLarge),
                    ) {
                        InfoColumn(
                            label = stringResource(R.string.header_build_version, buildVersion),
                            value = stringResource(R.string.header_android_version, androidVersion),
                        )
                        InfoColumn(
                            label = stringResource(R.string.build_date),
                            value = buildDate,
                        )
                        InfoColumn(
                            label = stringResource(R.string.security_update),
                            value = securityPatch,
                        )
                    }
                }
            }
        }

        // Back face: expanded build and device details.
        Card(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(if (isFlipped) 1f else 0f)
                .graphicsLayer {
                    rotationY = rotation + 180f
                    cameraDistance = 16f * density.density
                    alpha = if (rotation > 90f) 1f else 0f
                },
            shape = shape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.brand_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = buildVersion,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                DetailRow(
                    leftLabel = stringResource(R.string.header_android_version, androidVersion),
                    leftValue = "SDK ${DeviceInfoUtils.sdkLevel}",
                    rightLabel = stringResource(R.string.build_date),
                    rightValue = buildDate,
                )
                DetailRow(
                    leftLabel = stringResource(R.string.security_update),
                    leftValue = securityPatch,
                    rightLabel = stringResource(R.string.device_codename),
                    rightValue = DeviceInfoUtils.device,
                )
                DetailRow(
                    leftLabel = stringResource(R.string.build_type),
                    leftValue = DeviceInfoUtils.releaseType.ifBlank { "-" },
                    rightLabel = stringResource(R.string.build_number),
                    rightValue = DeviceInfoUtils.buildVersionIncremental.ifBlank { "-" },
                )
            }
        }
    }
}

@Composable
private fun rememberWallpaperBitmap(): Bitmap? {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { loadSystemWallpaper(context) }
    }
    return bitmap
}

private fun loadSystemWallpaper(context: android.content.Context): Bitmap? {
    return runCatching {
        val manager = WallpaperManager.getInstance(context)
        val file = manager.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)
        if (file != null) {
            file.use { pfd ->
                BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor)
            }
        } else {
            manager.drawable?.let { drawableToBitmap(it) }
        }
    }.getOrNull()
}

private fun drawableToBitmap(drawable: Drawable): Bitmap {
    val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 1080
    val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 1920
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}

@Composable
private fun DetailRow(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        DetailItem(
            label = leftLabel,
            value = leftValue,
            modifier = Modifier.weight(1f),
        )
        DetailItem(
            label = rightLabel,
            value = rightValue,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DetailItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun InfoColumn(
    label: String,
    value: String,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(SettingsSpace.extraSmall2),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Normal,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@UiModePreviews
@Composable
private fun UpdaterCardPreview() {
    SettingsTheme {
        UpdaterCard(
            buildVersion = "1.0-BETA",
            androidVersion = "16",
            buildDate = "Feb 20",
            securityPatch = "Feb 2026",
            modifier = Modifier.padding(SettingsDimension.itemPadding),
        )
    }
}
