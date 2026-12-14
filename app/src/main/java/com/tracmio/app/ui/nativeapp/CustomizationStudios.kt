package com.tracmio.app.ui.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun IconStudioScreen(
    settings: LiquidGlassSettings,
    palette: ThemePalette,
    viewModel: NativeTracmioViewModel,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryRow by remember { mutableStateOf<Int?>(null) }
    var inspectedIcon by remember { mutableStateOf(TracmioIconCatalog.ALL_ICONS.first()) }

    val filteredIcons = remember(searchQuery, selectedCategoryRow) {
        val q = searchQuery.trim().lowercase()
        TracmioIconCatalog.ALL_ICONS.filter { spec ->
            (selectedCategoryRow == null || spec.row == selectedCategoryRow) &&
                (q.isEmpty() || spec.label.lowercase().contains(q) || spec.id.lowercase().contains(q) || spec.usage.lowercase().contains(q))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("icon_studio_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("icon_studio_back_button")
                ) {
                    Text("← Back", color = palette.primary, fontWeight = FontWeight.ExtraBold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Icon Studio · 48 Glass Badges", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                    Text("Unified 3D Neon Glass icon frame, scale & glow across all screens", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
            }
        }

        // Frame style + Scale + Glow controls
        item {
            LiquidGlassComponents(settings = settings, palette = palette) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("✨ Icon Frame & Optics", fontWeight = FontWeight.ExtraBold, color = palette.primary)
                    TextButton(
                        onClick = {
                            viewModel.updateSettings {
                                it.copy(iconScalePct = 100, iconFrameStyle = "glass", iconGlowPct = 100)
                            }
                            viewModel.postStatus("Icon Studio reset to defaults")
                        },
                        modifier = Modifier.testTag("icon_studio_reset_button")
                    ) {
                        Text("Reset", color = palette.secondary, fontWeight = FontWeight.Bold)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("glass" to "Glass Tile", "neon" to "Neon Rim", "minimal" to "Minimal").forEach { (id, label) ->
                        val sel = settings.iconFrameStyle == id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) palette.primary.copy(alpha = 0.24f) else palette.surface)
                                .border(1.2.dp, if (sel) palette.primary else palette.surfaceBorder, RoundedCornerShape(12.dp))
                                .clickable { viewModel.updateSettings { it.copy(iconFrameStyle = id) } }
                                .padding(vertical = 9.dp)
                                .testTag("icon_frame_$id")
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = if (sel) palette.primary else palette.textPrimary)
                        }
                    }
                }
                LiquidCapsuleSlider(
                    label = "Icon Badge Size",
                    value = settings.iconScalePct.toFloat(),
                    valueRange = 80f..120f,
                    displayText = "${settings.iconScalePct}%",
                    palette = palette,
                    onValueChange = { v -> viewModel.updateSettings { it.copy(iconScalePct = v.toInt().coerceIn(80, 120)) } },
                    onStepMinus = { viewModel.updateSettings { it.copy(iconScalePct = (it.iconScalePct - 5).coerceAtLeast(80)) } },
                    onStepPlus = { viewModel.updateSettings { it.copy(iconScalePct = (it.iconScalePct + 5).coerceAtMost(120)) } }
                )
                LiquidCapsuleSlider(
                    label = "Icon Glow Intensity",
                    value = settings.iconGlowPct.toFloat(),
                    valueRange = 0f..150f,
                    displayText = "${settings.iconGlowPct}%",
                    palette = palette,
                    onValueChange = { v -> viewModel.updateSettings { it.copy(iconGlowPct = v.toInt().coerceIn(0, 150)) } },
                    onStepMinus = { viewModel.updateSettings { it.copy(iconGlowPct = (it.iconGlowPct - 10).coerceAtLeast(0)) } },
                    onStepPlus = { viewModel.updateSettings { it.copy(iconGlowPct = (it.iconGlowPct + 10).coerceAtMost(150)) } }
                )
            }
        }

        // Inspected icon detail preview
        item {
            val inspectedColor = parseHexColorOrDefault(inspectedIcon.accentHex, palette.primary)
            LiquidGlassComponents(settings = settings, palette = palette) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TracmioIconBadge(
                        iconId = inspectedIcon.id,
                        settings = settings,
                        accent = inspectedColor,
                        sizeDp = 58.dp,
                        selected = true,
                        contentDescription = inspectedIcon.label
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(inspectedIcon.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                            Surface(shape = RoundedCornerShape(8.dp), color = inspectedColor.copy(alpha = 0.18f)) {
                                Text(inspectedIcon.category, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = inspectedColor, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(inspectedIcon.usage, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        Text("Asset ID: ic_tracmio_${inspectedIcon.id}", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                    }
                }
            }
        }

        // Search & Category filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search 48 icons by name or usage") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("icon_studio_search_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TracmioIconCatalog.CATEGORIES.forEach { (rowId, label) ->
                        val sel = selectedCategoryRow == rowId
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) palette.primary else palette.surface)
                                .border(1.dp, if (sel) palette.primary else palette.surfaceBorder, RoundedCornerShape(12.dp))
                                .clickable { selectedCategoryRow = rowId }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("icon_cat_${rowId ?: "all"}")
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.background else palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 4-column grid of filtered icons
        val rows = filteredIcons.chunked(4)
        items(rows.size) { rowIdx ->
            val chunk = rows[rowIdx]
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                chunk.forEach { spec ->
                    val iconAccent = parseHexColorOrDefault(spec.accentHex, palette.primary)
                    val isSelected = inspectedIcon.id == spec.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) iconAccent.copy(alpha = 0.16f) else palette.surface)
                            .border(1.2.dp, if (isSelected) iconAccent else palette.surfaceBorder, RoundedCornerShape(16.dp))
                            .clickable { inspectedIcon = spec }
                            .padding(horizontal = 6.dp, vertical = 10.dp)
                            .testTag("icon_tile_${spec.id}")
                    ) {
                        TracmioIconBadge(
                            iconId = spec.id,
                            settings = settings,
                            accent = iconAccent,
                            sizeDp = 42.dp,
                            selected = isSelected,
                            contentDescription = spec.label
                        )
                        Text(
                            text = spec.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                repeat(4 - chunk.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun MoneyTypographyDialog(
    settings: LiquidGlassSettings,
    palette: ThemePalette,
    onUpdate: (MoneyDisplayStyle) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(settings.moneyStyle) { mutableStateOf(settings.moneyStyle) }
    val previewSettings = remember(settings, draft) { settings.copy(moneyStyle = draft) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            settings = settings,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 540.dp)
                .testTag("money_typography_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Money Typography Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = palette.primary)
                        Text("Customize currency font, treatment & role colors", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    TextButton(onClick = { draft = MoneyDisplayStyle() }) {
                        Text("Reset", color = palette.secondary, fontWeight = FontWeight.Bold)
                    }
                }

                // Live Preview
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.surfaceBorder, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("LIVE AMOUNT PREVIEW", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, fontWeight = FontWeight.Bold)
                    AnimatedCurrencyText(
                        targetValue = 84250.0,
                        currencySymbol = settings.currencySymbol,
                        stealth = false,
                        mask = false,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                        settings = previewSettings,
                        role = MoneyDisplayRole.NET_WORTH
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        AnimatedCurrencyText(
                            targetValue = 52000.0,
                            currencySymbol = "+${settings.currencySymbol}",
                            stealth = false,
                            mask = false,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color(0xFF34D399),
                            settings = previewSettings,
                            role = MoneyDisplayRole.INCOME
                        )
                        AnimatedCurrencyText(
                            targetValue = 18400.0,
                            currencySymbol = "-${settings.currencySymbol}",
                            stealth = false,
                            mask = false,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color(0xFFFB7185),
                            settings = previewSettings,
                            role = MoneyDisplayRole.EXPENSE
                        )
                    }
                }

                // 5 Presets
                Text("Quick Presets", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.textSecondary)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MoneyTypographyPresets.ALL.forEach { presetDef ->
                        val sel = draft.preset == presetDef.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) palette.primary else palette.surface)
                                .border(1.dp, if (sel) palette.primary else palette.surfaceBorder, RoundedCornerShape(12.dp))
                                .clickable { draft = presetDef.style }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("money_preset_${presetDef.id}")
                        ) {
                            Text(presetDef.label, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.background else palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Font family & Weight
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("display" to "Display", "editorial" to "Editorial", "mono" to "Mono").forEach { (id, label) ->
                        val sel = draft.fontFamily == id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) palette.primary.copy(alpha = 0.22f) else palette.surface)
                                .border(1.dp, if (sel) palette.primary else palette.surfaceBorder, RoundedCornerShape(12.dp))
                                .clickable { draft = draft.copy(fontFamily = id) }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.primary else palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Treatment & Spacing
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("solid" to "Solid", "gradient" to "Gradient", "glass_glow" to "Glass Glow").forEach { (id, label) ->
                        val sel = draft.treatment == id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) palette.primary.copy(alpha = 0.22f) else palette.surface)
                                .border(1.dp, if (sel) palette.primary else palette.surfaceBorder, RoundedCornerShape(12.dp))
                                .clickable { draft = draft.copy(treatment = id) }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.primary else palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("tight" to "Tight", "normal" to "Normal", "wide" to "Wide").forEach { (id, label) ->
                        val sel = draft.letterSpacing == id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) palette.secondary.copy(alpha = 0.22f) else palette.surface)
                                .border(1.dp, if (sel) palette.secondary else palette.surfaceBorder, RoundedCornerShape(12.dp))
                                .clickable { draft = draft.copy(letterSpacing = id) }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.secondary else palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Size Scale: ${draft.sizeScalePct}%", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    Text("Weight: ${draft.fontWeight}", style = MaterialTheme.typography.labelSmall, color = palette.primary, modifier = Modifier.clickable {
                        draft = draft.copy(fontWeight = if (draft.fontWeight >= 800) 700 else 800)
                    })
                }
                Slider(
                    value = draft.sizeScalePct.toFloat(),
                    onValueChange = { draft = draft.copy(sizeScalePct = it.toInt().coerceIn(90, 115)) },
                    valueRange = 90f..115f
                )

                // Role hex overrides
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = draft.netWorthColorHex,
                        onValueChange = { draft = draft.copy(netWorthColorHex = it.take(9)) },
                        label = { Text("Net Worth Hex") },
                        placeholder = { Text("Default") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = draft.incomeColorHex,
                        onValueChange = { draft = draft.copy(incomeColorHex = it.take(9)) },
                        label = { Text("Income Hex") },
                        placeholder = { Text("Default") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = draft.expenseColorHex,
                        onValueChange = { draft = draft.copy(expenseColorHex = it.take(9)) },
                        label = { Text("Expense Hex") },
                        placeholder = { Text("Default") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = draft.savingsColorHex,
                        onValueChange = { draft = draft.copy(savingsColorHex = it.take(9)) },
                        label = { Text("Savings Hex") },
                        placeholder = { Text("Default") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel", color = palette.textSecondary)
                    }
                    Button(
                        onClick = {
                            onUpdate(draft)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                        modifier = Modifier.weight(1f).testTag("money_typography_apply_button")
                    ) {
                        Text("Apply Style", color = palette.background, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
fun PersonalPhotoDialog(
    settings: LiquidGlassSettings,
    palette: ThemePalette,
    hostCallbacks: NativeHostCallbacks,
    viewModel: NativeTracmioViewModel,
    onDismiss: () -> Unit
) {
    val photo = settings.personalPhoto
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            settings = settings,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 520.dp)
                .testTag("personal_photo_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Personal Photo Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = palette.primary)
                Text("100% local avatar stored inside your private app vault — never uploaded.", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!photo.localPath.isNullOrBlank()) {
                        PersonalPhotoAvatar(photo = photo, sizeDp = 72.dp, accent = palette.primary)
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(palette.surface)
                                .border(1.4.dp, palette.surfaceBorder, CircleShape)
                        ) {
                            Text("No Photo", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { hostCallbacks.pickPersonalPhotoImage() },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                            modifier = Modifier.fillMaxWidth().testTag("personal_photo_pick_button")
                        ) {
                            Text(if (photo.localPath.isNullOrBlank()) "Pick Personal Photo" else "Change Photo", color = palette.background, fontWeight = FontWeight.ExtraBold)
                        }
                        if (!photo.localPath.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = { viewModel.removePersonalPhoto() },
                                modifier = Modifier.fillMaxWidth().testTag("personal_photo_remove_button")
                            ) {
                                Text("Remove Photo", color = Color(0xFFFB7185), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Frame Shape
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("circle" to "Circle", "squircle" to "Squircle", "rounded" to "Rounded").forEach { (id, label) ->
                        val sel = photo.shape == id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) palette.primary.copy(alpha = 0.22f) else palette.surface)
                                .border(1.dp, if (sel) palette.primary else palette.surfaceBorder, RoundedCornerShape(12.dp))
                                .clickable { viewModel.updateSettings { it.copy(personalPhoto = it.personalPhoto.copy(shape = id)) } }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.primary else palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Overlay Strength
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("soft" to "Soft Tint", "balanced" to "Balanced", "deep" to "Deep Tint").forEach { (id, label) ->
                        val sel = photo.overlayStrength == id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) palette.secondary.copy(alpha = 0.22f) else palette.surface)
                                .border(1.dp, if (sel) palette.secondary else palette.surfaceBorder, RoundedCornerShape(12.dp))
                                .clickable { viewModel.updateSettings { it.copy(personalPhoto = it.personalPhoto.copy(overlayStrength = id)) } }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.secondary else palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                LiquidCapsuleSlider(
                    label = "Zoom",
                    value = photo.zoomPct.toFloat(),
                    valueRange = 100f..220f,
                    displayText = "${photo.zoomPct}%",
                    palette = palette,
                    onValueChange = { v -> viewModel.updateSettings { it.copy(personalPhoto = it.personalPhoto.copy(zoomPct = v.toInt().coerceIn(100, 220))) } },
                    onStepMinus = { viewModel.updateSettings { it.copy(personalPhoto = it.personalPhoto.copy(zoomPct = (it.personalPhoto.zoomPct - 10).coerceAtLeast(100))) } },
                    onStepPlus = { viewModel.updateSettings { it.copy(personalPhoto = it.personalPhoto.copy(zoomPct = (it.personalPhoto.zoomPct + 10).coerceAtMost(220))) } }
                )
                LiquidCapsuleSlider(
                    label = "Horizontal Pan",
                    value = photo.posX.toFloat(),
                    valueRange = 0f..100f,
                    displayText = "${photo.posX}%",
                    palette = palette,
                    onValueChange = { v -> viewModel.updateSettings { it.copy(personalPhoto = it.personalPhoto.copy(posX = v.toInt().coerceIn(0, 100))) } },
                    onStepMinus = { viewModel.updateSettings { it.copy(personalPhoto = it.personalPhoto.copy(posX = (it.personalPhoto.posX - 5).coerceAtLeast(0))) } },
                    onStepPlus = { viewModel.updateSettings { it.copy(personalPhoto = it.personalPhoto.copy(posX = (it.personalPhoto.posX + 5).coerceAtMost(100))) } }
                )
                LiquidCapsuleSlider(
                    label = "Vertical Pan",
                    value = photo.posY.toFloat(),
                    valueRange = 0f..100f,
                    displayText = "${photo.posY}%",
                    palette = palette,
                    onValueChange = { v -> viewModel.updateSettings { it.copy(personalPhoto = it.personalPhoto.copy(posY = v.toInt().coerceIn(0, 100))) } },
                    onStepMinus = { viewModel.updateSettings { it.copy(personalPhoto = it.personalPhoto.copy(posY = (it.personalPhoto.posY - 5).coerceAtLeast(0))) } },
                    onStepPlus = { viewModel.updateSettings { it.copy(personalPhoto = it.personalPhoto.copy(posY = (it.personalPhoto.posY + 5).coerceAtMost(100))) } }
                )

                // Placement switches
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show in Top Bar Avatar", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    Switch(checked = photo.showInProfile, onCheckedChange = { v -> viewModel.updateSettings { it.copy(personalPhoto = it.personalPhoto.copy(showInProfile = v)) } })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show in Welcome Splash", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    Switch(checked = photo.showInWelcome, onCheckedChange = { v -> viewModel.updateSettings { it.copy(personalPhoto = it.personalPhoto.copy(showInWelcome = v)) } })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show Subtle Card Portrait", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    Switch(checked = photo.showInNetWorthCard, onCheckedChange = { v -> viewModel.updateSettings { it.copy(personalPhoto = it.personalPhoto.copy(showInNetWorthCard = v)) } })
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Done", color = palette.background, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
fun SavedCustomThemesCard(
    settings: LiquidGlassSettings,
    palette: ThemePalette,
    viewModel: NativeTracmioViewModel,
    hostCallbacks: NativeHostCallbacks
) {
    var editingTheme by remember { mutableStateOf<CustomThemeDesign?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }

    LiquidGlassComponents(settings = settings, palette = palette) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("🎨 Saved Custom Themes (${settings.customThemes.size})", fontWeight = FontWeight.ExtraBold, color = palette.primary)
                Text("Full 9-token palette + glass geometry + JSON import/export", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }
            OutlinedButton(
                onClick = {
                    editingTheme = CustomThemeDesign(
                        id = "custom_${System.currentTimeMillis()}",
                        name = "My Glass Theme"
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("custom_theme_new_button")
            ) {
                Text("+ New", color = palette.primary, fontWeight = FontWeight.ExtraBold)
            }
        }

        Text("Starter Templates", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SavedCustomThemeTemplates.STARTERS.forEach { starter ->
                val isActive = settings.activeCustomThemeId == starter.id
                val pColor = parseHexColorOrDefault(starter.primaryHex, palette.primary)
                val sColor = parseHexColorOrDefault(starter.secondaryHex, palette.secondary)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(parseHexColorOrDefault(starter.bgMidHex, palette.backgroundMid))
                        .border(if (isActive) 2.dp else 1.dp, if (isActive) pColor else palette.surfaceBorder, RoundedCornerShape(14.dp))
                        .clickable { viewModel.applyCustomThemeDesign(starter) }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                        .testTag("starter_theme_${starter.id}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(pColor))
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(sColor))
                        Text(starter.name, style = MaterialTheme.typography.labelSmall, color = parseHexColorOrDefault(starter.textHex, Color.White), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (settings.customThemes.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                settings.customThemes.forEach { design ->
                    val isActive = settings.activeCustomThemeId == design.id
                    val pColor = parseHexColorOrDefault(design.primaryHex, palette.primary)
                    val sColor = parseHexColorOrDefault(design.secondaryHex, palette.secondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isActive) palette.primary.copy(alpha = 0.14f) else palette.surface)
                            .border(1.2.dp, if (isActive) palette.primary else palette.surfaceBorder, RoundedCornerShape(14.dp))
                            .clickable { viewModel.applyCustomThemeDesign(design) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(pColor))
                            Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(sColor))
                            Column {
                                Text(design.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                                Text("${design.mode.uppercase()} · R${design.cardRadiusPx} · Blur ${design.glassBlurPx}px", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { editingTheme = design }) { Text("Edit", color = palette.primary) }
                            TextButton(onClick = { viewModel.duplicateCustomThemeDesign(design) }) { Text("Dup", color = palette.secondary) }
                            TextButton(onClick = { viewModel.deleteCustomThemeDesign(design.id) }) { Text("Del", color = Color(0xFFFB7185)) }
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    if (settings.customThemes.isEmpty()) {
                        viewModel.postStatus("Save at least one custom theme to export")
                    } else {
                        hostCallbacks.copyToClipboard(viewModel.exportCustomThemesJson())
                    }
                },
                modifier = Modifier.weight(1f).testTag("custom_theme_export_button")
            ) {
                Text("Export JSON", color = palette.primary, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { showImportDialog = true },
                modifier = Modifier.weight(1f).testTag("custom_theme_import_button")
            ) {
                Text("Import JSON", color = palette.secondary, fontWeight = FontWeight.Bold)
            }
        }
    }

    editingTheme?.let { initial ->
        CustomThemeEditorDialog(
            initial = initial,
            settings = settings,
            palette = palette,
            onSave = { saved ->
                viewModel.saveCustomThemeDesign(saved)
                editingTheme = null
            },
            onDismiss = { editingTheme = null }
        )
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showImportDialog = false }) {
            GlassCard(settings = settings, shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Import Custom Themes JSON", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = palette.primary)
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = { jsonInput = it },
                        label = { Text("Paste Custom Theme JSON") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().testTag("custom_theme_import_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showImportDialog = false }, modifier = Modifier.weight(1f)) {
                            Text("Cancel", color = palette.textSecondary)
                        }
                        Button(
                            onClick = {
                                val count = viewModel.importCustomThemesJson(jsonInput)
                                if (count > 0) showImportDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                            modifier = Modifier.weight(1f).testTag("custom_theme_import_confirm")
                        ) {
                            Text("Import", color = palette.background, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomThemeEditorDialog(
    initial: CustomThemeDesign,
    settings: LiquidGlassSettings,
    palette: ThemePalette,
    onSave: (CustomThemeDesign) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var mode by remember { mutableStateOf(initial.mode) }
    var primaryHex by remember { mutableStateOf(initial.primaryHex) }
    var secondaryHex by remember { mutableStateOf(initial.secondaryHex) }
    var bgHex by remember { mutableStateOf(initial.bgHex) }
    var bgMidHex by remember { mutableStateOf(initial.bgMidHex) }
    var surfaceHex by remember { mutableStateOf(initial.surfaceHex) }
    var borderHex by remember { mutableStateOf(initial.borderHex) }
    var textHex by remember { mutableStateOf(initial.textHex) }
    var text2Hex by remember { mutableStateOf(initial.text2Hex) }
    var radius by remember { mutableIntStateOf(initial.cardRadiusPx) }
    var borderWidth by remember { mutableFloatStateOf(initial.borderWidthPx) }
    var blurPx by remember { mutableIntStateOf(initial.glassBlurPx) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        GlassCard(
            settings = settings,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier.fillMaxWidth().padding(16.dp).widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Custom Theme Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = palette.primary)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Theme Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("dark" to "Dark Mode", "light" to "Light Mode").forEach { (id, label) ->
                        val sel = mode == id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                .background(if (sel) palette.primary else palette.surface)
                                .clickable { mode = id }.padding(vertical = 8.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.background else palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = primaryHex, onValueChange = { primaryHex = it }, label = { Text("Primary Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = secondaryHex, onValueChange = { secondaryHex = it }, label = { Text("Secondary Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = bgHex, onValueChange = { bgHex = it }, label = { Text("Bg Top Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = bgMidHex, onValueChange = { bgMidHex = it }, label = { Text("Bg Mid Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = surfaceHex, onValueChange = { surfaceHex = it }, label = { Text("Surface Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = borderHex, onValueChange = { borderHex = it }, label = { Text("Border Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = textHex, onValueChange = { textHex = it }, label = { Text("Text Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = text2Hex, onValueChange = { text2Hex = it }, label = { Text("Muted Text Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("Radius: ${radius}px · Border: ${"%.1f".format(borderWidth)}px · Blur: ${blurPx}px", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                Slider(value = radius.toFloat(), onValueChange = { radius = it.toInt().coerceIn(8, 32) }, valueRange = 8f..32f)
                Slider(value = borderWidth, onValueChange = { borderWidth = it.coerceIn(0.8f, 3.0f) }, valueRange = 0.8f..3.0f)
                Slider(value = blurPx.toFloat(), onValueChange = { blurPx = it.toInt().coerceIn(0, 32) }, valueRange = 0f..32f)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel", color = palette.textSecondary) }
                    Button(
                        onClick = {
                            onSave(
                                initial.copy(
                                    name = name.trim().ifBlank { "Custom Theme" },
                                    mode = mode,
                                    primaryHex = primaryHex.trim(),
                                    secondaryHex = secondaryHex.trim(),
                                    bgHex = bgHex.trim(),
                                    bgMidHex = bgMidHex.trim(),
                                    surfaceHex = surfaceHex.trim(),
                                    borderHex = borderHex.trim(),
                                    textHex = textHex.trim(),
                                    text2Hex = text2Hex.trim(),
                                    cardRadiusPx = radius,
                                    borderWidthPx = borderWidth,
                                    glassBlurPx = blurPx
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Theme", color = palette.background, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
