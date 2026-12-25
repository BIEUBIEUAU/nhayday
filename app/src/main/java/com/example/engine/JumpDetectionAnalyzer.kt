package com.example.engine

import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions

data class NormalizedSkeleton(
    val points: List<Pair<Float, Float>>,
    val bones: List<Pair<Pair<Float, Float>, Pair<Float, Float>>>
)

class JumpDetectionAnalyzer(
    private val isActiveProvider: () -> Boolean,
    private val onJumpDetected: () -> Unit,
    private val onTrackingUpdate: (TrackingStatus, Int, Boolean, NormalizedSkeleton?) -> Unit
) : ImageAnalysis.Analyzer {

    private val detector = PoseDetection.getClient(
        PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build()
    )
    private val stateMachine = JumpCounterStateMachine()
    private var lastFrameHandledMs = 0L

    fun resetCounterState() {
        stateMachine.reset()
    }

    fun close() {
        runCatching { detector.close() }
    }

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null || !isActiveProvider()) {
            imageProxy.close()
            return
        }

        val nowMs = SystemClock.elapsedRealtime()
        // Cap processing smoothly (~24 fps max) to stay cool on mid-range phones
        if (nowMs - lastFrameHandledMs < 38L) {
            imageProxy.close()
            return
        }
        lastFrameHandledMs = nowMs

        val rotation = imageProxy.imageInfo.rotationDegrees
        val isRotated = rotation == 90 || rotation == 270
        val imgWidth = if (isRotated) imageProxy.height else imageProxy.width
        val imgHeight = if (isRotated) imageProxy.width else imageProxy.height

        val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
        detector.process(inputImage)
            .addOnSuccessListener { pose ->
                if (!isActiveProvider()) return@addOnSuccessListener
                val frame = poseToFrame(pose, nowMs, imgWidth, imgHeight)
                val result = stateMachine.processFrame(frame)
                val skeleton = buildNormalizedSkeleton(pose, imgWidth, imgHeight)
                if (result.jumpDetected) {
                    onJumpDetected()
                }
                onTrackingUpdate(
                    result.status,
                    result.cadencePerMinute,
                    result.fullBodyVisible,
                    skeleton
                )
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    private fun poseToFrame(pose: Pose, ts: Long, width: Int, height: Int): PoseFrameData {
        fun pt(type: Int): PosePoint? = pose.getPoseLandmark(type)?.let {
            PosePoint(it.position.x, it.position.y, it.inFrameLikelihood)
        }
        return PoseFrameData(
            timestampMs = ts,
            imageWidth = width,
            imageHeight = height,
            nose = pt(PoseLandmark.NOSE),
            leftShoulder = pt(PoseLandmark.LEFT_SHOULDER),
            rightShoulder = pt(PoseLandmark.RIGHT_SHOULDER),
            leftHip = pt(PoseLandmark.LEFT_HIP),
            rightHip = pt(PoseLandmark.RIGHT_HIP),
            leftAnkle = pt(PoseLandmark.LEFT_ANKLE),
            rightAnkle = pt(PoseLandmark.RIGHT_ANKLE),
            leftKnee = pt(PoseLandmark.LEFT_KNEE),
            rightKnee = pt(PoseLandmark.RIGHT_KNEE),
            leftElbow = pt(PoseLandmark.LEFT_ELBOW),
            rightElbow = pt(PoseLandmark.RIGHT_ELBOW),
            leftWrist = pt(PoseLandmark.LEFT_WRIST),
            rightWrist = pt(PoseLandmark.RIGHT_WRIST)
        )
    }

    private fun buildNormalizedSkeleton(pose: Pose, w: Int, h: Int): NormalizedSkeleton? {
        if (w <= 0 || h <= 0) return null
        fun norm(type: Int): Pair<Float, Float>? {
            val lm = pose.getPoseLandmark(type) ?: return null
            if (lm.inFrameLikelihood < 0.45f) return null
            // Front camera preview is mirrored horizontally
            val nx = 1f - (lm.position.x / w.toFloat()).coerceIn(0f, 1f)
            val ny = (lm.position.y / h.toFloat()).coerceIn(0f, 1f)
            return nx to ny
        }

        val pairs = listOf(
            PoseLandmark.LEFT_SHOULDER to PoseLandmark.RIGHT_SHOULDER,
            PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_ELBOW,
            PoseLandmark.LEFT_ELBOW to PoseLandmark.LEFT_WRIST,
            PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_ELBOW,
            PoseLandmark.RIGHT_ELBOW to PoseLandmark.RIGHT_WRIST,
            PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_HIP,
            PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_HIP,
            PoseLandmark.LEFT_HIP to PoseLandmark.RIGHT_HIP,
            PoseLandmark.LEFT_HIP to PoseLandmark.LEFT_KNEE,
            PoseLandmark.LEFT_KNEE to PoseLandmark.LEFT_ANKLE,
            PoseLandmark.RIGHT_HIP to PoseLandmark.RIGHT_KNEE,
            PoseLandmark.RIGHT_KNEE to PoseLandmark.RIGHT_ANKLE
        )

        val bones = pairs.mapNotNull { (a, b) ->
            val pa = norm(a)
            val pb = norm(b)
            if (pa != null && pb != null) pa to pb else null
        }
        val pts = listOf(
            PoseLandmark.NOSE,
            PoseLandmark.LEFT_SHOULDER,
            PoseLandmark.RIGHT_SHOULDER,
            PoseLandmark.LEFT_HIP,
            PoseLandmark.RIGHT_HIP,
            PoseLandmark.LEFT_KNEE,
            PoseLandmark.RIGHT_KNEE,
            PoseLandmark.LEFT_ANKLE,
            PoseLandmark.RIGHT_ANKLE,
            PoseLandmark.LEFT_WRIST,
            PoseLandmark.RIGHT_WRIST
        ).mapNotNull(::norm)

        return if (pts.isEmpty()) null else NormalizedSkeleton(pts, bones)
    }
}
