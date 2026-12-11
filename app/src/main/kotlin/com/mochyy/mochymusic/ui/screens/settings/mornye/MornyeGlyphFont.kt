// MornyeGlyphFont.kt
// The Cupertino icon face Mornye draws its settings glyphs with, read as its own raw bytes
// (res/raw/mornye_cupertino_icons.ttf — the cupertino_icons.ttf the reference ships) and drawn
// as the outline its own glyf table defines: the table directory, cmap, loca and glyf parsed
// here, the contour points turned into quadratic paths, the outline scaled from the face's
// units-per-em to the size asked. Nothing of the platform's text stack touches it — no
// Typeface, no font resolver, no text measure — so every glyph renders exactly the outline the
// face carries, on every device, at every weight: the same shapes Flutter's Icon draws.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import android.content.Context
import com.mochyy.mochymusic.R
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * The parsed face. Read once on first use and kept for the process's life; outlines are cached
 * by glyph id. [outline] gives a glyph's contours in font units (TrueType axes: y up), with
 * the ink box the glyf table itself states.
 */
internal object MornyeGlyphFont {

    /** one contour point in font units */
    internal class Pt(val x: Float, val y: Float, val on: Boolean)

    /** one contour: its points in order, closed back onto the first */
    internal class Contour(val pts: Array<Pt>)

    /**
     * a glyph's whole outline plus the ink box the face states for it (font units, y up),
     * with the face's units per em the outline scales from
     */
    internal class Outline(
        val contours: Array<Contour>,
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
        val upem: Float,
    )

    // the tables this reader needs, by tag
    private const val TagHead = 0x68656164 // 'head'
    private const val TagMaxp = 0x6D617870 // 'maxp'
    private const val TagCmap = 0x636D6170 // 'cmap'
    private const val TagLoca = 0x6C6F6361 // 'loca'
    private const val TagGlyf = 0x676C7966 // 'glyf'

    // the composite-glyph flags that carry geometry (the glyf spec)
    private const val ComponentArgWords = 0x0001
    private const val ComponentArgsAreXY = 0x0002
    private const val ComponentHasScale = 0x0008
    private const val ComponentMore = 0x0020
    private const val ComponentHasXYScale = 0x0040
    private const val ComponentHasTwoByTwo = 0x0080

    @Volatile private var loaded = false

    // set once the face's bytes have proved unreadable: the icons then draw nothing and the
    // read is never retried — a broken face degrades, it cannot crash a composition
    @Volatile private var failed = false

    private var upem = 1000f
    private var glyphCount = 0
    private var glyfBase = 0
    private var face: ByteArray? = null
    private var loca = IntArray(0)
    private val outlines = HashMap<Int, Outline>(256)
    private val cmap = HashMap<Int, Int>(1024)

