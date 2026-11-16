package com.example.camera

import android.graphics.Bitmap
import android.graphics.Color
import androidx.camera.core.ImageProxy
import com.example.domain.model.CubeColor
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class CellAnalysisResult(
    val color: CubeColor,
    val confidence: Float, // 0f..1f; < 0.72f triggers user review warning
    val sampleRgb: Int
)

data class FaceScanAnalysis(
    val dimension: Int,
    val cells: List<CellAnalysisResult>,
    val isBlurry: Boolean,
    val isLowLight: Boolean,
    val isGlareDetected: Boolean,
    val warningMessageVi: String?
) {
    val hasLowConfidenceCells: Boolean
        get() = cells.any { it.confidence < 0.72f }
}

/**
 * On-device computer vision color classifier for Rubik cube faces.
 * Handles white-balance normalization, HSV/Lab distance matching,
 * glare/shadow detection, blur estimation, and per-cell confidence scoring.
 */
object CubeColorAnalyzer {

    fun analyzeImageProxy(image: ImageProxy, dimension: Int): FaceScanAnalysis {
        val bmp = imageProxyToSmallBitmap(image)
        return analyzeBitmap(bmp, dimension, image.imageInfo.rotationDegrees)
    }

    fun analyzeBitmap(
        bitmap: Bitmap,
        dimension: Int,
        rotationDegrees: Int = 0
    ): FaceScanAnalysis {
        val w = bitmap.width
        val h = bitmap.height
        val side = min(w, h)
        val roiSize = (side * 0.62f).toInt().coerceAtLeast(dimension * 12)
        val startX = (w - roiSize) / 2
        val startY = (h - roiSize) / 2

        val cellW = roiSize / dimension.toFloat()
        val rawRgb = ArrayList<Triple<Float, Float, Float>>(dimension * dimension)
        var totalLuma = 0f
        var blownPixels = 0
        var totalSampled = 0
        var edgeEnergy = 0f

        for (r in 0 until dimension) {
            for (c in 0 until dimension) {
                // Sample inner 45% of each sticker cell to avoid black cube borders
                val cx = (startX + (c + 0.5f) * cellW).toInt().coerceIn(2, w - 3)
                val cy = (startY + (r + 0.5f) * cellW).toInt().coerceIn(2, h - 3)
                val patchR = (cellW * 0.22f).toInt().coerceIn(2, 18)

                var sr = 0f; var sg = 0f; var sb = 0f; var count = 0
                for (dy in -patchR..patchR step 2) {
                    for (dx in -patchR..patchR step 2) {
                        val px = (cx + dx).coerceIn(0, w - 1)
                        val py = (cy + dy).coerceIn(0, h - 1)
                        val pixel = bitmap.getPixel(px, py)
                        val pr = Color.red(pixel).toFloat()
                        val pg = Color.green(pixel).toFloat()
                        val pb = Color.blue(pixel).toFloat()
                        sr += pr; sg += pg; sb += pb
                        val luma = 0.299f * pr + 0.587f * pg + 0.114f * pb
                        totalLuma += luma
                        if (pr > 250f && pg > 250f && pb > 250f) blownPixels++
                        totalSampled++
                        count++

                        // Estimate sharpness via neighbor gradient
                        if (px + 1 < w && py + 1 < h) {
                            val rightPx = bitmap.getPixel(px + 1, py)
                            val downPx = bitmap.getPixel(px, py + 1)
                            edgeEnergy += abs(Color.green(rightPx) - pg) + abs(Color.green(downPx) - pg)
                        }
                    }
                }
                val mr = sr / count.coerceAtLeast(1)
                val mg = sg / count.coerceAtLeast(1)
                val mb = sb / count.coerceAtLeast(1)
                rawRgb.add(Triple(mr, mg, mb))
            }
        }

        val avgLuma = totalLuma / totalSampled.coerceAtLeast(1)
        val avgEdge = edgeEnergy / totalSampled.coerceAtLeast(1)
        val glareRatio = blownPixels.toFloat() / totalSampled.coerceAtLeast(1)

        val isLowLight = avgLuma < 52f
        val isBlurry = avgEdge < 4.2f
        val isGlare = glareRatio > 0.35f

        // Gray-world / white balance gentle gain normalization
        val avgR = rawRgb.map { it.first }.average().toFloat().coerceAtLeast(1f)
        val avgG = rawRgb.map { it.second }.average().toFloat().coerceAtLeast(1f)
        val avgB = rawRgb.map { it.third }.average().toFloat().coerceAtLeast(1f)
        val meanAll = (avgR + avgG + avgB) / 3f
        val gainR = (meanAll / avgR).coerceIn(0.82f, 1.22f)
        val gainG = (meanAll / avgG).coerceIn(0.82f, 1.22f)
        val gainB = (meanAll / avgB).coerceIn(0.82f, 1.22f)

        val cells = rawRgb.map { (r0, g0, b0) ->
            val r = (r0 * gainR).coerceIn(0f, 255f).toInt()
            val g = (g0 * gainG).coerceIn(0f, 255f).toInt()
            val b = (b0 * gainB).coerceIn(0f, 255f).toInt()
            classifyColorWithConfidence(r, g, b, isLowLight, isGlare)
        }

        // Rotate grid coordinates if camera sensor rotation requires adjustment
        val rotatedCells = rotateCells(cells, dimension, rotationDegrees)

        val warning = when {
            isLowLight -> "Ánh sáng yếu — kết quả có thể kém chính xác, hãy bật đèn hoặc kiểm tra lại."
            isGlare -> "Phát hiện phản sáng mạnh trên bề mặt — nghiêng nhẹ khối Rubik để giảm lóa."
            isBlurry -> "Hình ảnh hơi mờ — giữ chắc tay 1 giây để lấy nét."
            rotatedCells.any { it.confidence < 0.72f } -> "Một số ô có độ tin cậy thấp (viền vàng), chạm vào ô để chỉnh sửa nếu cần."
            else -> null
        }

        return FaceScanAnalysis(
            dimension = dimension,
            cells = rotatedCells,
            isBlurry = isBlurry,
            isLowLight = isLowLight,
            isGlareDetected = isGlare,
            warningMessageVi = warning
        )
    }

