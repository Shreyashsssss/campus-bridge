package com.example.data.remote

import android.os.Build
import android.util.Log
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
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

sealed interface GrafanaTelemetryStatus {
    data object NotConfigured : GrafanaTelemetryStatus
    data class Ready(
        val serviceName: String,
        val endpointHost: String,
        val exportedSpans: Int = 0,
        val exportedMetrics: Int = 0,
        val lastExportedAtMs: Long? = null
    ) : GrafanaTelemetryStatus

    data class Error(
        val message: String,
        val endpointHost: String
    ) : GrafanaTelemetryStatus
}

/**
 * Native Android OpenTelemetry (OTLP/HTTP JSON) exporter for Grafana Cloud.
 *
 * Streams standards-compliant OTLP traces (`/v1/traces` -> Grafana Tempo),
 * metrics (`/v1/metrics` -> Grafana Mimir/Prometheus), and structured logs
 * (`/v1/logs` -> Grafana Loki) to the configured Grafana Cloud OTLP Gateway
 * under `service.name = "erp tgpcet"`.
 *
 * Security: `OTEL_SERVICE_NAME` and `OTEL_EXPORTER_OTLP_ENDPOINT` are public
 * BuildConfig fields; the Basic Authorization credential is injected exclusively
 * at build time from AI Studio Secrets via `BuildConfig.GRAFANA_OTLP_AUTH_HEADER`.
 */
