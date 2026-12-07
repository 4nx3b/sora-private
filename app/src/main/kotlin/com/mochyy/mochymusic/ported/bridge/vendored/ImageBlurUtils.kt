/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.mochyy.mochymusic.ported.bridge

import android.graphics.Bitmap
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object ImageBlurUtils {
    // Mochy: one reusable set of working arrays, so a blur on a timer (the Flamingo canvas
    // backdrop bakes every 50 ms) stops allocating four width*height IntArrays plus the
    // divide table per call. At most one set is kept; a call that finds it in use allocates its own
    private val scratchPool = AtomicReference<BlurScratch?>(null)
    private const val MaxPooledPixels = 1_048_576

    fun blur(
        source: Bitmap,
        radius: Float,
    ): Bitmap {
        val safeRadius = radius.coerceIn(0f, 48f)
        if (safeRadius <= 0.5f) return source

        val maxDimension = max(source.width, source.height)
        if (maxDimension <= 720 || safeRadius < 8f) {
            return stackBlur(source, safeRadius.roundToInt().coerceAtLeast(1))
        }

        val scale = 720f / maxDimension.toFloat()
        val scaledWidth = (source.width * scale).roundToInt().coerceAtLeast(1)
        val scaledHeight = (source.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(source, scaledWidth, scaledHeight, true)
        val blurred = stackBlur(scaled, (safeRadius * scale).roundToInt().coerceAtLeast(1))
        return Bitmap.createScaledBitmap(blurred, source.width, source.height, true)
    }

    private fun stackBlur(
        source: Bitmap,
        radius: Int,
    ): Bitmap {
        val bitmap = source.copy(Bitmap.Config.ARGB_8888, true) ?: source
        val width = bitmap.width
        val height = bitmap.height
        val scratch = scratchPool.getAndSet(null) ?: BlurScratch()
        try {
            scratch.ensure(width, height, radius)
            val pixels = scratch.pixels
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            stackBlurPixels(pixels, width, height, radius, scratch)
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        } finally {
            // a one-off huge image is not kept alive between calls
            if (width * height <= MaxPooledPixels) scratchPool.set(scratch)
        }
        return bitmap
    }

    // the vendored stack blur, unchanged except that its working arrays come from [scratch]
    internal fun stackBlurPixels(
        pixels: IntArray,
        width: Int,
        height: Int,
        radius: Int,
        scratch: BlurScratch,
    ) {
        scratch.ensure(width, height, radius)
        val wm = width - 1
        val hm = height - 1
        val div = radius + radius + 1
        val red = scratch.red
        val green = scratch.green
        val blue = scratch.blue
        val vMin = scratch.vMin
        val divTable = scratch.divTable
        val stack = scratch.stack

        var yi = 0
        var yw = 0
        for (y in 0 until height) {
            var rinsum = 0
            var ginsum = 0
            var binsum = 0
            var routsum = 0
            var goutsum = 0
            var boutsum = 0
            var rsum = 0
            var gsum = 0
            var bsum = 0

            for (i in -radius..radius) {
                val p = pixels[yi + i.coerceIn(0, wm)]
                val sir = stack[i + radius]
                sir[0] = p shr 16 and 0xFF
                sir[1] = p shr 8 and 0xFF
                sir[2] = p and 0xFF
                val rbs = radius + 1 - abs(i)
                rsum += sir[0] * rbs
                gsum += sir[1] * rbs
                bsum += sir[2] * rbs
                if (i > 0) {
                    rinsum += sir[0]
                    ginsum += sir[1]
                    binsum += sir[2]
                } else {
                    routsum += sir[0]
                    goutsum += sir[1]
                    boutsum += sir[2]
                }
            }

            var stackPointer = radius
            for (x in 0 until width) {
                red[yi] = divTable[rsum]
                green[yi] = divTable[gsum]
                blue[yi] = divTable[bsum]

                rsum -= routsum
                gsum -= goutsum
                bsum -= boutsum

                val stackStart = (stackPointer - radius + div) % div
                val sir = stack[stackStart]

                routsum -= sir[0]
                goutsum -= sir[1]
                boutsum -= sir[2]

                if (y == 0) {
                    vMin[x] = (x + radius + 1).coerceAtMost(wm)
                }
                val p = pixels[yw + vMin[x]]
                sir[0] = p shr 16 and 0xFF
                sir[1] = p shr 8 and 0xFF
                sir[2] = p and 0xFF

                rinsum += sir[0]
                ginsum += sir[1]
                binsum += sir[2]

                rsum += rinsum
                gsum += ginsum
                bsum += binsum

                stackPointer = (stackPointer + 1) % div
                val nextSir = stack[stackPointer]

                routsum += nextSir[0]
                goutsum += nextSir[1]
                boutsum += nextSir[2]

                rinsum -= nextSir[0]
                ginsum -= nextSir[1]
                binsum -= nextSir[2]
                yi++
            }
            yw += width
        }

        for (x in 0 until width) {
            var rinsum = 0
            var ginsum = 0
            var binsum = 0
            var routsum = 0
            var goutsum = 0
            var boutsum = 0
            var rsum = 0
            var gsum = 0
            var bsum = 0
            var yp = -radius * width

            for (i in -radius..radius) {
                val yiIndex = max(0, yp) + x
                val sir = stack[i + radius]
                sir[0] = red[yiIndex]
                sir[1] = green[yiIndex]
                sir[2] = blue[yiIndex]
                val rbs = radius + 1 - abs(i)
                rsum += red[yiIndex] * rbs
                gsum += green[yiIndex] * rbs
                bsum += blue[yiIndex] * rbs
                if (i > 0) {
                    rinsum += sir[0]
                    ginsum += sir[1]
                    binsum += sir[2]
                } else {
                    routsum += sir[0]
                    goutsum += sir[1]
                    boutsum += sir[2]
                }
                if (i < hm) yp += width
            }

            var yiIndex = x
            var stackPointer = radius
            for (y in 0 until height) {
                pixels[yiIndex] =
                    pixels[yiIndex] and -0x1000000 or
                    (divTable[rsum] shl 16) or
                    (divTable[gsum] shl 8) or
                    divTable[bsum]

                rsum -= routsum
                gsum -= goutsum
                bsum -= boutsum

                val stackStart = (stackPointer - radius + div) % div
                val sir = stack[stackStart]

                routsum -= sir[0]
                goutsum -= sir[1]
                boutsum -= sir[2]

                if (x == 0) {
                    vMin[y] = ((y + radius + 1).coerceAtMost(hm)) * width
                }
                val p = x + vMin[y]
                sir[0] = red[p]
                sir[1] = green[p]
                sir[2] = blue[p]

                rinsum += sir[0]
                ginsum += sir[1]
                binsum += sir[2]

                rsum += rinsum
                gsum += ginsum
                bsum += binsum

                stackPointer = (stackPointer + 1) % div
                val nextSir = stack[stackPointer]

                routsum += nextSir[0]
                goutsum += nextSir[1]
                boutsum += nextSir[2]

                rinsum -= nextSir[0]
                ginsum -= nextSir[1]
                binsum -= nextSir[2]

                yiIndex += width
            }
        }
    }
}

/** working arrays for [ImageBlurUtils.stackBlurPixels], grown when a larger image needs them and reused otherwise */
internal class BlurScratch {
    var pixels = IntArray(0)
        private set
    var red = IntArray(0)
        private set
    var green = IntArray(0)
        private set
    var blue = IntArray(0)
        private set
    var vMin = IntArray(0)
        private set
    var divTable = IntArray(0)
        private set
    var stack: Array<IntArray> = emptyArray()
        private set
    private var divSum = -1

    fun ensure(width: Int, height: Int, radius: Int) {
        val size = width * height
        if (pixels.size < size) pixels = IntArray(size)
        if (red.size < size) {
            red = IntArray(size)
            green = IntArray(size)
            blue = IntArray(size)
        }
        val side = max(width, height)
        if (vMin.size < side) vMin = IntArray(side)
        val div = radius + radius + 1
        val sum = ((div + 1) shr 1).let { it * it }
        if (sum != divSum) {
            divTable = IntArray(256 * sum) { it / sum }
            divSum = sum
        }
        if (stack.size != div) stack = Array(div) { IntArray(3) }
        // start every call from a clean stack, as the fresh arrays did
        for (row in stack) {
            row[0] = 0
            row[1] = 0
            row[2] = 0
        }
    }
}
