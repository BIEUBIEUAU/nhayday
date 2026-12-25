package com.example.engine

import kotlin.math.abs
import kotlin.math.max

enum class TrackingStatus(val message: String) {
    READY("Sẵn sàng! Đứng lùi lại để thấy toàn thân"),
    NO_PERSON("Chưa thấy người tập – tạm dừng đếm"),
    TOO_CLOSE("Đứng lùi lại thêm chút nhé!"),
    JUMPING("Tuyệt vời! Đang nhận diện nhảy dây"),
    IDLE("Đang đứng nghỉ – không tự tăng số"),
    PAUSED("Đang tạm dừng")
}

data class PosePoint(
    val x: Float,
    val y: Float,
    val confidence: Float
)

data class PoseFrameData(
    val timestampMs: Long,
    val imageWidth: Int,
    val imageHeight: Int,
    val nose: PosePoint?,
    val leftShoulder: PosePoint?,
    val rightShoulder: PosePoint?,
    val leftHip: PosePoint?,
    val rightHip: PosePoint?,
    val leftAnkle: PosePoint?,
    val rightAnkle: PosePoint?,
    val leftKnee: PosePoint?,
    val rightKnee: PosePoint?,
    val leftElbow: PosePoint?,
    val rightElbow: PosePoint?,
    val leftWrist: PosePoint?,
    val rightWrist: PosePoint?
)

data class JumpDetectionResult(
    val jumpDetected: Boolean,
    val status: TrackingStatus,
    val normalizedLift: Float,
    val cadencePerMinute: Int,
    val fullBodyVisible: Boolean
)

/**
 * Pure Kotlin real-time jump rope state machine driven by ML Kit Pose landmarks.
 * Uses scale-normalized vertical displacement of hips + shoulders with a strict
 * peak-valley cycle, minimum takeoff duration, and refractory cooldown so standing
 * still, swaying slowly, or leaving the frame NEVER causes false counts.
 */
