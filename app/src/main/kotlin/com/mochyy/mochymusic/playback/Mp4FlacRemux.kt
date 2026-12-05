// Mp4FlacRemux.kt

package com.mochyy.mochymusic.playback

import java.io.DataInputStream
import java.io.EOFException
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.io.SequenceInputStream
import java.util.Enumeration

// lossless songs from some sources arrive as flac inside an mp4, which players open as an m4a; this writes the same frames out as a plain .flac, nothing re-encoded
internal object Mp4FlacRemux {
    // a moov bigger than this isn't an audio download's, so it's not searched
    private const val MaxMoovBytes = 16L * 1024 * 1024

    // each span is buffered on its own, and only the one being read is open
    private const val SpanBufferBytes = 64 * 1024
    private const val CopyBufferBytes = 256 * 1024
    private val FlacTag = "dfLa".toByteArray(Charsets.US_ASCII)

    // what was done with a box: read through, stepped over, or the walk found what it came for
    private enum class Step { Read, Skip, Stop }

    // flac's own header (the marker and its metadata blocks) when this mp4 holds flac, else null
    fun flacHeader(spans: List<File>, open: (File) -> InputStream = { it.inputStream() }): ByteArray? = runCatching {
        var header: ByteArray? = null
        walk(spans, open) { type, size, body ->
            if (type == "moov" && size in 1..MaxMoovBytes) {
                header = metadataBlocks(body, size)?.let { "fLaC".toByteArray(Charsets.US_ASCII) + it }
                Step.Stop
            } else {
                Step.Skip
            }
        }
        header
    }.getOrNull()

    // the header, then every mdat's frames in file order, which is the order they play in
    fun write(spans: List<File>, header: ByteArray, out: OutputStream, open: (File) -> InputStream = { it.inputStream() }) {
        out.write(header)
        // one copy buffer for the whole write, made at the first mdat, not one per box
        var buffer: ByteArray? = null
        walk(spans, open) { type, size, body ->
            if (type == "mdat") {
                body.copyExactly(size, out, buffer ?: ByteArray(CopyBufferBytes).also { buffer = it })
                Step.Read
            } else {
                Step.Skip
            }
        }
    }

    // the dfLa box inside the flac sample entry holds flac's metadata blocks as they'd sit in a .flac file.
    // moov is streamed through holding only its last eight bytes (a box's size, then its type), so the
    // first well-formed dfLa is the same one the old whole-box scan found, without a moov-sized array
    private fun metadataBlocks(moov: InputStream, size: Long): ByteArray? {
        val window = ByteArray(8)
        var read = 0L
        while (read < size) {
            val next = moov.read()
            if (next < 0) throw EOFException()
            System.arraycopy(window, 1, window, 0, 7)
            window[7] = next.toByte()
            read++
            if (read < 8 || (0 until 4).any { window[4 + it] != FlacTag[it] }) continue
            val boxSize = readInt(window, 0)
            // the tag ends at [read]; four bytes of version and flags, then the blocks up to the box's end
            val end = read - 8 + boxSize
            if (boxSize <= 12 || end > size) continue
            moov.skipExactly(4)
            val blocks = moov.readExactly(boxSize - 12)
            // the old code read all of moov before looking, so a moov cut off after its dfLa gave
            // null (and the export fell back to the original file); stepping to moov's end keeps
            // that. It is a skip, not a buffer
            moov.skipExactly(size - end)
            return blocks
        }
        return null
    }

    // reads the top-level boxes one after another, handing each to the block
    private fun walk(spans: List<File>, open: (File) -> InputStream, onBox: (type: String, size: Long, body: DataInputStream) -> Step) {
        val sources = LazySpans(spans, open)
        val input = DataInputStream(SequenceInputStream(sources))
        try {
            while (true) {
                val small = try {
                    input.readInt().toLong() and 0xFFFFFFFFL
                } catch (_: EOFException) {
                    return
                }
                val type = String(input.readExactly(4), Charsets.US_ASCII)
                var headerBytes = 8L
                val size = when (small) {
                    1L -> input.readLong().also { headerBytes = 16L }
                    // a box that runs to the end of the file
                    0L -> Long.MAX_VALUE
                    else -> small
                }
                val body = if (size == Long.MAX_VALUE) Long.MAX_VALUE else size - headerBytes
                if (body < 0) return
                when (onBox(type, body, input)) {
                    Step.Stop -> return
                    Step.Read -> Unit
                    Step.Skip -> if (body == Long.MAX_VALUE) return else input.skipExactly(body)
                }
            }
        } finally {
            // spans after the one being read are never opened just to be closed
            sources.stop()
            input.close()
        }
    }

    // hands the spans to SequenceInputStream one at a time: a span is opened only when the one
    // before it is used up (SequenceInputStream closes each as it moves on), never in hasMoreElements
    private class LazySpans(
        private val spans: List<File>,
        private val open: (File) -> InputStream,
    ) : Enumeration<InputStream> {
        private var next = 0
        private var stopped = false

        fun stop() {
            stopped = true
        }

        override fun hasMoreElements(): Boolean = !stopped && next < spans.size

        override fun nextElement(): InputStream {
            if (!hasMoreElements()) throw NoSuchElementException()
            return open(spans[next++]).buffered(SpanBufferBytes)
        }
    }

    private fun readInt(bytes: ByteArray, at: Int): Int =
        ((bytes[at].toInt() and 0xFF) shl 24) or ((bytes[at + 1].toInt() and 0xFF) shl 16) or
            ((bytes[at + 2].toInt() and 0xFF) shl 8) or (bytes[at + 3].toInt() and 0xFF)

    private fun InputStream.readExactly(count: Int): ByteArray {
        val bytes = ByteArray(count)
        var read = 0
        while (read < count) {
            val got = read(bytes, read, count - read)
            if (got < 0) throw EOFException()
            read += got
        }
        return bytes
    }

    private fun InputStream.skipExactly(count: Long) {
        var left = count
        while (left > 0) {
            val skipped = skip(left)
            if (skipped > 0) {
                left -= skipped
            } else {
                if (read() < 0) throw EOFException()
                left--
            }
        }
    }

    // a box that runs to the end of the file copies everything left
    private fun InputStream.copyExactly(count: Long, out: OutputStream, buffer: ByteArray) {
        var left = count
        while (left > 0) {
            val got = read(buffer, 0, minOf(buffer.size.toLong(), left).toInt())
            if (got < 0) {
                if (count == Long.MAX_VALUE) return
                throw EOFException()
            }
            out.write(buffer, 0, got)
            left -= got
        }
    }
}
