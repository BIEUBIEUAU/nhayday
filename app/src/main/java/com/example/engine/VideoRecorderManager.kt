package com.example.engine

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedVideoResult(
    val uriString: String,
    val title: String,
    val isMediaStore: Boolean
)

/**
 * Manages temporary local video recording via CameraX VideoCapture.
 * Never auto-saves to gallery! Copies to MediaStore (Movies/AnhKhoiVuiKhoe) only
 * after explicit user confirmation, and deletes temp recordings when declined.
 */
class VideoRecorderManager(private val context: Context) {

    var videoCapture: VideoCapture<Recorder>? = null
        private set

    private var activeRecording: Recording? = null
    private var currentTempFile: File? = null
    var isRecordingPaused: Boolean = false
        private set

    val hasPendingTempVideo: Boolean
        get() = currentTempFile?.let { it.exists() && it.length() > 0L } == true

    fun createVideoCapture(): VideoCapture<Recorder> {
        val recorder = Recorder.Builder()
            .setQualitySelector(QualitySelector.from(Quality.HD))
            .build()
        return VideoCapture.withOutput(recorder).also { videoCapture = it }
    }

    @SuppressLint("MissingPermission")
    fun startRecording(
        audioGranted: Boolean,
        onStarted: () -> Unit,
        onError: (String) -> Unit
    ) {
        val capture = videoCapture ?: run {
            onError("Thiết bị chưa sẵn sàng quay video.")
            return
        }
        if (activeRecording != null) return

        val tempDir = File(context.cacheDir, "temp_videos").apply { mkdirs() }
        val fileName = "temp_jump_${System.currentTimeMillis()}.mp4"
        val tempFile = File(tempDir, fileName)
        currentTempFile = tempFile
        isRecordingPaused = false

        val outputOptions = FileOutputOptions.Builder(tempFile).build()
        var pending = capture.output.prepareRecording(context, outputOptions)
        if (audioGranted) {
            pending = pending.withAudioEnabled()
        }

        try {
            activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
                when (event) {
                    is VideoRecordEvent.Start -> onStarted()
                    is VideoRecordEvent.Pause -> isRecordingPaused = true
                    is VideoRecordEvent.Resume -> isRecordingPaused = false
                    is VideoRecordEvent.Finalize -> {
                        activeRecording = null
                        isRecordingPaused = false
                        if (event.hasError()) {
                            // Keep file if non-empty, otherwise clean up
                            if (!tempFile.exists() || tempFile.length() == 0L) {
                                tempFile.delete()
                                currentTempFile = null
                                onError("Không thể hoàn tất ghi video trên thiết bị này.")
                            }
                        }
                    }
                }
            }
        } catch (t: Throwable) {
            activeRecording = null
            tempFile.delete()
            currentTempFile = null
            onError("Không thể bật quay video: ${t.localizedMessage ?: "lỗi thiết bị"}")
        }
    }

    fun pauseRecording() {
        runCatching {
            activeRecording?.pause()
            isRecordingPaused = true
        }
    }

    fun resumeRecording() {
        runCatching {
            activeRecording?.resume()
            isRecordingPaused = false
        }
    }

    fun stopRecording() {
        runCatching { activeRecording?.stop() }
        activeRecording = null
        isRecordingPaused = false
    }

    suspend fun saveTempVideoToGallery(totalJumps: Int): Result<SavedVideoResult> = withContext(Dispatchers.IO) {
        val tempFile = currentTempFile
        if (tempFile == null || !tempFile.exists() || tempFile.length() == 0L) {
            return@withContext Result.failure(IllegalStateException("Không tìm thấy video tạm để lưu."))
        }

        val timestampLabel = SimpleDateFormat("ddMMyyyy_HHmm", Locale.getDefault()).format(Date())
        val displayTitle = "AnhKhoi_${totalJumps}cai_$timestampLabel.mp4"

        return@withContext runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, displayTitle)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/AnhKhoiVuiKhoe")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Không thể tạo mục lưu trong thư viện video.")

                resolver.openOutputStream(uri)?.use { out ->
                    tempFile.inputStream().use { input -> input.copyTo(out) }
                } ?: error("Không thể ghi dữ liệu video.")

                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)

                tempFile.delete()
                currentTempFile = null

                SavedVideoResult(
                    uriString = uri.toString(),
                    title = displayTitle,
                    isMediaStore = true
                )
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "AnhKhoiVuiKhoe")
                    .apply { mkdirs() }
                val dest = File(dir, displayTitle)
                tempFile.copyTo(dest, overwrite = true)
                tempFile.delete()
                currentTempFile = null
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    dest
                )
                SavedVideoResult(
                    uriString = uri.toString(),
                    title = displayTitle,
                    isMediaStore = false
                )
            }
        }
    }

    fun discardTempVideo() {
        stopRecording()
        currentTempFile?.let { file ->
            if (file.exists()) {
                file.delete()
            }
        }
        currentTempFile = null
        // Also clear any leftover temp videos safely
        val tempDir = File(context.cacheDir, "temp_videos")
        tempDir.listFiles()?.forEach { runCatching { it.delete() } }
    }

    fun deleteSavedVideoFile(uriString: String, isMediaStore: Boolean) {
        runCatching {
            val uri = Uri.parse(uriString)
            if (isMediaStore) {
                context.contentResolver.delete(uri, null, null)
            } else {
                context.contentResolver.delete(uri, null, null)
            }
        }
    }

    fun openVideoIntent(uriString: String): Intent {
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(uriString), "video/mp4")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
