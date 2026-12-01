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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.suvo.playtube.data.model.FeedLayoutMode
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Shared state holder for [WindowedLazyList] and [WindowedLazyRow].
 *
 * Keeps the full dataset in memory (ViewModel/repository) while slicing only a
 * sliding window [windowStartIndex, windowEndIndex) into the underlying Lazy list.
 * - Adapts window size to screen dimensions and list vs grid mode.
 * - Appends new items at the bottom and drops old items from the top when scrolling down.
 * - Restores items at the top and drops from the bottom when scrolling up.
 * - Rebases scroll indices atomically when the window shifts so scroll position stays stable.
 * - Preserves the user's logical item position when switching between LIST and GRID modes.
 * - Triggers [onLoadMore] when the window nears the end of the in-memory dataset.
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

    /** Logical index in the full in-memory dataset of the first visible item. */
    var anchorItemIndex by mutableIntStateOf(initialStartIndex)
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
        anchorItemIndex = 0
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

    val visibleRowsPerScreen = remember(screenHeightDp, effectiveColumns, estimatedListItemHeightDp, estimatedGridRowHeightDp) {
        val rowHeight = if (effectiveColumns > 1) estimatedGridRowHeightDp else estimatedListItemHeightDp
        ceil(screenHeightDp.toFloat() / rowHeight.coerceAtLeast(48)).toInt().coerceIn(3, 18)
    }

    val bufferRows = remember(visibleRowsPerScreen, bufferScreens) {
        (visibleRowsPerScreen * bufferScreens).roundToInt().coerceAtLeast(4)
    }

    // Window holds visible screen + buffer above + buffer below
    val windowRowsCapacity = visibleRowsPerScreen + bufferRows * 2
    val windowItemsCapacity = (windowRowsCapacity * effectiveColumns).coerceAtLeast(effectiveColumns * 8)
    val edgeTriggerRows = (visibleRowsPerScreen / 2).coerceAtLeast(3)

    val totalItems = items.size

    // Synchronize window bounds when dataset size or capacity changes (including single-shot data arrival)
    LaunchedEffect(totalItems, windowItemsCapacity, effectiveColumns) {
        if (totalItems == 0) {
            state.windowStartIndex = 0
            state.windowEndIndex = 0
            state.anchorItemIndex = 0
            state.lastLoadMoreTriggeredSize = -1
        } else {
            val alignedStart = ((state.windowStartIndex.coerceIn(0, (totalItems - 1).coerceAtLeast(0))) / effectiveColumns) * effectiveColumns
            val targetEnd = (alignedStart + windowItemsCapacity).coerceAtMost(totalItems)
            if (state.windowStartIndex != alignedStart) {
                state.windowStartIndex = alignedStart
            }
            if (state.windowEndIndex < targetEnd || state.windowEndIndex > totalItems) {
                state.windowEndIndex = targetEnd
            }
        }
    }

    // Preserve logical item position when switching between LIST and GRID modes
    LaunchedEffect(layoutMode, effectiveColumns) {
        val prevMode = state.lastLayoutMode
        state.lastLayoutMode = layoutMode
        if (prevMode != null && prevMode != layoutMode && totalItems > 0) {
            val anchor = state.anchorItemIndex.coerceIn(0, totalItems - 1)
            val targetGlobalRow = anchor / effectiveColumns
            val newStartRow = (targetGlobalRow - bufferRows).coerceAtLeast(0)
            val newStartItem = newStartRow * effectiveColumns
            val newEndItem = (newStartItem + windowItemsCapacity).coerceAtMost(totalItems)
            val wasPastHeaders = state.windowStartIndex > 0 || state.listState.firstVisibleItemIndex >= headerCount
            state.windowStartIndex = newStartItem
            state.windowEndIndex = newEndItem
            if (wasPastHeaders) {
                val targetLazyIndex = headerCount + (targetGlobalRow - newStartRow)
                state.listState.scrollToItem(targetLazyIndex, 0)
            }
        }
    }

    // Slide the window smoothly during scroll and trigger endless prefetch near the end
    LaunchedEffect(totalItems, headerCount, effectiveColumns, windowItemsCapacity, bufferRows, onLoadMore) {
        snapshotFlow {
            val info = state.listState.layoutInfo
            val firstIdx = state.listState.firstVisibleItemIndex
            val firstOffset = state.listState.firstVisibleItemScrollOffset
            val lastIdx = info.visibleItemsInfo.lastOrNull()?.index ?: firstIdx
            Triple(firstIdx, firstOffset, lastIdx)
        }
            .distinctUntilChanged()
            .collect { (firstLazyIdx, firstOffset, lastLazyIdx) ->
                if (totalItems <= 0) return@collect

                val startItem = state.windowStartIndex.coerceIn(0, totalItems)
                val endItem = state.windowEndIndex.coerceIn(startItem, totalItems)
                val windowItemCount = (endItem - startItem).coerceAtLeast(0)
                val windowRowCount = ceil(windowItemCount.toDouble() / effectiveColumns).toInt()
                val startRow = startItem / effectiveColumns

                val firstRowInWindow = (firstLazyIdx - headerCount).coerceAtLeast(0)
                val lastRowInWindow = (lastLazyIdx - headerCount).coerceAtLeast(0)
                val currentGlobalRow = startRow + firstRowInWindow
                state.anchorItemIndex = (currentGlobalRow * effectiveColumns).coerceIn(0, totalItems - 1)

                // Endless feed prefetch when nearing the end of in-memory data
                if (onLoadMore != null && totalItems > 0) {
                    val globalLastVisibleItem = (startRow + lastRowInWindow + 1) * effectiveColumns
                    val nearEndOfData = endItem >= totalItems &&
                        (totalItems - globalLastVisibleItem <= edgeTriggerRows * effectiveColumns)
                    if (nearEndOfData && state.lastLoadMoreTriggeredSize != totalItems) {
                        state.lastLoadMoreTriggeredSize = totalItems
                        onLoadMore()
                    }
                }

                // Scrolling down: append bottom items and drop old top items
                if (endItem < totalItems && lastRowInWindow >= (windowRowCount - edgeTriggerRows).coerceAtLeast(1)) {
                    val desiredStartRow = (currentGlobalRow - bufferRows).coerceAtLeast(0)
                    val desiredStartItem = desiredStartRow * effectiveColumns
                    val desiredEndItem = (desiredStartItem + windowItemsCapacity).coerceAtMost(totalItems)
                    if (desiredStartItem > startItem) {
                        val droppedRows = (desiredStartItem - startItem) / effectiveColumns
                        val rebasedLazyIdx = (firstLazyIdx - droppedRows).coerceAtLeast(headerCount)
                        state.windowStartIndex = desiredStartItem
                        state.windowEndIndex = desiredEndItem
                        state.listState.scrollToItem(rebasedLazyIdx, firstOffset)
                    } else if (desiredEndItem > endItem) {
                        state.windowEndIndex = desiredEndItem
                    }
                }
                // Scrolling up: restore top items and drop old bottom items
                else if (startItem > 0 && firstRowInWindow <= edgeTriggerRows) {
                    val desiredStartRow = (currentGlobalRow - bufferRows).coerceAtLeast(0)
                    val desiredStartItem = desiredStartRow * effectiveColumns
                    val desiredEndItem = (desiredStartItem + windowItemsCapacity).coerceAtMost(totalItems)
                    if (desiredStartItem < startItem) {
                        val addedRows = (startItem - desiredStartItem) / effectiveColumns
                        val rebasedLazyIdx = firstLazyIdx + addedRows
                        state.windowStartIndex = desiredStartItem
                        state.windowEndIndex = desiredEndItem
                        state.listState.scrollToItem(rebasedLazyIdx, firstOffset)
                    }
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
                key = { row -> "wg_${row.joinToString("_") { itemKey(it).toString() }}" }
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
 * Shared windowed horizontal row using [WindowedListState] for horizontal feeds
 * (such as the endless "For You" rail and Following channels row).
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
    val visibleCount = remember(screenWidthDp, estimatedItemWidthDp) {
        ceil(screenWidthDp.toFloat() / estimatedItemWidthDp.coerceAtLeast(48)).toInt().coerceIn(2, 10)
    }
    val bufferCount = remember(visibleCount, bufferScreens) {
        (visibleCount * bufferScreens).roundToInt().coerceAtLeast(4)
    }
    val windowCapacity = visibleCount + bufferCount * 2
    val edgeTrigger = (visibleCount / 2).coerceAtLeast(2)
    val totalItems = items.size

    LaunchedEffect(totalItems, windowCapacity) {
        if (totalItems == 0) {
            state.windowStartIndex = 0
            state.windowEndIndex = 0
            state.anchorItemIndex = 0
            state.lastLoadMoreTriggeredSize = -1
        } else {
            val safeStart = state.windowStartIndex.coerceIn(0, (totalItems - 1).coerceAtLeast(0))
            val targetEnd = (safeStart + windowCapacity).coerceAtMost(totalItems)
            if (state.windowStartIndex != safeStart) state.windowStartIndex = safeStart
            if (state.windowEndIndex < targetEnd || state.windowEndIndex > totalItems) {
                state.windowEndIndex = targetEnd
            }
        }
    }

    LaunchedEffect(totalItems, windowCapacity, bufferCount, onLoadMore) {
        snapshotFlow {
            val info = state.listState.layoutInfo
            val firstIdx = state.listState.firstVisibleItemIndex
            val firstOffset = state.listState.firstVisibleItemScrollOffset
            val lastIdx = info.visibleItemsInfo.lastOrNull()?.index ?: firstIdx
            Triple(firstIdx, firstOffset, lastIdx)
        }
            .distinctUntilChanged()
            .collect { (firstIdx, firstOffset, lastIdx) ->
                if (totalItems <= 0) return@collect
                val startItem = state.windowStartIndex.coerceIn(0, totalItems)
                val endItem = state.windowEndIndex.coerceIn(startItem, totalItems)
                val windowCount = (endItem - startItem).coerceAtLeast(0)
                val globalFirst = startItem + firstIdx
                state.anchorItemIndex = globalFirst.coerceIn(0, totalItems - 1)

                if (onLoadMore != null && totalItems > 0) {
                    val globalLast = startItem + lastIdx + 1
                    if (endItem >= totalItems && (totalItems - globalLast <= edgeTrigger + 2)) {
                        if (state.lastLoadMoreTriggeredSize != totalItems) {
                            state.lastLoadMoreTriggeredSize = totalItems
                            onLoadMore()
                        }
                    }
                }

                if (endItem < totalItems && lastIdx >= (windowCount - edgeTrigger).coerceAtLeast(1)) {
                    val desiredStart = (globalFirst - bufferCount).coerceAtLeast(0)
                    val desiredEnd = (desiredStart + windowCapacity).coerceAtMost(totalItems)
                    if (desiredStart > startItem) {
                        val dropped = desiredStart - startItem
                        state.windowStartIndex = desiredStart
                        state.windowEndIndex = desiredEnd
                        state.listState.scrollToItem((firstIdx - dropped).coerceAtLeast(0), firstOffset)
                    } else if (desiredEnd > endItem) {
                        state.windowEndIndex = desiredEnd
                    }
                } else if (startItem > 0 && firstIdx <= edgeTrigger) {
                    val desiredStart = (globalFirst - bufferCount).coerceAtLeast(0)
                    val desiredEnd = (desiredStart + windowCapacity).coerceAtMost(totalItems)
                    if (desiredStart < startItem) {
                        val added = startItem - desiredStart
                        state.windowStartIndex = desiredStart
                        state.windowEndIndex = desiredEnd
                        state.listState.scrollToItem(firstIdx + added, firstOffset)
                    }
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
