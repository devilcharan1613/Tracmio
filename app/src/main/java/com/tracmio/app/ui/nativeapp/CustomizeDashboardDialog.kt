package com.tracmio.app.ui.nativeapp

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tracmio.app.data.DEFAULT_DASHBOARD_CARDS
import com.tracmio.app.data.DashboardCardConfig
import com.tracmio.app.data.DashboardCardId

@Composable
fun CustomizeDashboardDialog(
    cards: List<DashboardCardConfig>,
    palette: ThemePalette,
    onSave: (List<DashboardCardConfig>) -> Unit,
    onDismiss: () -> Unit,
    dashboardDensity: String = "compact",
    onDensitySave: (String) -> Unit = {}
) {
    var draftCards by remember(cards) { mutableStateOf(cards) }
    var draftDensity by remember(dashboardDensity) { mutableStateOf(dashboardDensity) }

    BackHandler {
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "⚙️ Customize Dashboard",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
                Text(
                    "Toggle cards or reorder sections, then tap Save Changes. Back or Cancel discards unsaved edits.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("customize_dashboard_dialog_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("DASHBOARD DENSITY", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary, fontWeight = FontWeight.ExtraBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("compact" to "Compact", "standard" to "Standard", "expanded" to "Expanded").forEach { (value, label) ->
                        FilterChip(
                            selected = draftDensity == value,
                            onClick = { draftDensity = value },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f).testTag("customize_density_" + value)
                        )
                    }
                }
                draftCards.forEachIndexed { idx, card ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    if (card.visible) {
                                        listOf(palette.primary.copy(alpha = 0.14f), palette.surface)
                                    } else {
                                        listOf(palette.surface, palette.surface)
                                    }
                                )
                            )
                            .border(
                                1.1.dp,
                                if (card.visible) palette.primary.copy(alpha = 0.50f) else palette.surfaceBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                            Text(
                                card.id.defaultTitle,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (card.visible) palette.textPrimary else palette.textSecondary
                            )
                            Text(
                                card.id.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                fontSize = 10.sp
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(palette.surfaceElevated)
                                    .border(1.dp, palette.surfaceBorder, RoundedCornerShape(9.dp))
                                    .clickable(enabled = idx > 0) {
                                        val mutable = draftCards.toMutableList()
                                        val moving = mutable.removeAt(idx)
                                        mutable.add(idx - 1, moving)
                                        draftCards = mutable
                                    }
                                    .testTag("customize_move_up_${card.id.name.lowercase()}")
                            ) {
                                Text(
                                    "↑",
                                    color = if (idx > 0) palette.primary else palette.textSecondary.copy(alpha = 0.35f),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(palette.surfaceElevated)
                                    .border(1.dp, palette.surfaceBorder, RoundedCornerShape(9.dp))
                                    .clickable(enabled = idx < draftCards.lastIndex) {
                                        val mutable = draftCards.toMutableList()
                                        val moving = mutable.removeAt(idx)
                                        mutable.add(idx + 1, moving)
                                        draftCards = mutable
                                    }
                                    .testTag("customize_move_down_${card.id.name.lowercase()}")
                            ) {
                                Text(
                                    "↓",
                                    color = if (idx < draftCards.lastIndex) palette.primary else palette.textSecondary.copy(alpha = 0.35f),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Switch(
                                checked = card.visible,
                                onCheckedChange = { checked ->
                                    draftCards = draftCards.map { cur ->
                                        if (cur.id == card.id) cur.copy(visible = checked) else cur
                                    }
                                },
                                modifier = Modifier.testTag("customize_toggle_${card.id.name.lowercase()}")
                            )
                        }
                    }
                }
                TextButton(
                    onClick = { draftCards = DEFAULT_DASHBOARD_CARDS },
                    modifier = Modifier
                        .align(Alignment.Start)
                        .testTag("customize_reset_default_button")
                ) {
                    Text("↺ Reset to Default Layout", color = palette.primary, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(draftCards)
                    onDensitySave(draftDensity)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                modifier = Modifier.testTag("customize_save_button")
            ) {
                Text("Save Changes", color = palette.background, fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("customize_cancel_button")
            ) {
                Text("Cancel", color = palette.textSecondary, fontWeight = FontWeight.Bold)
            }
        }
    )
}
