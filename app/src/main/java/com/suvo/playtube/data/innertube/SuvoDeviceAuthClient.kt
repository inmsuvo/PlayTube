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
 * Dynamically extracts the live base-js URL from youtube.com/tv (Cobalt path), parses the live
 * clientId + obfuscated secret property, calls /o/oauth2/device/code with model_name="ytlr::"
 * and YouTube TV scope, polls /o/oauth2/token every 3s, and returns OAuth tokens so PlayTube
 * automatically closes the Chrome Custom Tab and returns to the app.
 */
class SuvoDeviceAuthClient {

    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    @Volatile
    private var cachedCreds: Pair<String, String>? = null

    private fun extractLiveTvCredentials(): Pair<String, String> {
        cachedCreds?.let { return it }

        val tvHtml = http.newCall(
            Request.Builder()
                .url("https://www.youtube.com/tv")
                .header("User-Agent", TV_USER_AGENT)
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()
        ).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Could not reach youtube.com/tv (HTTP ${resp.code})")
            }
            resp.body?.string().orEmpty()
        }

        val baseJsPatterns = listOf(
            Regex("""id="base-js"\s+src="(.*?)""""),
            Regex("""\.src\s*=\s*'(.*?m=base)'"""),
            Regex("""\.src\s*=\s*'(.*?)';\s*.\.id\s*=\s*'base-js'"""),
            Regex("""["']((?:https://www\.youtube\.com)?/s/[^"']+?(?:base|main|tv-player)[^"']*?\.js)["']""")
        )

        val candidateUrls = LinkedHashSet<String>()
        for (pattern in baseJsPatterns) {
            pattern.findAll(tvHtml).forEach { m ->
                val raw = m.groupValues[1].trim()
                if (raw.isNotBlank()) {
                    val normalized = when {
                        raw.startsWith("http://") || raw.startsWith("https://") -> raw
                        raw.startsWith("//") -> "https:$raw"
                        raw.startsWith("/") -> "https://www.youtube.com$raw"
                        else -> "https://www.youtube.com/$raw"
                    }
                    candidateUrls.add(normalized)
                }
            }
        }

        // Exact pattern from YouTube TV base-js: clientId:"xxx.apps.googleusercontent.com",<minVar>:"<secret>"
        val exactCredRegex = Regex(
            """clientId:"([-\w]+\.apps\.googleusercontent\.com)",\n?[$\w]+:"([\w-]+)""""
        )

        for (jsUrl in candidateUrls.take(6)) {
            val js = runCatching {
                http.newCall(
                    Request.Builder()
                        .url(jsUrl)
                        .header("User-Agent", TV_USER_AGENT)
                        .build()
                ).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                }
            }.getOrDefault("")
            if (js.isBlank()) continue

            exactCredRegex.find(js)?.let { m ->
                val pair = m.groupValues[1] to m.groupValues[2]
                cachedCreds = pair
                return pair
            }
        }

        throw IllegalStateException("Could not extract live YouTube TV sign-in credentials. Tap Use Web Sign-In below.")
    }

    suspend fun requestDeviceCode(): DeviceCodeSession = withContext(Dispatchers.IO) {
        val (clientId, clientSecret) = extractLiveTvCredentials()

        val payload = buildJsonObject {
            put("client_id", clientId)
            put("device_id", UUID.randomUUID().toString())
            put("model_name", MODEL_NAME)
            put("scope", APP_SCOPE)
        }.toString()

        val req = Request.Builder()
            .url("https://www.youtube.com/o/oauth2/device/code")
            .header("User-Agent", TV_USER_AGENT)
            .header("Content-Type", "application/json")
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
            val completeUrl = obj["verification_url_complete"]?.jsonPrimitive?.contentOrNull
                ?.takeIf { it.isNotBlank() }
                ?: "https://www.youtube.com/activate?user_code=$userCode"
            val interval = (obj["interval"]?.jsonPrimitive?.intOrNull ?: 3).coerceIn(3, 10)
            val expiresIn = obj["expires_in"]?.jsonPrimitive?.intOrNull ?: 1800
            DeviceCodeSession(
                deviceCode = deviceCode,
                userCode = userCode,
                verificationUrl = verificationUrl,
                fullVerificationUrl = completeUrl,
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
                put("code", session.deviceCode)
                put("client_id", session.clientId)
                put("client_secret", session.clientSecret)
                put("grant_type", GRANT_TYPE_DEVICE)
            }.toString()

            val req = Request.Builder()
                .url("https://www.youtube.com/o/oauth2/token")
                .header("User-Agent", TV_USER_AGENT)
                .header("Content-Type", "application/json")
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

    suspend fun refreshAccessToken(refreshToken: String): String? = withContext(Dispatchers.IO) {
        if (refreshToken.isBlank()) return@withContext null
        runCatching {
            val (clientId, clientSecret) = extractLiveTvCredentials()
            val payload = buildJsonObject {
                put("refresh_token", refreshToken)
                put("client_id", clientId)
                put("client_secret", clientSecret)
                put("grant_type", "refresh_token")
            }.toString()
            val req = Request.Builder()
                .url("https://www.youtube.com/o/oauth2/token")
                .header("User-Agent", TV_USER_AGENT)
                .header("Content-Type", "application/json")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val obj = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                obj["access_token"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    companion object {
        private const val APP_SCOPE = "http://gdata.youtube.com https://www.googleapis.com/auth/youtube-paid-content"
        private const val GRANT_TYPE_DEVICE = "http://oauth.net/grant_type/device/1.0"
        private const val MODEL_NAME = "ytlr::"
        private const val TV_USER_AGENT = "Mozilla/5.0 (ChromiumStylePlatform) Cobalt/Version"
    }
}
