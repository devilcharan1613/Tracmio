package com.tracmio.app.ui.nativeapp

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun OnboardingDialog(
    settings: LiquidGlassSettings,
    palette: ThemePalette,
    isReplayMode: Boolean = false,
    onDismiss: () -> Unit = {},
    onComplete: (userName: String, currencySymbol: String) -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isSystemReducedMotionEnabled(context) }
    var name by remember(settings.userName) { mutableStateOf(settings.userName.ifBlank { "Charan" }) }
    var selectedCurrency by remember(settings.currencySymbol) { mutableStateOf(settings.currencySymbol.ifBlank { "₹" }) }
    var customCurrency by remember { mutableStateOf("") }
    var currencyMenuExpanded by remember { mutableStateOf(false) }
    var showCustomCurrency by remember {
        mutableStateOf(settings.currencySymbol !in LiquidGlassSettings.ALLOWED_CURRENCIES)
    }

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
            targetValue = 1.65f,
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
            targetValue = 1.65f,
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
            initialValue = -5f,
            targetValue = 5f,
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
        animationSpec = tween(if (reducedMotion) 0 else 420, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "welcome_entrance_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.background.copy(alpha = 0.82f),
                        palette.backgroundMid.copy(alpha = 0.86f),
                        palette.backgroundBottom.copy(alpha = 0.90f)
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
                    .padding(horizontal = 22.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Animated Sonar Pulse Rings + Floating Brand Badge
                Box(
                    modifier = Modifier.size(128.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .scale(pulse1)
                            .alpha(pulse1Alpha)
                            .border(1.8.dp, palette.primary, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .scale(pulse2)
                            .alpha(pulse2Alpha)
                            .border(1.5.dp, palette.secondary, CircleShape)
                    )
                    Box(modifier = Modifier.offset(y = badgeFloatY.dp)) {
                        TracmioBrandBadge(sizeDp = 76.dp, accent = palette.primary)
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontStyle = FontStyle.Italic
                                )
                            ) {
                                append("Trac")
                            }
                            withStyle(
                                SpanStyle(
                                    color = if (palette.isLight) palette.primary else Color(0xFF10E89A),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontStyle = FontStyle.Italic
                                )
                            ) {
                                append("mio")
                            }
                        },
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 34.sp,
                        letterSpacing = (-0.6).sp
                    )
                    Text(
                        text = "FINANCE & EXPENSES TRACKER",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.primary.copy(alpha = 0.14f),
                        modifier = Modifier.border(1.dp, palette.primary.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                    ) {
                        Text(
                            text = if (isReplayMode) "WELCOME SPLASH PREVIEW · v16.13" else "100% OFFLINE ENCRYPTED VAULT · v16.13",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    WelcomeFeaturePill("🔒", "100% Offline & Private", palette)
                    WelcomeFeaturePill("⚡", "UPI, Bank & UPI (Bharat)", palette)
                    WelcomeFeaturePill("📊", "Multi-Theme Reports", palette)
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Your Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("welcome_name_input")
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "DEFAULT CURRENCY",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surface.copy(alpha = 0.92f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.4.dp, palette.primary.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                                .clickable { currencyMenuExpanded = true }
                                .testTag("welcome_currency_selector")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (showCustomCurrency) customCurrency.ifBlank { "Other" } else currencyLabel(selectedCurrency),
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("⌄", color = palette.primary, fontSize = 22.sp)
                            }
                        }
                        DropdownMenu(
                            expanded = currencyMenuExpanded,
                            onDismissRequest = { currencyMenuExpanded = false },
                            modifier = Modifier.background(palette.surfaceElevated)
                        ) {
                            LiquidGlassSettings.ALLOWED_CURRENCIES.forEach { curr ->
                                DropdownMenuItem(
                                    text = { Text(currencyLabel(curr), color = palette.textPrimary) },
                                    onClick = {
                                        selectedCurrency = curr
                                        showCustomCurrency = false
                                        currencyMenuExpanded = false
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Other / Custom symbol", color = palette.textPrimary) },
                                onClick = {
                                    showCustomCurrency = true
                                    currencyMenuExpanded = false
                                }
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
                            modifier = Modifier.fillMaxWidth().testTag("welcome_custom_currency_input")
                        )
                    }
                }

                val resolvedCurrency = if (showCustomCurrency && customCurrency.isNotBlank()) {
                    customCurrency.trim()
                } else {
                    selectedCurrency.ifBlank { "₹" }
                }

                Button(
                    onClick = {
                        onComplete(name.trim().ifBlank { "Charan" }, resolvedCurrency)
                        if (isReplayMode) onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("welcome_get_started_button")
                ) {
                    Text(
                        if (isReplayMode) "Apply & Return to Studio" else "Get Started →",
                        color = palette.background,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }

                if (isReplayMode) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("welcome_close_preview_button")
                    ) {
                        Text("Close Splash Preview", color = palette.textSecondary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}


@Composable
private fun WelcomeFeaturePill(icon: String, label: String, palette: ThemePalette) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = palette.surface.copy(alpha = 0.78f),
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .border(1.dp, palette.primary.copy(alpha = 0.62f), RoundedCornerShape(999.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(icon, fontSize = 17.sp)
            Spacer(Modifier.width(10.dp))
            Text(label, color = palette.textPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun currencyLabel(symbol: String): String = when (symbol) {
    "₹" -> "₹ — Indian Rupee (INR)"
    "$" -> "$ — US Dollar (USD)"
    "€" -> "€ — Euro (EUR)"
    "£" -> "£ — British Pound (GBP)"
    else -> symbol
}
