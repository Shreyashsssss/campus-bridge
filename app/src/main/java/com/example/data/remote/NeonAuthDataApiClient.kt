package com.example.data.remote

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed interface NeonAuthApiStatus {
    data object NotConfigured : NeonAuthApiStatus
    data class Checking(val message: String) : NeonAuthApiStatus
    data class Ready(
        val authHost: String,
        val dataApiHost: String,
        val authenticatedEmail: String? = null,
        val lastCheckedAtMs: Long? = null
    ) : NeonAuthApiStatus
    data class Error(val message: String) : NeonAuthApiStatus
}

data class NeonAuthSession(
    val userId: String,
    val email: String,
    val accessToken: String,
    val expiresAtEpochSec: Long? = null
)

/**
 * Unified native Kotlin client for Neon Auth (Better Auth) and Neon Data API (PostgREST),
 * serving as the Android equivalent of `@neondatabase/neon-js`'s `createClient`.
 *
 * Security design:
 * - Uses public non-secret Neon endpoint URLs (`NEON_AUTH_URL` and `NEON_DATA_API_URL`) from `BuildConfig`.
 * - Enforces HTTPS and validates target hosts end with `.neon.tech`.
 * - Disables HTTP redirects so Bearer JWT tokens and session cookies are never forwarded to other origins.
 * - Validates table identifiers and URL-encodes PostgREST query parameters.
 * - Never logs passwords, session cookies, or JWT access tokens.
 */
