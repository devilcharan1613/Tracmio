package com.tracmio.app.ui.nativeapp

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class OnboardingHighlight(
    val chipLabel: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentHex: Long
)

private val ONBOARDING_HIGHLIGHTS = listOf(
    OnboardingHighlight(
        chipLabel = "3-Sec Log",
        title = "Log a coffee in one tap",
        subtitle = "Inline math, UPI splits, and 1-tap quick chips keep tracking effortless.",
        icon = Icons.Rounded.Bolt,
        accentHex = 0xFF2DD4BF
    ),
    OnboardingHighlight(
        chipLabel = "Private",
        title = "Yours alone — 100% offline",
        subtitle = "No accounts, no cloud tracking, and triple-tap stealth whenever you're in public.",
        icon = Icons.Rounded.VerifiedUser,
        accentHex = 0xFF38BDF8
    ),
    OnboardingHighlight(
        chipLabel = "Daily Clarity",
        title = "Know what's safe to spend today",
        subtitle = "Smart budgets, spare-change jars, and calm insights that work quietly for you.",
        icon = Icons.Rounded.AutoAwesome,
        accentHex = 0xFFA78BFA
    )
)

@Composable
fun OnboardingDialog(
    settings: LiquidGlassSettings,
    palette: ThemePalette,
    isReplayMode: Boolean = false,
    onDismiss: () -> Unit = {},
    onStarterWalletsSelected: (Set<String>) -> Unit = {},
    onComplete: (userName: String, currencySymbol: String) -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isSystemReducedMotionEnabled(context) }
    val haptics = rememberTracmioHaptics()

    var name by remember(settings.userName) { mutableStateOf(settings.userName) }
    var selectedCurrency by remember(settings.currencySymbol) { mutableStateOf(settings.currencySymbol.ifBlank { "₹" }) }
    var customCurrency by remember { mutableStateOf("") }
    var showCustomCurrency by remember {
        mutableStateOf(settings.currencySymbol !in LiquidGlassSettings.ALLOWED_CURRENCIES)
    }
    var activeHighlightIndex by remember { mutableIntStateOf(0) }
    var selectedStarterWallets by remember { mutableStateOf(emptySet<String>()) }

    val pulse1: Float
    val pulse1Alpha: Float
    val pulse2: Float
    val pulse2Alpha: Float
    val badgeFloatY: Float
    if (reducedMotion) {
        pulse1 = 1.15f
        pulse1Alpha = 0.35f
        pulse2 = 1.35f
        pulse2Alpha = 0.22f
        badgeFloatY = 0f
    } else {
        val infinite = rememberInfiniteTransition(label = "welcome_splash_anim")
        val p1 by infinite.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.62f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
                repeatMode = RepeatMode.Restart
            ),
            label = "pulse_ring_1"
        )
        val p1a by infinite.animateFloat(
            initialValue = 0.55f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pulse_alpha_1"
        )
        val p2 by infinite.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.62f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, delayMillis = 900, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
                repeatMode = RepeatMode.Restart
            ),
            label = "pulse_ring_2"
        )
        val p2a by infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, delayMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pulse_alpha_2"
        )
        val bfy by infinite.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "badge_float"
        )
        pulse1 = p1
        pulse1Alpha = p1a
        pulse2 = p2
        pulse2Alpha = p2a
        badgeFloatY = bfy
    }

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val entranceScale by animateFloatAsState(
        targetValue = if (visible || reducedMotion) 1f else 0.94f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "welcome_entrance_scale"
    )

    val resolvedCurrency = if (showCustomCurrency && customCurrency.isNotBlank()) {
        customCurrency.trim()
    } else {
        selectedCurrency.ifBlank { "₹" }
    }
    val previewName = name.trim().ifBlank { "friend" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.background.copy(alpha = 0.84f),
                        palette.backgroundMid.copy(alpha = 0.88f),
                        palette.backgroundBottom.copy(alpha = 0.92f)
                    )
                )
            )
            .clickable(enabled = false) {}
            .systemBarsPadding()
            .imePadding()
            .padding(20.dp)
            .testTag("welcome_splash_overlay"),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            settings = settings,
            shape = RoundedCornerShape(30.dp),
            borderColor = palette.primary.copy(alpha = 0.55f),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .scale(entranceScale)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Animated Sonar Pulse Rings + Floating Brand Badge
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .scale(pulse1)
                            .alpha(pulse1Alpha)
                            .border(1.8.dp, palette.primary, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .scale(pulse2)
                            .alpha(pulse2Alpha)
                            .border(1.5.dp, palette.secondary, CircleShape)
                    )
                    Box(modifier = Modifier.offset(y = badgeFloatY.dp)) {
                        if (!settings.personalPhoto.localPath.isNullOrBlank() && settings.personalPhoto.showInWelcome) {
                            PersonalPhotoAvatar(
                                photo = settings.personalPhoto,
                                sizeDp = 72.dp,
                                accent = palette.primary
                            )
                        } else {
                            TracmioBrandBadge(sizeDp = 72.dp, accent = palette.primary)
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TracmioWordmark(fontSize = 32.sp)
                    Text(
                        text = "Track smart. Spend wise.",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.primary.copy(alpha = 0.14f),
                        modifier = Modifier.border(1.dp, palette.primary.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                    ) {
                        Text(
                            text = if (isReplayMode) "WELCOME PREVIEW · v16.13" else "100% PRIVATE & OFFLINE · v16.13",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.7.sp
                        )
                    }
                }

                // Interactive Quick-Value Preview Strip
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ONBOARDING_HIGHLIGHTS.forEachIndexed { index, item ->
                            val selected = index == activeHighlightIndex
                            val chipAccent = Color(item.accentHex)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) chipAccent.copy(alpha = 0.22f) else palette.surface)
                                    .border(
                                        1.1.dp,
                                        if (selected) chipAccent else palette.surfaceBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        haptics.tap()
                                        activeHighlightIndex = index
                                    }
                                    .padding(vertical = 8.dp, horizontal = 6.dp)
                            ) {
                                Text(
                                    text = item.chipLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) chipAccent else palette.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = activeHighlightIndex,
                        transitionSpec = {
                            val dir = if (targetState >= initialState) 1 else -1
                            (fadeIn(tween(200)) + slideInHorizontally(tween(220)) { dir * it / 6 })
                                .togetherWith(fadeOut(tween(150)) + slideOutHorizontally(tween(180)) { -dir * it / 6 })
                        },
                        label = "onboarding_value_card"
                    ) { idx ->
                        val highlight = ONBOARDING_HIGHLIGHTS[idx]
                        val accent = Color(highlight.accentHex)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.surface.copy(alpha = 0.85f))
                                .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassBadge3D(
                                icon = highlight.icon,
                                accent = accent,
                                sizeDp = 42.dp,
                                contentDescription = null
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = highlight.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = highlight.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }

                // Friendly Live Personalization
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("What should we call you?") },
                    placeholder = { Text("e.g. Alex") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("welcome_name_input")
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Pick your currency",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassSettings.ALLOWED_CURRENCIES.forEach { curr ->
                            val isSelected = !showCustomCurrency && selectedCurrency == curr
                            val chipInteraction = remember { MutableInteractionSource() }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .tactilePressScale(chipInteraction)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) palette.primary.copy(alpha = 0.26f) else palette.surface)
                                    .border(1.3.dp, if (isSelected) palette.primary else palette.surfaceBorder, RoundedCornerShape(14.dp))
                                    .clickable(interactionSource = chipInteraction, indication = null) {
                                        haptics.tap()
                                        showCustomCurrency = false
                                        selectedCurrency = curr
                                    }
                                    .padding(vertical = 11.dp)
                            ) {
                                Text(
                                    curr,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSelected) palette.primary else palette.textPrimary
                                )
                            }
                        }
                        val otherInteraction = remember { MutableInteractionSource() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1.2f)
                                .tactilePressScale(otherInteraction)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (showCustomCurrency) palette.primary.copy(alpha = 0.26f) else palette.surface)
                                .border(1.3.dp, if (showCustomCurrency) palette.primary else palette.surfaceBorder, RoundedCornerShape(14.dp))
                                .clickable(interactionSource = otherInteraction, indication = null) {
                                    haptics.tap()
                                    showCustomCurrency = !showCustomCurrency
                                }
                                .padding(vertical = 11.dp)
                        ) {
                            Text(
                                "Other",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (showCustomCurrency) palette.primary else palette.textPrimary
                            )
                        }
                    }
                    if (showCustomCurrency) {
                        OutlinedTextField(
                            value = customCurrency,
                            onValueChange = { if (it.length <= 4) customCurrency = it },
                            label = { Text("Custom Symbol (e.g. ¥, AED, RM)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (!isReplayMode) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "Optional starter accounts (0 added unless selected)",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("cash" to "Cash Wallet", "bank" to "Primary Bank").forEach { (id, label) ->
                                val checked = id in selectedStarterWallets
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (checked) palette.primary.copy(alpha = 0.22f) else palette.surface)
                                        .border(1.1.dp, if (checked) palette.primary else palette.surfaceBorder, RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptics.tap()
                                            selectedStarterWallets = if (checked) selectedStarterWallets - id else selectedStarterWallets + id
                                        }
                                        .padding(vertical = 9.dp, horizontal = 8.dp)
                                        .testTag("welcome_starter_wallet_$id")
                                ) {
                                    Text(
                                        text = "${if (checked) "✓ " else "+ "}$label",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (checked) palette.primary else palette.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Live personal greeting touch
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.primary.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Hey $previewName — your $resolvedCurrency money hub is ready in seconds.",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }

                val ctaInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        haptics.confirm()
                        onStarterWalletsSelected(selectedStarterWallets)
                        onComplete(name.trim(), resolvedCurrency)
                        if (isReplayMode) onDismiss()
                    },
                    interactionSource = ctaInteraction,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .tactilePressScale(ctaInteraction)
                        .testTag("welcome_get_started_button")
                ) {
                    Text(
                        if (isReplayMode) "Apply & Return to Studio" else "Let's Get Started →",
                        color = palette.background,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }

                if (isReplayMode) {
                    TextButton(
                        onClick = {
                            haptics.tap()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("welcome_close_preview_button")
                    ) {
                        Text("Close Splash Preview", color = palette.textSecondary, fontWeight = FontWeight.Bold)
                    }
                } else {
                    TextButton(
                        onClick = {
                            haptics.tap()
                            onStarterWalletsSelected(emptySet())
                            onComplete(name.trim(), resolvedCurrency)
                        },
                        modifier = Modifier.testTag("welcome_skip_empty_button")
                    ) {
                        Text("Skip · Start with Empty Vault", color = palette.textSecondary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
