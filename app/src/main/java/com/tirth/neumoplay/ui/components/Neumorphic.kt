package com.tirth.neumoplay.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import android.graphics.RectF
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tirth.neumoplay.ui.theme.NeumoPalette
import com.tirth.neumoplay.ui.theme.NeumoTheme

/**
 * Draws a raised dual-shadow neumorphic surface with rounded edges.
 */
fun Modifier.neumorphicRaised(
    palette: NeumoPalette,
    cornerRadius: Dp = 24.dp,
    elevation: Dp = 8.dp,
    surfaceColor: Color = palette.surface,
    accentGlowColor: Color? = null,
    showBorder: Boolean = true
): Modifier = this
    .drawBehind {
        val radiusPx = cornerRadius.toPx()
        val offsetPx = elevation.toPx() * 0.55f
        val blurPx = (elevation.toPx() * 1.45f).coerceAtLeast(1f)

        drawIntoCanvas { canvas ->
            val nativeCanvas = canvas.nativeCanvas

            // Optional subtle glow for primary/active buttons
            if (accentGlowColor != null) {
                val glowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    color = accentGlowColor.copy(alpha = if (palette.isDark) 0.42f else 0.30f).toArgb()
                    maskFilter = BlurMaskFilter(blurPx * 1.3f, BlurMaskFilter.Blur.NORMAL)
                }
                nativeCanvas.drawRoundRect(
                    RectF(0f, offsetPx * 0.5f, size.width, size.height + offsetPx * 0.5f),
                    radiusPx,
                    radiusPx,
                    glowPaint
                )
            }

            // Bottom-right dark shadow
            val darkPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = palette.shadowDark.copy(alpha = if (palette.isDark) 0.85f else 0.70f).toArgb()
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
            nativeCanvas.drawRoundRect(
                RectF(
                    offsetPx,
                    offsetPx,
                    size.width + offsetPx,
                    size.height + offsetPx
                ),
                radiusPx,
                radiusPx,
                darkPaint
            )

            // Top-left bright highlight
            val lightPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = palette.shadowLight.copy(alpha = if (palette.isDark) 0.65f else 0.92f).toArgb()
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
            nativeCanvas.drawRoundRect(
                RectF(
                    -offsetPx * 0.85f,
                    -offsetPx * 0.85f,
                    size.width - offsetPx * 0.85f,
                    size.height - offsetPx * 0.85f
                ),
                radiusPx,
                radiusPx,
                lightPaint
            )
        }
    }
    .clip(RoundedCornerShape(cornerRadius))
    .background(surfaceColor)
    .then(
        if (showBorder) {
            Modifier.border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.shadowLight.copy(alpha = if (palette.isDark) 0.50f else 0.85f),
                        Color.Transparent,
                        palette.shadowDark.copy(alpha = if (palette.isDark) 0.35f else 0.18f)
                    )
                ),
                shape = RoundedCornerShape(cornerRadius)
            )
        } else {
            Modifier
        }
    )

/**
 * Draws a recessed/inset neumorphic well for tracks, active toggles, and badges.
 */
fun Modifier.neumorphicInset(
    palette: NeumoPalette,
    cornerRadius: Dp = 18.dp,
    surfaceColor: Color = palette.surfaceInset
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .background(
        brush = Brush.linearGradient(
            colors = listOf(
                palette.shadowDark.copy(alpha = if (palette.isDark) 0.55f else 0.25f),
                surfaceColor,
                palette.shadowLight.copy(alpha = if (palette.isDark) 0.28f else 0.55f)
            )
        )
    )
    .border(
        width = 1.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                palette.shadowDark.copy(alpha = if (palette.isDark) 0.70f else 0.32f),
                Color.Transparent,
                palette.shadowLight.copy(alpha = if (palette.isDark) 0.30f else 0.72f)
            )
        ),
        shape = RoundedCornerShape(cornerRadius)
    )

