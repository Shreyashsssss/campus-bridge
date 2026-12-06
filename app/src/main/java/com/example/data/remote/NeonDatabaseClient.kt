package com.example.data.remote

import com.example.BuildConfig
import com.example.data.model.AssignmentEntity
import com.example.data.model.AttendanceRecordEntity
import com.example.data.model.AttendanceSessionEntity
import com.example.data.model.HodBroadcastEntity
import com.example.data.model.LeaveRequestEntity
import com.example.data.model.StudentRemarkEntity
import com.example.data.model.StudyMaterialEntity
import com.example.data.model.UploadedCertificateEntity
import com.example.data.model.UserAccountEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit

sealed interface NeonSyncStatus {
    data object NotConfigured : NeonSyncStatus
    data class Syncing(val message: String) : NeonSyncStatus
    data class Connected(
        val databaseName: String,
        val hostLabel: String,
        val syncedRecordCount: Int,
        val lastSyncedAtMs: Long
    ) : NeonSyncStatus
    data class Error(
        val message: String,
        val hostLabel: String? = null
    ) : NeonSyncStatus
}

data class NeonEndpointConfig(
    val connectionString: String,
    val httpsSqlEndpoint: String,
    val hostLabel: String,
    val databaseName: String
)

data class NeonQueryResult(
    val command: String,
    val rowCount: Int,
    val rows: List<Map<String, Any?>>
)

data class NeonSqlStatement(
    val query: String,
    val params: List<Any?> = emptyList()
)

/**
 * Client for Neon serverless PostgreSQL over Neon's official HTTPS SQL endpoint (`POST https://<host>/sql`).
 *
 * Security design:
 * - Reads `NEON_DATABASE_URL` exclusively from `BuildConfig` (injected via Secrets Gradle Plugin from AI Studio Secrets).
 * - Enforces HTTPS and validates the target host ends with `.neon.tech` (blocking loopback/private/arbitrary hosts).
 * - Disables HTTP redirects so the `Neon-Connection-String` header is never forwarded elsewhere.
 * - Executes all SQL statements strictly with positional parameters (`$1, $2, ...`) passed in the JSON `params` array.
 * - Never logs credentials, connection strings, or raw auth headers.
 */
