package com.suvo.playtube.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowedListLogicTest {

    @Test
    fun fastFlingDownAndUp_keepsWindowBoundedAndNeverPingPongs() {
        val params = WindowSlideCalculator.computeParams(visibleRowsOnScreen = 6, bufferScreens = 1.5f)
        val totalItems = 300
        var bounds = WindowSlideCalculator.initialOrClampedBounds(0, totalItems, 1, params.windowRows)
        assertEquals(0, bounds.startItemIndex)
        assertEquals(params.windowRows, bounds.endItemIndex)

        // Simulate very fast fling down in steps of 4 items
        var firstVis = 0
        while (firstVis + params.visibleRows < totalItems) {
            val lastVis = (firstVis + params.visibleRows - 1).coerceAtMost(totalItems - 1)
            val next = WindowSlideCalculator.computeNextWindow(
                currentStartItem = bounds.startItemIndex,
                currentEndItem = bounds.endItemIndex,
                firstVisibleGlobalItem = firstVis,
                lastVisibleGlobalItem = lastVis,
                totalItems = totalItems,
                columns = 1,
                params = params
            )
            if (next != null) {
                assertTrue("Downward fling must never shift backward", next.startItemIndex > bounds.startItemIndex)
                assertTrue("Window size must remain bounded", next.endItemIndex - next.startItemIndex <= params.windowRows)
                bounds = next
                // Immediately calling again with same viewport must NOT shift (hysteresis prevents ping-pong)
                val immediate = WindowSlideCalculator.computeNextWindow(
                    currentStartItem = bounds.startItemIndex,
                    currentEndItem = bounds.endItemIndex,
                    firstVisibleGlobalItem = firstVis,
                    lastVisibleGlobalItem = lastVis,
                    totalItems = totalItems,
                    columns = 1,
                    params = params
                )
                assertNull("Hysteresis must prevent immediate re-shift", immediate)
            }
            firstVis += 4
        }
        assertEquals(totalItems, bounds.endItemIndex)

        // Simulate very fast fling back up to index 0
        while (firstVis > 0) {
            firstVis = (firstVis - 4).coerceAtLeast(0)
            val lastVis = (firstVis + params.visibleRows - 1).coerceAtMost(totalItems - 1)
            val next = WindowSlideCalculator.computeNextWindow(
                currentStartItem = bounds.startItemIndex,
                currentEndItem = bounds.endItemIndex,
                firstVisibleGlobalItem = firstVis,
                lastVisibleGlobalItem = lastVis,
                totalItems = totalItems,
                columns = 1,
                params = params
            )
            if (next != null) {
                assertTrue("Upward fling must never shift forward", next.startItemIndex < bounds.startItemIndex)
                assertTrue("Window size must remain bounded", next.endItemIndex - next.startItemIndex <= params.windowRows)
                bounds = next
            }
        }
        assertEquals(0, bounds.startItemIndex)
    }

    @Test
    fun gridMode_windowStartAndSizeAlwaysAlignedToColumns() {
        val params = WindowSlideCalculator.computeParams(visibleRowsOnScreen = 4, bufferScreens = 1.5f)
        val cols = 2
        val totalItems = 151 // odd count to test trailing partial row
        var bounds = WindowSlideCalculator.initialOrClampedBounds(0, totalItems, cols, params.windowRows)
        assertEquals(0, bounds.startItemIndex % cols)

        for (firstVis in 0 until totalItems step 6) {
            val lastVis = (firstVis + params.visibleRows * cols - 1).coerceAtMost(totalItems - 1)
            val next = WindowSlideCalculator.computeNextWindow(
                currentStartItem = bounds.startItemIndex,
                currentEndItem = bounds.endItemIndex,
                firstVisibleGlobalItem = firstVis,
                lastVisibleGlobalItem = lastVis,
                totalItems = totalItems,
                columns = cols,
                params = params
            )
            if (next != null) {
                assertEquals("Grid start must be multiple of columns", 0, next.startItemIndex % cols)
                if (next.endItemIndex < totalItems) {
                    assertEquals("Grid end must be multiple of columns before tail", 0, next.endItemIndex % cols)
                }
                bounds = next
            }
        }
    }

    @Test
    fun listGridSwitch_preservesAnchorItemPosition() {
        val params = WindowSlideCalculator.computeParams(visibleRowsOnScreen = 5, bufferScreens = 1.5f)
        val totalItems = 120
        val anchorIndex = 53 // middle of the list
        val (gridBounds, gridLocalRow) = WindowSlideCalculator.boundsForAnchorItem(anchorIndex, totalItems, 2, params)
        assertEquals(0, gridBounds.startItemIndex % 2)
        val computedGridRow = (gridBounds.startItemIndex / 2) + gridLocalRow
        assertEquals(anchorIndex / 2, computedGridRow)

        val (listBounds, listLocalRow) = WindowSlideCalculator.boundsForAnchorItem(anchorIndex, totalItems, 1, params)
        assertEquals(anchorIndex, listBounds.startItemIndex + listLocalRow)
    }

    @Test
    fun dataSizeShrinkingWhileScrolled_clampsSafely() {
        val params = WindowSlideCalculator.computeParams(visibleRowsOnScreen = 6, bufferScreens = 1.5f)
        val clamped = WindowSlideCalculator.initialOrClampedBounds(
            currentStartItem = 140,
            totalItems = 25,
            columns = 2,
            windowRows = params.windowRows
        )
        assertEquals(0, clamped.startItemIndex)
        assertEquals(25, clamped.endItemIndex)
    }

    @Test
    fun prefetchTriggersNearEndOfData() {
        assertTrue(WindowSlideCalculator.shouldTriggerLoadMore(95, 100, 1, prefetchRows = 4))
        assertTrue(WindowSlideCalculator.shouldTriggerLoadMore(99, 100, 2, prefetchRows = 3))
        assertNotNull(WindowSlideCalculator.computeParams(6, 1.5f))
    }
}
