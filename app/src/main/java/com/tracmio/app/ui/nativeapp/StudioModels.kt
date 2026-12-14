package com.tracmio.app.ui.nativeapp

import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

data class CustomThemeDesign(
    val id: String,
    val name: String,
    val mode: String = "dark",
    val primaryHex: String = "#00F5D4",
    val secondaryHex: String = "#A855F7",
    val bgHex: String = "#020C0F",
    val bgMidHex: String = "#051E26",
    val surfaceHex: String = "#07242C",
    val borderHex: String = "#38F5D4",
    val textHex: String = "#F8FAFC",
    val text2Hex: String = "#B9DCE0",
    val cardRadiusPx: Int = 22,
    val borderWidthPx: Float = 1.4f,
    val borderOpacity: Int = 42,
    val glassBlurPx: Int = 22,
    val glassOpacity: Int = 78
)

object SavedCustomThemeTemplates {
    val STARTERS: List<CustomThemeDesign> = listOf(
        CustomThemeDesign(
            id = "preset_aurora_prism",
            name = "Aurora Prism",
            mode = "dark",
            primaryHex = "#00F5D4",
            secondaryHex = "#A855F7",
            bgHex = "#020C0F",
            bgMidHex = "#051E26",
            surfaceHex = "#07242C",
            borderHex = "#38F5D4",
            textHex = "#F8FAFC",
            text2Hex = "#B9DCE0",
            cardRadiusPx = 22,
            borderWidthPx = 1.4f,
            borderOpacity = 42,
            glassBlurPx = 22,
            glassOpacity = 78
        ),
        CustomThemeDesign(
            id = "preset_sapphire_glass",
            name = "Sapphire Glass",
            mode = "dark",
            primaryHex = "#38BDF8",
            secondaryHex = "#818CF8",
            bgHex = "#061022",
            bgMidHex = "#0D1E3D",
            surfaceHex = "#11284E",
            borderHex = "#60A5FA",
            textHex = "#F8FAFC",
            text2Hex = "#CBD5E1",
            cardRadiusPx = 24,
            borderWidthPx = 1.5f,
            borderOpacity = 45,
            glassBlurPx = 24,
            glassOpacity = 76
        ),
        CustomThemeDesign(
            id = "preset_pearl_mint",
            name = "Pearl Mint Light",
            mode = "light",
            primaryHex = "#00897B",
            secondaryHex = "#0284C7",
            bgHex = "#ECF6F9",
            bgMidHex = "#F6FBFC",
            surfaceHex = "#FFFFFF",
            borderHex = "#00897B",
            textHex = "#0D2733",
            text2Hex = "#3B5D6E",
            cardRadiusPx = 22,
            borderWidthPx = 1.3f,
            borderOpacity = 32,
            glassBlurPx = 20,
            glassOpacity = 88
        ),
        CustomThemeDesign(
            id = "preset_obsidian_gold",
            name = "Obsidian Gold",
            mode = "dark",
            primaryHex = "#F5A623",
            secondaryHex = "#FBBF24",
            bgHex = "#100E09",
            bgMidHex = "#1C170D",
            surfaceHex = "#241D11",
            borderHex = "#F5A623",
            textHex = "#FFFBF0",
            text2Hex = "#D6CBB5",
            cardRadiusPx = 22,
            borderWidthPx = 1.4f,
            borderOpacity = 38,
            glassBlurPx = 22,
            glassOpacity = 80
        )
    )
}

enum class MoneyDisplayRole {
    NET_WORTH,
    INCOME,
    EXPENSE,
    SAVINGS,
    BALANCE
}

data class MoneyDisplayStyle(
    val preset: String = "default",
    val fontFamily: String = "display",
    val fontWeight: Int = 800,
    val sizeScalePct: Int = 100,
    val letterSpacing: String = "normal",
    val treatment: String = "solid",
    val incomeColorHex: String = "",
    val expenseColorHex: String = "",
    val savingsColorHex: String = "",
    val balanceColorHex: String = "",
    val netWorthColorHex: String = ""
)

data class MoneyPresetDefinition(
    val id: String,
    val label: String,
    val subtitle: String,
    val style: MoneyDisplayStyle
)

