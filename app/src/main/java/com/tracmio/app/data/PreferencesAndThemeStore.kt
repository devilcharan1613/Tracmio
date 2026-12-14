package com.tracmio.app.data

import android.content.Context
import com.tracmio.app.ui.nativeapp.CustomThemeDesign
import com.tracmio.app.ui.nativeapp.LiquidGlassSelectiveConfig
import com.tracmio.app.ui.nativeapp.LiquidGlassSettings
import com.tracmio.app.ui.nativeapp.MoneyDisplayStyle
import com.tracmio.app.ui.nativeapp.PersonalPhotoConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class CashCountLine(
    val denomType: String,
    val value: Int,
    val count: Int
)

class PreferencesAndThemeStore(context: Context) {
    private val prefs = context.getSharedPreferences("tracmio_prefs", Context.MODE_PRIVATE)

    private val _settingsFlow = MutableStateFlow(getInitialSettings())
    val settingsFlow: StateFlow<LiquidGlassSettings> = _settingsFlow.asStateFlow()

    fun getInitialSettings(): LiquidGlassSettings {
        val uiScaleVal = prefs.getFloat("ui_scale", 1.0f)
        return LiquidGlassSettings(
            themePreset = prefs.getString("theme", "emerald") ?: "emerald",
            glassUiStyle = prefs.getString("ui_style", "ui1") ?: "ui1",
            wallpaperPreset = prefs.getString("wallpaper", "wp1") ?: "wp1",
            backgroundVisibility = prefs.getFloat("bg_visibility", 0.45f),
            wallpaperBlurDp = prefs.getFloat("bg_blur", 8f),
            glowIntensity = prefs.getFloat("glow_intensity", 0.75f),
            uiScale = uiScaleVal,
            deviceMotionEnabled = prefs.getBoolean("device_motion", false),
            animationStyle = prefs.getInt("anim_style", 1),
            customPrimaryHex = prefs.getString("custom_primary", "#00F5D4") ?: "#00F5D4",
            customSecondaryHex = prefs.getString("custom_secondary", "#A855F7") ?: "#A855F7",
            privacyMaskEnabled = prefs.getBoolean("privacy", false),
            privacyMaskActive = prefs.getBoolean("privacy", false),
            stealthModeActive = prefs.getBoolean("stealth", false),
            customWallpaperPath = prefs.getString("custom_wallpaper_path", null),
            userName = prefs.getString("user_name", "") ?: "",
            currencySymbol = prefs.getString("currency", "₹") ?: "₹",
            hasCompletedOnboarding = prefs.getBoolean("onboarding", false),
            roundUpEnabled = prefs.getBoolean("round_up", false),
            dashboardDensity = prefs.getString("dashboard_density", "compact") ?: "compact",
            activeCustomThemeId = prefs.getString("active_custom_theme_id", null)?.takeIf { it.isNotBlank() },
            customThemes = StudioPrefsCodec.decodeCustomThemes(prefs.getString("custom_themes_json", null)),
            moneyStyle = StudioPrefsCodec.decodeMoneyStyle(prefs.getString("money_style_json", null)),
            personalPhoto = StudioPrefsCodec.decodePersonalPhoto(prefs.getString("personal_photo_json", null)),
            iconScalePct = prefs.getInt("icon_scale_pct", 100).coerceIn(80, 120),
            iconFrameStyle = prefs.getString("icon_frame_style", "glass") ?: "glass",
            iconGlowPct = prefs.getInt("icon_glow_pct", 100).coerceIn(0, 150),
            cardSize = prefs.getString("card_size", "standard") ?: "standard",
            cardShape = prefs.getString("card_shape", "squircle") ?: "squircle",
            cardRadiusPx = prefs.getInt("card_radius_px", 22).coerceIn(8, 32),
            cardBorderWidthPx = prefs.getFloat("card_border_width_px", 1.35f).coerceIn(0.8f, 3.0f),
            cardBorderOpacity = prefs.getInt("card_border_opacity", 36).coerceIn(10, 90),
            uiScaleLevel = prefs.getFloat("ui_scale_level", 5.0f).coerceIn(3.0f, 7.0f),
            parallaxIntensity = prefs.getInt("parallax_intensity", 100).coerceIn(0, 150),
            liquidGlass = StudioPrefsCodec.decodeLiquidGlass(prefs.getString("liquid_glass_json", null))
        )
    }