@Composable
fun NeumoCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevation: Dp = 8.dp,
    accentGlow: Boolean = false,
    showShadow: Boolean = true,
    surfaceColor: Color = NeumoTheme.colors.surface,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = NeumoTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(stiffness = 600f),
        label = "card_scale"
    )
    val animatedElevation by animateDpAsState(
        targetValue = if (pressed && onClick != null) 3.dp else elevation,
        label = "card_elev"
    )

    val surfaceMod = if (showShadow) {
        Modifier.neumorphicRaised(
            palette = palette,
            cornerRadius = cornerRadius,
            elevation = animatedElevation,
            surfaceColor = surfaceColor,
            accentGlowColor = if (accentGlow) palette.accent else null
        )
    } else {
        Modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(surfaceColor)
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(cornerRadius))
    }

    Box(
        modifier = modifier
            .scale(scale)
            .then(surfaceMod)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        content = content
    )
}

@Composable
fun NeumoIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
    active: Boolean = false,
    primary: Boolean = false,
    showShadow: Boolean = true,
    elevation: Dp = 6.dp,
    tint: Color? = null,
    surfaceColor: Color? = null
) {
    val palette = NeumoTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "icon_btn_scale"
    )

    val bg = when {
        primary -> palette.accent
        surfaceColor != null -> surfaceColor
        active -> if (showShadow) palette.surfaceInset else palette.accent.copy(alpha = 0.24f)
        else -> palette.surface
    }
    val iconTint = when {
        tint != null -> tint
        primary -> Color.White
        active -> palette.accent
        else -> palette.onBackground
    }

    val shapeMod = when {
        !showShadow -> {
            Modifier
                .clip(CircleShape)
                .background(bg)
                .border(
                    width = 1.dp,
                    color = if (primary) Color.White.copy(alpha = 0.22f)
                    else if (active) palette.accent.copy(alpha = 0.45f)
                    else Color.White.copy(alpha = 0.14f),
                    shape = CircleShape
                )
        }
        active && !primary -> {
            Modifier.neumorphicInset(palette = palette, cornerRadius = size / 2, surfaceColor = bg)
        }
        else -> {
            Modifier.neumorphicRaised(
                palette = palette,
                cornerRadius = size / 2,
                elevation = if (pressed) 2.dp else elevation,
                surfaceColor = bg,
                accentGlowColor = if (primary) palette.accent else null
            )
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .then(shapeMod)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun NeumoPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    active: Boolean = false,
    primary: Boolean = false,
    showShadow: Boolean = true,
    cornerRadius: Dp = 20.dp
) {
    val palette = NeumoTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(stiffness = 650f),
        label = "pill_scale"
    )

    val bg = when {
        primary -> palette.accent
        active -> if (showShadow) palette.surfaceInset else palette.accent.copy(alpha = 0.22f)
        else -> if (showShadow) palette.surface else palette.playerOverlay
    }
    val fg = when {
        primary -> Color.White
        active -> palette.accent
        else -> if (showShadow) palette.onBackground else Color.White
    }

    val shapeMod = when {
        !showShadow -> {
            Modifier
                .clip(RoundedCornerShape(cornerRadius))
                .background(bg)
                .border(
                    width = 1.dp,
                    color = if (active || primary) palette.accent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(cornerRadius)
                )
        }
        active && !primary -> {
            Modifier.neumorphicInset(palette = palette, cornerRadius = cornerRadius, surfaceColor = bg)
        }
        else -> {
            Modifier.neumorphicRaised(
                palette = palette,
                cornerRadius = cornerRadius,
                elevation = if (pressed) 2.dp else 5.dp,
                surfaceColor = bg,
                accentGlowColor = if (primary) palette.accent else null
            )
        }
    }

    Box(
        modifier = modifier
            .scale(scale)
            .then(shapeMod)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = fg,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun NeumoBadge(
    text: String,
    accentColor: Color = NeumoTheme.colors.accent,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accentColor.copy(alpha = 0.16f))
            .border(1.dp, accentColor.copy(alpha = 0.32f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = accentColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            maxLines = 1
        )
    }
}

/**
 * Tactile neumorphic seekbar / slider with a recessed trough, gradient accent fill,
 * and raised glowing circular thumb.
 */
@Composable
fun NeumoSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    bufferedValue: Float = 0f,
    onValueChangeStart: (() -> Unit)? = null,
    onValueChangeFinished: (() -> Unit)? = null,
    trackHeight: Dp = 8.dp,
    thumbRadius: Dp = 9.dp,
    activeBrush: Brush? = null
) {
    val palette = NeumoTheme.colors
    val clamped = value.coerceIn(0f, 1f)
    val buffered = bufferedValue.coerceIn(0f, 1f)
    val fillBrush = activeBrush ?: Brush.horizontalGradient(
        colors = listOf(palette.accent, palette.accentSecondary)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val pad = thumbRadius.toPx()
                    val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                    val fraction = ((offset.x - pad) / usable).coerceIn(0f, 1f)
                    onValueChangeStart?.invoke()
                    onValueChange(fraction)
                    onValueChangeFinished?.invoke()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val pad = thumbRadius.toPx()
                        val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                        val fraction = ((offset.x - pad) / usable).coerceIn(0f, 1f)
                        onValueChangeStart?.invoke()
                        onValueChange(fraction)
                    },
                    onDragEnd = { onValueChangeFinished?.invoke() },
                    onDragCancel = { onValueChangeFinished?.invoke() },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val pad = thumbRadius.toPx()
                        val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                        val fraction = ((change.position.x - pad) / usable).coerceIn(0f, 1f)
                        onValueChange(fraction)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        ) {
            val pad = thumbRadius.toPx()
            val trackH = trackHeight.toPx()
            val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
            val centerY = size.height / 2f
            val trackTop = centerY - trackH / 2f
            val radius = CornerRadius(trackH / 2f, trackH / 2f)

            // Recessed track base
            drawRoundRect(
                color = palette.surfaceInset,
                topLeft = Offset(pad, trackTop),
                size = Size(usableW, trackH),
                cornerRadius = radius
            )
            // Subtle inner shadow top line
            drawRoundRect(
                color = palette.shadowDark.copy(alpha = if (palette.isDark) 0.55f else 0.25f),
                topLeft = Offset(pad, trackTop),
                size = Size(usableW, trackH * 0.4f),
                cornerRadius = radius
            )

            // Buffered progress
            if (buffered > 0f) {
                drawRoundRect(
                    color = palette.onSurfaceMuted.copy(alpha = 0.28f),
                    topLeft = Offset(pad, trackTop),
                    size = Size(usableW * buffered, trackH),
                    cornerRadius = radius
                )
            }

            // Active progress fill
            val fillW = usableW * clamped
            if (fillW > 0f) {
                drawRoundRect(
                    brush = fillBrush,
                    topLeft = Offset(pad, trackTop),
                    size = Size(fillW, trackH),
                    cornerRadius = radius
                )
            }

            // Thumb glow + raised circular knob
            val thumbCenter = Offset(pad + fillW, centerY)
            val r = thumbRadius.toPx()
            drawCircle(
                color = palette.accent.copy(alpha = 0.34f),
                radius = r * 1.55f,
                center = thumbCenter
            )
            drawCircle(
                color = palette.shadowDark.copy(alpha = 0.6f),
                radius = r,
                center = thumbCenter + Offset(1.5f, 2f)
            )
            drawCircle(
                color = if (palette.isDark) Color(0xFFEDF1FA) else Color.White,
                radius = r,
                center = thumbCenter
            )
            drawCircle(
                color = palette.accent,
                radius = r * 0.45f,
                center = thumbCenter
            )
        }
    }
}
