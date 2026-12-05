package com.mochyy.mochymusic.playback

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream

class Mp4FlacRemuxTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun box(type: String, body: ByteArray): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).apply {
            writeInt(8 + body.size)
            write(type.toByteArray(Charsets.US_ASCII))
            write(body)
            flush()
        }
        return bytes.toByteArray()
    }

    // one STREAMINFO block (last-block flag, type 0, length 34) with known contents
    private val blocks = byteArrayOf(0x80.toByte(), 0, 0, 34) + ByteArray(34) { (it * 7 + 3).toByte() }
    private val payload = ByteArray(100) { it.toByte() }
    private val header = "fLaC".toByteArray(Charsets.US_ASCII) + blocks

    // ftyp [0,16), moov [16,90) holding mvhd then dfLa (tag at 44..47), free [90,102), mdat [102,210)
    // with [trailing], a 16-byte udta follows dfLa inside moov: moov [16,106), udta [90,106)
    private fun mp4(withFlac: Boolean = true, trailing: Boolean = false): ByteArray {
        val dfLa = if (withFlac) box("dfLa", ByteArray(4) + blocks) else box("alac", ByteArray(4) + blocks)
        val after = if (trailing) box("udta", ByteArray(8)) else ByteArray(0)
        return box("ftyp", "isom".toByteArray(Charsets.US_ASCII) + ByteArray(4)) +
            box("moov", box("mvhd", ByteArray(8)) + dfLa + after) +
            box("free", ByteArray(4)) +
            box("mdat", payload)
    }

    private fun spans(bytes: ByteArray, vararg cuts: Int): List<File> {
        val bounds = listOf(0) + cuts.toList() + listOf(bytes.size)
        return bounds.zipWithNext().map { (from, to) ->
            folder.newFile().apply { writeBytes(bytes.copyOfRange(from, to)) }
        }
    }

    private class CountingOpener : (File) -> InputStream {
        var opened = 0
        var openNow = 0
        var mostAtOnce = 0

        override fun invoke(file: File): InputStream {
            opened++
            openNow++
            mostAtOnce = maxOf(mostAtOnce, openNow)
            return object : FilterInputStream(file.inputStream()) {
                private var closed = false
                override fun close() {
                    if (!closed) {
                        closed = true
                        openNow--
                    }
                    super.close()
                }
            }
        }
    }

    @Test
    fun headerIsFlacMarkerPlusBlocksAndOpensOnlyWhatItReads() {
        val opener = CountingOpener()
        assertArrayEquals(header, Mp4FlacRemux.flacHeader(spans(mp4(), 40, 120), opener))
        // moov ends inside the second span, so the third is never opened
        assertEquals(2, opener.opened)
        assertEquals(1, opener.mostAtOnce)
        assertEquals(0, opener.openNow)
    }

    @Test
    fun defaultOpenerGivesTheSameHeader() {
        assertArrayEquals(header, Mp4FlacRemux.flacHeader(spans(mp4(), 40, 120)))
    }

    @Test
    fun tagSplitAcrossSpansIsStillFound() {
        assertArrayEquals(header, Mp4FlacRemux.flacHeader(spans(mp4(), 46, 100)))
    }

    @Test
    fun writeCopiesHeaderThenMdatOneSpanAtATime() {
        val opener = CountingOpener()
        val out = ByteArrayOutputStream()
        Mp4FlacRemux.write(spans(mp4(), 40, 120), header, out, opener)
        assertArrayEquals(header + payload, out.toByteArray())
        assertEquals(3, opener.opened)
        assertEquals(1, opener.mostAtOnce)
        assertEquals(0, opener.openNow)
    }

    @Test
    fun noFlacBoxGivesNull() {
        assertNull(Mp4FlacRemux.flacHeader(spans(mp4(withFlac = false), 40, 120)))
    }

    @Test
    fun cutOffMoovGivesNull() {
        assertNull(Mp4FlacRemux.flacHeader(spans(mp4().copyOfRange(0, 60))))
    }

    @Test
    fun boxAfterDfLaIsReadThroughLikeTheWholeMoovRead() {
        assertArrayEquals(header, Mp4FlacRemux.flacHeader(spans(mp4(trailing = true), 40, 120)))
        // cut inside the box after dfLa: the old whole-moov read hit the end of file, so null
        assertNull(Mp4FlacRemux.flacHeader(spans(mp4(trailing = true).copyOfRange(0, 98))))
    }

    @Test
    fun failedOpenOfALaterSpanLeavesNothingOpen() {
        val counting = CountingOpener()
        var calls = 0
        val failing: (File) -> InputStream = { file ->
            if (calls++ == 1) throw IOException("span gone") else counting(file)
        }
        assertNull(Mp4FlacRemux.flacHeader(spans(mp4(), 40, 120), failing))
        assertEquals(1, counting.opened)
        assertEquals(0, counting.openNow)
    }
}