    fun updateSettings(transform: (LiquidGlassSettings) -> LiquidGlassSettings) {
        val next = transform(_settingsFlow.value)
        prefs.edit()
            .putString("theme", next.themePreset)
            .putString("ui_style", next.glassUiStyle)
            .putString("wallpaper", next.wallpaperPreset)
            .putFloat("bg_visibility", next.backgroundVisibility)
            .putFloat("bg_blur", next.wallpaperBlurDp)
            .putFloat("glow_intensity", next.glowIntensity)
            .putFloat("ui_scale", next.uiScale)
            .putBoolean("device_motion", next.deviceMotionEnabled)
            .putInt("anim_style", next.animationStyle)
            .putString("custom_primary", next.customPrimaryHex)
            .putString("custom_secondary", next.customSecondaryHex)
            .putBoolean("privacy", next.privacyMaskActive)
            .putBoolean("stealth", next.stealthModeActive)
            .putString("custom_wallpaper_path", next.customWallpaperPath)
            .putString("user_name", next.userName)
            .putString("currency", next.currencySymbol)
            .putBoolean("onboarding", next.hasCompletedOnboarding)
            .putBoolean("round_up", next.roundUpEnabled)
            .putString("dashboard_density", next.dashboardDensity)
            .putString("active_custom_theme_id", next.activeCustomThemeId)
            .putString("custom_themes_json", StudioPrefsCodec.encodeCustomThemes(next.customThemes).toString())
            .putString("money_style_json", StudioPrefsCodec.encodeMoneyStyle(next.moneyStyle).toString())
            .putString("personal_photo_json", StudioPrefsCodec.encodePersonalPhoto(next.personalPhoto).toString())
            .putInt("icon_scale_pct", next.iconScalePct)
            .putString("icon_frame_style", next.iconFrameStyle)
            .putInt("icon_glow_pct", next.iconGlowPct)
            .putString("card_size", next.cardSize)
            .putString("card_shape", next.cardShape)
            .putInt("card_radius_px", next.cardRadiusPx)
            .putFloat("card_border_width_px", next.cardBorderWidthPx)
            .putInt("card_border_opacity", next.cardBorderOpacity)
            .putFloat("ui_scale_level", next.uiScaleLevel)
            .putInt("parallax_intensity", next.parallaxIntensity)
            .putString("liquid_glass_json", StudioPrefsCodec.encodeLiquidGlass(next.liquidGlass).toString())
            .apply()
        _settingsFlow.value = next
    }

    fun updateTheme(preset: String) = updateSettings { it.copy(themePreset = preset, activeCustomThemeId = null) }
    fun updatePrivacyMask(active: Boolean) = updateSettings { it.copy(privacyMaskEnabled = active, privacyMaskActive = active) }
    fun updateStealthMode(active: Boolean) = updateSettings { it.copy(stealthModeActive = active) }
    fun completeOnboarding(name: String, currency: String) =
        updateSettings { it.copy(userName = name, currencySymbol = currency, hasCompletedOnboarding = true) }

    fun hasSeededDefaults(): Boolean = prefs.getBoolean("seeded_defaults_v1", false)
    fun markSeededDefaults() = prefs.edit().putBoolean("seeded_defaults_v1", true).apply()

    fun getQuickSpendChips(): List<QuickSpendChip> {
        val raw = prefs.getString("quick_spend_chips", null)
        if (raw == null) {
            return listOf(
                QuickSpendChip("q1", "☕", "Tea", 20.0, "Food & Chai"),
                QuickSpendChip("q2", "🚌", "Auto", 50.0, "Transport & Travel"),
                QuickSpendChip("q3", "🍽️", "Lunch", 120.0, "Food & Chai"),
                QuickSpendChip("q4", "📱", "Recharge", 199.0, "SIM, WiFi & Bills")
            )
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val o = arr.getJSONObject(idx)
                QuickSpendChip(
                    id = o.optString("id", "q_$idx"),
                    emoji = o.optString("emoji", "⚡"),
                    title = o.optString("title", "Spend"),
                    amount = o.optDouble("amount", 0.0),
                    category = o.optString("category", "Other")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveQuickSpendChips(chips: List<QuickSpendChip>) {
        val arr = JSONArray()
        chips.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("emoji", c.emoji)
                put("title", c.title)
                put("amount", c.amount)
                put("category", c.category)
            })
        }
        prefs.edit().putString("quick_spend_chips", arr.toString()).apply()
    }

