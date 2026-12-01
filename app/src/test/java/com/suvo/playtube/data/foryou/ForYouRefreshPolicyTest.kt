package com.suvo.playtube.data.foryou

import org.junit.Assert.assertEquals
import org.junit.Test

class ForYouRefreshPolicyTest {

    private val baseNow = 10_000_000L
    private val sampleKeywords = listOf("lofi hindi songs", "bengali indie acoustic", "4k cinematic travel")

    @Test
    fun `inFlight true ignores refresh`() {
        val path = ForYouRefreshPolicy.decide(
            RefreshPolicyInput(
                inFlight = true,
                isFirstLoad = false,
                isColdStart = false,
                nowMs = baseNow,
                lastRefreshAtMs = baseNow - 300_000L,
                currentProfileHash = "h2",
                lastProfileHash = "h1",
                cachedKeywords = sampleKeywords,
                cachedKeywordsAtMs = baseNow - 300_000L,
                unseenPoolCount = 12
            )
        )
        assertEquals(ForYouRefreshPath.IN_FLIGHT_IGNORE, path)
    }

    @Test
    fun `cold start skips LLM and uses default keywords`() {
        val path = ForYouRefreshPolicy.decide(
            RefreshPolicyInput(
                inFlight = false,
                isFirstLoad = true,
                isColdStart = true,
                nowMs = baseNow,
                lastRefreshAtMs = 0L,
                currentProfileHash = "|",
                lastProfileHash = "",
                cachedKeywords = emptyList(),
                cachedKeywordsAtMs = 0L,
                unseenPoolCount = 0
            )
        )
        assertEquals(ForYouRefreshPath.COLD_START, path)
    }

    @Test
    fun `under 15s returns NOOP`() {
        val path = ForYouRefreshPolicy.decide(
            RefreshPolicyInput(
                inFlight = false,
                isFirstLoad = false,
                isColdStart = false,
                nowMs = baseNow,
                lastRefreshAtMs = baseNow - 8_000L,
                currentProfileHash = "h2",
                lastProfileHash = "h1",
                cachedKeywords = sampleKeywords,
                cachedKeywordsAtMs = baseNow - 8_000L,
                unseenPoolCount = 10
            )
        )
        assertEquals(ForYouRefreshPath.NOOP, path)
    }

    @Test
    fun `between 15s and 120s with unseen pool reshuffles without LLM`() {
        val path = ForYouRefreshPolicy.decide(
            RefreshPolicyInput(
                inFlight = false,
                isFirstLoad = false,
                isColdStart = false,
                nowMs = baseNow,
                lastRefreshAtMs = baseNow - 45_000L,
                currentProfileHash = "h2",
                lastProfileHash = "h1",
                cachedKeywords = sampleKeywords,
                cachedKeywordsAtMs = baseNow - 45_000L,
                unseenPoolCount = 10
            )
        )
        assertEquals(ForYouRefreshPath.RESHUFFLE, path)
    }

    @Test
    fun `between 15s and 120s with depleted pool searches using cached keywords`() {
        val path = ForYouRefreshPolicy.decide(
            RefreshPolicyInput(
                inFlight = false,
                isFirstLoad = false,
                isColdStart = false,
                nowMs = baseNow,
                lastRefreshAtMs = baseNow - 45_000L,
                currentProfileHash = "h2",
                lastProfileHash = "h1",
                cachedKeywords = sampleKeywords,
                cachedKeywordsAtMs = baseNow - 45_000L,
                unseenPoolCount = 2
            )
        )
        assertEquals(ForYouRefreshPath.CACHED_KEYWORDS, path)
    }

    @Test
    fun `over 120s with changed profile hash calls LLM`() {
        val path = ForYouRefreshPolicy.decide(
            RefreshPolicyInput(
                inFlight = false,
                isFirstLoad = false,
                isColdStart = false,
                nowMs = baseNow,
                lastRefreshAtMs = baseNow - 150_000L,
                currentProfileHash = "h2",
                lastProfileHash = "h1",
                cachedKeywords = sampleKeywords,
                cachedKeywordsAtMs = baseNow - 150_000L,
                unseenPoolCount = 12
            )
        )
        assertEquals(ForYouRefreshPath.LLM, path)
    }

    @Test
    fun `over 120s with same profile hash and fresh keywords skips LLM`() {
        val path = ForYouRefreshPolicy.decide(
            RefreshPolicyInput(
                inFlight = false,
                isFirstLoad = false,
                isColdStart = false,
                nowMs = baseNow,
                lastRefreshAtMs = baseNow - 150_000L,
                currentProfileHash = "h1",
                lastProfileHash = "h1",
                cachedKeywords = sampleKeywords,
                cachedKeywordsAtMs = baseNow - 150_000L,
                unseenPoolCount = 12
            )
        )
        assertEquals(ForYouRefreshPath.CACHED_KEYWORDS, path)
    }

    @Test
    fun `over 30min keyword TTL calls LLM even if profile hash is unchanged`() {
        val path = ForYouRefreshPolicy.decide(
            RefreshPolicyInput(
                inFlight = false,
                isFirstLoad = false,
                isColdStart = false,
                nowMs = baseNow,
                lastRefreshAtMs = baseNow - 200_000L,
                currentProfileHash = "h1",
                lastProfileHash = "h1",
                cachedKeywords = sampleKeywords,
                cachedKeywordsAtMs = baseNow - (35L * 60L * 1000L),
                unseenPoolCount = 12
            )
        )
        assertEquals(ForYouRefreshPath.LLM, path)
    }
}
