package app.pony.companion.session

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import app.pony.companion.display.DisplayPolicy
import java.io.ByteArrayOutputStream

/**
 * Screenshots for Android 9, where [android.accessibilityservice.AccessibilityService.takeScreenshot]
 * does not exist yet. The session's media-projection token mirrors the main display
 * onto an [ImageReader]. The token itself stays owned by [PonySessionService].
 */
object ProjectionCapture {
    private val lock = Object()
    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var thread: HandlerThread? = null
    private var latest: Bitmap? = null
    private var latestAt = 0L
    private var displayReadyAt = 0L

    fun bind(next: MediaProjection) {
        synchronized(lock) {
            if (projection === next) return
            releaseDisplayLocked()
            projection = next
        }
    }

    fun unbind() {
        synchronized(lock) {
            releaseDisplayLocked()
            projection = null
            lock.notifyAll()
        }
    }

    fun captureJpeg(context: Context): Result<ByteArray> {
        val bitmap = grab(context) ?: return Result.failure(IllegalStateException("need_projection"))
        return try {
            val out = ByteArrayOutputStream()
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 70, out)) {
                Result.failure(IllegalStateException("screenshot_empty"))
            } else {
                val bytes = out.toByteArray()
                if (bytes.isEmpty()) Result.failure(IllegalStateException("screenshot_empty")) else Result.success(bytes)
            }
        } finally {
            bitmap.recycle()
        }
    }

    fun captureLuma(context: Context, cols: Int, rows: Int): IntArray? {
        val bitmap = grab(context, timeoutMs = 800L) ?: return null
        return try {
            val small = Bitmap.createScaledBitmap(bitmap, cols, rows, true)
            val pixels = IntArray(cols * rows)
            small.getPixels(pixels, 0, cols, 0, 0, cols, rows)
            if (small !== bitmap) small.recycle()
            IntArray(pixels.size) { i ->
                val color = pixels[i]
                val r = (color shr 16) and 0xFF
                val g = (color shr 8) and 0xFF
                val b = color and 0xFF
                (r * 299 + g * 587 + b * 114) / 1000
            }
        } catch (_: Throwable) {
            null
        } finally {
            bitmap.recycle()
        }
    }

    private fun grab(context: Context, timeoutMs: Long = 2_000L): Bitmap? {
        val (width, height) = DisplayPolicy.screenSize(context)
        val density = context.resources.displayMetrics.densityDpi.coerceAtLeast(1)
        synchronized(lock) {
            if (!ensureLocked(width, height, density)) return null
            val deadline = SystemClock.uptimeMillis() + timeoutMs
            while (true) {
                val frame = latest
                val warmed = frame != null &&
                    latestAt >= displayReadyAt &&
                    SystemClock.uptimeMillis() - displayReadyAt >= 120L &&
                    SystemClock.uptimeMillis() - latestAt < 500L
                if (warmed) return frame.copy(Bitmap.Config.ARGB_8888, false)
                val remaining = deadline - SystemClock.uptimeMillis()
                if (remaining <= 0L) {
                    return if (frame != null && latestAt >= displayReadyAt) {
                        frame.copy(Bitmap.Config.ARGB_8888, false)
                    } else {
                        null
                    }
                }
                try {
                    lock.wait(remaining.coerceAtMost(200L))
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    return null
                }
                if (projection == null) return null
            }
        }
    }

    private fun ensureLocked(width: Int, height: Int, density: Int): Boolean {
        val current = reader
        if (projection != null && display != null && current != null && current.width == width && current.height == height) {
            return true
        }
        releaseDisplayLocked()
        val proj = projection ?: return false
        val worker = HandlerThread("pony-projection").also { it.start() }
        val handler = Handler(worker.looper)
        val images = ImageReader.newInstance(width.coerceAtLeast(1), height.coerceAtLeast(1), PixelFormat.RGBA_8888, 2)
        images.setOnImageAvailableListener({ source ->
            val image = source.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val bitmap = imageToBitmap(image)
                synchronized(lock) {
                    latest?.recycle()
                    latest = bitmap
                    latestAt = SystemClock.uptimeMillis()
                    lock.notifyAll()
                }
            } catch (_: Throwable) {
                synchronized(lock) { lock.notifyAll() }
            } finally {
                runCatching { image.close() }
            }
        }, handler)
        val created = try {
            proj.createVirtualDisplay(
                "pony-capture",
                width.coerceAtLeast(1),
                height.coerceAtLeast(1),
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                images.surface,
                null,
                handler,
            )
        } catch (_: Throwable) {
            null
        }
        if (created == null) {
            runCatching { images.close() }
            worker.quitSafely()
            return false
        }
        thread = worker
        reader = images
        display = created
        displayReadyAt = SystemClock.uptimeMillis()
        return true
    }

    private fun releaseDisplayLocked() {
        runCatching { display?.release() }
        display = null
        runCatching { reader?.close() }
        reader = null
        thread?.quitSafely()
        thread = null
        latest?.recycle()
        latest = null
        latestAt = 0L
    }

    private fun imageToBitmap(image: Image): Bitmap {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride.coerceAtLeast(1)
        val rowPadding = plane.rowStride - pixelStride * image.width
        val fullWidth = image.width + (rowPadding / pixelStride).coerceAtLeast(0)
        val bitmap = Bitmap.createBitmap(fullWidth, image.height, Bitmap.Config.ARGB_8888)
        buffer.rewind()
        bitmap.copyPixelsFromBuffer(buffer)
        if (fullWidth == image.width) return bitmap
        val cropped = Bitmap.createBitmap(bitmap, 0, 0, image.width, image.height)
        bitmap.recycle()
        return cropped
    }
}