    private fun classifyColorWithConfidence(
        r: Int,
        g: Int,
        b: Int,
        lowLight: Boolean,
        glare: Boolean
    ): CellAnalysisResult {
        val hsv = FloatArray(3)
        Color.RGBToHSV(r, g, b, hsv)
        val hue = hsv[0]        // 0..360
        val sat = hsv[1]        // 0..1
        val value = hsv[2]      // 0..1

        val rgbInt = Color.rgb(r, g, b)

        // White detection: low saturation, decent brightness
        if (sat < 0.25f && value > 0.48f) {
            val conf = ((0.28f - sat) / 0.28f * 0.5f + value * 0.5f).coerceIn(0.45f, 0.98f)
            return CellAnalysisResult(CubeColor.WHITE, adjustConf(conf, lowLight, glare), rgbInt)
        }

        // Compare against chromatic Rubik hue & saturation anchors
        val candidates = listOf(
            CubeColor.RED to angularHueDist(hue, 356f),
            CubeColor.ORANGE to angularHueDist(hue, 24f),
            CubeColor.YELLOW to angularHueDist(hue, 56f),
            CubeColor.GREEN to angularHueDist(hue, 132f),
            CubeColor.BLUE to angularHueDist(hue, 222f)
        ).sortedBy { it.second }

        val best = candidates[0]
        val second = candidates[1]

        // Distinguish Red vs Orange with extra green-channel & brightness check
        val finalColor = if (best.first == CubeColor.RED && second.first == CubeColor.ORANGE && abs(best.second - second.second) < 12f) {
            if (g > r * 0.42f && hue > 13f) CubeColor.ORANGE else CubeColor.RED
        } else if (best.first == CubeColor.ORANGE && second.first == CubeColor.YELLOW && hue > 39f) {
            CubeColor.YELLOW
        } else {
            best.first
        }

        val margin = (second.second - best.second).coerceAtLeast(0f)
        var conf = when {
            sat < 0.30f -> 0.58f
            best.second > 34f -> 0.52f
            margin < 10f -> 0.66f
            else -> (0.76f + min(margin, 30f) / 140f).coerceIn(0.76f, 0.98f)
        }
        conf = adjustConf(conf, lowLight, glare)
        return CellAnalysisResult(finalColor, conf, rgbInt)
    }

    private fun adjustConf(conf: Float, lowLight: Boolean, glare: Boolean): Float {
        var c = conf
        if (lowLight) c -= 0.14f
        if (glare) c -= 0.12f
        return c.coerceIn(0.25f, 0.99f)
    }

    private fun angularHueDist(h1: Float, h2: Float): Float {
        val d = abs(h1 - h2) % 360f
        return min(d, 360f - d)
    }

    private fun rotateCells(
        cells: List<CellAnalysisResult>,
        n: Int,
        rotationDegrees: Int
    ): List<CellAnalysisResult> {
        val steps = ((rotationDegrees / 90) % 4 + 4) % 4
        if (steps == 0 || cells.size != n * n) return cells
        var cur = cells
        repeat(steps) {
            val next = MutableList(n * n) { cur[0] }
            for (r in 0 until n) {
                for (c in 0 until n) {
                    next[c * n + (n - 1 - r)] = cur[r * n + c]
                }
            }
            cur = next
        }
        return cur
    }

    private fun imageProxyToSmallBitmap(image: ImageProxy): Bitmap {
        val yBuffer = image.planes[0].buffer
        val uBuffer = image.planes[1].buffer
        val vBuffer = image.planes[2].buffer

        val yRowStride = image.planes[0].rowStride
        val uvRowStride = image.planes[1].rowStride
        val uvPixelStride = image.planes[1].pixelStride

        val targetSize = 180
        val bmp = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val w = image.width
        val h = image.height

        for (ty in 0 until targetSize) {
            val sy = (ty * h) / targetSize
            val yRowOffset = sy * yRowStride
            val uvRowOffset = (sy / 2) * uvRowStride
            for (tx in 0 until targetSize) {
                val sx = (tx * w) / targetSize
                val y = (yBuffer.get(yRowOffset + sx).toInt() and 0xFF)
                val uvIdx = uvRowOffset + (sx / 2) * uvPixelStride
                val u = (uBuffer.get(uvIdx).toInt() and 0xFF) - 128
                val v = (vBuffer.get(uvIdx).toInt() and 0xFF) - 128

                val r = (y + 1.370705f * v).toInt().coerceIn(0, 255)
                val g = (y - 0.337633f * u - 0.698001f * v).toInt().coerceIn(0, 255)
                val b = (y + 1.732446f * u).toInt().coerceIn(0, 255)
                bmp.setPixel(tx, ty, Color.rgb(r, g, b))
            }
        }
        return bmp
    }
}
