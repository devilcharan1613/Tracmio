package com.tracmio.app.ui.nativeapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Contract tests for the Tools Hub catalogue and its native route inventory. */
class ToolsCatalogContractTest {
    @Test
    fun catalogueContainsExactlyTwentyEightUniqueDestinations() {
        assertEquals(28, ALL_TOOLS_CATALOG.size)
        assertEquals(ALL_TOOLS_CATALOG.size, ALL_TOOLS_CATALOG.map { it.id }.toSet().size)
        assertEquals(ALL_TOOLS_CATALOG.size, ALL_TOOLS_CATALOG.map { it.route }.toSet().size)
    }

    @Test
    fun everyToolHasCompleteDisplayMetadata() {
        ALL_TOOLS_CATALOG.forEach { tool ->
            assertTrue("Blank ID for ${tool.title}", tool.id.isNotBlank())
            assertTrue("Blank route for ${tool.id}", tool.route.isNotBlank())
            assertTrue("Blank title for ${tool.id}", tool.title.isNotBlank())
            assertTrue("Blank subtitle for ${tool.id}", tool.subtitle.isNotBlank())
            assertTrue("Blank icon for ${tool.id}", tool.emoji.isNotBlank())
            assertFalse("Missing accent for ${tool.id}", tool.accent == androidx.compose.ui.graphics.Color.Unspecified)
            assertTrue("Blank group for ${tool.id}", tool.group.label.isNotBlank())
        }
    }

    @Test
    fun everyCatalogueRouteHasAnExplicitNativeDispatcherBranch() {
        val catalogRoutes = ALL_TOOLS_CATALOG.map { it.route }.toSet()
        val missing = catalogRoutes - TOOL_HUB_DISPATCHED_ROUTES
        val stale = TOOL_HUB_DISPATCHED_ROUTES - catalogRoutes
        assertTrue("Tools without a native dispatcher branch: $missing", missing.isEmpty())
        assertTrue("Dispatcher branches not represented in the catalogue: $stale", stale.isEmpty())
    }

    @Test
    fun catalogueCoversTheFourEstablishedMoreScreenDestinations() {
        val expected = setOf("budgets", "people", "cash_counter", "guide")
        val actual = ALL_TOOLS_CATALOG.map { it.route }.toSet()
        assertTrue("Missing one or more established More destinations", actual.containsAll(expected))
    }
}