    fun getPendingRefunds(): List<PendingRefundItem> {
        val raw = prefs.getString("pending_refunds", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val o = arr.getJSONObject(idx)
                PendingRefundItem(
                    id = o.optString("id", "ref_$idx"),
                    title = o.optString("title", "Refund"),
                    source = o.optString("source", "Store / App"),
                    amount = o.optDouble("amount", 0.0),
                    expectedDate = o.optString("expectedDate", "Soon"),
                    isReceived = o.optBoolean("isReceived", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun savePendingRefunds(items: List<PendingRefundItem>) {
        val arr = JSONArray()
        items.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("title", r.title)
                put("source", r.source)
                put("amount", r.amount)
                put("expectedDate", r.expectedDate)
                put("isReceived", r.isReceived)
            })
        }
        prefs.edit().putString("pending_refunds", arr.toString()).apply()
    }

    fun getPinnedToolIds(): List<String> {
        val raw = prefs.getString("pinned_tool_ids", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    fun savePinnedToolIds(ids: List<String>) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        prefs.edit().putString("pinned_tool_ids", arr.toString()).apply()
    }

    fun isDailyReminderEnabled(): Boolean = prefs.getBoolean("daily_reminder_enabled", false)
    fun getDailyReminderTime(): Pair<Int, Int> =
        prefs.getInt("daily_reminder_hour", 21) to prefs.getInt("daily_reminder_minute", 0)

    fun saveDailyReminderConfig(enabled: Boolean, hour: Int, minute: Int) {
        prefs.edit()
            .putBoolean("daily_reminder_enabled", enabled)
            .putInt("daily_reminder_hour", hour)
            .putInt("daily_reminder_minute", minute)
            .apply()
    }

    fun isMonthlyBackupEnabled(): Boolean = prefs.getBoolean("monthly_backup_enabled", false)
    fun saveMonthlyBackupEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("monthly_backup_enabled", enabled).apply()
    }

    fun getDashboardCards(): List<DashboardCardConfig> {
        val raw = prefs.getString("dashboard_cards_v1", null) ?: return DEFAULT_DASHBOARD_CARDS
        return runCatching {
            parseDashboardCardsJson(JSONArray(raw))
        }.getOrDefault(DEFAULT_DASHBOARD_CARDS)
    }

    fun parseDashboardCardsJson(arr: JSONArray?): List<DashboardCardConfig> {
        if (arr == null) return DEFAULT_DASHBOARD_CARDS
        return runCatching {
            val parsed = mutableListOf<DashboardCardConfig>()
            val seen = mutableSetOf<DashboardCardId>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = runCatching { DashboardCardId.valueOf(obj.getString("id")) }.getOrNull() ?: continue
                if (seen.add(id)) {
                    val defaultVisible = DEFAULT_DASHBOARD_CARDS.firstOrNull { it.id == id }?.visible ?: true
                    parsed += DashboardCardConfig(id = id, visible = obj.optBoolean("visible", defaultVisible))
                }
            }
            DEFAULT_DASHBOARD_CARDS.forEach { def ->
                if (seen.add(def.id)) parsed += def
            }
            if (parsed.isEmpty()) DEFAULT_DASHBOARD_CARDS else parsed
        }.getOrDefault(DEFAULT_DASHBOARD_CARDS)
    }

    fun saveDashboardCards(cards: List<DashboardCardConfig>) {
        val arr = JSONArray()
        cards.forEach { card ->
            arr.put(JSONObject().apply {
                put("id", card.id.name)
                put("visible", card.visible)
            })
        }
        prefs.edit().putString("dashboard_cards_v1", arr.toString()).apply()
    }

    fun resetDashboardCards(): List<DashboardCardConfig> {
        prefs.edit().remove("dashboard_cards_v1").apply()
        return DEFAULT_DASHBOARD_CARDS
    }

    fun getCustomSubcategories(): Map<String, List<String>> {
        val raw = prefs.getString("custom_subcategories_v1", null) ?: return defaultSubcategoriesSeed()
        return runCatching {
            val obj = JSONObject(raw)
            val map = linkedMapOf<String, List<String>>()
            obj.keys().forEach { key ->
                val arr = obj.optJSONArray(key)
                if (arr != null) {
                    val items = (0 until arr.length()).mapNotNull { idx ->
                        arr.optString(idx).takeIf { it.isNotBlank() }
                    }.distinct()
                    if (items.isNotEmpty()) map[key] = items
                }
            }
            map
        }.getOrDefault(defaultSubcategoriesSeed())
    }

    fun saveCustomSubcategories(map: Map<String, List<String>>) {
        val obj = JSONObject()
        map.forEach { (cat, subs) ->
            val arr = JSONArray()
            subs.distinct().forEach { arr.put(it) }
            obj.put(cat, arr)
        }
        prefs.edit().putString("custom_subcategories_v1", obj.toString()).apply()
    }

