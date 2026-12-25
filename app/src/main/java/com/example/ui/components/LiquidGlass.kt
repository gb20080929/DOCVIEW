package com.example.ui.components

import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.icons.IosIcons
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.cos
import kotlin.math.sin

/**
 * Exact Liquid Glass optical material parameters:
 *
 * Property       | Light mode              | Dark mode
 * ---------------|-------------------------|------------------------
 * Tint color     | White #FFFFFF           | Near-black #1C1C1E
 * Tint opacity   | 25% (75% transparent)   | 35% (65% transparent)
 * Blur           | 16 px                   | 20 px
 * Saturation     | 170% (1.70f)            | 160% (1.60f)
 * Edge highlight | White 30%               | White 15%
 */
data class LiquidGlassTokens(
    val tintColor: Color,
    val tintOpacity: Float,
    val blurPx: Float,
    val saturation: Float,
    val edgeHighlightAlpha: Float,
)

fun liquidGlassTokens(dark: Boolean): LiquidGlassTokens = if (dark) {
    LiquidGlassTokens(
        tintColor = Color(0xFF1C1C1E),
        tintOpacity = 0.35f,
        blurPx = 20f,
        saturation = 1.60f,
        edgeHighlightAlpha = 0.15f,
    )
} else {
    LiquidGlassTokens(
        tintColor = Color(0xFFFFFFFF),
        tintOpacity = 0.25f,
        blurPx = 16f,
        saturation = 1.70f,
        edgeHighlightAlpha = 0.30f,
    )
}

private data class AmbientBackdropState(
    val drift: Float = 0f,
    val size: IntSize = IntSize.Zero,
)

private val LocalAmbientBackdrop = compositionLocalOf { AmbientBackdropState() }

private fun DrawScope.drawAmbientMesh(
    drift: Float,
    dark: Boolean,
    viewportWidth: Float,
    viewportHeight: Float,
    originOffset: Offset = Offset.Zero,
    saturationBoost: Float = 1f,
) {
    val baseBg = if (dark) Color(0xFF000000) else Color(0xFFEAF2FC)
    drawRect(color = baseBg)

    fun boost(color: Color): Color {
        if (saturationBoost <= 1.01f) return color
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(
            android.graphics.Color.rgb(
                (color.red * 255).toInt(),
                (color.green * 255).toInt(),
                (color.blue * 255).toInt(),
            ),
            hsv,
        )
        hsv[1] = (hsv[1] * saturationBoost).coerceIn(0f, 1f)
        return Color(android.graphics.Color.HSVToColor((color.alpha * 255).toInt(), hsv))
    }

    val orb1 = boost(if (dark) Color(0xFF0A84FF).copy(alpha = 0.22f) else Color(0xFF8CC0FF).copy(alpha = 0.65f))
    val orb2 = boost(if (dark) Color(0xFF5E5CE6).copy(alpha = 0.18f) else Color(0xFFCBB8FF).copy(alpha = 0.56f))
    val orb3 = boost(if (dark) Color(0xFF30D158).copy(alpha = 0.12f) else Color(0xFF93E3DC).copy(alpha = 0.56f))
    val orb4 = boost(if (dark) Color(0xFFFF9F0A).copy(alpha = 0.10f) else Color(0xFFFCD6A4).copy(alpha = 0.50f))

    val w = viewportWidth.coerceAtLeast(1f)
    val h = viewportHeight.coerceAtLeast(1f)

    val c1 = Offset(w * (0.20f + 0.08f * sin(drift)) - originOffset.x, h * (0.14f + 0.05f * cos(drift)) - originOffset.y)
    drawCircle(
        brush = Brush.radialGradient(listOf(orb1, Color.Transparent), center = c1, radius = w * 0.85f),
        center = c1,
        radius = w * 0.85f,
    )

    val c2 = Offset(w * (0.86f + 0.06f * cos(drift * 0.8f)) - originOffset.x, h * (0.28f + 0.07f * sin(drift * 0.9f)) - originOffset.y)
    drawCircle(
        brush = Brush.radialGradient(listOf(orb2, Color.Transparent), center = c2, radius = w * 0.78f),
        center = c2,
        radius = w * 0.78f,
    )

    val c3 = Offset(w * (0.24f + 0.07f * cos(drift)) - originOffset.x, h * (0.78f + 0.06f * sin(drift)) - originOffset.y)
    drawCircle(
        brush = Brush.radialGradient(listOf(orb3, Color.Transparent), center = c3, radius = w * 0.82f),
        center = c3,
        radius = w * 0.82f,
    )

    val c4 = Offset(w * (0.82f + 0.06f * sin(drift * 0.7f)) - originOffset.x, h * (0.86f + 0.05f * cos(drift)) - originOffset.y)
    drawCircle(
        brush = Brush.radialGradient(listOf(orb4, Color.Transparent), center = c4, radius = w * 0.65f),
        center = c4,
        radius = w * 0.65f,
    )
}

