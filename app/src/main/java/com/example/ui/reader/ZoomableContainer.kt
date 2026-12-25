package com.example.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.icons.IosIcons
import kotlin.math.abs

/**
 * Reusable smooth document zoom wrapper supporting:
 * - Two-finger pinch-to-zoom (1x..4x) without stealing single-finger scroll at 1x
 * - Double-tap to toggle 1x <-> 2.25x zoom
 * - Smooth pan clamped within container bounds while zoomed
 * - Minimal floating Liquid Glass zoom control pill (- / % reset / +)
 */
@Composable
fun ZoomableDocumentContainer(
    modifier: Modifier = Modifier,
    minScale: Float = 1f,
    maxScale: Float = 4f,
    showZoomControls: Boolean = true,
    controlsAlignment: Alignment = Alignment.BottomEnd,
    controlsBottomPadding: Int = 18,
    content: @Composable BoxScope.(scale: Float) -> Unit,
) {
    var targetScale by remember { mutableFloatStateOf(1f) }
    var targetOffset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.85f),
        label = "doc_zoom_scale",
    )
    val animatedOffsetX by animateFloatAsState(
        targetValue = targetOffset.x,
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.85f),
        label = "doc_zoom_ox",
    )
    val animatedOffsetY by animateFloatAsState(
        targetValue = targetOffset.y,
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.85f),
        label = "doc_zoom_oy",
    )

    fun clampOffset(raw: Offset, scale: Float): Offset {
        if (scale <= 1.01f) return Offset.Zero
        val maxX = (containerSize.width * (scale - 1f)) / 2f
        val maxY = (containerSize.height * (scale - 1f)) / 2f
        return Offset(
            x = raw.x.coerceIn(-maxX, maxX),
            y = raw.y.coerceIn(-maxY, maxY),
        )
    }

    fun applyScale(nextRaw: Float) {
        val next = nextRaw.coerceIn(minScale, maxScale)
        targetScale = next
        targetOffset = if (next <= 1.02f) Offset.Zero else clampOffset(targetOffset, next)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { containerSize = it }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { tap ->
                        if (targetScale > 1.1f) {
                            targetScale = 1f
                            targetOffset = Offset.Zero
                        } else {
                            val next = 2.25f
                            val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
                            val focusDelta = (center - tap) * (next - 1f) * 0.65f
                            targetScale = next
                            targetOffset = clampOffset(focusDelta, next)
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            if (abs(zoomChange - 1f) > 0.005f || panChange != Offset.Zero) {
                                val next = (targetScale * zoomChange).coerceIn(minScale, maxScale)
                                targetScale = next
                                targetOffset = clampOffset(targetOffset + panChange, next)
                                event.changes.forEach {
                                    if (it.positionChanged()) it.consume()
                                }
                            }
                        } else if (pressedCount == 1 && targetScale > 1.03f) {
                            // Only consume single-finger pan when zoomed in horizontally
                            val panChange = event.calculatePan()
                            val maxX = (containerSize.width * (targetScale - 1f)) / 2f
                            val nextX = (targetOffset.x + panChange.x).coerceIn(-maxX, maxX)
                            val consumedHorizontal = abs(panChange.x) > abs(panChange.y) * 1.15f
                            if (consumedHorizontal && nextX != targetOffset.x) {
                                targetOffset = clampOffset(Offset(nextX, targetOffset.y), targetScale)
                                event.changes.forEach {
                                    if (it.positionChanged()) it.consume()
                                }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = animatedScale
                    scaleY = animatedScale
                    translationX = animatedOffsetX
                    translationY = animatedOffsetY
                },
        ) {
            content(animatedScale)
        }

        if (showZoomControls) {
            LiquidGlassSurface(
                modifier = Modifier
                    .align(controlsAlignment)
                    .padding(horizontal = 14.dp, vertical = controlsBottomPadding.dp),
                shape = CircleShape,
                elevated = true,
                elevation = 8.dp,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    IconButton(
                        onClick = { applyScale(targetScale - 0.5f) },
                        enabled = targetScale > minScale + 0.01f,
                        modifier = Modifier.testTag("zoom_out_button"),
                    ) {
                        Icon(
                            imageVector = IosIcons.Minus,
                            contentDescription = "Zoom out",
                            tint = if (targetScale > minScale + 0.01f) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            },
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    AnimatedVisibility(
                        visible = targetScale > 1.03f,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Text(
                            text = "${(targetScale * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable { applyScale(1f) }
                                .padding(horizontal = 10.dp, vertical = 14.dp)
                                .testTag("zoom_reset_button"),
                        )
                    }

                    IconButton(
                        onClick = { applyScale(targetScale + 0.5f) },
                        enabled = targetScale < maxScale - 0.01f,
                        modifier = Modifier.testTag("zoom_in_button"),
                    ) {
                        Icon(
                            imageVector = IosIcons.Plus,
                            contentDescription = "Zoom in",
                            tint = if (targetScale < maxScale - 0.01f) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            },
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