    /** reads the face once; cheap once done */
    @Synchronized fun ensure(context: Context) {
        if (loaded || failed) return
        try {
            context.resources.openRawResource(R.raw.mornye_cupertino_icons).use { stream ->
                val data = stream.readBytes()
                val dir = ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN)
                dir.int // sfntVersion
                val tables = dir.short.toInt()
                // the offset table's three search fields stand between the table count and the
                // records themselves — the header is 12 bytes, so the records begin only past them
                dir.short // searchRange
                dir.short // entrySelector
                dir.short // rangeShift
                var headAt = -1; var maxpAt = -1; var cmapAt = -1; var locaAt = -1; var glyfAt = -1
                repeat(tables) {
                    val tag = dir.int
                    dir.int // checksum
                    val offset = dir.int
                    dir.int // length
                    when (tag) {
                        TagHead -> headAt = offset
                        TagMaxp -> maxpAt = offset
                        TagCmap -> cmapAt = offset
                        TagLoca -> locaAt = offset
                        TagGlyf -> glyfAt = offset
                    }
                }

                // every table this reader needs must be present and lie inside the file's own
                // bytes — a face that fails this draws no glyphs rather than reading past its end
                fun inside(at: Int, span: Int) = at >= 0 && at + span <= data.size
                if (!inside(headAt, 54) || !inside(maxpAt, 6) || !inside(cmapAt, 0) ||
                    !inside(locaAt, 0) || !inside(glyfAt, 0)
                ) {
                    failed = true
                    return
                }

                // head: units per em (u16 at +18) and loca's format (i16 at +50)
                val head = ByteBuffer.wrap(data, headAt, 54).order(ByteOrder.BIG_ENDIAN)
                head.position(18)
                upem = head.short.toInt().toFloat().takeIf { it > 0f } ?: 1000f
                head.position(50)
                val locaLong = head.short.toInt() == 1

                // maxp: the glyph count (u16 at +4) — six bytes of it is all this reader reads
                val maxp = ByteBuffer.wrap(data, maxpAt, 6).order(ByteOrder.BIG_ENDIAN)
                maxp.position(4)
                glyphCount = maxp.short.toInt()

                // loca: each glyph's extent in the glyf table
                val locaSpan = if (locaLong) 4 * (glyphCount + 1) else 2 * (glyphCount + 1)
                if (!inside(locaAt, locaSpan)) {
                    failed = true
                    return
                }
                loca = IntArray(glyphCount + 1)
                val locaBuf = ByteBuffer.wrap(data, locaAt, locaSpan).order(ByteOrder.BIG_ENDIAN)
                for (i in 0..glyphCount) loca[i] = if (locaLong) locaBuf.int else locaBuf.short.toInt() * 2

                // cmap: the subtable that carries the most coverage, parsed into code point -> glyph id
                val cmapBuf = ByteBuffer.wrap(data, cmapAt, data.size - cmapAt).order(ByteOrder.BIG_ENDIAN)
                cmapBuf.short // version
                val subtables = cmapBuf.short.toInt()
                var best = -1
                var bestScore = -1
                repeat(subtables) {
                    val platform = cmapBuf.short.toInt()
                    val encoding = cmapBuf.short.toInt()
                    val at = cmapBuf.int
                    val score = when (platform) {
                        3 -> when (encoding) { 10 -> 5; 1 -> 4; 0 -> 2; else -> 1 }
                        0 -> 3
                        else -> 0
                    }
                    if (score > bestScore) { bestScore = score; best = at }
                }
                if (best in 0..data.size - cmapAt - 2) {
                    val sub = ByteBuffer.wrap(data, cmapAt + best, data.size - cmapAt - best).order(ByteOrder.BIG_ENDIAN)
                    when (sub.short.toInt()) {
                        4 -> parseCmap4(sub)
                        12 -> parseCmap12(sub)
                    }
                }

                glyfBase = glyfAt
                face = data
                loaded = true
            }
        } catch (t: Exception) {
            // the face ships inside the app, so this never trips in practice — but a read that
            // still goes wrong leaves the icons blank instead of taking a composition down
            failed = true
        }
    }

    /** cmap format 4: 16-bit segments, with their deltas and range offsets */
    private fun parseCmap4(sub: ByteBuffer) {
        sub.short // length
        sub.short // language
        val segCount = sub.short.toInt() / 2
        sub.short // searchRange
        sub.short // entrySelector
        sub.short // rangeShift
        // everything from here on is u16s in this order: endCode, reservedPad, startCode,
        // idDelta, idRangeOffset, then the glyph id array the range offsets point into
        val words = ArrayList<Int>(4 * segCount + 8)
        while (sub.remaining() >= 2) words.add(sub.short.toInt() and 0xFFFF)
        fun word(at: Int): Int = words.getOrElse(at) { 0 }
        val ends = IntArray(segCount) { word(it) }
        val starts = IntArray(segCount) { word(segCount + 1 + it) }
        val deltas = IntArray(segCount) {
            val raw = word(2 * segCount + 1 + it)
            if (raw > 32767) raw - 65536 else raw
        }
        val ranges = IntArray(segCount) { word(3 * segCount + 1 + it) }
        for (i in 0 until segCount) {
            val start = starts[i]
            val end = minOf(ends[i], 0xFFFE)
            for (cp in start..end) {
                val gid: Int = if (ranges[i] == 0) {
                    (cp + deltas[i]) and 0xFFFF
                } else {
                    // the range offset counts u16s from this segment's own range-offset slot,
                    // through the glyph id array that follows all the range-offset slots
                    val from = 3 * segCount + 1 + i + ranges[i] / 2 + (cp - start)
                    if (from >= words.size) continue
                    val value = word(from)
                    if (value == 0) continue
                    (value + deltas[i]) and 0xFFFF
                }
                if (gid != 0) cmap[cp] = gid
            }
        }
    }

    /** cmap format 12: 32-bit groups of (start, end, startGlyphId) */
    private fun parseCmap12(sub: ByteBuffer) {
        sub.short // reserved
        sub.int // length
        sub.int // language
        val groups = sub.int
        repeat(groups) {
            val start = sub.int
            val end = sub.int
            val gid = sub.int
            for (cp in start..end) cmap[cp] = gid + (cp - start)
        }
    }

    /** the outline of a character the face carries, or null when it carries nothing there */
    fun outline(context: Context, glyph: String): Outline? {
        ensure(context)
        if (glyph.isEmpty()) return null
        val cp = glyph.codePointAt(0)
        val gid = cmap[cp] ?: return null
        return synchronized(this) {
            outlines[gid]?.let { return it }
            // a glyph the face's own bytes cannot yield draws nothing — one code point's
            // anomaly must not take down the composition that is drawing it
            val read = runCatching { readGlyph(gid) }.getOrNull() ?: return null
            outlines[gid] = read
            read
        }
    }

    // ---- the glyf reader ----

    private fun readGlyph(gid: Int): Outline? {
        val data = face ?: return null
        if (gid < 0 || gid >= glyphCount) return null
        val from = loca[gid]
        val to = loca[gid + 1]
        if (from < 0 || from >= to || to > data.size - glyfBase) return null
        val buf = ByteBuffer.wrap(data, glyfBase + from, to - from).order(ByteOrder.BIG_ENDIAN)
        val contours = buf.short.toInt()
        return if (contours >= 0) readSimple(buf, contours) else readComposite(buf)
    }

    /** a simple glyph: its own points, cut into contours at each end point */
    private fun readSimple(buf: ByteBuffer, contourCount: Int): Outline {
        // the face's stated ink box (xMin, yMin, xMax, yMax)
        val xMin = buf.short.toFloat(); val yMin = buf.short.toFloat()
        val xMax = buf.short.toFloat(); val yMax = buf.short.toFloat()
        if (contourCount == 0) return Outline(emptyArray(), xMin, yMax, xMax, yMin, upem)
        val ends = IntArray(contourCount)
        for (i in 0 until contourCount) ends[i] = buf.short.toInt()
        val pointCount = ends.maxOrNull() ?: 0
        // the hinting instructions, skipped
        val instructions = buf.short.toInt()
        buf.position(buf.position() + instructions)
        // the flags, with their repeat byte
        val onCurve = BooleanArray(pointCount + 1)
        val xShort = BooleanArray(pointCount + 1)
        val yShort = BooleanArray(pointCount + 1)
        val xSame = BooleanArray(pointCount + 1)
        val ySame = BooleanArray(pointCount + 1)
        var p = 0
        while (p <= pointCount) {
            val flag = buf.get().toInt() and 0xFF
            onCurve[p] = flag and 0x01 != 0
            xShort[p] = flag and 0x02 != 0
            yShort[p] = flag and 0x04 != 0
            xSame[p] = flag and 0x10 != 0
            ySame[p] = flag and 0x20 != 0
            if (flag and 0x08 != 0) {
                val repeat = buf.get().toInt() and 0xFF
                for (r in 1..repeat) {
                    if (p + r > pointCount) break
                    onCurve[p + r] = onCurve[p]; xShort[p + r] = xShort[p]; yShort[p + r] = yShort[p]
                    xSame[p + r] = xSame[p]; ySame[p + r] = ySame[p]
                }
                p += repeat + 1
            } else {
                p++
            }
        }
        // the deltas, x then y, each accumulating onto the last point
        val xs = FloatArray(pointCount + 1)
        val ys = FloatArray(pointCount + 1)
        var x = 0f; var y = 0f
        for (i in 0..pointCount) {
            x += when {
                xShort[i] -> (buf.get().toInt() and 0xFF).let { if (xSame[i]) it.toFloat() else -it.toFloat() }
                xSame[i] -> 0f
                else -> buf.short.toFloat()
            }
            xs[i] = x
        }
        for (i in 0..pointCount) {
            y += when {
                yShort[i] -> (buf.get().toInt() and 0xFF).let { if (ySame[i]) it.toFloat() else -it.toFloat() }
                ySame[i] -> 0f
                else -> buf.short.toFloat()
            }
            ys[i] = y
        }
        // cut the points into their contours
        val out = ArrayList<Contour>(contourCount)
        var begin = 0
        for (c in 0 until contourCount) {
            val end = ends[c]
            out.add(Contour(Array(end - begin + 1) { k -> Pt(xs[begin + k], ys[begin + k], onCurve[begin + k]) }))
            begin = end + 1
        }
        return Outline(out.toTypedArray(), xMin, yMax, xMax, yMin, upem)
    }

    /** a composite glyph: its components' outlines, each placed by the transform stated for it */
    private fun readComposite(buf: ByteBuffer): Outline {
        val contours = ArrayList<Contour>()
        var left = Float.MAX_VALUE; var top = -Float.MAX_VALUE
        var right = -Float.MAX_VALUE; var bottom = Float.MAX_VALUE
        var more = true
        while (more) {
            val flags = buf.short.toInt()
            val component = buf.short.toInt()
            val words = flags and ComponentArgWords != 0
            val argsXY = flags and ComponentArgsAreXY != 0
            val arg1: Float
            val arg2: Float
            if (words) {
                arg1 = buf.short.toFloat(); arg2 = buf.short.toFloat()
            } else if (argsXY) {
                // one byte each, signed: an xy offset can pull either way
                arg1 = buf.get().toFloat(); arg2 = buf.get().toFloat()
            } else {
                arg1 = (buf.get().toInt() and 0xFF).toFloat()
                arg2 = (buf.get().toInt() and 0xFF).toFloat()
            }
            var a = 1f; var b = 0f; var c = 0f; var d = 1f
            when {
                flags and ComponentHasScale != 0 -> { val s = f2dot14(buf); a = s; d = s }
                flags and ComponentHasXYScale != 0 -> { a = f2dot14(buf); d = f2dot14(buf) }
                flags and ComponentHasTwoByTwo != 0 -> { a = f2dot14(buf); b = f2dot14(buf); c = f2dot14(buf); d = f2dot14(buf) }
            }
            more = flags and ComponentMore != 0
            val inner = innerGlyph(component) ?: continue
            val tx = if (argsXY) arg1 else 0f
            val ty = if (argsXY) arg2 else 0f
            for (contour in inner.contours) {
                val moved = Array(contour.pts.size) { k ->
                    val pt = contour.pts[k]
                    Pt(a * pt.x + c * pt.y + tx, b * pt.x + d * pt.y + ty, pt.on)
                }
                contours.add(Contour(moved))
                for (pt in moved) {
                    if (pt.x < left) left = pt.x
                    if (pt.x > right) right = pt.x
                    if (pt.y > top) top = pt.y
                    if (pt.y < bottom) bottom = pt.y
                }
            }
        }
        if (contours.isEmpty()) return Outline(emptyArray(), 0f, 0f, 0f, 0f, upem)
        return Outline(contours.toTypedArray(), left, top, right, bottom, upem)
    }

    /** a component glyph read on its own (cached like any other, so nesting composites works) */
    private fun innerGlyph(gid: Int): Outline? {
        if (gid < 0 || gid >= glyphCount) return null
        outlines[gid]?.let { return it }
        val read = readGlyph(gid) ?: return null
        outlines[gid] = read
        return read
    }

    private fun f2dot14(buf: ByteBuffer): Float = buf.short.toInt() / 16384f
}
