package com.example.domain

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.model.AttendanceSessionEntity
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class ParsedQrPayload(
    val sessionId: String,
    val courseId: String,
    val timeBucket: Long,
    val expiresAtMs: Long,
    val signature: String
)

object AttendanceSecurityEngine {
    const val QR_ROTATION_WINDOW_MS = 30_000L
    private const val PAYLOAD_PREFIX = "CB2FA"
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    /**
     * Exact Haversine distance between two WGS-84 GPS coordinates in meters.
     */
    fun distanceMeters(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)

        val a = sin(dLat / 2).pow(2) +
            cos(rLat1) * cos(rLat2) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_METERS * c
    }

    fun currentTimeBucket(nowMs: Long = System.currentTimeMillis()): Long =
        nowMs / QR_ROTATION_WINDOW_MS

    fun secondsRemainingInWindow(nowMs: Long = System.currentTimeMillis()): Int {
        val elapsedSec = ((nowMs % QR_ROTATION_WINDOW_MS) / 1000L).toInt()
        return (30 - elapsedSec).coerceIn(1, 30)
    }

    fun computeSignature(
        sessionId: String,
        courseId: String,
        secretSeed: String,
        timeBucket: Long
    ): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secretSeed.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val input = "$sessionId|$courseId|$timeBucket"
        val digest = mac.doFinal(input.toByteArray(Charsets.UTF_8))
        return digest.take(6).joinToString("") { "%02X".format(it) }
    }

    fun buildDynamicQrPayload(
        sessionId: String,
        courseId: String,
        secretSeed: String,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val bucket = currentTimeBucket(nowMs)
        val expiresAt = (bucket + 1) * QR_ROTATION_WINDOW_MS
        val sig = computeSignature(sessionId, courseId, secretSeed, bucket)
        return "$PAYLOAD_PREFIX|$sessionId|$courseId|$bucket|$expiresAt|$sig"
    }

    fun parseQrPayload(raw: String): ParsedQrPayload? {
        val parts = raw.trim().split("|")
        if (parts.size != 6 || parts[0] != PAYLOAD_PREFIX) return null
        val bucket = parts[3].toLongOrNull() ?: return null
        val expiresAt = parts[4].toLongOrNull() ?: return null
        return ParsedQrPayload(
            sessionId = parts[1],
            courseId = parts[2],
            timeBucket = bucket,
            expiresAtMs = expiresAt,
            signature = parts[5]
        )
    }

    fun validateTimeSensitiveToken(
        session: AttendanceSessionEntity,
        payload: ParsedQrPayload,
        nowMs: Long = System.currentTimeMillis()
    ): TokenValidationResult {
        if (payload.courseId != session.courseId) {
            return TokenValidationResult.Invalid("QR code does not match the scheduled course for this session.")
        }
        val currentBucket = currentTimeBucket(nowMs)
        val bucketDiff = currentBucket - payload.timeBucket
        if (bucketDiff > 1 || bucketDiff < -1) {
            return TokenValidationResult.Expired("This dynamic QR code has expired. Please scan the newly refreshed code on the faculty screen.")
        }
        val expectedSignature = computeSignature(
            sessionId = session.sessionId,
            courseId = session.courseId,
            secretSeed = session.secretSeed,
            timeBucket = payload.timeBucket
        )
        if (!expectedSignature.equals(payload.signature, ignoreCase = true)) {
            return TokenValidationResult.Invalid("QR cryptographic signature could not be verified.")
        }
        return TokenValidationResult.Valid
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val darkColor = Color.parseColor("#0F172A")
        val lightColor = Color.WHITE
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bitmap.setPixel(x, y, if (matrix[x, y]) darkColor else lightColor)
            }
        }
        return bitmap
    }
}

sealed interface TokenValidationResult {
    data object Valid : TokenValidationResult
    data class Expired(val message: String) : TokenValidationResult
    data class Invalid(val message: String) : TokenValidationResult
}
