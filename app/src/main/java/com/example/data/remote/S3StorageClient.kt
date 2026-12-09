package com.example.data.remote

import android.util.Xml
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.StringReader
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
        val listedObjectKeys: List<String> = emptyList(),
        val verifiedReadBackText: String? = null,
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

data class S3RoundTripVerification(
    val bucket: String,
    val objectKey: String,
    val uploadedBytes: Int,
    val listedKeys: List<String>,
    val readBackContent: String,
    val presignedGetUrl: String
)

/**
 * Native Android Kotlin client for Neon Object Storage and S3-compatible buckets
 * using AWS Signature Version 4 (SigV4) with `forcePathStyle = true`
 * (`https://<endpoint>/<bucket>/<key>`).
 *
 * Supports PutObject, ListObjectsV2, GetObject (read-back), and 1-hour presigned GET URLs
 * without requiring Node.js or heavy Java SE SDK dependencies.
 *
 * Security design:
 * - Reads credentials exclusively from `BuildConfig` (injected via AI Studio Secrets).
 * - Enforces `https://` scheme and blocks loopback/private/link-local endpoints.
 * - Sanitizes object keys to prevent path traversal (`..`).
 * - Disables HTTP redirects so SigV4 authorization headers are never forwarded.
 * - Never logs or returns access keys, secret keys, or raw credential headers.
 */
