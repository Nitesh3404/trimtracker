package com.example.data.auth

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit

enum class OtpChannel(val wireName: String, val label: String) {
    EMAIL("email", "Email OTP"),
    PHONE("phone", "Phone OTP")
}

sealed class OtpRequestResult {
    data class Sent(val expiresInSeconds: Int, val resendAfterSeconds: Int) : OtpRequestResult()
    data class NotConfigured(val message: String) : OtpRequestResult()
    data class Error(val message: String) : OtpRequestResult()
}

sealed class OtpVerifyResult {
    data class Verified(
        val channel: OtpChannel,
        val identifier: String,
        val customToken: String
    ) : OtpVerifyResult()
    data class NotConfigured(val message: String) : OtpVerifyResult()
    data class Error(val message: String) : OtpVerifyResult()
}

/**
 * HTTPS-only client for server-side Email & Phone OTP verification.
 * Never generates or logs OTP codes on-device; fails closed if backend URL is unconfigured.
 */
object OtpAuthClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private const val NOT_CONFIGURED_MESSAGE =
        "OTP verification is not active yet. Please sign in with your Password using your email or mobile number."

    fun isConfigured(): Boolean = isSafePublicHttpsUrl(configuredBaseUrl())

    fun configuredBaseUrl(): String {
        return runCatching {
            val field = BuildConfig::class.java.getField("OTP_BACKEND_BASE_URL")
            (field.get(null) as? String).orEmpty().trim().trimEnd('/')
        }.getOrDefault("")
    }

    internal fun isSafePublicHttpsUrl(rawUrl: String): Boolean {
        if (rawUrl.isBlank()) return false
        return runCatching {
            val uri = URI(rawUrl)
            if (!uri.scheme.equals("https", ignoreCase = true)) return@runCatching false
            val host = uri.host?.lowercase()?.trim() ?: return@runCatching false
            if (host.isBlank() || host == "localhost" || host == "127.0.0.1" || host == "::1" || host.endsWith(".local")) {
                return@runCatching false
            }
            if (host.startsWith("0.") || host.startsWith("10.") || host.startsWith("127.") ||
                host.startsWith("169.254.") || host.startsWith("192.168.")
            ) {
                return@runCatching false
            }
            val octets = host.split(".")
            if (octets.size == 4 && octets.all { it.toIntOrNull() in 0..255 }) {
                val first = octets[0].toInt()
                val second = octets[1].toInt()
                if (first == 172 && second in 16..31) return@runCatching false
            }
            true
        }.getOrDefault(false)
    }

    suspend fun requestOtp(channel: OtpChannel, identifier: String): OtpRequestResult =
        withContext(Dispatchers.IO) {
            val baseUrl = configuredBaseUrl()
            if (!isSafePublicHttpsUrl(baseUrl)) {
                return@withContext OtpRequestResult.NotConfigured(NOT_CONFIGURED_MESSAGE)
            }
            val endpoint = "$baseUrl/requestAuthOtp"
            if (!isSafePublicHttpsUrl(endpoint)) {
                return@withContext OtpRequestResult.NotConfigured(NOT_CONFIGURED_MESSAGE)
            }
            val bodyJson = JSONObject()
                .put("channel", channel.wireName)
                .put("identifier", identifier.trim())
                .toString()
            val request = Request.Builder()
                .url(endpoint)
                .post(bodyJson.toRequestBody(jsonMediaType))
                .build()

            runCatching {
                client.newCall(request).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(raw) }.getOrNull()
                    if (resp.isSuccessful) {
                        OtpRequestResult.Sent(
                            expiresInSeconds = json?.optInt("expiresInSeconds", 300) ?: 300,
                            resendAfterSeconds = json?.optInt("resendAfterSeconds", 60) ?: 60
                        )
                    } else {
                        OtpRequestResult.Error(
                            json?.optString("error")?.takeIf { it.isNotBlank() }
                                ?: "Could not send verification code. Please try again."
                        )
                    }
                }
            }.getOrElse {
                OtpRequestResult.Error("Unable to reach OTP service. Check your connection.")
            }
        }

    suspend fun verifyOtp(channel: OtpChannel, identifier: String, code: String): OtpVerifyResult =
        withContext(Dispatchers.IO) {
            val baseUrl = configuredBaseUrl()
            if (!isSafePublicHttpsUrl(baseUrl)) {
                return@withContext OtpVerifyResult.NotConfigured(NOT_CONFIGURED_MESSAGE)
            }
            val endpoint = "$baseUrl/verifyAuthOtp"
            if (!isSafePublicHttpsUrl(endpoint)) {
                return@withContext OtpVerifyResult.NotConfigured(NOT_CONFIGURED_MESSAGE)
            }
            val bodyJson = JSONObject()
                .put("channel", channel.wireName)
                .put("identifier", identifier.trim())
                .put("code", code.trim())
                .toString()
            val request = Request.Builder()
                .url(endpoint)
                .post(bodyJson.toRequestBody(jsonMediaType))
                .build()

            runCatching {
                client.newCall(request).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(raw) }.getOrNull()
                    if (resp.isSuccessful && json?.optBoolean("verified") == true) {
                        val token = json.optString("customToken")
                        if (token.isBlank()) {
                            OtpVerifyResult.Error("Verification token missing from server response.")
                        } else {
                            OtpVerifyResult.Verified(
                                channel = channel,
                                identifier = json.optString("identifier", identifier.trim()),
                                customToken = token
                            )
                        }
                    } else {
                        OtpVerifyResult.Error(
                            json?.optString("error")?.takeIf { it.isNotBlank() }
                                ?: "Invalid or expired verification code."
                        )
                    }
                }
            }.getOrElse {
                OtpVerifyResult.Error("Unable to verify code right now. Check your connection.")
            }
        }
}
