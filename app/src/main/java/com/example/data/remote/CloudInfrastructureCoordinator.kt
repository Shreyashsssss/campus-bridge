package com.example.data.remote

import com.example.data.local.CampusDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Coordinates live cloud synchronization with Neon PostgreSQL and S3-compatible object storage
 * while preserving fast offline-first Room persistence on device.
 */
class CloudInfrastructureCoordinator(
    private val dao: CampusDao,
    private val neonClient: NeonDatabaseClient = NeonDatabaseClient(),
    private val neonAuthDataApiClient: NeonAuthDataApiClient = NeonAuthDataApiClient(),
    private val s3Client: S3StorageClient = S3StorageClient(),
    private val grafanaOtlpClient: GrafanaOtlpTelemetryClient = GrafanaOtlpTelemetryClient()
) {
    private val _neonStatus = MutableStateFlow<NeonSyncStatus>(
        if (neonClient.isConfigured()) {
            NeonSyncStatus.Syncing("Initializing Neon PostgreSQL...")
        } else {
            NeonSyncStatus.NotConfigured
        }
    )
    val neonStatus: StateFlow<NeonSyncStatus> = _neonStatus.asStateFlow()

    private val _neonAuthStatus = MutableStateFlow<NeonAuthApiStatus>(
        if (neonAuthDataApiClient.isConfigured()) {
            NeonAuthApiStatus.Ready(
                authHost = neonAuthDataApiClient.authHost(),
                dataApiHost = neonAuthDataApiClient.dataApiHost()
            )
        } else {
            NeonAuthApiStatus.NotConfigured
        }
    )
    val neonAuthStatus: StateFlow<NeonAuthApiStatus> = _neonAuthStatus.asStateFlow()

    private val _s3Status = MutableStateFlow<S3StorageStatus>(
        if (s3Client.isConfigured()) {
            S3StorageStatus.Ready(
                bucket = s3Client.bucketName(),
                endpointHost = s3Client.endpointHost().orEmpty(),
                uploadedCount = 0
            )
        } else {
            S3StorageStatus.NotConfigured
        }
    )
    val s3Status: StateFlow<S3StorageStatus> = _s3Status.asStateFlow()

    private val _grafanaStatus = MutableStateFlow<GrafanaTelemetryStatus>(
        if (grafanaOtlpClient.isConfigured()) {
            GrafanaTelemetryStatus.Ready(
                serviceName = grafanaOtlpClient.serviceName(),
                endpointHost = grafanaOtlpClient.endpointHost()
            )
        } else {
            GrafanaTelemetryStatus.NotConfigured
        }
    )
    val grafanaStatus: StateFlow<GrafanaTelemetryStatus> = _grafanaStatus.asStateFlow()

    private var s3UploadedCounter = 0
    private var grafanaSpanCounter = 0
    private var grafanaMetricCounter = 0

    fun isNeonConfigured(): Boolean = neonClient.isConfigured()

    fun isNeonAuthDataApiConfigured(): Boolean = neonAuthDataApiClient.isConfigured()

    fun isS3Configured(): Boolean = s3Client.isConfigured()

    fun isGrafanaOtlpConfigured(): Boolean = grafanaOtlpClient.isConfigured()

    suspend fun recordGrafanaTelemetryEvent(
        spanName: String,
        metricName: String? = null,
        metricDescription: String = "",
        metricValue: Long = 1L,
        logMessage: String? = null,
        startTimeUnixNano: Long = System.currentTimeMillis() * 1_000_000L,
        attributes: Map<String, String> = emptyMap(),
        isError: Boolean = false,
        statusMessage: String = ""
    ): Result<Unit> {
        if (!grafanaOtlpClient.isConfigured()) {
            _grafanaStatus.value = GrafanaTelemetryStatus.NotConfigured
            return Result.failure(
                IllegalStateException("Set GRAFANA_OTLP_AUTH_HEADER in AI Studio Secrets.")
            )
        }
        val spanRes = grafanaOtlpClient.exportSpan(
            spanName = spanName,
            startTimeUnixNano = startTimeUnixNano,
            attributes = attributes,
            isError = isError,
            statusMessage = statusMessage
        )
        if (spanRes.isSuccess) {
            grafanaSpanCounter++
        }
        if (!metricName.isNullOrBlank()) {
            val metricRes = grafanaOtlpClient.exportMetricSum(
                metricName = metricName,
                description = metricDescription.ifBlank { spanName },
                value = metricValue,
                attributes = attributes
            )
            if (metricRes.isSuccess) {
                grafanaMetricCounter++
            }
        }
        if (!logMessage.isNullOrBlank()) {
            grafanaOtlpClient.exportLog(
                body = logMessage,
                severityText = if (isError) "ERROR" else "INFO",
                severityNumber = if (isError) 17 else 9,
                attributes = attributes
            )
        }
        spanRes.onSuccess {
            _grafanaStatus.value = GrafanaTelemetryStatus.Ready(
                serviceName = grafanaOtlpClient.serviceName(),
                endpointHost = grafanaOtlpClient.endpointHost(),
                exportedSpans = grafanaSpanCounter,
                exportedMetrics = grafanaMetricCounter,
                lastExportedAtMs = System.currentTimeMillis()
            )
        }.onFailure { err ->
            _grafanaStatus.value = GrafanaTelemetryStatus.Error(
                message = err.message ?: "Grafana OTLP export failed.",
                endpointHost = grafanaOtlpClient.endpointHost()
            )
        }
        return spanRes
    }

    suspend fun verifyNeonAuthAndDataApi(): Result<Pair<String, String>> {
        if (!neonAuthDataApiClient.isConfigured()) {
            _neonAuthStatus.value = NeonAuthApiStatus.NotConfigured
            return Result.failure(IllegalStateException("Neon Auth & Data API URLs not configured."))
        }
        _neonAuthStatus.value = NeonAuthApiStatus.Checking("Verifying Neon Auth & Data API...")
        val res = neonAuthDataApiClient.verifyEndpoints()
        res.onSuccess { (authHost, dataHost) ->
            _neonAuthStatus.value = NeonAuthApiStatus.Ready(
                authHost = authHost,
                dataApiHost = dataHost,
                authenticatedEmail = neonAuthDataApiClient.activeSession()?.email,
                lastCheckedAtMs = System.currentTimeMillis()
            )
        }.onFailure { err ->
            _neonAuthStatus.value = NeonAuthApiStatus.Error(
                err.message ?: "Unable to reach Neon Auth / Data API."
            )
        }
        return res
    }

    suspend fun signInNeonAuth(email: String, password: String): Result<NeonAuthSession> {
        if (!neonAuthDataApiClient.isConfigured()) {
            return Result.failure(IllegalStateException("Neon Auth is not configured."))
        }
        val res = neonAuthDataApiClient.signInWithEmail(email, password)
        res.onSuccess { session ->
            _neonAuthStatus.value = NeonAuthApiStatus.Ready(
                authHost = neonAuthDataApiClient.authHost(),
                dataApiHost = neonAuthDataApiClient.dataApiHost(),
                authenticatedEmail = session.email,
                lastCheckedAtMs = System.currentTimeMillis()
            )
        }
        return res
    }

    suspend fun signOutNeonAuth() {
        neonAuthDataApiClient.signOut()
        if (neonAuthDataApiClient.isConfigured()) {
            _neonAuthStatus.value = NeonAuthApiStatus.Ready(
                authHost = neonAuthDataApiClient.authHost(),
                dataApiHost = neonAuthDataApiClient.dataApiHost(),
                authenticatedEmail = null,
                lastCheckedAtMs = System.currentTimeMillis()
            )
        }
    }

    /**
     * Verifies Neon PostgreSQL connectivity, creates EDU BRIDGE tables if missing,
     * and synchronizes the current ERP snapshot using strictly parameterized SQL.
     */
    suspend fun syncFullSnapshotToNeon(): Result<Int> {
        if (!neonClient.isConfigured()) {
            _neonStatus.value = NeonSyncStatus.NotConfigured
            return Result.failure(IllegalStateException("NEON_DATABASE_URL is not set in AI Studio Secrets."))
        }

        _neonStatus.value = NeonSyncStatus.Syncing("Connecting to Neon PostgreSQL...")
        val connectionInfo = neonClient.testConnection().getOrElse { err ->
            _neonStatus.value = NeonSyncStatus.Error(
                message = err.message ?: "Unable to connect to Neon PostgreSQL.",
                hostLabel = neonClient.hostLabel()
            )
            return Result.failure(err)
        }

        _neonStatus.value = NeonSyncStatus.Syncing("Syncing schema & ERP records...")
        neonClient.ensureSchema().getOrElse { err ->
            _neonStatus.value = NeonSyncStatus.Error(
                message = err.message ?: "Failed to initialize Neon tables.",
                hostLabel = connectionInfo.second
            )
            return Result.failure(err)
        }

        val users = dao.getAllUsersSnapshot()
        val sessions = dao.getAllSessionsSnapshot()
        val records = dao.getAllAttendanceRecordsSnapshot()
        val leaves = dao.getAllLeaveRequestsSnapshot()
        val materials = dao.getAllStudyMaterialsSnapshot()
        val assignments = dao.getAllAssignmentsSnapshot()
        val broadcasts = dao.getAllHodBroadcastsSnapshot()
        val remarks = dao.getAllStudentRemarksSnapshot()
        val uploadedCerts = dao.getAllUploadedCertificatesSnapshot()

        val steps = listOf(
            neonClient.upsertUsers(users),
            neonClient.upsertAttendanceSessions(sessions),
            neonClient.upsertAttendanceRecords(records),
            neonClient.upsertLeaveRequests(leaves),
            neonClient.upsertStudyMaterials(materials),
            neonClient.upsertAssignments(assignments),
            neonClient.upsertHodBroadcasts(broadcasts),
            neonClient.upsertStudentRemarks(remarks),
            neonClient.upsertUploadedCertificates(uploadedCerts)
        )

        val firstFailure = steps.firstOrNull { it.isFailure }?.exceptionOrNull()
        if (firstFailure != null) {
            _neonStatus.value = NeonSyncStatus.Error(
                message = firstFailure.message ?: "Partial sync error on Neon PostgreSQL.",
                hostLabel = connectionInfo.second
            )
            return Result.failure(firstFailure)
        }

        val totalSynced = users.size + sessions.size + records.size + leaves.size +
            materials.size + assignments.size + broadcasts.size + remarks.size + uploadedCerts.size

        _neonStatus.value = NeonSyncStatus.Connected(
            databaseName = connectionInfo.first,
            hostLabel = connectionInfo.second,
            syncedRecordCount = totalSynced,
            lastSyncedAtMs = System.currentTimeMillis()
        )
        if (grafanaOtlpClient.isConfigured()) {
            recordGrafanaTelemetryEvent(
                spanName = "cloud.neon.sync_snapshot",
                metricName = "erp.neon.synced_records",
                metricDescription = "Total ERP records synchronized to Neon PostgreSQL",
                metricValue = totalSynced.toLong(),
                logMessage = "Synced $totalSynced ERP records to Neon DB ${connectionInfo.first}",
                attributes = mapOf(
                    "db.system" to "postgresql",
                    "db.name" to connectionInfo.first,
                    "erp.records.count" to totalSynced.toString()
                )
            )
        }
        return Result.success(totalSynced)
    }

    /**
     * Silently mirrors latest ERP changes to Neon when configured.
     */
    suspend fun mirrorSnapshotIfConfigured() {
        if (!neonClient.isConfigured()) return
        syncFullSnapshotToNeon()
    }

    /**
     * Uploads a local file attachment (study material, assignment, certificate, or mark sheet)
     * to the configured S3-compatible bucket (`forcePathStyle = true`) and returns a 1-hour
     * SigV4 presigned GET URL.
     */
    suspend fun uploadAttachmentToS3IfConfigured(
        categoryFolder: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ): Result<S3UploadResult>? {
        if (!s3Client.isConfigured() || localFilePath.isBlank()) return null

        val safeName = fileName.ifBlank { "attachment.bin" }
        val objectKey = "uploads/$categoryFolder/${System.currentTimeMillis()}_$safeName"
        _s3Status.value = S3StorageStatus.Uploading("Uploading $safeName...")

        val result = s3Client.uploadLocalFile(
            localFilePath = localFilePath,
            objectKey = objectKey,
            mimeType = mimeType
        )

        result.onSuccess { uploaded ->
            s3UploadedCounter++
            _s3Status.value = S3StorageStatus.Ready(
                bucket = uploaded.bucket,
                endpointHost = s3Client.endpointHost().orEmpty(),
                uploadedCount = s3UploadedCounter,
                lastObjectKey = uploaded.objectKey,
                lastPresignedUrl = uploaded.presignedGetUrl,
                lastUpdatedAtMs = System.currentTimeMillis()
            )
        }.onFailure { err ->
            _s3Status.value = S3StorageStatus.Error(
                err.message ?: "S3 upload failed."
            )
        }
        return result
    }

    /**
     * Runs a live end-to-end Neon Object Storage verification against the configured bucket
     * (`uploads` by default): uploads a small UTF-8 text file, lists the bucket via ListObjectsV2,
     * and reads the file back via GetObject.
     */
    suspend fun testS3UploadAndPresign(): Result<S3RoundTripVerification> {
        if (!s3Client.isConfigured()) {
            _s3Status.value = S3StorageStatus.NotConfigured
            return Result.failure(
                IllegalStateException("Configure AWS_ACCESS_KEY_ID and AWS_SECRET_ACCESS_KEY in AI Studio Secrets.")
            )
        }
        val key = "healthchecks/edubridge-test.txt"
        val bodyText = "Hello from EDU BRIDGE Neon Object Storage (bucket=${s3Client.bucketName()}) · ${System.currentTimeMillis()}"

        _s3Status.value = S3StorageStatus.Uploading("Uploading, listing bucket, and reading back...")
        val result = s3Client.verifyBucketRoundTrip(
            key = key,
            content = bodyText
        )
        result.onSuccess { verified ->
            s3UploadedCounter++
            _s3Status.value = S3StorageStatus.Ready(
                bucket = verified.bucket,
                endpointHost = s3Client.endpointHost().orEmpty(),
                uploadedCount = s3UploadedCounter,
                lastObjectKey = verified.objectKey,
                lastPresignedUrl = verified.presignedGetUrl,
                listedObjectKeys = verified.listedKeys,
                verifiedReadBackText = verified.readBackContent,
                lastUpdatedAtMs = System.currentTimeMillis()
            )
        }.onFailure { err ->
            _s3Status.value = S3StorageStatus.Error(err.message ?: "Bucket round-trip test failed.")
        }
        return result
    }
}