class S3StorageClient(
    rawEndpoint: String = BuildConfig.AWS_ENDPOINT_URL_S3,
    rawRegion: String = BuildConfig.AWS_REGION,
    rawBucket: String = BuildConfig.S3_BUCKET,
    rawAccessKeyId: String = BuildConfig.AWS_ACCESS_KEY_ID,
    rawSecretAccessKey: String = BuildConfig.AWS_SECRET_ACCESS_KEY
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

    fun bucketName(): String = config?.bucket ?: DEFAULT_BUCKET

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
                IllegalStateException("Neon Object Storage credentials are not configured in AI Studio Secrets.")
            )
        val safeKey = sanitizeObjectKey(key)
            ?: return@withContext Result.failure(IllegalArgumentException("Invalid object key."))
        val safeExpiry = presignExpiresSeconds.coerceIn(60L, 604_800L)

        runCatching {
            val now = Date()
            val amzDate = formatAmzDate(now)
            val dateStamp = formatDateStamp(now)
            val payloadHash = sha256Hex(bytes)

            val canonicalUri = buildPathStyleCanonicalUri(cfg.bucket, safeKey)
            val canonicalHeaders = StringBuilder()
                .append("content-type:").append(contentType.trim()).append('\n')
                .append("host:").append(cfg.hostHeader).append('\n')
                .append("x-amz-content-sha256:").append(payloadHash).append('\n')
                .append("x-amz-date:").append(amzDate).append('\n')
                .toString()
            val signedHeaders = "content-type;host;x-amz-content-sha256;x-amz-date"

            val authorization = buildAuthorizationHeader(
                cfg = cfg,
                method = "PUT",
                canonicalUri = canonicalUri,
                canonicalQuery = "",
                canonicalHeaders = canonicalHeaders,
                signedHeaders = signedHeaders,
                payloadHash = payloadHash,
                amzDate = amzDate,
                dateStamp = dateStamp
            )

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
                    throw IllegalStateException("Object upload failed (HTTP ${response.code}).")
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
     * Lists object keys in the configured bucket via SigV4 ListObjectsV2 (`GET /<bucket>?list-type=2`).
     */
    suspend fun listObjects(
        prefix: String = "",
        maxKeys: Int = 25
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        val cfg = config
            ?: return@withContext Result.failure(
                IllegalStateException("Neon Object Storage credentials are not configured in AI Studio Secrets.")
            )
        val safeMaxKeys = maxKeys.coerceIn(1, 100)
        val safePrefix = if (prefix.isBlank()) "" else sanitizeObjectKey(prefix).orEmpty()

        runCatching {
            val now = Date()
            val amzDate = formatAmzDate(now)
            val dateStamp = formatDateStamp(now)
            val payloadHash = EMPTY_SHA256

            val canonicalUri = "/${awsUriEncode(cfg.bucket)}"
            val queryParams = TreeMap<String, String>().apply {
                put("list-type", "2")
                put("max-keys", safeMaxKeys.toString())
                if (safePrefix.isNotEmpty()) {
                    put("prefix", safePrefix)
                }
            }
            val canonicalQuery = queryParams.entries.joinToString("&") { (k, v) ->
                "${awsUriEncode(k)}=${awsUriEncode(v)}"
            }
            val canonicalHeaders = StringBuilder()
                .append("host:").append(cfg.hostHeader).append('\n')
                .append("x-amz-content-sha256:").append(payloadHash).append('\n')
                .append("x-amz-date:").append(amzDate).append('\n')
                .toString()
            val signedHeaders = "host;x-amz-content-sha256;x-amz-date"

            val authorization = buildAuthorizationHeader(
                cfg = cfg,
                method = "GET",
                canonicalUri = canonicalUri,
                canonicalQuery = canonicalQuery,
                canonicalHeaders = canonicalHeaders,
                signedHeaders = signedHeaders,
                payloadHash = payloadHash,
                amzDate = amzDate,
                dateStamp = dateStamp
            )

            val requestUrl = "${cfg.endpointBaseUrl}$canonicalUri?$canonicalQuery"
            val request = Request.Builder()
                .url(requestUrl)
                .header("Host", cfg.hostHeader)
                .header("x-amz-content-sha256", payloadHash)
                .header("x-amz-date", amzDate)
                .header("Authorization", authorization)
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Bucket listing failed (HTTP ${response.code}).")
                }
                val xmlBody = response.body?.string().orEmpty()
                parseListObjectsXmlKeys(xmlBody)
            }
        }
    }

    /**
     * Reads a UTF-8 text object back from the configured bucket via SigV4 GetObject.
     */
    suspend fun getObjectText(
        key: String,
        maxBytes: Int = 65_536
    ): Result<String> = withContext(Dispatchers.IO) {
        val cfg = config
            ?: return@withContext Result.failure(
                IllegalStateException("Neon Object Storage credentials are not configured in AI Studio Secrets.")
            )
        val safeKey = sanitizeObjectKey(key)
            ?: return@withContext Result.failure(IllegalArgumentException("Invalid object key."))

        runCatching {
            val now = Date()
            val amzDate = formatAmzDate(now)
            val dateStamp = formatDateStamp(now)
            val payloadHash = EMPTY_SHA256

            val canonicalUri = buildPathStyleCanonicalUri(cfg.bucket, safeKey)
            val canonicalHeaders = StringBuilder()
                .append("host:").append(cfg.hostHeader).append('\n')
                .append("x-amz-content-sha256:").append(payloadHash).append('\n')
                .append("x-amz-date:").append(amzDate).append('\n')
                .toString()
            val signedHeaders = "host;x-amz-content-sha256;x-amz-date"

            val authorization = buildAuthorizationHeader(
                cfg = cfg,
                method = "GET",
                canonicalUri = canonicalUri,
                canonicalQuery = "",
                canonicalHeaders = canonicalHeaders,
                signedHeaders = signedHeaders,
                payloadHash = payloadHash,
                amzDate = amzDate,
                dateStamp = dateStamp
            )

            val requestUrl = "${cfg.endpointBaseUrl}$canonicalUri"
            val request = Request.Builder()
                .url(requestUrl)
                .header("Host", cfg.hostHeader)
                .header("x-amz-content-sha256", payloadHash)
                .header("x-amz-date", amzDate)
                .header("Authorization", authorization)
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Object read-back failed (HTTP ${response.code}).")
                }
                val bodyBytes = response.body?.bytes() ?: ByteArray(0)
                val boundedBytes = if (bodyBytes.size > maxBytes) {
                    bodyBytes.copyOf(maxBytes)
                } else {
                    bodyBytes
                }
                String(boundedBytes, StandardCharsets.UTF_8)
            }
        }
    }

    /**
     * Full end-to-end Neon Object Storage verification:
     * 1. Upload a small UTF-8 text file via PutObject
     * 2. List the bucket via ListObjectsV2
     * 3. Read the uploaded file back via GetObject
     */
    suspend fun verifyBucketRoundTrip(
        key: String,
        content: String
    ): Result<S3RoundTripVerification> {
        val uploaded = putObjectAndPresign(
            key = key,
            bytes = content.toByteArray(StandardCharsets.UTF_8),
            contentType = "text/plain; charset=utf-8",
            presignExpiresSeconds = DEFAULT_PRESIGN_EXPIRES_SECONDS
        ).getOrElse { return Result.failure(it) }

        val listedKeys = listObjects(maxKeys = 25).getOrElse { return Result.failure(it) }
        val readBack = getObjectText(uploaded.objectKey).getOrElse { return Result.failure(it) }

        return Result.success(
            S3RoundTripVerification(
                bucket = uploaded.bucket,
                objectKey = uploaded.objectKey,
                uploadedBytes = uploaded.uploadedBytes,
                listedKeys = listedKeys,
                readBackContent = readBack,
                presignedGetUrl = uploaded.presignedGetUrl
            )
        )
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
            ?: return Result.failure(IllegalStateException("Neon Object Storage credentials are not configured."))
        val safeKey = sanitizeObjectKey(key)
            ?: return Result.failure(IllegalArgumentException("Invalid object key."))
        val safeExpiry = expiresSeconds.coerceIn(60L, 604_800L)
        return runCatching {
            createPresignedGetUrl(cfg, safeKey, safeExpiry, Date())
        }
    }

    private fun buildAuthorizationHeader(
        cfg: S3EndpointConfig,
        method: String,
        canonicalUri: String,
        canonicalQuery: String,
        canonicalHeaders: String,
        signedHeaders: String,
        payloadHash: String,
        amzDate: String,
        dateStamp: String
    ): String {
        val canonicalRequest = listOf(
            method,
            canonicalUri,
            canonicalQuery,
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
        return "AWS4-HMAC-SHA256 Credential=${cfg.accessKeyId}/$credentialScope, " +
            "SignedHeaders=$signedHeaders, Signature=$signature"
    }

    private fun parseListObjectsXmlKeys(xmlBody: String): List<String> {
        if (xmlBody.isBlank()) return emptyList()
        val keys = mutableListOf<String>()
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(StringReader(xmlBody))
        }
        var insideContents = false
        var insideKey = false
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "Contents" -> insideContents = true
                        "Key" -> if (insideContents) insideKey = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideContents && insideKey) {
                        val keyText = parser.text?.trim().orEmpty()
                        if (keyText.isNotEmpty()) {
                            keys.add(keyText)
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "Contents" -> insideContents = false
                        "Key" -> insideKey = false
                    }
                }
            }
            eventType = parser.next()
        }
        return keys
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
        const val DEFAULT_BUCKET = "uploads"
        const val DEFAULT_REGION = "us-east-2"

        private const val EMPTY_SHA256 =
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
        private const val ENDPOINT_PLACEHOLDER = "AWS_ENDPOINT_URL_S3_DEFAULT_VALUE"
        private const val ACCESS_KEY_PLACEHOLDER = "AWS_ACCESS_KEY_ID_DEFAULT_VALUE"
        private const val SECRET_KEY_PLACEHOLDER = "AWS_SECRET_ACCESS_KEY_DEFAULT_VALUE"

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
            val bucket = rawBucket.trim().ifBlank { DEFAULT_BUCKET }
            val region = rawRegion.trim().ifBlank { DEFAULT_REGION }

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