class GrafanaOtlpTelemetryClient(
    private val serviceName: String = BuildConfig.OTEL_SERVICE_NAME,
    private val otlpEndpoint: String = BuildConfig.OTEL_EXPORTER_OTLP_ENDPOINT,
    private val rawAuthHeader: String = BuildConfig.GRAFANA_OTLP_AUTH_HEADER
) {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val random = SecureRandom()

    private val normalizedAuthHeader: String
        get() {
            val trimmed = rawAuthHeader.trim()
            if (trimmed.isEmpty() || trimmed.contains("DEFAULT_VALUE")) return ""
            val strippedKey = if (trimmed.startsWith("Authorization=", ignoreCase = true)) {
                trimmed.substringAfter("=")
            } else {
                trimmed
            }.trim()
            return if (strippedKey.startsWith("Basic ", ignoreCase = true)) {
                strippedKey
            } else {
                "Basic $strippedKey"
            }
        }

    fun isConfigured(): Boolean =
        otlpEndpoint.trim().startsWith("https://") && normalizedAuthHeader.isNotBlank()

    fun serviceName(): String = serviceName.ifBlank { "erp tgpcet" }

    fun endpointHost(): String = runCatching {
        URI(otlpEndpoint.trim()).host ?: otlpEndpoint
    }.getOrDefault(otlpEndpoint)

    /**
     * Exports a single OpenTelemetry trace span to Grafana Cloud Tempo (`/v1/traces`).
     */
    suspend fun exportSpan(
        spanName: String,
        startTimeUnixNano: Long,
        endTimeUnixNano: Long = System.currentTimeMillis() * 1_000_000L,
        attributes: Map<String, String> = emptyMap(),
        isError: Boolean = false,
        statusMessage: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            Log.d(TAG, "Grafana OTLP not configured (set GRAFANA_OTLP_AUTH_HEADER in AI Studio Secrets). Skipping span '$spanName'.")
            return@withContext Result.failure(
                IllegalStateException("GRAFANA_OTLP_AUTH_HEADER is not set in AI Studio Secrets.")
            )
        }

        val safeEnd = if (endTimeUnixNano <= startTimeUnixNano) startTimeUnixNano + 1_000_000L else endTimeUnixNano
        val spanObj = JSONObject()
            .put("traceId", randomHex(16))
            .put("spanId", randomHex(8))
            .put("name", spanName)
            .put("kind", 1) // SPAN_KIND_INTERNAL
            .put("startTimeUnixNano", startTimeUnixNano.toString())
            .put("endTimeUnixNano", safeEnd.toString())
            .put("attributes", buildAttributesArray(attributes))
            .put(
                "status",
                JSONObject()
                    .put("code", if (isError) 2 else 1) // 1=OK, 2=ERROR
                    .apply { if (statusMessage.isNotBlank()) put("message", statusMessage) }
            )

        val payload = JSONObject().put(
            "resourceSpans",
            JSONArray().put(
                JSONObject()
                    .put("resource", buildResourceObject())
                    .put(
                        "scopeSpans",
                        JSONArray().put(
                            JSONObject()
                                .put("scope", buildScopeObject())
                                .put("spans", JSONArray().put(spanObj))
                        )
                    )
            )
        )

        postOtlpJson(pathSuffix = "/v1/traces", payload = payload)
    }

    /**
     * Exports an OpenTelemetry counter/gauge metric data point to Grafana Cloud Mimir (`/v1/metrics`).
     */
    suspend fun exportMetricSum(
        metricName: String,
        description: String,
        value: Long = 1L,
        unit: String = "1",
        attributes: Map<String, String> = emptyMap()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("GRAFANA_OTLP_AUTH_HEADER is not set in AI Studio Secrets.")
            )
        }

        val nowNano = System.currentTimeMillis() * 1_000_000L
        val dataPoint = JSONObject()
            .put("startTimeUnixNano", (nowNano - 1_000_000_000L).toString())
            .put("timeUnixNano", nowNano.toString())
            .put("asInt", value.toString())
            .put("attributes", buildAttributesArray(attributes))

        val metricObj = JSONObject()
            .put("name", metricName)
            .put("description", description)
            .put("unit", unit)
            .put(
                "sum",
                JSONObject()
                    .put("aggregationTemporality", 1) // DELTA
                    .put("isMonotonic", true)
                    .put("dataPoints", JSONArray().put(dataPoint))
            )

        val payload = JSONObject().put(
            "resourceMetrics",
            JSONArray().put(
                JSONObject()
                    .put("resource", buildResourceObject())
                    .put(
                        "scopeMetrics",
                        JSONArray().put(
                            JSONObject()
                                .put("scope", buildScopeObject())
                                .put("metrics", JSONArray().put(metricObj))
                        )
                    )
            )
        )

        postOtlpJson(pathSuffix = "/v1/metrics", payload = payload)
    }

    /**
     * Exports a structured OpenTelemetry log record to Grafana Cloud Loki (`/v1/logs`).
     */
    suspend fun exportLog(
        body: String,
        severityText: String = "INFO",
        severityNumber: Int = 9,
        attributes: Map<String, String> = emptyMap()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("GRAFANA_OTLP_AUTH_HEADER is not set in AI Studio Secrets.")
            )
        }

        val nowNano = System.currentTimeMillis() * 1_000_000L
        val logRecord = JSONObject()
            .put("timeUnixNano", nowNano.toString())
            .put("observedTimeUnixNano", nowNano.toString())
            .put("severityNumber", severityNumber)
            .put("severityText", severityText)
            .put("body", JSONObject().put("stringValue", body))
            .put("attributes", buildAttributesArray(attributes))

        val payload = JSONObject().put(
            "resourceLogs",
            JSONArray().put(
                JSONObject()
                    .put("resource", buildResourceObject())
                    .put(
                        "scopeLogs",
                        JSONArray().put(
                            JSONObject()
                                .put("scope", buildScopeObject())
                                .put("logRecords", JSONArray().put(logRecord))
                        )
                    )
            )
        )

        postOtlpJson(pathSuffix = "/v1/logs", payload = payload)
    }

    private fun postOtlpJson(pathSuffix: String, payload: JSONObject): Result<Unit> {
        val base = otlpEndpoint.trim().trimEnd('/')
        val url = "$base$pathSuffix"
        val request = Request.Builder()
            .url(url)
            .header("Authorization", normalizedAuthHeader)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        return runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string().orEmpty().take(180)
                    error("Grafana OTLP HTTP ${response.code}: $errBody")
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Grafana OTLP export ($pathSuffix) failed: ${err.message}")
        }
    }

    private fun buildResourceObject(): JSONObject = JSONObject().put(
        "attributes",
        buildAttributesArray(
            mapOf(
                "service.name" to serviceName(),
                "service.version" to BuildConfig.VERSION_NAME,
                "deployment.environment" to "production",
                "os.type" to "android",
                "os.version" to Build.VERSION.RELEASE,
                "device.model" to "${Build.MANUFACTURER} ${Build.MODEL}",
                "telemetry.sdk.name" to "edubridge-otel-android",
                "telemetry.sdk.language" to "kotlin"
            )
        )
    )

    private fun buildScopeObject(): JSONObject = JSONObject()
        .put("name", "com.example.edubridge.telemetry")
        .put("version", BuildConfig.VERSION_NAME)

    private fun buildAttributesArray(attrs: Map<String, String>): JSONArray {
        val array = JSONArray()
        attrs.forEach { (key, value) ->
            array.put(
                JSONObject()
                    .put("key", key)
                    .put("value", JSONObject().put("stringValue", value))
            )
        }
        return array
    }

    private fun randomHex(byteCount: Int): String {
        val bytes = ByteArray(byteCount)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val TAG = "GrafanaOtlpTelemetry"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
