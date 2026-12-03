package com.tracmio.app.ui.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tracmio.app.data.DashboardCardConfig
import com.tracmio.app.data.DashboardCardId

@Composable
fun CustomizeDashboardDialog(
    cards: List<DashboardCardConfig>,
    palette: ThemePalette,
    onToggleVisibility: (DashboardCardId, Boolean) -> Unit,
    onMoveUp: (DashboardCardId) -> Unit,
    onMoveDown: (DashboardCardId) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "⚙️ Customize Dashboard",
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
                Text(
                    "Show, hide, or reorder cards. Changes persist automatically.",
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
                cards.forEachIndexed { idx, card ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surface)
                            .border(
                                1.dp,
                                if (card.visible) palette.primary.copy(alpha = 0.45f) else palette.surfaceBorder,
                                RoundedCornerShape(12.dp)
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
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.surfaceElevated)
                                    .clickable(enabled = idx > 0) { onMoveUp(card.id) }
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
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.surfaceElevated)
                                    .clickable(enabled = idx < cards.lastIndex) { onMoveDown(card.id) }
                                    .testTag("customize_move_down_${card.id.name.lowercase()}")
                            ) {
                                Text(
                                    "↓",
                                    color = if (idx < cards.lastIndex) palette.primary else palette.textSecondary.copy(alpha = 0.35f),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Switch(
                                checked = card.visible,
                                onCheckedChange = { onToggleVisibility(card.id, it) },
                                modifier = Modifier.testTag("customize_toggle_${card.id.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                modifier = Modifier.testTag("customize_done_button")
            ) {
                Text("Done", color = palette.background, fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onResetDefault,
                modifier = Modifier.testTag("customize_reset_default_button")
            ) {
                Text("↺ Reset Default", color = palette.primary, fontWeight = FontWeight.Bold)
            }
        }
    )
}
