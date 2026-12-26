package com.suvo.playtube.data.foryou

object ForYouConfig {
    const val COOLDOWN_NOOP_MS: Long = 15_000L
    const val COOLDOWN_LLM_MS: Long = 120_000L
    const val KEYWORD_TTL_MS: Long = 30L * 60L * 1000L
    const val LLM_TIMEOUT_MS: Long = 8_000L
    const val POOL_SIZE_PER_KW: Int = 12
    const val INITIAL_VISIBLE_COUNT: Int = 18
    const val PAGE_BATCH_SIZE: Int = 12
    const val MIN_RESHUFFLE_UNSEEN: Int = 6
    const val MAX_RECENT_KEYWORDS: Int = 16
    const val EXPLORATION_RATIO: Double = 0.25
    const val RERANK_MAX_CANDIDATES: Int = 24

    const val KILO_ENDPOINT: String = "https://ai-gateway.kilo.ai/api/v1/chat/completions"
    const val KILO_MODEL: String = "kilo-auto/free"
    const val LLM_TEMPERATURE: Double = 0.85
    const val LLM_MAX_TOKENS: Int = 160
    const val RERANK_MAX_TOKENS: Int = 240

    val DEFAULT_COLD_START_KEYWORDS: List<String> = listOf(
        "trending music videos india",
        "latest bollywood punjabi hits",
        "tech reviews gadgets india",
        "top gaming highlights 2026",
        "popular hindi podcasts clips",
        "cricket highlights match moments",
        "official movie trailers 2026",
        "4k travel cinematic vlog",
        "science mysteries documentary",
        "lofi chill beats mix",
        "stand up comedy india",
        "indie music live session"
    )

    val EXPLORATION_BY_TIME_OF_DAY: Map<String, List<String>> = mapOf(
        "morning" to listOf(
            "morning acoustic playlist",
            "tech news daily roundup",
            "energetic workout music mix",
            "science explained documentary"
        ),
        "afternoon" to listOf(
            "focus study lofi beats",
            "indie film short cinema",
            "creative coding tutorials",
            "street food documentary 4k"
        ),
        "evening" to listOf(
            "live concert acoustic session",
            "trending music remixes",
            "cinematic travel vlog 4k",
            "podcast highlights conversation"
        ),
        "night" to listOf(
            "late night ambient chill mix",
            "soft piano rain relax",
            "space astronomy documentary 4k",
            "midnight lofi hip hop"
        )
    )
}
