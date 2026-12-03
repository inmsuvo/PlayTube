package com.suvo.playtube.data.innertube

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import java.util.concurrent.TimeUnit

data class DeviceCodeSession(
    val deviceCode: String,
    val userCode: String,
    val verificationUrl: String,
    val fullVerificationUrl: String,
    val intervalSec: Int,
    val expiresInSec: Int,
    val clientId: String,
    val clientSecret: String
)

sealed interface DeviceTokenPollResult {
    data object Pending : DeviceTokenPollResult
    data object SlowDown : DeviceTokenPollResult
    data class Expired(val message: String) : DeviceTokenPollResult
    data class Error(val message: String) : DeviceTokenPollResult
    data class Success(
        val accessToken: String,
        val refreshToken: String,
        val expiresInSec: Int
    ) : DeviceTokenPollResult
}

/**
 * YouTube TV OAuth 2.0 Device Flow client for official youtube.com Chrome Custom Tab sign-in.
 * Dynamically extracts live YouTube TV OAuth client credentials from youtube.com/tv so they
 * never go stale (preventing HTTP 401 invalid_client), requests a pairing code, polls every ~3s,
 * and returns OAuth tokens so PlayTube automatically closes the Chrome tab and returns to the app.
 */
class SuvoDeviceAuthClient {

    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    @Volatile
    private var cachedCreds: Pair<String, String>? = null

    private fun extractLiveTvCredentials(): Pair<String, String> {
        cachedCreds?.let { return it }

        val tvHtml = runCatching {
            val req = Request.Builder()
                .url("https://www.youtube.com/tv")
                .header("User-Agent", TV_USER_AGENT)
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
            }
        }.getOrDefault("")

        // Find all JS bundle URLs referenced by youtube.com/tv
        val scriptUrls = Regex("""["']((?:https://www\.youtube\.com)?/s/[^"']+?\.js)["']""")
            .findAll(tvHtml)
            .map { m ->
                val u = m.groupValues[1]
                if (u.startsWith("http")) u else "https://www.youtube.com$u"
            }
            .distinct()
            .sortedByDescending { it.contains("tv") || it.contains("base") || it.contains("app") }
            .take(6)
            .toList()

        val idRegex = Regex("""(\d{10,15}-[a-zA-Z0-9_-]{20,45}\.apps\.googleusercontent\.com)""")
        val secretPairRegex = Regex(
            """(\d{10,15}-[a-zA-Z0-9_-]{20,45}\.apps\.googleusercontent\.com)["']?\s*[,;:\s\w="']*?(?:client_?secret|secret)["']?\s*[:=]\s*["']([a-zA-Z0-9_-]{18,45})["']""",
            RegexOption.IGNORE_CASE
        )

        for (jsUrl in scriptUrls) {
            val js = runCatching {
                val req = Request.Builder()
                    .url(jsUrl)
                    .header("User-Agent", TV_USER_AGENT)
                    .build()
                http.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                }
            }.getOrDefault("")
            if (js.isBlank()) continue

            secretPairRegex.find(js)?.let { m ->
                val pair = m.groupValues[1] to m.groupValues[2]
                cachedCreds = pair
                return pair
            }