    fun getHiddenDefaultCategories(): Set<String> {
        val raw = prefs.getString("hidden_default_categories_v1", null) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }.toSet()
        }.getOrDefault(emptySet())
    }

    fun saveHiddenDefaultCategories(hidden: Set<String>) {
        val arr = JSONArray()
        hidden.forEach { arr.put(it) }
        prefs.edit().putString("hidden_default_categories_v1", arr.toString()).apply()
    }

    private fun defaultSubcategoriesSeed(): Map<String, List<String>> = mapOf(
        "Food & Chai" to listOf("Chai / Coffee", "Tiffin", "Lunch", "Dinner", "Swiggy", "Zomato"),
        "Transport & Travel" to listOf("Auto", "Metro", "Bus", "Cab", "Train", "Flight"),
        "SIM, WiFi & Bills" to listOf("Mobile Recharge", "Jio Fiber", "Electricity", "Water", "Gas"),
        "Shopping & Personal" to listOf("Groceries", "Clothes", "Electronics", "Personal Care"),
        "Family & Income" to listOf("Salary", "Freelance", "Allowance", "Bonus", "Refund"),
        "Fuel & Commute" to listOf("Petrol", "Diesel", "EV Charge", "Parking"),
        "Rent & Housing" to listOf("Monthly Rent", "Maintenance", "Hostel / PG")
    )
}