/**
 * Full-bleed ambient liquid mesh gradient backdrop.
 * Dark mode strictly uses pure OLED #000000 systemBackground.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val dark = LocalIsDarkTheme.current
    val transition = rememberInfiniteTransition(label = "liquid_mesh")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "drift_angle",
    )
    var rootSize by remember { mutableStateOf(IntSize.Zero) }

    CompositionLocalProvider(LocalAmbientBackdrop provides AmbientBackdropState(drift = drift, size = rootSize)) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(if (dark) Color(0xFF000000) else Color(0xFFEAF2FC))
                .onGloballyPositioned { coords -> rootSize = coords.size },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawAmbientMesh(
                    drift = drift,
                    dark = dark,
                    viewportWidth = size.width,
                    viewportHeight = size.height,
                )
            }
            content()
        }
    }
}

/**
 * True optical Liquid Glass surface implementing the exact material spec:
 * - Light: #FFFFFF @ 25% tint, 16px blur, 170% saturation, White @ 30% edge highlight
 * - Dark:  #1C1C1E @ 35% tint, 20px blur, 160% saturation, White @ 15% edge highlight
 *
 * The blur + saturation RenderEffect runs strictly on the clipped backdrop layer behind
 * the content, keeping text and iOS icons razor-sharp on all Android versions.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevated: Boolean = false,
    tintColor: Color? = null,
    elevation: Dp = if (elevated) 14.dp else 4.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val dark = LocalIsDarkTheme.current
    val tokens = remember(dark) { liquidGlassTokens(dark) }
    val backdrop = LocalAmbientBackdrop.current
    var positionInRoot by remember { mutableStateOf(Offset.Zero) }

    // Hardware-accelerated blur (16px light / 20px dark) + saturation (170% light / 160% dark)
    val backdropRenderEffect = remember(dark, tokens.blurPx, tokens.saturation) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val blur = RenderEffect.createBlurEffect(
                tokens.blurPx,
                tokens.blurPx,
                Shader.TileMode.CLAMP,
            )
            val satMatrix = AndroidColorMatrix().apply { setSaturation(tokens.saturation) }
            val satFilter = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(satMatrix))
            RenderEffect.createChainEffect(blur, satFilter).asComposeRenderEffect()
        } else {
            null
        }
    }

    val effectiveTint = remember(tokens, tintColor, dark) {
        if (tintColor != null) {
            tintColor.copy(alpha = tintColor.alpha.coerceAtLeast(if (dark) 0.55f else 0.72f))
        } else {
            tokens.tintColor.copy(alpha = tokens.tintOpacity)
        }
    }

    val edgeHighlight = remember(tokens.edgeHighlightAlpha) {
        Color.White.copy(alpha = tokens.edgeHighlightAlpha)
    }

    val shadowColor = if (dark) Color(0x80000000) else Color(0x181E3A5F)

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = if (dark) Color.White else Color(0xFF0A66D6)),
            onClick = onClick,
        )
    } else Modifier

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                positionInRoot = coords.positionInRoot()
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            )
            .clip(shape)
            .then(clickMod),
    ) {
        // Layer 1: Optical refracted backdrop (blurred 16px/20px + saturated 170%/160%)
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    renderEffect = backdropRenderEffect
                },
        ) {
            val vw = if (backdrop.size.width > 0) backdrop.size.width.toFloat() else size.width
            val vh = if (backdrop.size.height > 0) backdrop.size.height.toFloat() else size.height
            drawAmbientMesh(
                drift = backdrop.drift,
                dark = dark,
                viewportWidth = vw,
                viewportHeight = vh,
                originOffset = positionInRoot,
                saturationBoost = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 1.0f else tokens.saturation,
            )
        }

        // Layer 2: Exact tint fill (#FFFFFF 25% light / #1C1C1E 35% dark)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(effectiveTint),
        )

        // Layer 3: Exact edge highlight border (White 30% light / White 15% dark)
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            edgeHighlight,
                            edgeHighlight.copy(alpha = tokens.edgeHighlightAlpha * 0.55f),
                            edgeHighlight.copy(alpha = tokens.edgeHighlightAlpha * 0.75f),
                        )
                    ),
                    shape = shape,
                ),
        )

        // Layer 4: Crisp unblurred foreground content
        content()
    }
}

/**
 * Circular Liquid Glass action button (detached "+" or header icon button).
 */
