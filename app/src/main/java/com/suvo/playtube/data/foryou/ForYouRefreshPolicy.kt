package com.suvo.playtube.data.foryou

enum class ForYouRefreshPath(val logTag: String) {
    IN_FLIGHT_IGNORE("in-flight-ignore"),
    NOOP("noop"),
    RESHUFFLE("reshuffle"),
    COLD_START("cold-start"),
    CACHED_KEYWORDS("cached-kw"),
    LLM("llm")
}

data class RefreshPolicyInput(
    val inFlight: Boolean,
    val isFirstLoad: Boolean,
    val isColdStart: Boolean,
    val nowMs: Long,
    val lastRefreshAtMs: Long,
    val currentProfileHash: String,
    val lastProfileHash: String,
    val cachedKeywords: List<String>,
    val cachedKeywordsAtMs: Long,
    val unseenPoolCount: Int,
    val forceRefresh: Boolean = false
)

object ForYouRefreshPolicy {

    fun decide(input: RefreshPolicyInput): ForYouRefreshPath {
        if (input.inFlight) {
            return ForYouRefreshPath.IN_FLIGHT_IGNORE
        }

        if (input.isColdStart) {
            return ForYouRefreshPath.COLD_START
        }

        // Explicit pull-to-refresh always fetches fresh related content
        if (input.forceRefresh) {
            return ForYouRefreshPath.LLM
        }

        val hasEverRefreshed = input.lastRefreshAtMs > 0L
        val elapsedSinceRefresh = if (hasEverRefreshed) (input.nowMs - input.lastRefreshAtMs).coerceAtLeast(0L) else Long.MAX_VALUE
        val hasValidCachedKeywords = input.cachedKeywords.size >= 3
        val keywordsAgeMs = if (input.cachedKeywordsAtMs > 0L) (input.nowMs - input.cachedKeywordsAtMs).coerceAtLeast(0L) else Long.MAX_VALUE
        val keywordsExpired = !hasValidCachedKeywords || keywordsAgeMs >= ForYouConfig.KEYWORD_TTL_MS
        val hashChanged = input.currentProfileHash != input.lastProfileHash

        // First load on app launch: bypass NOOP/reshuffle cooldown and refresh smartly
        if (!input.isFirstLoad && hasEverRefreshed) {
            if (elapsedSinceRefresh < ForYouConfig.COOLDOWN_NOOP_MS) {
                return ForYouRefreshPath.NOOP
            }
            if (elapsedSinceRefresh < ForYouConfig.COOLDOWN_LLM_MS) {
                return if (input.unseenPoolCount >= ForYouConfig.MIN_RESHUFFLE_UNSEEN) {
                    ForYouRefreshPath.RESHUFFLE
                } else if (hasValidCachedKeywords) {
                    ForYouRefreshPath.CACHED_KEYWORDS
                } else {
                    ForYouRefreshPath.LLM
                }
            }
        }

        // >= 120s (or first load): call LLM if hash changed OR keyword TTL (30m) expired
        return if (hashChanged || keywordsExpired) {
            ForYouRefreshPath.LLM
        } else {
            ForYouRefreshPath.CACHED_KEYWORDS
        }
    }
}