            // Fallback: look near any matched client_id for a GOCSPX- or standard secret
            idRegex.findAll(js).forEach { idMatch ->
                val start = (idMatch.range.first - 200).coerceAtLeast(0)
                val end = (idMatch.range.last + 350).coerceAtMost(js.length)
                val window = js.substring(start, end)
                val secMatch = Regex("""["'](GOCSPX-[a-zA-Z0-9_-]{20,40}|[a-zA-Z0-9_-]{24})["']""")
                    .findAll(window)
                    .map { it.groupValues[1] }
                    .firstOrNull { !it.contains("apps.googleusercontent") && it != idMatch.groupValues[1] }
                if (secMatch != null) {
                    val pair = idMatch.groupValues[1] to secMatch
                    cachedCreds = pair
                    return pair
                }
            }
        }

        throw IllegalStateException("Could not load live YouTube TV sign-in credentials. Tap Use Web Sign-In below.")
    }

    suspend fun requestDeviceCode(): DeviceCodeSession = withContext(Dispatchers.IO) {
        val (clientId, clientSecret) = extractLiveTvCredentials()

        val payload = buildJsonObject {
            put("client_id", clientId)
            put("scope", YOUTUBE_SCOPE)
            put("device_id", UUID.randomUUID().toString())
            put("device_model", "ytlr::")
        }.toString()

        val req = Request.Builder()
            .url("https://www.youtube.com/o/oauth2/device/code")
            .header("User-Agent", TV_USER_AGENT)
            .header("Origin", "https://www.youtube.com")
            .header("Referer", "https://www.youtube.com/tv")
            .post(payload.toRequestBody(jsonMediaType))
            .build()

        http.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                cachedCreds = null
                throw IllegalStateException("YouTube rejected device code (HTTP ${resp.code}). Try Use Web Sign-In.")
            }
            val obj = json.parseToJsonElement(raw).jsonObject
            val deviceCode = obj["device_code"]?.jsonPrimitive?.contentOrNull
                ?: throw IllegalStateException("Missing device_code")
            val userCode = obj["user_code"]?.jsonPrimitive?.contentOrNull
                ?: throw IllegalStateException("Missing user_code")
            val verificationUrl = obj["verification_url"]?.jsonPrimitive?.contentOrNull
                ?: "https://www.youtube.com/activate"
            val interval = (obj["interval"]?.jsonPrimitive?.intOrNull ?: 3).coerceIn(3, 10)
            val expiresIn = obj["expires_in"]?.jsonPrimitive?.intOrNull ?: 1800
            val fullUrl = "https://www.youtube.com/activate?user_code=$userCode"
            DeviceCodeSession(
                deviceCode = deviceCode,
                userCode = userCode,
                verificationUrl = verificationUrl,
                fullVerificationUrl = fullUrl,
                intervalSec = interval,
                expiresInSec = expiresIn,
                clientId = clientId,
                clientSecret = clientSecret
            )
        }
    }

    suspend fun pollForToken(session: DeviceCodeSession): DeviceTokenPollResult = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildJsonObject {
                put("client_id", session.clientId)
                put("client_secret", session.clientSecret)
                put("code", session.deviceCode)
                put("grant_type", "http://oauth.net/grant_type/device/1.0")
            }.toString()

            val req = Request.Builder()
                .url("https://www.youtube.com/o/oauth2/token")
                .header("User-Agent", TV_USER_AGENT)
                .header("Origin", "https://www.youtube.com")
                .header("Referer", "https://www.youtube.com/tv")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
                if (resp.isSuccessful && obj != null) {
                    val access = obj["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val refresh = obj["refresh_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val expires = obj["expires_in"]?.jsonPrimitive?.intOrNull ?: 3600
                    if (access.isNotBlank()) {
                        return@use DeviceTokenPollResult.Success(access, refresh, expires)
                    }
                }
                val err = obj?.get("error")?.jsonPrimitive?.contentOrNull.orEmpty()
                when (err) {
                    "authorization_pending" -> DeviceTokenPollResult.Pending
                    "slow_down" -> DeviceTokenPollResult.SlowDown
                    "expired_token", "access_denied" -> DeviceTokenPollResult.Expired("Code expired or access denied.")
                    else -> if (resp.code == 428 || resp.code == 400) {
                        DeviceTokenPollResult.Pending
                    } else {
                        DeviceTokenPollResult.Error("Sign-in check failed (HTTP ${resp.code})")
                    }
                }
            }
        }.getOrElse {
            DeviceTokenPollResult.Pending
        }
    }

    companion object {
        private const val YOUTUBE_SCOPE = "http://gdata.youtube.com https://www.googleapis.com/auth/youtube"
        private const val TV_USER_AGENT = "Mozilla/5.0 (ChromiumStylePlatform) Cobalt/Version"
    }
}