class NeonAuthDataApiClient(
    rawAuthUrl: String = BuildConfig.NEON_AUTH_URL,
    rawDataApiUrl: String = BuildConfig.NEON_DATA_API_URL,
    rawJwksUrl: String = BuildConfig.NEON_JWKS_URL
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private val authBaseUrl: String? = validateNeonHttpsUrl(rawAuthUrl)
    private val dataApiBaseUrl: String? = validateNeonHttpsUrl(rawDataApiUrl)
    private val jwksUrl: String? = validateNeonHttpsUrl(rawJwksUrl)

    @Volatile
    private var currentSession: NeonAuthSession? = null

    fun isConfigured(): Boolean = authBaseUrl != null && dataApiBaseUrl != null

    fun authHost(): String = authBaseUrl?.let { runCatching { URI(it).host }.getOrNull() }.orEmpty()

    fun dataApiHost(): String = dataApiBaseUrl?.let { runCatching { URI(it).host }.getOrNull() }.orEmpty()

    fun activeSession(): NeonAuthSession? = currentSession

    /**
     * Checks HTTPS reachability of Neon Auth JWKS (`/.well-known/jwks.json`) and Neon Data API endpoints.
     */
    suspend fun verifyEndpoints(): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        val authUrl = authBaseUrl
        val restUrl = dataApiBaseUrl
        val resolvedJwksUrl = jwksUrl ?: authUrl?.let { "$it/.well-known/jwks.json" }
        if (authUrl == null || restUrl == null || resolvedJwksUrl == null) {
            return@withContext Result.failure(IllegalStateException("Neon Auth / Data API URLs not configured."))
        }
        runCatching {
            val jwksReq = Request.Builder()
                .url(resolvedJwksUrl)
                .header("Accept", "application/json")
                .get()
                .build()
            httpClient.newCall(jwksReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Neon Auth JWKS endpoint failed (HTTP ${resp.code}).")
                }
                val body = resp.body?.string().orEmpty()
                val keys = runCatching { JSONObject(body).optJSONArray("keys") }.getOrNull()
                if (keys == null || keys.length() == 0) {
                    throw IllegalStateException("Neon Auth JWKS response did not contain signing keys.")
                }
            }

            val restReq = Request.Builder()
                .url("$restUrl/")
                .header("Accept", "application/json")
                .apply {
                    currentSession?.accessToken?.let { token ->
                        header("Authorization", "Bearer $token")
                    }
                }
                .get()
                .build()
            httpClient.newCall(restReq).execute().use { resp ->
                if (resp.code >= 500) {
                    throw IllegalStateException("Neon Data API unavailable (HTTP ${resp.code}).")
                }
            }

            authHost() to dataApiHost()
        }
    }

    /**
     * Signs in a user via Neon Auth (`POST /sign-in/email`) and attaches the returned Bearer JWT
     * for authenticated PostgREST Data API queries (with PostgreSQL RLS enforcement).
     */
    suspend fun signInWithEmail(email: String, password: String): Result<NeonAuthSession> =
        withContext(Dispatchers.IO) {
            val authUrl = authBaseUrl
                ?: return@withContext Result.failure(IllegalStateException("Neon Auth URL not configured."))
            val cleanEmail = email.trim()
            if (cleanEmail.isBlank() || password.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Email and password are required."))
            }

            runCatching {
                val payload = JSONObject().apply {
                    put("email", cleanEmail)
                    put("password", password)
                }
                val req = Request.Builder()
                    .url("$authUrl/sign-in/email")
                    .header("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val msg = extractSafeError(body, "Neon Auth sign-in failed (HTTP ${resp.code}).")
                        throw IllegalStateException(msg)
                    }
                    val cookieHeader = resp.headers("Set-Cookie")
                        .mapNotNull { it.substringBefore(";").trim().takeIf(String::isNotBlank) }
                        .joinToString("; ")
                    val parsed = parseAuthSessionResponse(body, fallbackEmail = cleanEmail)
                    val jwtToken = if (parsed.accessToken.count { it == '.' } == 2) {
                        parsed.accessToken
                    } else {
                        exchangeJwtToken(authUrl, cookieHeader, parsed.accessToken) ?: parsed.accessToken
                    }
                    val finalSession = parsed.copy(accessToken = jwtToken)
                    currentSession = finalSession
                    finalSession
                }
            }
        }

    /**
     * Registers a new Neon Auth user (`POST /sign-up/email`) and stores the resulting session token.
     */
    suspend fun signUpWithEmail(name: String, email: String, password: String): Result<NeonAuthSession> =
        withContext(Dispatchers.IO) {
            val authUrl = authBaseUrl
                ?: return@withContext Result.failure(IllegalStateException("Neon Auth URL not configured."))
            val cleanEmail = email.trim()
            val cleanName = name.trim().ifBlank { cleanEmail.substringBefore("@") }
            if (cleanEmail.isBlank() || password.length < 8) {
                return@withContext Result.failure(
                    IllegalArgumentException("Valid email and password (8+ chars) required.")
                )
            }

            runCatching {
                val payload = JSONObject().apply {
                    put("name", cleanName)
                    put("email", cleanEmail)
                    put("password", password)
                }
                val req = Request.Builder()
                    .url("$authUrl/sign-up/email")
                    .header("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val msg = extractSafeError(body, "Neon Auth sign-up failed (HTTP ${resp.code}).")
                        throw IllegalStateException(msg)
                    }
                    val cookieHeader = resp.headers("Set-Cookie")
                        .mapNotNull { it.substringBefore(";").trim().takeIf(String::isNotBlank) }
                        .joinToString("; ")
                    val parsed = parseAuthSessionResponse(body, fallbackEmail = cleanEmail)
                    val jwtToken = if (parsed.accessToken.count { it == '.' } == 2) {
                        parsed.accessToken
                    } else {
                        exchangeJwtToken(authUrl, cookieHeader, parsed.accessToken) ?: parsed.accessToken
                    }
                    val finalSession = parsed.copy(accessToken = jwtToken)
                    currentSession = finalSession
                    finalSession
                }
            }
        }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        val token = currentSession?.accessToken
        currentSession = null
        val authUrl = authBaseUrl ?: return@withContext
        runCatching {
            val req = Request.Builder()
                .url("$authUrl/sign-out")
                .apply {
                    if (!token.isNullOrBlank()) {
                        header("Authorization", "Bearer $token")
                    }
                }
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().close()
        }
    }

    /**
     * Executes an authenticated PostgREST `GET` query against Neon Data API (`$NEON_DATA_API_URL/<table>`).
     * Automatically attaches the active Neon Auth Bearer JWT so PostgreSQL RLS policies apply.
     */
    suspend fun queryTable(
        table: String,
        filters: Map<String, String> = emptyMap(),
        select: String = "*",
        limit: Int = 50
    ): Result<JSONArray> = withContext(Dispatchers.IO) {
        val restUrl = dataApiBaseUrl
            ?: return@withContext Result.failure(IllegalStateException("Neon Data API URL not configured."))
        val safeTable = sanitizeIdentifier(table)
            ?: return@withContext Result.failure(IllegalArgumentException("Invalid table identifier."))
        val token = currentSession?.accessToken
            ?: return@withContext Result.failure(IllegalStateException("Sign in with Neon Auth first."))

        runCatching {
            val queryParts = mutableListOf(
                "select=${URLEncoder.encode(select, "UTF-8")}",
                "limit=${limit.coerceIn(1, 500)}"
            )
            filters.forEach { (col, expr) ->
                val safeCol = sanitizeIdentifier(col) ?: return@forEach
                queryParts.add("$safeCol=${URLEncoder.encode(expr, "UTF-8")}")
            }
            val url = "$restUrl/$safeTable?${queryParts.joinToString("&")}"
            val req = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException(
                        extractSafeError(body, "Neon Data API query failed (HTTP ${resp.code}).")
                    )
                }
                if (body.isBlank()) JSONArray() else JSONArray(body)
            }
        }
    }

    /**
     * Executes an authenticated PostgREST `POST` upsert against Neon Data API (`$NEON_DATA_API_URL/<table>`).
     */
    suspend fun upsertRow(
        table: String,
        rowJson: JSONObject
    ): Result<JSONArray> = withContext(Dispatchers.IO) {
        val restUrl = dataApiBaseUrl
            ?: return@withContext Result.failure(IllegalStateException("Neon Data API URL not configured."))
        val safeTable = sanitizeIdentifier(table)
            ?: return@withContext Result.failure(IllegalArgumentException("Invalid table identifier."))
        val token = currentSession?.accessToken
            ?: return@withContext Result.failure(IllegalStateException("Sign in with Neon Auth first."))

        runCatching {
            val req = Request.Builder()
                .url("$restUrl/$safeTable")
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .header("Prefer", "return=representation,resolution=merge-duplicates")
                .post(rowJson.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException(
                        extractSafeError(body, "Neon Data API insert failed (HTTP ${resp.code}).")
                    )
                }
                if (body.isBlank()) JSONArray() else JSONArray(body)
            }
        }
    }

    private fun exchangeJwtToken(
        authUrl: String,
        cookieHeader: String,
        bearerFallback: String
    ): String? {
        return runCatching {
            val req = Request.Builder()
                .url("$authUrl/token")
                .apply {
                    if (cookieHeader.isNotBlank()) {
                        header("Cookie", cookieHeader)
                    } else if (bearerFallback.isNotBlank()) {
                        header("Authorization", "Bearer $bearerFallback")
                    }
                }
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                val obj = JSONObject(body)
                obj.optString("token").ifBlank {
                    obj.optJSONObject("data")?.optString("token").orEmpty()
                }.takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    private fun parseAuthSessionResponse(body: String, fallbackEmail: String): NeonAuthSession {
        val root = JSONObject(body)
        val dataObj = root.optJSONObject("data") ?: root
        val sessionObj = dataObj.optJSONObject("session")
        val userObj = dataObj.optJSONObject("user")

        val accessToken = sessionObj?.optString("access_token")?.takeIf { it.isNotBlank() }
            ?: sessionObj?.optString("token")?.takeIf { it.isNotBlank() }
            ?: dataObj.optString("token").takeIf { it.isNotBlank() }
            ?: root.optString("token").takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Neon Auth did not return a session token.")

        val userId = userObj?.optString("id")?.takeIf { it.isNotBlank() } ?: "neon_user"
        val userEmail = userObj?.optString("email")?.takeIf { it.isNotBlank() } ?: fallbackEmail
        val expiresAt = sessionObj?.optLong("expires_at", 0L)?.takeIf { it > 0L }

        return NeonAuthSession(
            userId = userId,
            email = userEmail,
            accessToken = accessToken,
            expiresAtEpochSec = expiresAt
        )
    }

    private fun extractSafeError(body: String, fallback: String): String {
        val parsed = runCatching {
            val obj = JSONObject(body)
            obj.optString("message").ifBlank { obj.optString("error") }
        }.getOrNull()?.take(160)?.takeIf { it.isNotBlank() }
        return parsed ?: fallback
    }

    companion object {
        private val IDENTIFIER_REGEX = Regex("^[a-zA-Z_][a-zA-Z0-9_]{0,62}$")

        fun sanitizeIdentifier(raw: String): String? =
            raw.trim().takeIf { IDENTIFIER_REGEX.matches(it) }

        fun validateNeonHttpsUrl(raw: String): String? {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isBlank()) return null
            val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
            if (uri.scheme?.lowercase() != "https") return null
            val host = uri.host?.lowercase()?.trim() ?: return null
            if (!host.endsWith(".neon.tech") || host.contains("..") || host.startsWith(".")) {
                return null
            }
            return trimmed
        }
    }
}
