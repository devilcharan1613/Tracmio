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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tracmio.app.data.DEFAULT_DASHBOARD_CARDS
import com.tracmio.app.data.DashboardCardConfig

/**
 * Full-screen dashboard editor.
 *
 * Changes stay in local draft state until Save Changes is pressed. Back, Close,
 * and Cancel all discard the draft; Reset only changes the draft until saved.
 */
@Composable
fun CustomizeDashboardDialog(
    cards: List<DashboardCardConfig>,
    palette: ThemePalette,
    onSave: (List<DashboardCardConfig>) -> Unit,
    onDismiss: () -> Unit
) {
    var draftCards by remember(cards) { mutableStateOf(cards) }

    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.background,
                        palette.backgroundMid,
                        palette.backgroundBottom
                    )
                )
            )
            .testTag("customize_dashboard_full_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Customize Dashboard",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary
                    )
                    Text(
                        "Arrange the cards that matter to you",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("customize_close_button")
                ) {
                    Text("Close", color = palette.primary, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                "VISIBLE SECTIONS",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
            Text(
                "Use the arrows to change order. Switch a section off to hide it from Home.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("customize_dashboard_dialog_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                draftCards.forEachIndexed { idx, card ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(
                                    if (card.visible) {
                                        listOf(palette.primary.copy(alpha = 0.16f), palette.surfaceElevated)
                                    } else {
                                        listOf(palette.surface, palette.surface)
                                    }
                                )
                            )
                            .border(
                                1.dp,
                                if (card.visible) palette.primary.copy(alpha = 0.52f) else palette.surfaceBorder,
                                RoundedCornerShape(18.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                card.id.defaultTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (card.visible) palette.textPrimary else palette.textSecondary
                            )
                            Text(
                                card.id.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                "ORDER",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                fontSize = 9.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val mutable = draftCards.toMutableList()
                                        val moving = mutable.removeAt(idx)
                                        mutable.add(idx - 1, moving)
                                        draftCards = mutable
                                    },
                                    enabled = idx > 0,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("customize_move_up_${card.id.name.lowercase()}")
                                ) {
                                    Text("↑")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val mutable = draftCards.toMutableList()
                                        val moving = mutable.removeAt(idx)
                                        mutable.add(idx + 1, moving)
                                        draftCards = mutable
                                    },
                                    enabled = idx < draftCards.lastIndex,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("customize_move_down_${card.id.name.lowercase()}")
                                ) {
                                    Text("↓")
                                }
                            }
                        }
                        Switch(
                            checked = card.visible,
                            onCheckedChange = { checked ->
                                draftCards = draftCards.map { current ->
                                    if (current.id == card.id) current.copy(visible = checked) else current
                                }
                            },
                            modifier = Modifier.testTag("customize_toggle_${card.id.name.lowercase()}")
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { draftCards = DEFAULT_DASHBOARD_CARDS },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("customize_reset_default_button")
                ) {
                    Text("Reset", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        onSave(draftCards)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 52.dp)
                        .testTag("customize_save_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        "Save Changes",
                        color = palette.background,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("customize_cancel_button")
            ) {
                Text("Cancel without saving", color = palette.textSecondary)
            }
        }
    }
}