@Composable
fun LiquidGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
    iconSize: Dp = 22.dp,
    accentFill: Boolean = false,
    tint: Color = if (accentFill) Color.White else MaterialTheme.colorScheme.onSurface,
) {
    LiquidGlassSurface(
        modifier = modifier.size(size),
        shape = CircleShape,
        elevated = true,
        tintColor = if (accentFill) MaterialTheme.colorScheme.primary else null,
        elevation = 12.dp,
        onClick = onClick,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * Compact 100% Offline glass pill badge with iOS wifi.slash icon.
 */
@Composable
fun OfflineGlassBadge(
    modifier: Modifier = Modifier,
) {
    val dark = LocalIsDarkTheme.current
    val accent = if (dark) Color(0xFF30D158) else Color(0xFF137A52)
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(accent.copy(alpha = if (dark) 0.18f else 0.14f))
            .border(1.dp, accent.copy(alpha = 0.30f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = IosIcons.WifiSlash,
            contentDescription = "100 percent offline",
            tint = accent,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = "Offline",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
            fontSize = 10.sp,
        )
    }
}

/**
 * iOS 26 floating Liquid Glass capsule Tab Bar with animated sliding lens pill
 * plus optional detached circular "+" glass button on the trailing side.
 */
data class GlassTabItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

@Composable
fun LiquidGlassTabBar(
    items: List<GlassTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onAddClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val dark = LocalIsDarkTheme.current
    val tokens = remember(dark) { liquidGlassTokens(dark) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .weight(1f)
                .height(64.dp),
            shape = CircleShape,
            elevated = true,
            elevation = 16.dp,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp),
            ) {
                val tabWidth = maxWidth / items.size.coerceAtLeast(1)
                val pillOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
                    label = "glass_lens_offset",
                )

                // Active sliding refractive lens pill
                Box(
                    modifier = Modifier
                        .offset(x = pillOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            if (dark) {
                                Color(0xFF2C2C2E).copy(alpha = 0.72f)
                            } else {
                                Color.White.copy(alpha = 0.55f)
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = tokens.edgeHighlightAlpha),
                            shape = CircleShape,
                        ),
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    items.forEachIndexed { idx, item ->
                        val selected = idx == selectedIndex
                        val tint by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            label = "tab_tint",
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { onSelect(idx) }
                                .testTag("nav_${item.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.icon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = tint,
                                fontSize = 10.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        if (onAddClick != null) {
            LiquidGlassCircleButton(
                icon = IosIcons.Plus,
                contentDescription = "Open document",
                onClick = onAddClick,
                size = 64.dp,
                iconSize = 26.dp,
                accentFill = true,
                modifier = Modifier.testTag("fab_open_document"),
            )
        }
    }
}
