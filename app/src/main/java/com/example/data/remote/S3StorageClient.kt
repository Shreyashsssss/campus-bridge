package com.example.data.remote

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.net.InetAddress
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.TreeMap
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

sealed interface S3StorageStatus {
    data object NotConfigured : S3StorageStatus
    data class Uploading(val label: String) : S3StorageStatus
    data class Ready(
        val bucket: String,
        val endpointHost: String,
        val uploadedCount: Int,
        val lastObjectKey: String? = null,
        val lastPresignedUrl: String? = null,
        val lastUpdatedAtMs: Long? = null
    ) : S3StorageStatus
    data class Error(val message: String) : S3StorageStatus
}

data class S3EndpointConfig(
    val endpointBaseUrl: String,
    val hostHeader: String,
    val endpointHost: String,
    val region: String,
    val bucket: String,
    val accessKeyId: String,
    val secretAccessKey: String
)

data class S3UploadResult(
    val bucket: String,
    val objectKey: String,
    val presignedGetUrl: String,
    val expiresInSeconds: Long,
    val uploadedBytes: Int
)

/**
 * Native Android Kotlin client for S3-compatible object storage (AWS S3, Cloudflare R2,
 * Supabase S3, Tigris, MinIO, etc.) using AWS Signature Version 4 (SigV4) with
 * `forcePathStyle = true` (`https://<endpoint>/<bucket>/<key>`).
 *
 * Mirrors the standard S3 PutObject + GetObject presigned URL (3600s) workflow without
 * requiring Node.js or heavy Java SE SDK dependencies.
 *
 * Security design:
 * - Reads credentials exclusively from `BuildConfig` (injected via AI Studio Secrets).
 * - Enforces `https://` scheme and blocks loopback/private network endpoints.
 * - Sanitizes object keys to prevent path traversal (`..`).
 * - Disables HTTP redirects so SigV4 authorization headers are never forwarded.
 * - Never logs access keys, secret keys, or presigned URLs.
 */
