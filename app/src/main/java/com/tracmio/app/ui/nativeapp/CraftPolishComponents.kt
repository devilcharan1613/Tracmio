package com.tracmio.app.ui.nativeapp

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Physical haptic feedback controller for Tracmio.
 * Differentiates subtle navigation/chip taps from satisfying confirmations,
 * hold-to-delete completions, and gentle error rejections.
 */
@Stable
class TracmioHaptics(
    private val view: View,
    private val haptic: HapticFeedback
) {
    fun tap() {
        val performed = runCatching {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }.getOrDefault(false)
        if (!performed) {
            runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
        }
    }

    fun confirm() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.KEYBOARD_TAP
        }
        val performed = runCatching { view.performHapticFeedback(constant) }.getOrDefault(false)
        if (!performed) {
            runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
        }
    }

    fun heavy() {
        runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    }

    fun error() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        val performed = runCatching { view.performHapticFeedback(constant) }.getOrDefault(false)
        if (!performed) {
            runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
        }
    }
}

@Composable
fun rememberTracmioHaptics(): TracmioHaptics {
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    return remember(view, haptic) { TracmioHaptics(view, haptic) }
}

/**
 * Purposeful press-down spring scale modifier so buttons and cards feel responsive.
 */
fun Modifier.tactilePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactile_press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Circular press-and-hold destructive button ("Hold to delete").
 * Sweeps a bright coral-red progress arc over [holdDurationMs] with progressive
 * spring scale and physical haptic confirmation upon completion.
 * A quick tap reveals a friendly inline hint instead of deleting by accident.
 */
