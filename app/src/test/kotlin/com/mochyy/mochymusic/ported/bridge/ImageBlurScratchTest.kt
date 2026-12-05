package com.mochyy.mochymusic.ported.bridge

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.util.Random

class ImageBlurScratchTest {

    private fun image(width: Int, height: Int, seed: Long): IntArray {
        val random = Random(seed)
        return IntArray(width * height) { random.nextInt() }
    }

    @Test
    fun reusedScratchGivesTheSameResultAsFreshArrays() {
        val fresh = image(37, 23, 1L)
        ImageBlurUtils.stackBlurPixels(fresh, 37, 23, 5, BlurScratch())

        val shared = BlurScratch()
        val larger = image(100, 80, 2L)
        ImageBlurUtils.stackBlurPixels(larger, 100, 80, 9, shared)
        val reused = image(37, 23, 1L)
        ImageBlurUtils.stackBlurPixels(reused, 37, 23, 5, shared)

        assertArrayEquals(fresh, reused)
    }

    @Test
    fun pooledBlurAtTheSameRadiusMatchesAFreshBlur() {
        val shared = BlurScratch()
        ImageBlurUtils.stackBlurPixels(image(37, 23, 3L), 37, 23, 5, shared)
        val pooled = image(37, 23, 4L)
        ImageBlurUtils.stackBlurPixels(pooled, 37, 23, 5, shared)
        val fresh = image(37, 23, 4L)
        ImageBlurUtils.stackBlurPixels(fresh, 37, 23, 5, BlurScratch())
        assertArrayEquals(fresh, pooled)
    }

    @Test
    fun sameOrSmallerSizeKeepsTheArrays() {
        val scratch = BlurScratch()
        scratch.ensure(40, 30, 6)
        val red = scratch.red
        val divTable = scratch.divTable
        val stack = scratch.stack
        scratch.ensure(40, 30, 6)
        scratch.ensure(20, 10, 6)
        assertSame(red, scratch.red)
        assertSame(divTable, scratch.divTable)
        assertSame(stack, scratch.stack)
    }

    @Test
    fun uniformImageStaysUniform() {
        val color = 0xFF336699.toInt()
        val pixels = IntArray(20 * 20) { color }
        ImageBlurUtils.stackBlurPixels(pixels, 20, 20, 4, BlurScratch())
        pixels.forEach { assertEquals(color, it) }
    }
}
