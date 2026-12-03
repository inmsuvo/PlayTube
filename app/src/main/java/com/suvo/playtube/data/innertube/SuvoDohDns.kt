package com.suvo.playtube.data.innertube

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Optional Cloudflare DNS-over-HTTPS (1.1.1.1) resolver for OkHttp with automatic
 * in-memory TTL caching and seamless fallback to system DNS when disabled or offline.
 */
class SuvoDohDns : Dns {

    @Volatile
    var enabled: Boolean = false

    private val json = Json { ignoreUnknownKeys = true }
    private val dohHttp = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    private data class CacheEntry(val addresses: List<InetAddress>, val expiresAtMs: Long)
    private val cache = ConcurrentHashMap<String, CacheEntry>()

    override fun lookup(hostname: String): List<InetAddress> {
        if (!enabled || hostname == "1.1.1.1" || hostname == "cloudflare-dns.com") {
            return Dns.SYSTEM.lookup(hostname)
        }
        val now = System.currentTimeMillis()
        cache[hostname]?.takeIf { it.expiresAtMs > now && it.addresses.isNotEmpty() }?.let {
            return it.addresses
        }
        val resolved = runCatching { queryCloudflareDoh(hostname) }.getOrDefault(emptyList())
        if (resolved.isNotEmpty()) {
            cache[hostname] = CacheEntry(resolved, now + 5L * 60L * 1000L)
            return resolved
        }
        return Dns.SYSTEM.lookup(hostname)
    }

    private fun queryCloudflareDoh(hostname: String): List<InetAddress> {
        val encoded = URLEncoder.encode(hostname, "UTF-8")
        val req = Request.Builder()
            .url("https://1.1.1.1/dns-query?name=$encoded&type=A")
            .header("Accept", "application/dns-json")
            .build()
        return dohHttp.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use emptyList()
            val obj = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
            val answers = (obj["Answer"] as? JsonArray).orEmpty()
            answers.mapNotNull { el ->
                val a = el as? JsonObject ?: return@mapNotNull null
                val type = a["type"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                if (type != 1) return@mapNotNull null
                val ip = a["data"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                runCatching { InetAddress.getByName(ip) }.getOrNull()
            }
        }
    }
}