class S3StorageClient(
    rawEndpoint: String = BuildConfig.S3_ENDPOINT,
    rawRegion: String = BuildConfig.S3_REGION,
    rawBucket: String = BuildConfig.S3_BUCKET,
    rawAccessKeyId: String = BuildConfig.S3_ACCESS_KEY_ID,
    rawSecretAccessKey: String = BuildConfig.S3_SECRET_ACCESS_KEY
) {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private val config: S3EndpointConfig? = parseAndValidateConfig(
        rawEndpoint = rawEndpoint,
        rawRegion = rawRegion,
        rawBucket = rawBucket,
        rawAccessKeyId = rawAccessKeyId,
        rawSecretAccessKey = rawSecretAccessKey
    )

    fun isConfigured(): Boolean = config != null

    fun bucketName(): String = config?.bucket ?: "assets"

    fun endpointHost(): String? = config?.endpointHost

    /**
     * Uploads bytes to `https://<endpoint>/<bucket>/<key>` using SigV4 PutObject
     * and returns a pre-signed GetObject URL valid for [presignExpiresSeconds] (default 3600s).
     */
    suspend fun putObjectAndPresign(
        key: String,
        bytes: ByteArray,
        contentType: String = "application/octet-stream",
        presignExpiresSeconds: Long = DEFAULT_PRESIGN_EXPIRES_SECONDS
    ): Result<S3UploadResult> = withContext(Dispatchers.IO) {
        val cfg = config
            ?: return@withContext Result.failure(
                IllegalStateException("S3 credentials are not configured in AI Studio Secrets.")
            )
        val safeKey = sanitizeObjectKey(key)
            ?: return@withContext Result.failure(IllegalArgumentException("Invalid S3 object key."))
        val safeExpiry = presignExpiresSeconds.coerceIn(60L, 604_800L)

        runCatching {
            val now = Date()
            val amzDate = formatAmzDate(now)
            val dateStamp = formatDateStamp(now)
            val payloadHash = sha256Hex(bytes)

            // forcePathStyle = true -> /<bucket>/<key>
            val canonicalUri = buildPathStyleCanonicalUri(cfg.bucket, safeKey)
            val canonicalHeaders = StringBuilder()
                .append("content-type:").append(contentType.trim()).append('\n')
                .append("host:").append(cfg.hostHeader).append('\n')
                .append("x-amz-content-sha256:").append(payloadHash).append('\n')
                .append("x-amz-date:").append(amzDate).append('\n')
                .toString()
            val signedHeaders = "content-type;host;x-amz-content-sha256;x-amz-date"

            val canonicalRequest = listOf(
                "PUT",
                canonicalUri,
                "",
                canonicalHeaders,
                signedHeaders,
                payloadHash
            ).joinToString("\n")

            val credentialScope = "$dateStamp/${cfg.region}/s3/aws4_request"
            val stringToSign = listOf(
                "AWS4-HMAC-SHA256",
                amzDate,
                credentialScope,
                sha256Hex(canonicalRequest.toByteArray(StandardCharsets.UTF_8))
            ).joinToString("\n")

            val signingKey = deriveSigningKey(cfg.secretAccessKey, dateStamp, cfg.region, "s3")
            val signature = hmacSha256Hex(signingKey, stringToSign)
            val authorization =
                "AWS4-HMAC-SHA256 Credential=${cfg.accessKeyId}/$credentialScope, " +
                    "SignedHeaders=$signedHeaders, Signature=$signature"

            val requestUrl = "${cfg.endpointBaseUrl}$canonicalUri"
            val request = Request.Builder()
                .url(requestUrl)
                .header("Host", cfg.hostHeader)
                .header("Content-Type", contentType.trim())
                .header("x-amz-content-sha256", payloadHash)
                .header("x-amz-date", amzDate)
                .header("Authorization", authorization)
                .put(bytes.toRequestBody(contentType.toMediaTypeOrNull()))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("S3 PutObject failed (HTTP ${response.code}).")
                }
            }

            val presignedUrl = createPresignedGetUrl(
                cfg = cfg,
                safeKey = safeKey,
                expiresSeconds = safeExpiry,
                now = now
            )

            S3UploadResult(
                bucket = cfg.bucket,
                objectKey = safeKey,
                presignedGetUrl = presignedUrl,
                expiresInSeconds = safeExpiry,
                uploadedBytes = bytes.size
            )
        }
    }

    /**
     * Uploads a local file to S3 and returns a 1-hour presigned GetObject URL.
     */
    suspend fun uploadLocalFile(
        localFilePath: String,
        objectKey: String,
        mimeType: String
    ): Result<S3UploadResult> = withContext(Dispatchers.IO) {
        if (localFilePath.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("No local file to upload."))
        }
        val file = File(localFilePath)
        if (!file.exists() || !file.isFile) {
            return@withContext Result.failure(IllegalStateException("Local file not found."))
        }
        val maxBytes = 15 * 1024 * 1024 // 15 MB safeguard
        if (file.length() > maxBytes) {
            return@withContext Result.failure(IllegalArgumentException("File exceeds 15 MB upload limit."))
        }
        val bytes = runCatching { file.readBytes() }.getOrElse {
            return@withContext Result.failure(it)
        }
        putObjectAndPresign(
            key = objectKey,
            bytes = bytes,
            contentType = mimeType.ifBlank { "application/octet-stream" }
        )
    }

    /**
     * Generates a SigV4 pre-signed GET URL (`GetObjectCommand`) with `forcePathStyle = true`.
     */
    fun generatePresignedGetUrl(
        key: String,
        expiresSeconds: Long = DEFAULT_PRESIGN_EXPIRES_SECONDS
    ): Result<String> {
        val cfg = config
            ?: return Result.failure(IllegalStateException("S3 credentials are not configured."))
        val safeKey = sanitizeObjectKey(key)
            ?: return Result.failure(IllegalArgumentException("Invalid S3 object key."))
        val safeExpiry = expiresSeconds.coerceIn(60L, 604_800L)
        return runCatching {
            createPresignedGetUrl(cfg, safeKey, safeExpiry, Date())
        }
    }

    private fun createPresignedGetUrl(
        cfg: S3EndpointConfig,
        safeKey: String,
        expiresSeconds: Long,
        now: Date
    ): String {
        val amzDate = formatAmzDate(now)
        val dateStamp = formatDateStamp(now)
        val credentialScope = "$dateStamp/${cfg.region}/s3/aws4_request"
        val canonicalUri = buildPathStyleCanonicalUri(cfg.bucket, safeKey)

        val queryParams = TreeMap<String, String>().apply {
            put("X-Amz-Algorithm", "AWS4-HMAC-SHA256")
            put("X-Amz-Credential", "${cfg.accessKeyId}/$credentialScope")
            put("X-Amz-Date", amzDate)
            put("X-Amz-Expires", expiresSeconds.toString())
            put("X-Amz-SignedHeaders", "host")
        }
        val canonicalQuery = queryParams.entries.joinToString("&") { (k, v) ->
            "${awsUriEncode(k)}=${awsUriEncode(v)}"
        }
        val canonicalHeaders = "host:${cfg.hostHeader}\n"
        val canonicalRequest = listOf(
            "GET",
            canonicalUri,
            canonicalQuery,
            canonicalHeaders,
            "host",
            "UNSIGNED-PAYLOAD"
        ).joinToString("\n")

        val stringToSign = listOf(
            "AWS4-HMAC-SHA256",
            amzDate,
            credentialScope,
            sha256Hex(canonicalRequest.toByteArray(StandardCharsets.UTF_8))
        ).joinToString("\n")

        val signingKey = deriveSigningKey(cfg.secretAccessKey, dateStamp, cfg.region, "s3")
        val signature = hmacSha256Hex(signingKey, stringToSign)

        return "${cfg.endpointBaseUrl}$canonicalUri?$canonicalQuery&X-Amz-Signature=$signature"
    }

    private fun buildPathStyleCanonicalUri(bucket: String, key: String): String {
        val encodedBucket = awsUriEncode(bucket)
        val encodedKey = key.split("/")
            .filter { it.isNotEmpty() }
            .joinToString("/") { awsUriEncode(it) }
        return "/$encodedBucket/$encodedKey"
    }

    private fun deriveSigningKey(
        secretKey: String,
        dateStamp: String,
        region: String,
        service: String
    ): ByteArray {
        val kSecret = ("AWS4$secretKey").toByteArray(StandardCharsets.UTF_8)
        val kDate = hmacSha256(kSecret, dateStamp)
        val kRegion = hmacSha256(kDate, region)
        val kService = hmacSha256(kRegion, service)
        return hmacSha256(kService, "aws4_request")
    }

    private fun hmacSha256(key: ByteArray, data: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data.toByteArray(StandardCharsets.UTF_8))
    }

    private fun hmacSha256Hex(key: ByteArray, data: String): String =
        hmacSha256(key, data).toHexString()

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).toHexString()

    private fun ByteArray.toHexString(): String {
        val sb = StringBuilder(size * 2)
        for (b in this) {
            sb.append(String.format(Locale.US, "%02x", b))
        }
        return sb.toString()
    }

    private fun awsUriEncode(value: String): String =
        URLEncoder.encode(value, "UTF-8")
            .replace("+", "%20")
            .replace("*", "%2A")
            .replace("%7E", "~")

    private fun formatAmzDate(date: Date): String =
        SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(date)

    private fun formatDateStamp(date: Date): String =
        SimpleDateFormat("yyyyMMdd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(date)

    companion object {
        const val DEFAULT_PRESIGN_EXPIRES_SECONDS = 3600L

        private const val ENDPOINT_PLACEHOLDER = "S3_ENDPOINT_DEFAULT_VALUE"
        private const val ACCESS_KEY_PLACEHOLDER = "S3_ACCESS_KEY_ID_DEFAULT_VALUE"
        private const val SECRET_KEY_PLACEHOLDER = "S3_SECRET_ACCESS_KEY_DEFAULT_VALUE"

        fun sanitizeObjectKey(rawKey: String): String? {
            val cleaned = rawKey.trim().trimStart('/').replace("\\", "/")
            if (cleaned.isBlank() || cleaned.length > 512) return null
            val segments = cleaned.split("/").filter { it.isNotBlank() }
            if (segments.isEmpty()) return null
            if (segments.any { it == "." || it == ".." || it.contains('\u0000') }) return null
            return segments.joinToString("/") { seg ->
                seg.replace(Regex("[^A-Za-z0-9._\\- ]"), "_").trim()
            }.takeIf { it.isNotBlank() }
        }

        fun parseAndValidateConfig(
            rawEndpoint: String,
            rawRegion: String,
            rawBucket: String,
            rawAccessKeyId: String,
            rawSecretAccessKey: String
        ): S3EndpointConfig? {
            val endpoint = rawEndpoint.trim().trimEnd('/')
            val accessKey = rawAccessKeyId.trim()
            val secretKey = rawSecretAccessKey.trim()
            val bucket = rawBucket.trim().ifBlank { "assets" }
            val region = rawRegion.trim().ifBlank { "us-east-1" }

            if (endpoint.isBlank() || endpoint == ENDPOINT_PLACEHOLDER) return null
            if (accessKey.isBlank() || accessKey == ACCESS_KEY_PLACEHOLDER) return null
            if (secretKey.isBlank() || secretKey == SECRET_KEY_PLACEHOLDER) return null
            if (!bucket.matches(Regex("^[a-z0-9][a-z0-9.-]{1,61}[a-z0-9]$"))) return null

            val uri = runCatching { URI(endpoint) }.getOrNull() ?: return null
            if (uri.scheme?.lowercase() != "https") return null
            val host = uri.host?.lowercase()?.trim() ?: return null
            if (host.isBlank() || isDisallowedHost(host)) return null

            val portSuffix = if (uri.port != -1 && uri.port != 443) ":${uri.port}" else ""
            val hostHeader = "$host$portSuffix"
            val pathPrefix = uri.path?.trimEnd('/').orEmpty()
            val baseUrl = "https://$hostHeader$pathPrefix"

            return S3EndpointConfig(
                endpointBaseUrl = baseUrl,
                hostHeader = hostHeader,
                endpointHost = host,
                region = region,
                bucket = bucket,
                accessKeyId = accessKey,
                secretAccessKey = secretKey
            )
        }

        private fun isDisallowedHost(host: String): Boolean {
            if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) return true
            if (host.startsWith("127.") || host.startsWith("10.") || host.startsWith("192.168.") ||
                host.startsWith("169.254.") || host == "::1" || host == "0.0.0.0"
            ) return true
            val isIpLiteral = host.all { it.isDigit() || it == '.' || it == ':' }
            if (isIpLiteral) {
                val addr = runCatching { InetAddress.getByName(host) }.getOrNull()
                if (addr != null && (addr.isAnyLocalAddress || addr.isLoopbackAddress ||
                        addr.isLinkLocalAddress || addr.isSiteLocalAddress)
                ) {
                    return true
                }
            }
            return false
        }
    }
}