object StudioPrefsCodec {
    fun encodeCustomThemes(themes: List<CustomThemeDesign>): JSONArray {
        val arr = JSONArray()
        themes.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("mode", t.mode)
                put("primaryHex", t.primaryHex)
                put("secondaryHex", t.secondaryHex)
                put("bgHex", t.bgHex)
                put("bgMidHex", t.bgMidHex)
                put("surfaceHex", t.surfaceHex)
                put("borderHex", t.borderHex)
                put("textHex", t.textHex)
                put("text2Hex", t.text2Hex)
                put("cardRadiusPx", t.cardRadiusPx)
                put("borderWidthPx", t.borderWidthPx.toDouble())
                put("borderOpacity", t.borderOpacity)
                put("glassBlurPx", t.glassBlurPx)
                put("glassOpacity", t.glassOpacity)
            })
        }
        return arr
    }

    fun decodeCustomThemes(raw: String?): List<CustomThemeDesign> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { decodeCustomThemesArray(JSONArray(raw)) }.getOrDefault(emptyList())
    }

    fun decodeCustomThemesArray(arr: JSONArray?): List<CustomThemeDesign> {
        if (arr == null) return emptyList()
        val list = mutableListOf<CustomThemeDesign>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id", "").trim()
            val name = o.optString("name", "").trim()
            if (id.isEmpty() || name.isEmpty()) continue
            list += CustomThemeDesign(
                id = id,
                name = name,
                mode = o.optString("mode", "dark").let { if (it == "light") "light" else "dark" },
                primaryHex = o.optString("primaryHex", "#00F5D4"),
                secondaryHex = o.optString("secondaryHex", "#A855F7"),
                bgHex = o.optString("bgHex", "#020C0F"),
                bgMidHex = o.optString("bgMidHex", "#051E26"),
                surfaceHex = o.optString("surfaceHex", "#07242C"),
                borderHex = o.optString("borderHex", "#38F5D4"),
                textHex = o.optString("textHex", "#F8FAFC"),
                text2Hex = o.optString("text2Hex", "#B9DCE0"),
                cardRadiusPx = o.optInt("cardRadiusPx", 22).coerceIn(8, 32),
                borderWidthPx = o.optDouble("borderWidthPx", 1.4).toFloat().coerceIn(0.8f, 3.0f),
                borderOpacity = o.optInt("borderOpacity", 42).coerceIn(10, 90),
                glassBlurPx = o.optInt("glassBlurPx", 22).coerceIn(0, 32),
                glassOpacity = o.optInt("glassOpacity", 78).coerceIn(40, 98)
            )
        }
        return list
    }

    fun encodeMoneyStyle(style: MoneyDisplayStyle): JSONObject = JSONObject().apply {
        put("preset", style.preset)
        put("fontFamily", style.fontFamily)
        put("fontWeight", style.fontWeight)
        put("sizeScalePct", style.sizeScalePct)
        put("letterSpacing", style.letterSpacing)
        put("treatment", style.treatment)
        put("incomeColorHex", style.incomeColorHex)
        put("expenseColorHex", style.expenseColorHex)
        put("savingsColorHex", style.savingsColorHex)
        put("balanceColorHex", style.balanceColorHex)
        put("netWorthColorHex", style.netWorthColorHex)
    }

    fun decodeMoneyStyle(raw: String?): MoneyDisplayStyle {
        if (raw.isNullOrBlank()) return MoneyDisplayStyle()
        return runCatching { decodeMoneyStyleObj(JSONObject(raw)) }.getOrDefault(MoneyDisplayStyle())
    }

    fun decodeMoneyStyleObj(o: JSONObject?): MoneyDisplayStyle {
        if (o == null) return MoneyDisplayStyle()
        return MoneyDisplayStyle(
            preset = o.optString("preset", "default"),
            fontFamily = o.optString("fontFamily", "display"),
            fontWeight = o.optInt("fontWeight", 800).coerceIn(600, 900),
            sizeScalePct = o.optInt("sizeScalePct", 100).coerceIn(85, 120),
            letterSpacing = o.optString("letterSpacing", "normal"),
            treatment = o.optString("treatment", "solid"),
            incomeColorHex = o.optString("incomeColorHex", ""),
            expenseColorHex = o.optString("expenseColorHex", ""),
            savingsColorHex = o.optString("savingsColorHex", ""),
            balanceColorHex = o.optString("balanceColorHex", ""),
            netWorthColorHex = o.optString("netWorthColorHex", "")
        )
    }

    fun encodePersonalPhoto(photo: PersonalPhotoConfig): JSONObject = JSONObject().apply {
        put("localPath", photo.localPath ?: JSONObject.NULL)
        put("zoomPct", photo.zoomPct)
        put("posX", photo.posX)
        put("posY", photo.posY)
        put("shape", photo.shape)
        put("overlayStrength", photo.overlayStrength)
        put("showInProfile", photo.showInProfile)
        put("showInWelcome", photo.showInWelcome)
        put("showInNetWorthCard", photo.showInNetWorthCard)
    }

    fun decodePersonalPhoto(raw: String?): PersonalPhotoConfig {
        if (raw.isNullOrBlank()) return PersonalPhotoConfig()
        return runCatching { decodePersonalPhotoObj(JSONObject(raw)) }.getOrDefault(PersonalPhotoConfig())
    }

    fun decodePersonalPhotoObj(o: JSONObject?): PersonalPhotoConfig {
        if (o == null) return PersonalPhotoConfig()
        val path = if (o.has("localPath") && !o.isNull("localPath")) {
            o.optString("localPath", "").takeIf { it.isNotBlank() }
        } else null
        return PersonalPhotoConfig(
            localPath = path,
            zoomPct = o.optInt("zoomPct", 100).coerceIn(100, 220),
            posX = o.optInt("posX", 50).coerceIn(0, 100),
            posY = o.optInt("posY", 50).coerceIn(0, 100),
            shape = o.optString("shape", "circle"),
            overlayStrength = o.optString("overlayStrength", "balanced"),
            showInProfile = o.optBoolean("showInProfile", true),
            showInWelcome = o.optBoolean("showInWelcome", false),
            showInNetWorthCard = o.optBoolean("showInNetWorthCard", false)
        )
    }

    fun encodeLiquidGlass(lg: LiquidGlassSelectiveConfig): JSONObject = JSONObject().apply {
        put("enabled", lg.enabled)
        put("icons", lg.icons)
        put("dashboardCards", lg.dashboardCards)
        put("transactionCards", lg.transactionCards)
        put("navigation", lg.navigation)
        put("surfaces", lg.surfaces)
        put("blurPx", lg.blurPx)
        put("tintOpacity", lg.tintOpacity)
    }

    fun decodeLiquidGlass(raw: String?): LiquidGlassSelectiveConfig {
        if (raw.isNullOrBlank()) return LiquidGlassSelectiveConfig()
        return runCatching { decodeLiquidGlassObj(JSONObject(raw)) }.getOrDefault(LiquidGlassSelectiveConfig())
    }

    fun decodeLiquidGlassObj(o: JSONObject?): LiquidGlassSelectiveConfig {
        if (o == null) return LiquidGlassSelectiveConfig()
        return LiquidGlassSelectiveConfig(
            enabled = o.optBoolean("enabled", false),
            icons = o.optBoolean("icons", true),
            dashboardCards = o.optBoolean("dashboardCards", true),
            transactionCards = o.optBoolean("transactionCards", true),
            navigation = o.optBoolean("navigation", true),
            surfaces = o.optBoolean("surfaces", true),
            blurPx = o.optInt("blurPx", 22).coerceIn(0, 32),
            tintOpacity = o.optInt("tintOpacity", 72).coerceIn(40, 96)
        )
    }
}