class JumpCounterStateMachine(
    private val minConfidence: Float = 0.50f,
    private val jumpUpThreshold: Float = 0.048f,
    private val landThreshold: Float = 0.018f,
    private val minAirborneMs: Long = 130L,
    private val maxAirborneMs: Long = 1050L,
    private val refractoryMs: Long = 240L,
    private val idleTimeoutMs: Long = 3200L
) {
    private enum class Phase { GROUNDED, AIRBORNE }

    private var phase = Phase.GROUNDED
    private var baselineY: Float? = null
    private var smoothedTrackY: Float? = null
    private var takeoffTimeMs: Long = 0L
    private var peakLift: Float = 0f
    private var lastJumpTimeMs: Long = 0L
    private var recentJumpTimes = ArrayDeque<Long>()

    fun reset() {
        phase = Phase.GROUNDED
        baselineY = null
        smoothedTrackY = null
        takeoffTimeMs = 0L
        peakLift = 0f
        lastJumpTimeMs = 0L
        recentJumpTimes.clear()
    }

    fun processFrame(frame: PoseFrameData): JumpDetectionResult {
        val ls = frame.leftShoulder?.takeIf { it.confidence >= minConfidence }
        val rs = frame.rightShoulder?.takeIf { it.confidence >= minConfidence }
        val lh = frame.leftHip?.takeIf { it.confidence >= minConfidence }
        val rh = frame.rightHip?.takeIf { it.confidence >= minConfidence }

        if ((ls == null && rs == null) || (lh == null && rh == null)) {
            phase = Phase.GROUNDED
            peakLift = 0f
            return JumpDetectionResult(
                jumpDetected = false,
                status = TrackingStatus.NO_PERSON,
                normalizedLift = 0f,
                cadencePerMinute = computeCadence(frame.timestampMs),
                fullBodyVisible = false
            )
        }

        val shoulderY = averageY(ls, rs)
        val hipY = averageY(lh, rh)
        val la = frame.leftAnkle?.takeIf { it.confidence >= minConfidence }
        val ra = frame.rightAnkle?.takeIf { it.confidence >= minConfidence }
        val anklesVisible = la != null || ra != null

        val nose = frame.nose?.takeIf { it.confidence >= minConfidence }
        val bodyHeight = when {
            anklesVisible -> abs(averageY(la, ra) - shoulderY)
            nose != null -> abs(hipY - nose.y) * 2.4f
            else -> abs(hipY - shoulderY) * 2.6f
        }

        val minRequiredHeight = frame.imageHeight * 0.14f
        if (bodyHeight < minRequiredHeight) {
            return JumpDetectionResult(
                jumpDetected = false,
                status = TrackingStatus.TOO_CLOSE,
                normalizedLift = 0f,
                cadencePerMinute = computeCadence(frame.timestampMs),
                fullBodyVisible = false
            )
        }

        // Check if body is excessively close (fills almost entire frame height)
        if (!anklesVisible && abs(hipY - shoulderY) > frame.imageHeight * 0.45f) {
            return JumpDetectionResult(
                jumpDetected = false,
                status = TrackingStatus.TOO_CLOSE,
                normalizedLift = 0f,
                cadencePerMinute = computeCadence(frame.timestampMs),
                fullBodyVisible = false
            )
        }

        val rawTrackY = hipY * 0.65f + shoulderY * 0.35f
        val smoothY = smoothedTrackY?.let { prev -> prev * 0.45f + rawTrackY * 0.55f } ?: rawTrackY
        smoothedTrackY = smoothY

        val currentBaseline = baselineY
        if (currentBaseline == null) {
            baselineY = smoothY
            return JumpDetectionResult(
                jumpDetected = false,
                status = TrackingStatus.READY,
                normalizedLift = 0f,
                cadencePerMinute = 0,
                fullBodyVisible = anklesVisible
            )
        }

        // Positive lift means body moved UP in image coordinates (smaller Y)
        val lift = (currentBaseline - smoothY) / bodyHeight
        var jumpCounted = false

        when (phase) {
            Phase.GROUNDED -> {
                if (lift >= jumpUpThreshold) {
                    phase = Phase.AIRBORNE
                    takeoffTimeMs = frame.timestampMs
                    peakLift = lift
                } else {
                    // Gently adapt standing baseline while grounded (even if user shifts position)
                    val alpha = if (abs(lift) > 0.02f) 0.08f else 0.04f
                    baselineY = currentBaseline * (1f - alpha) + smoothY * alpha
                }
            }

            Phase.AIRBORNE -> {
                peakLift = max(peakLift, lift)
                val airborneDuration = frame.timestampMs - takeoffTimeMs

                if (airborneDuration > maxAirborneMs) {
                    // Not a jump (e.g., child stood up straighter or stepped closer) — re-anchor baseline
                    phase = Phase.GROUNDED
                    peakLift = 0f
                    baselineY = smoothY
                } else if (lift <= landThreshold) {
                    val sinceLastJump = frame.timestampMs - lastJumpTimeMs
                    if (airborneDuration >= minAirborneMs &&
                        peakLift >= jumpUpThreshold &&
                        (lastJumpTimeMs == 0L || sinceLastJump >= refractoryMs)
                    ) {
                        jumpCounted = true
                        lastJumpTimeMs = frame.timestampMs
                        recentJumpTimes.addLast(frame.timestampMs)
                    }
                    phase = Phase.GROUNDED
                    peakLift = 0f
                    baselineY = currentBaseline * 0.90f + smoothY * 0.10f
                }
            }
        }

        val cadence = computeCadence(frame.timestampMs)
        val status = when {
            jumpCounted || (lastJumpTimeMs > 0L && frame.timestampMs - lastJumpTimeMs < idleTimeoutMs) ->
                TrackingStatus.JUMPING
            lastJumpTimeMs > 0L ->
                TrackingStatus.IDLE
            else ->
                TrackingStatus.READY
        }

        return JumpDetectionResult(
            jumpDetected = jumpCounted,
            status = status,
            normalizedLift = lift.coerceIn(-0.2f, 0.35f),
            cadencePerMinute = cadence,
            fullBodyVisible = anklesVisible
        )
    }

    private fun computeCadence(nowMs: Long): Int {
        val windowMs = 6000L
        while (recentJumpTimes.isNotEmpty() && nowMs - recentJumpTimes.first() > windowMs) {
            recentJumpTimes.removeFirst()
        }
        return if (recentJumpTimes.size < 2) {
            0
        } else {
            val spanSec = ((recentJumpTimes.last() - recentJumpTimes.first()).coerceAtLeast(500L)) / 1000f
            (((recentJumpTimes.size - 1) / spanSec) * 60f).toInt().coerceIn(0, 240)
        }
    }

    private fun averageY(a: PosePoint?, b: PosePoint?): Float {
        return when {
            a != null && b != null -> (a.y + b.y) * 0.5f
            a != null -> a.y
            b != null -> b.y
            else -> 0f
        }
    }
}
