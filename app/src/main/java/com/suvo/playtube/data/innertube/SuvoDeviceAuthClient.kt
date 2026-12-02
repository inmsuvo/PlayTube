package com.suvo.playtube.data.innertube

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.UUID
import java.util.concurrent.TimeUnit

data class DeviceCodeSession(
    val deviceCode: String,
    val userCode: String,
    val verificationUrl: String,
    val fullVerificationUrl: String,
    val intervalSec: Int,
    val expiresInSec: Int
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
 * Requests a pairing code, polls for approval every ~3s, and returns OAuth tokens so PlayTube
 * can automatically close the Chrome Custom Tab and return to the app.
 */
class SuvoDeviceAuthClient {

    private val json = Json { ignoreUnknownKeys = true }
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun requestDeviceCode(): DeviceCodeSession = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("client_id", TV_CLIENT_ID)
            .add("scope", YOUTUBE_SCOPE)
            .add("device_id", UUID.randomUUID().toString())
            .add("device_model", "ytlr::")
            .build()

        val req = Request.Builder()
            .url("https://www.youtube.com/o/oauth2/device/code")
            .header("User-Agent", TV_USER_AGENT)
            .post(body)
            .build()

        http.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Device code request failed (HTTP ${resp.code})")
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
                expiresInSec = expiresIn
            )
        }
    }

    suspend fun pollForToken(deviceCode: String): DeviceTokenPollResult = withContext(Dispatchers.IO) {
        runCatching {
            val body = FormBody.Builder()
                .add("client_id", TV_CLIENT_ID)
                .add("client_secret", TV_CLIENT_SECRET)
                .add("code", deviceCode)
                .add("grant_type", "http://oauth.net/grant_type/device/1.0")
                .build()

            val req = Request.Builder()
                .url("https://www.youtube.com/o/oauth2/token")
                .header("User-Agent", TV_USER_AGENT)
                .post(body)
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
        // Public YouTube TV OAuth client credentials used for standard TV device activation
        private const val TV_CLIENT_ID = "861556708454-d6dlm3lh05idd8njs1e2lemjpsoadscb.apps.googleusercontent.com"
        private const val TV_CLIENT_SECRET = "S4JIQCoL2s1SmariGnBhLhrV"
        private const val YOUTUBE_SCOPE = "http://gdata.youtube.com https://www.googleapis.com/auth/youtube"
        private const val TV_USER_AGENT = "Mozilla/5.0 (ChromiumStylePlatform) Cobalt/Version"
    }
}