object MoneyTypographyPresets {
    val ALL: List<MoneyPresetDefinition> = listOf(
        MoneyPresetDefinition(
            id = "default",
            label = "Tracmio Adaptive",
            subtitle = "Crisp Space Grotesk · Theme colors",
            style = MoneyDisplayStyle(
                preset = "default",
                fontFamily = "display",
                fontWeight = 800,
                sizeScalePct = 100,
                letterSpacing = "normal",
                treatment = "solid"
            )
        ),
        MoneyPresetDefinition(
            id = "emerald_glass",
            label = "Emerald Glass",
            subtitle = "Lush mint gradient numerals",
            style = MoneyDisplayStyle(
                preset = "emerald_glass",
                fontFamily = "display",
                fontWeight = 800,
                sizeScalePct = 104,
                letterSpacing = "tight",
                treatment = "gradient",
                incomeColorHex = "#34D399",
                expenseColorHex = "#FB7185",
                savingsColorHex = "#00F5D4",
                balanceColorHex = "#E2FBF7",
                netWorthColorHex = "#5EEAD4"
            )
        ),
        MoneyPresetDefinition(
            id = "royal_gold",
            label = "Royal Gold",
            subtitle = "Editorial Plus Jakarta · Warm gold",
            style = MoneyDisplayStyle(
                preset = "royal_gold",
                fontFamily = "editorial",
                fontWeight = 800,
                sizeScalePct = 105,
                letterSpacing = "wide",
                treatment = "gradient",
                incomeColorHex = "#34D399",
                expenseColorHex = "#FB7185",
                savingsColorHex = "#FBBF24",
                balanceColorHex = "#FFFBEB",
                netWorthColorHex = "#FDE68A"
            )
        ),
        MoneyPresetDefinition(
            id = "ocean_cyan",
            label = "Ocean Cyan",
            subtitle = "JetBrains Mono · Neon glass glow",
            style = MoneyDisplayStyle(
                preset = "ocean_cyan",
                fontFamily = "mono",
                fontWeight = 700,
                sizeScalePct = 100,
                letterSpacing = "normal",
                treatment = "glass_glow",
                incomeColorHex = "#2DD4BF",
                expenseColorHex = "#F472B6",
                savingsColorHex = "#38BDF8",
                balanceColorHex = "#E0F2FE",
                netWorthColorHex = "#67E8F9"
            )
        ),
        MoneyPresetDefinition(
            id = "high_contrast",
            label = "High Contrast",
            subtitle = "Maximum clarity · Bold display",
            style = MoneyDisplayStyle(
                preset = "high_contrast",
                fontFamily = "display",
                fontWeight = 800,
                sizeScalePct = 108,
                letterSpacing = "normal",
                treatment = "solid",
                incomeColorHex = "#10B981",
                expenseColorHex = "#EF4444",
                savingsColorHex = "#0EA5E9",
                balanceColorHex = "#FFFFFF",
                netWorthColorHex = "#FFFFFF"
            )
        )
    )

    fun styleForPreset(presetId: String): MoneyDisplayStyle =
        ALL.firstOrNull { it.id == presetId }?.style ?: ALL.first().style
}

data class PersonalPhotoConfig(
    val localPath: String? = null,
    val zoomPct: Int = 100,
    val posX: Int = 50,
    val posY: Int = 50,
    val shape: String = "circle",
    val overlayStrength: String = "balanced",
    val showInProfile: Boolean = true,
    val showInWelcome: Boolean = false,
    val showInNetWorthCard: Boolean = false
)

data class LiquidGlassSelectiveConfig(
    val enabled: Boolean = false,
    val icons: Boolean = true,
    val dashboardCards: Boolean = true,
    val transactionCards: Boolean = true,
    val navigation: Boolean = true,
    val surfaces: Boolean = true,
    val blurPx: Int = 22,
    val tintOpacity: Int = 72
)

fun uiScaleFromLevel(level: Float): Float =
    (1.0f + (level.coerceIn(3.0f, 7.0f) - 5.0f) * 0.09f).coerceIn(0.8f, 1.3f)

fun levelFromUiScale(scale: Float): Float {
    val raw = 5.0f + (scale.coerceIn(0.8f, 1.3f) - 1.0f) / 0.09f
    return ((raw * 2f).roundToInt() / 2f).coerceIn(3.0f, 7.0f)
}

fun parseHexColorOrDefault(hex: String, fallback: Color): Color {
    val cleaned = hex.trim().removePrefix("#")
    if (cleaned.length != 6 && cleaned.length != 8) return fallback
    return runCatching {
        val value = cleaned.toLong(16)
        if (cleaned.length == 6) Color(0xFF000000L or value) else Color(value)
    }.getOrDefault(fallback)
}

fun CustomThemeDesign.toThemePalette(): ThemePalette {
    val isLight = mode.equals("light", ignoreCase = true)
    val p = parseHexColorOrDefault(primaryHex, if (isLight) Color(0xFF00897B) else Color(0xFF00F5D4))
    val s = parseHexColorOrDefault(secondaryHex, if (isLight) Color(0xFF0284C7) else Color(0xFFA855F7))
    val bg = parseHexColorOrDefault(bgHex, if (isLight) Color(0xFFECF6F9) else Color(0xFF020C0F))
    val bgMid = parseHexColorOrDefault(bgMidHex, if (isLight) Color(0xFFF6FBFC) else Color(0xFF051E26))
    val surfaceAlpha = (glassOpacity.coerceIn(35, 98) / 100f)
    val surfBase = parseHexColorOrDefault(surfaceHex, if (isLight) Color(0xFFFFFFFF) else Color(0xFF07242C))
    val borderAlpha = (borderOpacity.coerceIn(10, 90) / 100f)
    val borderColor = parseHexColorOrDefault(borderHex, p).copy(alpha = borderAlpha)
    val txt1 = parseHexColorOrDefault(textHex, if (isLight) Color(0xFF0D2733) else Color(0xFFF8FAFC))
    val txt2 = parseHexColorOrDefault(text2Hex, if (isLight) Color(0xFF3B5D6E) else Color(0xFFB9DCE0))
    return ThemePalette(
        id = "custom",
        displayName = name.ifBlank { "Custom Studio Theme" },
        isLight = isLight,
        primary = p,
        secondary = s,
        tertiary = if (isLight) Color(0xFF6366F1) else Color(0xFFFBBF24),
        background = bg,
        backgroundMid = bgMid,
        backgroundBottom = bg,
        surface = surfBase.copy(alpha = surfaceAlpha),
        surfaceElevated = surfBase.copy(alpha = (surfaceAlpha + 0.14f).coerceAtMost(0.98f)),
        surfaceBorder = borderColor,
        textPrimary = txt1,
        textSecondary = txt2,
        meshGlow1 = p,
        meshGlow2 = s
    )
}
