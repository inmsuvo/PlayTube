package com.suvo.playtube.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.suvo.playtube.data.model.FeedLayoutMode
import com.suvo.playtube.ui.theme.LocalGlassPerf
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * Pure, testable window calculation engine for [WindowedLazyList] and [WindowedLazyRow].
 *
 * Guarantees:
 * - Bounded window length: visible rows + buffer above + buffer below (never grows unbounded).
 * - Non-overlapping scroll-down and scroll-up trigger zones (zero ping-pong).
 * - Hysteresis chunked shifting (shifts by half the buffer so it won't re-trigger immediately).
 * - Grid alignment: start and end item indices are always exact multiples of [columns]
 *   (except the final partial row at [totalItems]).
 */
internal data class WindowBounds(
    val startItemIndex: Int,
    val endItemIndex: Int
)

internal object WindowSlideCalculator {

    data class Params(
        val visibleRows: Int,
        val bufferRows: Int,
        val windowRows: Int,
        val edgeMarginRows: Int,
        val shiftChunkRows: Int,
        val prefetchRows: Int
    )

    fun computeParams(visibleRowsOnScreen: Int, bufferScreens: Float): Params {
        val visible = visibleRowsOnScreen.coerceIn(3, 16)
        val buffer = ceil(visible * bufferScreens.coerceIn(1.0f, 2.0f)).toInt().coerceAtLeast(6)
        val window = visible + buffer * 2
        // Edge margin strictly smaller than half of buffer so up/down trigger zones never overlap
        val edgeMargin = (buffer / 3).coerceIn(2, max(2, buffer / 2 - 1))
        val shiftChunk = (buffer / 2).coerceAtLeast(3)
        val prefetch = (visible / 2).coerceIn(2, 6)
        return Params(
            visibleRows = visible,
            bufferRows = buffer,
            windowRows = window,
            edgeMarginRows = edgeMargin,
            shiftChunkRows = shiftChunk,
            prefetchRows = prefetch
        )
    }

    fun initialOrClampedBounds(
        currentStartItem: Int,
        totalItems: Int,
        columns: Int,
        windowRows: Int
    ): WindowBounds {
        if (totalItems <= 0) return WindowBounds(0, 0)
        val cols = columns.coerceAtLeast(1)
        val totalRows = ceil(totalItems.toDouble() / cols).toInt()
        val maxStartRow = (totalRows - windowRows).coerceAtLeast(0)
        val currentStartRow = (currentStartItem / cols).coerceIn(0, maxStartRow)
        val startItem = currentStartRow * cols
        val endItem = min(totalItems, (currentStartRow + windowRows) * cols)
        return WindowBounds(startItem, endItem)
    }

    /**
     * Computes the next bounded window given the exact global row indices of the first
     * and last visible data items (resolved by item KEY, never by index arithmetic).
     * Returns null if no shift is needed (inside hysteresis safe zone).
     */
    fun computeNextWindow(
        currentStartItem: Int,
        currentEndItem: Int,
        firstVisibleGlobalItem: Int,
        lastVisibleGlobalItem: Int,
        totalItems: Int,
        columns: Int,
        params: Params
    ): WindowBounds? {
        if (totalItems <= 0) return null
        val cols = columns.coerceAtLeast(1)
        val totalRows = ceil(totalItems.toDouble() / cols).toInt()
        if (totalRows <= params.windowRows) {
            val full = WindowBounds(0, totalItems)
            return if (currentStartItem != full.startItemIndex || currentEndItem != full.endItemIndex) full else null
        }

        val startRow = (currentStartItem / cols).coerceIn(0, totalRows - 1)
        val endRow = ceil(currentEndItem.toDouble() / cols).toInt().coerceIn(startRow, totalRows)
        val firstVisRow = (firstVisibleGlobalItem / cols).coerceIn(0, totalRows - 1)
        val lastVisRow = (lastVisibleGlobalItem / cols).coerceIn(firstVisRow, totalRows - 1)
        val maxStartRow = (totalRows - params.windowRows).coerceAtLeast(0)

        val nearBottomEdge = endRow < totalRows && lastVisRow >= (endRow - params.edgeMarginRows)
        val nearTopEdge = startRow > 0 && firstVisRow <= (startRow + params.edgeMarginRows)

        // Non-overlapping guard: if both somehow trigger (e.g. giant single-frame jump),
        // center cleanly around firstVisRow.
        if (nearBottomEdge && nearTopEdge) {
            val centeredStart = (firstVisRow - params.bufferRows).coerceIn(0, maxStartRow)
            val newStart = centeredStart * cols
            val newEnd = min(totalItems, (centeredStart + params.windowRows) * cols)
            return if (newStart != currentStartItem || newEnd != currentEndItem) {
                WindowBounds(newStart, newEnd)
            } else null
        }

        if (nearBottomEdge) {
            // Advance by at least shiftChunkRows, or further if a fast fling jumped past the buffer
            val minAdvance = startRow + params.shiftChunkRows
            val catchUp = firstVisRow - params.bufferRows
            val newStartRow = max(minAdvance, catchUp).coerceIn(0, maxStartRow)
            if (newStartRow > startRow) {
                val newStart = newStartRow * cols
                val newEnd = min(totalItems, (newStartRow + params.windowRows) * cols)
                return WindowBounds(newStart, newEnd)
            }
        }

        if (nearTopEdge) {
            // Retreat by at least shiftChunkRows, or further if a fast fling jumped above the buffer
            val minRetreat = startRow - params.shiftChunkRows
            val catchUp = firstVisRow - params.bufferRows
            val newStartRow = min(minRetreat, catchUp).coerceIn(0, maxStartRow)
            if (newStartRow < startRow) {
                val newStart = newStartRow * cols
                val newEnd = min(totalItems, (newStartRow + params.windowRows) * cols)
                return WindowBounds(newStart, newEnd)
            }
        }

        return null
    }

    fun shouldTriggerLoadMore(
        lastVisibleGlobalItem: Int,
        totalItems: Int,
        columns: Int,
        prefetchRows: Int
    ): Boolean {
        if (totalItems <= 0) return false
        val cols = columns.coerceAtLeast(1)
        val totalRows = ceil(totalItems.toDouble() / cols).toInt()
        val lastVisRow = (lastVisibleGlobalItem / cols).coerceIn(0, totalRows - 1)
        return lastVisRow >= (totalRows - 1 - prefetchRows).coerceAtLeast(0)
    }

    fun boundsForAnchorItem(
        anchorItemIndex: Int,
        totalItems: Int,
        columns: Int,
        params: Params
    ): Pair<WindowBounds, Int> {
        if (totalItems <= 0) return WindowBounds(0, 0) to 0
        val cols = columns.coerceAtLeast(1)
        val totalRows = ceil(totalItems.toDouble() / cols).toInt()
        val maxStartRow = (totalRows - params.windowRows).coerceAtLeast(0)
        val targetGlobalRow = (anchorItemIndex.coerceIn(0, totalItems - 1)) / cols
        val newStartRow = (targetGlobalRow - params.bufferRows).coerceIn(0, maxStartRow)
        val newStartItem = newStartRow * cols
        val newEndItem = min(totalItems, (newStartRow + params.windowRows) * cols)
        val localRowOffset = (targetGlobalRow - newStartRow).coerceAtLeast(0)
        return WindowBounds(newStartItem, newEndItem) to localRowOffset
    }
}

/**
 * Shared state holder for [WindowedLazyList] and [WindowedLazyRow].
 *
 * Tracks the active sliding window [windowStartIndex, windowEndIndex) and the stable
 * [anchorItemKey] of the first visible data item. Never calls scrollToItem during normal
 * scrolling — relies on LazyColumn/LazyRow's built-in key anchoring so flings remain
 * uninterrupted and scroll position never shakes.
 */
@Stable
class WindowedListState(
    val listState: LazyListState,
    initialStartIndex: Int = 0
) {
    var windowStartIndex by mutableIntStateOf(initialStartIndex)
        internal set
    var windowEndIndex by mutableIntStateOf(0)
        internal set

    /** Stable key of the first visible data item (used for list/grid mode switch). */
    var anchorItemKey by mutableStateOf<Any?>(null)
        internal set

    internal var lastLoadMoreTriggeredSize: Int = -1
    internal var lastLayoutMode: FeedLayoutMode? = null

    val isScrolled: Boolean
        get() = windowStartIndex > 0 ||
            listState.firstVisibleItemIndex > 0 ||
            listState.firstVisibleItemScrollOffset > 24

    fun reset() {
        windowStartIndex = 0
        windowEndIndex = 0
        anchorItemKey = null
        lastLoadMoreTriggeredSize = -1
    }
}

@Composable
fun rememberWindowedListState(
    key: Any? = Unit,
    listState: LazyListState = rememberLazyListState()
): WindowedListState {
    return remember(key, listState) {
        WindowedListState(listState = listState)
    }
}

private const val GRID_ROW_KEY_PREFIX = "wg:"

private fun gridRowKeyFor(firstItemKey: Any): String = "$GRID_ROW_KEY_PREFIX$firstItemKey"

/**
 * Shared windowed vertical list / grid component used across the entire app:
 * Home feed, Search results, Player "Up Next", Library, and Following "See more" sheet.
 */
@Composable
fun <T> WindowedLazyList(
    items: List<T>,
    itemKey: (T) -> Any,
    modifier: Modifier = Modifier,
    state: WindowedListState = rememberWindowedListState(),
    layoutMode: FeedLayoutMode = FeedLayoutMode.LIST,
    gridColumns: Int = 2,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(12.dp),
    gridHorizontalSpacing: Dp = 12.dp,
    gridHorizontalPadding: Dp = 0.dp,
    estimatedListItemHeightDp: Int = 112,
    estimatedGridRowHeightDp: Int = 196,
    bufferScreens: Float = 1.5f,
    headerCount: Int = 0,
    onLoadMore: (() -> Unit)? = null,
    headerContent: (LazyListScope.() -> Unit)? = null,
    footerContent: (LazyListScope.() -> Unit)? = null,
    gridItemContent: (@Composable (item: T, modifier: Modifier) -> Unit)? = null,
    listItemContent: @Composable (item: T) -> Unit
) {
    val configuration = LocalConfiguration.current
    val screenHeightDp = configuration.screenHeightDp.coerceAtLeast(480)
    val screenWidthDp = configuration.screenWidthDp.coerceAtLeast(320)
    val glassPerf = LocalGlassPerf.current

    // Report active scroll state to GlassPerfController so live blur steps down during flings
    if (glassPerf != null) {
        var reportedScrolling by remember { mutableStateOf(false) }
        LaunchedEffect(state.listState, glassPerf) {
            snapshotFlow { state.listState.isScrollInProgress }
                .distinctUntilChanged()
                .collect { scrolling ->
                    if (scrolling && !reportedScrolling) {
                        reportedScrolling = true
                        glassPerf.onScrollStart()
                    } else if (!scrolling && reportedScrolling) {
                        reportedScrolling = false
                        glassPerf.onScrollEnd()
                    }
                }
        }
        DisposableEffect(glassPerf) {
            onDispose {
                if (reportedScrolling) {
                    reportedScrolling = false
                    glassPerf.onScrollEnd()
                }
            }
        }
    }

    val effectiveColumns = remember(layoutMode, gridColumns, screenWidthDp, gridItemContent) {
        if (layoutMode == FeedLayoutMode.GRID && gridItemContent != null) {
            if (gridColumns <= 0) {
                if (screenWidthDp >= 600) 3 else 2
            } else {
                if (screenWidthDp >= 720 && gridColumns == 2) 3 else gridColumns
            }
        } else {
            1
        }
    }

    val params = remember(screenHeightDp, effectiveColumns, estimatedListItemHeightDp, estimatedGridRowHeightDp, bufferScreens) {
        val rowHeight = if (effectiveColumns > 1) estimatedGridRowHeightDp else estimatedListItemHeightDp
        val visibleRows = ceil(screenHeightDp.toFloat() / rowHeight.coerceAtLeast(48)).toInt()
        WindowSlideCalculator.computeParams(visibleRows, bufferScreens)
    }

    val totalItems = items.size

    // Key-to-global-index map built ONCE per data change (never rely on index arithmetic)
    val keyToIndex: Map<Any, Int> = remember(items) {
        val map = HashMap<Any, Int>(items.size * 2)
        items.forEachIndexed { idx, item ->
            val k = itemKey(item)
            map[k] = idx
            map[gridRowKeyFor(k)] = idx
        }
        map
    }

    // Initialize or clamp window bounds when dataset size or column count changes
    LaunchedEffect(totalItems, effectiveColumns, params.windowRows) {
        val bounds = WindowSlideCalculator.initialOrClampedBounds(
            currentStartItem = state.windowStartIndex,
            totalItems = totalItems,
            columns = effectiveColumns,
            windowRows = params.windowRows
        )
        state.windowStartIndex = bounds.startItemIndex
        state.windowEndIndex = bounds.endItemIndex
        if (totalItems == 0) {
            state.anchorItemKey = null
            state.lastLoadMoreTriggeredSize = -1
        }
    }

    // Preserve logical position BY KEY when switching between LIST and GRID modes
    LaunchedEffect(layoutMode, effectiveColumns) {
        val prevMode = state.lastLayoutMode
        state.lastLayoutMode = layoutMode
        if (prevMode != null && prevMode != layoutMode && totalItems > 0) {
            val anchorIdx = state.anchorItemKey?.let { keyToIndex[it] } ?: 0
            val (bounds, localRow) = WindowSlideCalculator.boundsForAnchorItem(
                anchorItemIndex = anchorIdx,
                totalItems = totalItems,
                columns = effectiveColumns,
                params = params
            )
            val wasPastHeaders = state.windowStartIndex > 0 || state.listState.firstVisibleItemIndex >= headerCount
            state.windowStartIndex = bounds.startItemIndex
            state.windowEndIndex = bounds.endItemIndex
            if (wasPastHeaders) {
                state.listState.scrollToItem(headerCount + localRow, 0)
            }
        }
    }

    // Slide window using ONLY visible item KEYS (zero manual scrollToItem during scrolling!)
    LaunchedEffect(keyToIndex, totalItems, effectiveColumns, params, onLoadMore) {
        snapshotFlow {
            val visible = state.listState.layoutInfo.visibleItemsInfo
            var firstKey: Any? = null
            var lastKey: Any? = null
            for (i in visible.indices) {
                val k = visible[i].key
                if (k in keyToIndex) {
                    if (firstKey == null) firstKey = k
                    lastKey = k
                }
            }
            firstKey to lastKey
        }
            .distinctUntilChanged()
            .collect { (firstVisKey, lastVisKey) ->
                if (totalItems <= 0 || firstVisKey == null || lastVisKey == null) return@collect

                val firstGlobalIdx = keyToIndex[firstVisKey] ?: return@collect
                val lastGlobalBase = keyToIndex[lastVisKey] ?: return@collect
                val lastGlobalIdx = min(totalItems - 1, lastGlobalBase + effectiveColumns - 1)

                // Store stable underlying item key for list/grid switch
                state.anchorItemKey = itemKey(items[firstGlobalIdx])

                // Endless feed prefetch near end of in-memory data
                if (onLoadMore != null &&
                    WindowSlideCalculator.shouldTriggerLoadMore(
                        lastVisibleGlobalItem = lastGlobalIdx,
                        totalItems = totalItems,
                        columns = effectiveColumns,
                        prefetchRows = params.prefetchRows
                    ) &&
                    state.lastLoadMoreTriggeredSize != totalItems
                ) {
                    state.lastLoadMoreTriggeredSize = totalItems
                    onLoadMore()
                }

                // Hysteresis chunked window shift — NO scrollToItem! LazyColumn anchors by key.
                val nextBounds = WindowSlideCalculator.computeNextWindow(
                    currentStartItem = state.windowStartIndex,
                    currentEndItem = state.windowEndIndex,
                    firstVisibleGlobalItem = firstGlobalIdx,
                    lastVisibleGlobalItem = lastGlobalIdx,
                    totalItems = totalItems,
                    columns = effectiveColumns,
                    params = params
                )
                if (nextBounds != null) {
                    state.windowStartIndex = nextBounds.startItemIndex
                    state.windowEndIndex = nextBounds.endItemIndex
                }
            }
    }

    val safeStart = state.windowStartIndex.coerceIn(0, totalItems)
    val safeEnd = state.windowEndIndex.coerceIn(safeStart, totalItems)
    val windowedItems = remember(items, safeStart, safeEnd) {
        if (safeStart < safeEnd) items.subList(safeStart, safeEnd) else emptyList()
    }

    LazyColumn(
        state = state.listState,
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = verticalArrangement
    ) {
        headerContent?.invoke(this)

        if (effectiveColumns > 1 && gridItemContent != null) {
            val rows = windowedItems.chunked(effectiveColumns)
            items(
                items = rows,
                key = { row -> gridRowKeyFor(itemKey(row.first())) }
            ) { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = gridHorizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(gridHorizontalSpacing)
                ) {
                    rowItems.forEach { item ->
                        gridItemContent(item, Modifier.weight(1f))
                    }
                    repeat(effectiveColumns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(
                items = windowedItems,
                key = { itemKey(it) }
            ) { item ->
                listItemContent(item)
            }
        }

        footerContent?.invoke(this)
    }
}

/**
 * Shared windowed horizontal row using [WindowedListState] and key-based hysteresis shifting
 * (zero manual scrollToItem rebasing during scroll).
 */
@Composable
fun <T> WindowedLazyRow(
    items: List<T>,
    itemKey: (T) -> Any,
    modifier: Modifier = Modifier,
    state: WindowedListState = rememberWindowedListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(12.dp),
    estimatedItemWidthDp: Int = 172,
    bufferScreens: Float = 1.5f,
    onLoadMore: (() -> Unit)? = null,
    footerContent: (LazyListScope.() -> Unit)? = null,
    itemContent: @Composable (item: T) -> Unit
) {
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.coerceAtLeast(320)
    val glassPerf = LocalGlassPerf.current

    if (glassPerf != null) {
        var reportedScrolling by remember { mutableStateOf(false) }
        LaunchedEffect(state.listState, glassPerf) {
            snapshotFlow { state.listState.isScrollInProgress }
                .distinctUntilChanged()
                .collect { scrolling ->
                    if (scrolling && !reportedScrolling) {
                        reportedScrolling = true
                        glassPerf.onScrollStart()
                    } else if (!scrolling && reportedScrolling) {
                        reportedScrolling = false
                        glassPerf.onScrollEnd()
                    }
                }
        }
        DisposableEffect(glassPerf) {
            onDispose {
                if (reportedScrolling) {
                    reportedScrolling = false
                    glassPerf.onScrollEnd()
                }
            }
        }
    }

    val params = remember(screenWidthDp, estimatedItemWidthDp, bufferScreens) {
        val visibleCols = ceil(screenWidthDp.toFloat() / estimatedItemWidthDp.coerceAtLeast(48)).toInt()
        WindowSlideCalculator.computeParams(visibleCols, bufferScreens)
    }

    val totalItems = items.size
    val keyToIndex: Map<Any, Int> = remember(items) {
        val map = HashMap<Any, Int>(items.size * 2)
        items.forEachIndexed { idx, item -> map[itemKey(item)] = idx }
        map
    }

    LaunchedEffect(totalItems, params.windowRows) {
        val bounds = WindowSlideCalculator.initialOrClampedBounds(
            currentStartItem = state.windowStartIndex,
            totalItems = totalItems,
            columns = 1,
            windowRows = params.windowRows
        )
        state.windowStartIndex = bounds.startItemIndex
        state.windowEndIndex = bounds.endItemIndex
        if (totalItems == 0) {
            state.anchorItemKey = null
            state.lastLoadMoreTriggeredSize = -1
        }
    }

    LaunchedEffect(keyToIndex, totalItems, params, onLoadMore) {
        snapshotFlow {
            val visible = state.listState.layoutInfo.visibleItemsInfo
            var firstKey: Any? = null
            var lastKey: Any? = null
            for (i in visible.indices) {
                val k = visible[i].key
                if (k in keyToIndex) {
                    if (firstKey == null) firstKey = k
                    lastKey = k
                }
            }
            firstKey to lastKey
        }
            .distinctUntilChanged()
            .collect { (firstVisKey, lastVisKey) ->
                if (totalItems <= 0 || firstVisKey == null || lastVisKey == null) return@collect
                val firstGlobalIdx = keyToIndex[firstVisKey] ?: return@collect
                val lastGlobalIdx = keyToIndex[lastVisKey] ?: return@collect
                state.anchorItemKey = firstVisKey

                if (onLoadMore != null &&
                    WindowSlideCalculator.shouldTriggerLoadMore(
                        lastVisibleGlobalItem = lastGlobalIdx,
                        totalItems = totalItems,
                        columns = 1,
                        prefetchRows = params.prefetchRows
                    ) &&
                    state.lastLoadMoreTriggeredSize != totalItems
                ) {
                    state.lastLoadMoreTriggeredSize = totalItems
                    onLoadMore()
                }

                val nextBounds = WindowSlideCalculator.computeNextWindow(
                    currentStartItem = state.windowStartIndex,
                    currentEndItem = state.windowEndIndex,
                    firstVisibleGlobalItem = firstGlobalIdx,
                    lastVisibleGlobalItem = lastGlobalIdx,
                    totalItems = totalItems,
                    columns = 1,
                    params = params
                )
                if (nextBounds != null) {
                    state.windowStartIndex = nextBounds.startItemIndex
                    state.windowEndIndex = nextBounds.endItemIndex
                }
            }
    }

    val safeStart = state.windowStartIndex.coerceIn(0, totalItems)
    val safeEnd = state.windowEndIndex.coerceIn(safeStart, totalItems)
    val windowedItems = remember(items, safeStart, safeEnd) {
        if (safeStart < safeEnd) items.subList(safeStart, safeEnd) else emptyList()
    }

    LazyRow(
        state = state.listState,
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = horizontalArrangement
    ) {
        items(items = windowedItems, key = { itemKey(it) }) { item ->
            itemContent(item)
        }
        footerContent?.invoke(this)
    }
}