@Composable
fun HoldToDeleteCircleButton(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    holdDurationMs: Int = 650,
    onQuickTapHint: (() -> Unit)? = null,
    contentDescriptionText: String = "Hold to delete"
) {
    val haptics = rememberTracmioHaptics()
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var isHolding by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isHolding) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "hold_delete_circle_scale"
    )
    val dangerColor = Color(0xFFFB7185)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                contentDescription = contentDescriptionText
                role = Role.Button
                onClick(label = contentDescriptionText) {
                    onDelete()
                    true
                }
            }
            .clip(CircleShape)
            .background(
                dangerColor.copy(alpha = 0.18f + (0.48f * progress.value))
            )
            .pointerInput(onDelete, holdDurationMs) {
                detectTapGestures(
                    onPress = {
                        isHolding = true
                        haptics.tap()
                        var completed = false
                        val fillJob = scope.launch {
                            progress.snapTo(0f)
                            progress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    durationMillis = holdDurationMs,
                                    easing = LinearEasing
                                )
                            )
                            completed = true
                            haptics.heavy()
                            onDelete()
                        }
                        tryAwaitRelease()
                        isHolding = false
                        if (!completed) {
                            fillJob.cancel()
                            val hadShortTap = progress.value < 0.85f
                            scope.launch {
                                progress.animateTo(
                                    0f,
                                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                                )
                            }
                            if (hadShortTap) {
                                onQuickTapHint?.invoke()
                            }
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 2.6.dp.toPx()
            val inset = strokePx / 2f
            drawCircle(
                color = dangerColor.copy(alpha = 0.45f),
                radius = (this.size.minDimension - strokePx) / 2f,
                style = Stroke(width = 1.2.dp.toPx())
            )
            if (progress.value > 0.01f) {
                drawArc(
                    color = dangerColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.value,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(this.size.width - strokePx, this.size.height - strokePx),
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = null,
            tint = if (progress.value > 0.4f) Color.White else dangerColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Illustrated, human-first empty state card with a layered Aurora glass emblem,
 * warm copy, and one clear primary CTA so empty views always feel inviting and actionable.
 */
@Composable
fun TracmioEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    palette: ThemePalette,
    modifier: Modifier = Modifier,
    accent: Color = palette.primary,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionTestTag: String? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    compact: Boolean = false
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isSystemReducedMotionEnabled(context) }
    val haptics = rememberTracmioHaptics()

    val floatOffsetY = if (reducedMotion) {
        0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "empty_state_float")
        val offset by infiniteTransition.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "empty_state_bob"
        )
        offset
    }

    if (compact) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .graphicsLayer { translationY = floatOffsetY * 0.5f }
            ) {
                GlassBadge3D(
                    icon = icon,
                    accent = accent,
                    sizeDp = 38.dp,
                    contentDescription = null
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2
                )
            }
            if (actionLabel != null && onAction != null) {
                TextButton(
                    onClick = {
                        haptics.tap()
                        onAction()
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier
                ) {
                    Text(
                        text = actionLabel,
                        color = accent,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(88.dp)
                .graphicsLayer { translationY = floatOffsetY }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.28f),
                            accent.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.52f
                    ),
                    radius = size.minDimension * 0.52f,
                    center = center
                )
                drawCircle(
                    color = accent.copy(alpha = 0.22f),
                    radius = size.minDimension * 0.42f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            GlassBadge3D(
                icon = icon,
                accent = accent,
                sizeDp = 56.dp,
                contentDescription = null
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = palette.textPrimary,
            textAlign = TextAlign.Center
        )

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        haptics.tap()
                        onAction()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier
                ) {
                    Text(
                        text = actionLabel,
                        color = palette.background,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    TextButton(
                        onClick = {
                            haptics.tap()
                            onSecondaryAction()
                        }
                    ) {
                        Text(
                            text = secondaryActionLabel,
                            color = palette.textSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Smooth diagonal glass shimmer skeleton for immediate perceived speed
 * while encrypted ledger streams warm up.
 */
@Composable
fun GlassShimmerBox(
    palette: ThemePalette,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isSystemReducedMotionEnabled(context) }

    val shimmerOffset = if (reducedMotion) {
        0.5f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "glass_shimmer")
        val progress by infiniteTransition.animateFloat(
            initialValue = -1f,
            targetValue = 2f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1350, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "glass_shimmer_progress"
        )
        progress
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        palette.surface.copy(alpha = 0.55f),
                        palette.primary.copy(alpha = 0.14f),
                        palette.surface.copy(alpha = 0.55f)
                    ),
                    start = Offset(shimmerOffset * 600f, 0f),
                    end = Offset((shimmerOffset + 0.8f) * 600f, 240f)
                )
            )
            .border(1.dp, palette.surfaceBorder.copy(alpha = 0.45f), shape)
    )
}

@Composable
fun DashboardShimmerSkeleton(
    palette: ThemePalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GlassShimmerBox(
            palette = palette,
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp),
            cornerRadius = 26.dp
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassShimmerBox(
                palette = palette,
                modifier = Modifier
                    .weight(1f)
                    .height(84.dp),
                cornerRadius = 20.dp
            )
            GlassShimmerBox(
                palette = palette,
                modifier = Modifier
                    .weight(1f)
                    .height(84.dp),
                cornerRadius = 20.dp
            )
        }
        GlassShimmerBox(
            palette = palette,
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp),
            cornerRadius = 22.dp
        )
        GlassShimmerBox(
            palette = palette,
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
            cornerRadius = 22.dp
        )
    }
}

/**
 * Brief floating pill toast used by HoldToDeleteCircleButton when tapped quickly.
 */
@Composable
fun HoldHintPill(
    visible: Boolean,
    text: String,
    palette: ThemePalette,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(220)),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFFFB7185).copy(alpha = 0.18f),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFB7185).copy(alpha = 0.65f))
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFB7185),
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

/**
 * Helper to trigger a temporary boolean banner (e.g. "Hold to delete") for [durationMs].
 */
fun kotlinx.coroutines.CoroutineScope.flashTemporaryHint(
    durationMs: Long = 1600L,
    setVisible: (Boolean) -> Unit
) {
    launch {
        setVisible(true)
        delay(durationMs)
        setVisible(false)
    }
}