class NeonDatabaseClient(
    private val rawConnectionString: String = BuildConfig.NEON_DATABASE_URL
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private val endpointConfig: NeonEndpointConfig? = parseAndValidateConnectionString(rawConnectionString)

    fun isConfigured(): Boolean = endpointConfig != null

    fun hostLabel(): String? = endpointConfig?.hostLabel

    suspend fun testConnection(): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        val config = endpointConfig
            ?: return@withContext Result.failure(
                IllegalStateException("NEON_DATABASE_URL is not configured in AI Studio Secrets.")
            )
        executeQuery(
            sql = "SELECT current_database() AS db_name, current_user AS db_user",
            params = emptyList()
        ).map { result ->
            val firstRow = result.rows.firstOrNull()
            val dbName = firstRow?.get("db_name")?.toString()?.ifBlank { config.databaseName }
                ?: config.databaseName
            dbName to config.hostLabel
        }
    }

    suspend fun ensureSchema(): Result<Unit> = withContext(Dispatchers.IO) {
        val ddlStatements = listOf(
            """
            CREATE TABLE IF NOT EXISTS eb_users (
                id TEXT PRIMARY KEY,
                login_id TEXT UNIQUE NOT NULL,
                email TEXT UNIQUE NOT NULL,
                full_name TEXT NOT NULL,
                role TEXT NOT NULL,
                department TEXT NOT NULL,
                phone TEXT NOT NULL,
                updated_at BIGINT NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS eb_attendance_sessions (
                session_id TEXT PRIMARY KEY,
                course_id TEXT NOT NULL,
                mentor_id TEXT NOT NULL,
                classroom TEXT NOT NULL,
                campus_name TEXT NOT NULL,
                latitude DOUBLE PRECISION NOT NULL,
                longitude DOUBLE PRECISION NOT NULL,
                radius_meters DOUBLE PRECISION NOT NULL,
                started_at BIGINT NOT NULL,
                expires_at BIGINT NOT NULL,
                is_active BOOLEAN NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS eb_attendance_records (
                session_id TEXT NOT NULL,
                student_id TEXT NOT NULL,
                course_id TEXT NOT NULL,
                status TEXT NOT NULL,
                verification_method TEXT NOT NULL,
                distance_meters DOUBLE PRECISION NOT NULL,
                captured_lat DOUBLE PRECISION NOT NULL,
                captured_lng DOUBLE PRECISION NOT NULL,
                verified_at BIGINT NOT NULL,
                PRIMARY KEY (session_id, student_id)
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS eb_leave_requests (
                client_key TEXT PRIMARY KEY,
                student_id TEXT NOT NULL,
                mentor_id TEXT NOT NULL,
                leave_type TEXT NOT NULL,
                start_date TEXT NOT NULL,
                end_date TEXT NOT NULL,
                reason TEXT NOT NULL,
                status TEXT NOT NULL,
                mentor_remark TEXT NOT NULL,
                hod_remark TEXT NOT NULL,
                created_at BIGINT NOT NULL,
                updated_at BIGINT NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS eb_study_materials (
                client_key TEXT PRIMARY KEY,
                department TEXT NOT NULL,
                course_code TEXT NOT NULL,
                course_title TEXT NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL,
                category TEXT NOT NULL,
                uploaded_by_user_id TEXT NOT NULL,
                uploaded_by_name TEXT NOT NULL,
                uploaded_by_role TEXT NOT NULL,
                file_name TEXT NOT NULL,
                mime_type TEXT NOT NULL,
                is_updated BOOLEAN NOT NULL,
                created_at BIGINT NOT NULL,
                updated_at BIGINT NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS eb_assignments (
                client_key TEXT PRIMARY KEY,
                department TEXT NOT NULL,
                course_id TEXT NOT NULL,
                course_code TEXT NOT NULL,
                course_title TEXT NOT NULL,
                semester INT NOT NULL,
                title TEXT NOT NULL,
                instructions TEXT NOT NULL,
                due_date TEXT NOT NULL,
                max_marks INT NOT NULL,
                created_by_user_id TEXT NOT NULL,
                created_by_name TEXT NOT NULL,
                file_name TEXT NOT NULL,
                created_at BIGINT NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS eb_hod_broadcasts (
                client_key TEXT PRIMARY KEY,
                department TEXT NOT NULL,
                sender_name TEXT NOT NULL,
                audience_label TEXT NOT NULL,
                recipient_count INT NOT NULL,
                category TEXT NOT NULL,
                title TEXT NOT NULL,
                message TEXT NOT NULL,
                sent_at BIGINT NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS eb_student_remarks (
                client_key TEXT PRIMARY KEY,
                student_id TEXT NOT NULL,
                author_id TEXT NOT NULL,
                author_name TEXT NOT NULL,
                author_role TEXT NOT NULL,
                category TEXT NOT NULL,
                remark_text TEXT NOT NULL,
                created_at BIGINT NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS eb_uploaded_certificates (
                client_key TEXT PRIMARY KEY,
                student_id TEXT NOT NULL,
                mentor_id TEXT NOT NULL,
                title TEXT NOT NULL,
                certificate_type TEXT NOT NULL,
                issuer TEXT NOT NULL,
                event_date TEXT NOT NULL,
                file_name TEXT NOT NULL,
                mime_type TEXT NOT NULL,
                status TEXT NOT NULL,
                mentor_remark TEXT NOT NULL,
                uploaded_at BIGINT NOT NULL,
                reviewed_at BIGINT
            )
            """.trimIndent()
        )

        executeBatch(ddlStatements.map { NeonSqlStatement(it) })
    }

    suspend fun upsertUsers(users: List<UserAccountEntity>): Result<Unit> {
        if (users.isEmpty()) return Result.success(Unit)
        val now = System.currentTimeMillis()
        val statements = users.map { u ->
            NeonSqlStatement(
                query = """
                    INSERT INTO eb_users (id, login_id, email, full_name, role, department, phone, updated_at)
                    VALUES (${'$'}1, ${'$'}2, ${'$'}3, ${'$'}4, ${'$'}5, ${'$'}6, ${'$'}7, ${'$'}8)
                    ON CONFLICT (id) DO UPDATE SET
                        full_name = EXCLUDED.full_name,
                        email = EXCLUDED.email,
                        role = EXCLUDED.role,
                        department = EXCLUDED.department,
                        phone = EXCLUDED.phone,
                        updated_at = EXCLUDED.updated_at
                """.trimIndent(),
                params = listOf(u.id, u.loginId, u.email, u.fullName, u.role, u.department, u.phone, now)
            )
        }
        return executeBatch(statements)
    }

    suspend fun upsertAttendanceSessions(sessions: List<AttendanceSessionEntity>): Result<Unit> {
        if (sessions.isEmpty()) return Result.success(Unit)
        val statements = sessions.map { s ->
            NeonSqlStatement(
                query = """
                    INSERT INTO eb_attendance_sessions (
                        session_id, course_id, mentor_id, classroom, campus_name,
                        latitude, longitude, radius_meters, started_at, expires_at, is_active
                    ) VALUES (${'$'}1, ${'$'}2, ${'$'}3, ${'$'}4, ${'$'}5, ${'$'}6, ${'$'}7, ${'$'}8, ${'$'}9, ${'$'}10, ${'$'}11)
                    ON CONFLICT (session_id) DO UPDATE SET
                        is_active = EXCLUDED.is_active,
                        expires_at = EXCLUDED.expires_at
                """.trimIndent(),
                params = listOf(
                    s.sessionId, s.courseId, s.mentorId, s.classroom, s.campusName,
                    s.latitude, s.longitude, s.radiusMeters, s.startedAt, s.expiresAt, s.isActive
                )
            )
        }
        return executeBatch(statements)
    }

    suspend fun upsertAttendanceRecords(records: List<AttendanceRecordEntity>): Result<Unit> {
        if (records.isEmpty()) return Result.success(Unit)
        val statements = records.map { r ->
            NeonSqlStatement(
                query = """
                    INSERT INTO eb_attendance_records (
                        session_id, student_id, course_id, status, verification_method,
                        distance_meters, captured_lat, captured_lng, verified_at
                    ) VALUES (${'$'}1, ${'$'}2, ${'$'}3, ${'$'}4, ${'$'}5, ${'$'}6, ${'$'}7, ${'$'}8, ${'$'}9)
                    ON CONFLICT (session_id, student_id) DO NOTHING
                """.trimIndent(),
                params = listOf(
                    r.sessionId, r.studentId, r.courseId, r.status, r.verificationMethod,
                    r.distanceMeters, r.capturedLat, r.capturedLng, r.verifiedAt
                )
            )
        }
        return executeBatch(statements)
    }

    suspend fun upsertLeaveRequests(leaves: List<LeaveRequestEntity>): Result<Unit> {
        if (leaves.isEmpty()) return Result.success(Unit)
        val statements = leaves.map { l ->
            val key = "${l.studentId}|${l.startDate}|${l.endDate}|${l.createdAt}"
            NeonSqlStatement(
                query = """
                    INSERT INTO eb_leave_requests (
                        client_key, student_id, mentor_id, leave_type, start_date, end_date,
                        reason, status, mentor_remark, hod_remark, created_at, updated_at
                    ) VALUES (${'$'}1, ${'$'}2, ${'$'}3, ${'$'}4, ${'$'}5, ${'$'}6, ${'$'}7, ${'$'}8, ${'$'}9, ${'$'}10, ${'$'}11, ${'$'}12)
                    ON CONFLICT (client_key) DO UPDATE SET
                        mentor_id = EXCLUDED.mentor_id,
                        status = EXCLUDED.status,
                        mentor_remark = EXCLUDED.mentor_remark,
                        hod_remark = EXCLUDED.hod_remark,
                        updated_at = EXCLUDED.updated_at
                """.trimIndent(),
                params = listOf(
                    key, l.studentId, l.mentorId, l.leaveType, l.startDate, l.endDate,
                    l.reason, l.status, l.mentorRemark, l.hodRemark, l.createdAt, l.updatedAt
                )
            )
        }
        return executeBatch(statements)
    }

    suspend fun upsertStudyMaterials(materials: List<StudyMaterialEntity>): Result<Unit> {
        if (materials.isEmpty()) return Result.success(Unit)
        val statements = materials.map { m ->
            val key = "${m.department}|${m.courseCode}|${m.uploadedByUserId}|${m.createdAt}"
            NeonSqlStatement(
                query = """
                    INSERT INTO eb_study_materials (
                        client_key, department, course_code, course_title, title, description,
                        category, uploaded_by_user_id, uploaded_by_name, uploaded_by_role,
                        file_name, mime_type, is_updated, created_at, updated_at
                    ) VALUES (${'$'}1, ${'$'}2, ${'$'}3, ${'$'}4, ${'$'}5, ${'$'}6, ${'$'}7, ${'$'}8, ${'$'}9, ${'$'}10, ${'$'}11, ${'$'}12, ${'$'}13, ${'$'}14, ${'$'}15)
                    ON CONFLICT (client_key) DO UPDATE SET
                        title = EXCLUDED.title,
                        description = EXCLUDED.description,
                        category = EXCLUDED.category,
                        file_name = EXCLUDED.file_name,
                        mime_type = EXCLUDED.mime_type,
                        is_updated = EXCLUDED.is_updated,
                        updated_at = EXCLUDED.updated_at
                """.trimIndent(),
                params = listOf(
                    key, m.department, m.courseCode, m.courseTitle, m.title, m.description,
                    m.category, m.uploadedByUserId, m.uploadedByName, m.uploadedByRole,
                    m.fileName, m.mimeType, m.isUpdated, m.createdAt, m.updatedAt
                )
            )
        }
        return executeBatch(statements)
    }

    suspend fun upsertAssignments(assignments: List<AssignmentEntity>): Result<Unit> {
        if (assignments.isEmpty()) return Result.success(Unit)
        val statements = assignments.map { a ->
            val key = "${a.courseId}|${a.createdByUserId}|${a.createdAt}"
            NeonSqlStatement(
                query = """
                    INSERT INTO eb_assignments (
                        client_key, department, course_id, course_code, course_title, semester,
                        title, instructions, due_date, max_marks, created_by_user_id, created_by_name,
                        file_name, created_at
                    ) VALUES (${'$'}1, ${'$'}2, ${'$'}3, ${'$'}4, ${'$'}5, ${'$'}6, ${'$'}7, ${'$'}8, ${'$'}9, ${'$'}10, ${'$'}11, ${'$'}12, ${'$'}13, ${'$'}14)
                    ON CONFLICT (client_key) DO UPDATE SET
                        title = EXCLUDED.title,
                        instructions = EXCLUDED.instructions,
                        due_date = EXCLUDED.due_date,
                        max_marks = EXCLUDED.max_marks
                """.trimIndent(),
                params = listOf(
                    key, a.department, a.courseId, a.courseCode, a.courseTitle, a.semester,
                    a.title, a.instructions, a.dueDate, a.maxMarks, a.createdByUserId,
                    a.createdByName, a.fileName, a.createdAt
                )
            )
        }
        return executeBatch(statements)
    }

    suspend fun upsertHodBroadcasts(broadcasts: List<HodBroadcastEntity>): Result<Unit> {
        if (broadcasts.isEmpty()) return Result.success(Unit)
        val statements = broadcasts.map { b ->
            val key = "${b.department}|${b.senderName}|${b.sentAt}"
            NeonSqlStatement(
                query = """
                    INSERT INTO eb_hod_broadcasts (
                        client_key, department, sender_name, audience_label, recipient_count,
                        category, title, message, sent_at
                    ) VALUES (${'$'}1, ${'$'}2, ${'$'}3, ${'$'}4, ${'$'}5, ${'$'}6, ${'$'}7, ${'$'}8, ${'$'}9)
                    ON CONFLICT (client_key) DO NOTHING
                """.trimIndent(),
                params = listOf(
                    key, b.department, b.senderName, b.audienceLabel, b.recipientCount,
                    b.category, b.title, b.message, b.sentAt
                )
            )
        }
        return executeBatch(statements)
    }

    suspend fun upsertStudentRemarks(remarks: List<StudentRemarkEntity>): Result<Unit> {
        if (remarks.isEmpty()) return Result.success(Unit)
        val statements = remarks.map { r ->
            val key = "${r.studentId}|${r.authorId}|${r.createdAt}"
            NeonSqlStatement(
                query = """
                    INSERT INTO eb_student_remarks (
                        client_key, student_id, author_id, author_name, author_role,
                        category, remark_text, created_at
                    ) VALUES (${'$'}1, ${'$'}2, ${'$'}3, ${'$'}4, ${'$'}5, ${'$'}6, ${'$'}7, ${'$'}8)
                    ON CONFLICT (client_key) DO NOTHING
                """.trimIndent(),
                params = listOf(
                    key, r.studentId, r.authorId, r.authorName, r.authorRole,
                    r.category, r.remarkText, r.createdAt
                )
            )
        }
        return executeBatch(statements)
    }

    suspend fun upsertUploadedCertificates(certificates: List<UploadedCertificateEntity>): Result<Unit> {
        if (certificates.isEmpty()) return Result.success(Unit)
        val statements = certificates.map { c ->
            val key = "${c.studentId}|${c.fileName}|${c.uploadedAt}"
            NeonSqlStatement(
                query = """
                    INSERT INTO eb_uploaded_certificates (
                        client_key, student_id, mentor_id, title, certificate_type, issuer,
                        event_date, file_name, mime_type, status, mentor_remark, uploaded_at, reviewed_at
                    ) VALUES (${'$'}1, ${'$'}2, ${'$'}3, ${'$'}4, ${'$'}5, ${'$'}6, ${'$'}7, ${'$'}8, ${'$'}9, ${'$'}10, ${'$'}11, ${'$'}12, ${'$'}13)
                    ON CONFLICT (client_key) DO UPDATE SET
                        mentor_id = EXCLUDED.mentor_id,
                        status = EXCLUDED.status,
                        mentor_remark = EXCLUDED.mentor_remark,
                        reviewed_at = EXCLUDED.reviewed_at
                """.trimIndent(),
                params = listOf(
                    key, c.studentId, c.mentorId, c.title, c.certificateType, c.issuer,
                    c.eventDate, c.fileName, c.mimeType, c.status, c.mentorRemark,
                    c.uploadedAt, c.reviewedAt
                )
            )
        }
        return executeBatch(statements)
    }

    suspend fun executeQuery(
        sql: String,
        params: List<Any?> = emptyList()
    ): Result<NeonQueryResult> = withContext(Dispatchers.IO) {
        val config = endpointConfig
            ?: return@withContext Result.failure(
                IllegalStateException("NEON_DATABASE_URL is not configured.")
            )
        runCatching {
            val payload = JSONObject().apply {
                put("query", sql)
                put("params", encodeParams(params))
            }
            val request = Request.Builder()
                .url(config.httpsSqlEndpoint)
                .header("Content-Type", "application/json")
                .header("Neon-Connection-String", config.connectionString)
                .header("Neon-Raw-Text-Output", "false")
                .header("Neon-Array-Mode", "false")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val serverMsg = parseNeonErrorMessage(bodyText, response.code)
                    throw IllegalStateException(serverMsg)
                }
                parseSingleQueryResponse(bodyText)
            }
        }
    }

    suspend fun executeBatch(statements: List<NeonSqlStatement>): Result<Unit> = withContext(Dispatchers.IO) {
        if (statements.isEmpty()) return@withContext Result.success(Unit)
        val config = endpointConfig
            ?: return@withContext Result.failure(
                IllegalStateException("NEON_DATABASE_URL is not configured.")
            )
        runCatching {
            // Execute in safe chunks of 25 statements per HTTP transaction payload
            statements.chunked(25).forEach { chunk ->
                val queriesArray = JSONArray()
                chunk.forEach { stmt ->
                    queriesArray.put(
                        JSONObject().apply {
                            put("query", stmt.query)
                            put("params", encodeParams(stmt.params))
                        }
                    )
                }
                val payload = JSONObject().apply {
                    put("queries", queriesArray)
                }
                val request = Request.Builder()
                    .url(config.httpsSqlEndpoint)
                    .header("Content-Type", "application/json")
                    .header("Neon-Connection-String", config.connectionString)
                    .header("Neon-Raw-Text-Output", "false")
                    .header("Neon-Array-Mode", "false")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val bodyText = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException(parseNeonErrorMessage(bodyText, response.code))
                    }
                }
            }
        }
    }

    private fun encodeParams(params: List<Any?>): JSONArray {
        val arr = JSONArray()
        params.forEach { value ->
            if (value == null) {
                arr.put(JSONObject.NULL)
            } else {
                arr.put(value)
            }
        }
        return arr
    }

    private fun parseSingleQueryResponse(bodyText: String): NeonQueryResult {
        if (bodyText.isBlank()) return NeonQueryResult("", 0, emptyList())
        val obj = JSONObject(bodyText)
        val command = obj.optString("command", "")
        val rowCount = obj.optInt("rowCount", 0)
        val rowsArray = obj.optJSONArray("rows") ?: JSONArray()
        val parsedRows = buildList {
            for (i in 0 until rowsArray.length()) {
                val rowObj = rowsArray.optJSONObject(i) ?: continue
                val rowMap = LinkedHashMap<String, Any?>()
                val keys = rowObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val v = rowObj.opt(key)
                    rowMap[key] = if (v === JSONObject.NULL) null else v
                }
                add(rowMap)
            }
        }
        return NeonQueryResult(command = command, rowCount = rowCount, rows = parsedRows)
    }

    private fun parseNeonErrorMessage(bodyText: String, httpCode: Int): String {
        val parsed = runCatching {
            val obj = JSONObject(bodyText)
            obj.optString("message").ifBlank { obj.optString("error") }
        }.getOrNull()
        val clean = parsed?.take(180)?.takeIf { it.isNotBlank() }
        return if (clean != null) {
            "Neon SQL error ($httpCode): $clean"
        } else {
            "Neon connection failed (HTTP $httpCode)."
        }
    }

    companion object {
        private const val PLACEHOLDER_VALUE = "NEON_DATABASE_URL_DEFAULT_VALUE"

        /**
         * Validates and parses a Neon PostgreSQL connection string into an HTTPS SQL endpoint.
         * Strictly restricts targets to verified `*.neon.tech` hostnames over HTTPS.
         */
        fun parseAndValidateConnectionString(raw: String): NeonEndpointConfig? {
            val trimmed = raw.trim()
            if (trimmed.isBlank() || trimmed == PLACEHOLDER_VALUE) return null
            val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
            val scheme = uri.scheme?.lowercase() ?: return null
            if (scheme != "postgresql" && scheme != "postgres") return null

            val host = uri.host?.lowercase()?.trim() ?: return null
            if (host.isBlank() || !isAllowedNeonHost(host)) return null

            val dbName = uri.path?.trimStart('/')?.substringBefore('/')?.ifBlank { "neondb" } ?: "neondb"
            return NeonEndpointConfig(
                connectionString = trimmed,
                httpsSqlEndpoint = "https://$host/sql",
                hostLabel = host,
                databaseName = dbName
            )
        }

        private fun isAllowedNeonHost(host: String): Boolean {
            if (!host.endsWith(".neon.tech")) return false
            if (host.contains("..") || host.startsWith(".") || host.contains("@")) return false
            return host.all { ch -> ch.isLetterOrDigit() || ch == '.' || ch == '-' }
        }
    }
}
