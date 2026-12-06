package com.tracmio.app.ui.nativeapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the Tools Hub catalogue against regressions that create duplicate,
 * blank, or unroutable tiles. A tile is only useful when its identity and
 * navigation destination are both stable.
 */
class ToolsCatalogContractTest {
    @Test
    fun catalogueHasAtLeastTheExpectedCoreToolCount() {
        assertTrue(
            "The Tools Hub should retain its 24-tool core catalogue",
            ALL_TOOLS_CATALOG.size >= 24
        )
    }

    @Test
    fun everyToolHasUniqueStableIdentityAndDestination() {
        val ids = ALL_TOOLS_CATALOG.map { it.id }
        val routes = ALL_TOOLS_CATALOG.map { it.route }

        assertEquals("Tool IDs must be unique", ids.size, ids.toSet().size)
        assertEquals("Tool routes must be unique", routes.size, routes.toSet().size)
        assertTrue("Tool IDs must not be blank", ids.all { it.isNotBlank() })
        assertTrue("Tool routes must not be blank", routes.all { it.isNotBlank() })
    }

    @Test
    fun everyToolHasAccessibleDisplayMetadata() {
        ALL_TOOLS_CATALOG.forEach { tool ->
            assertFalse("Missing title for ${tool.id}", tool.title.isBlank())
            assertFalse("Missing subtitle for ${tool.id}", tool.subtitle.isBlank())
            assertTrue("Missing accent for ${tool.id}", tool.accent != androidx.compose.ui.graphics.Color.Unspecified)
            assertFalse("Missing category for ${tool.id}", tool.group.label.isBlank())
        }
    }
}
