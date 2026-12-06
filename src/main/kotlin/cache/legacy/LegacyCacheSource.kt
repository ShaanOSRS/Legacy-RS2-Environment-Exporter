// Added by ShaanOSRS, 2026, for the legacy-cache fork. Licensed under GPL-3.0 like the rest of this project.
package cache.legacy

import cache.CacheSource
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.slf4j.LoggerFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.GZIPInputStream

/**
 * Reader for 2004/2005 era RuneScape caches: main_file_cache.dat + idx0..idx4, jag archives
 * (config.jag, versionlist.jag, textures.jag, ...) and gzip'd model/map files.
 *
 * All definitions are translated into the modern opcode encodings so the shared loaders can parse them.
 */
class LegacyCacheSource(cacheDir: String) : CacheSource {
    private val logger = LoggerFactory.getLogger(LegacyCacheSource::class.java)

    private val dat: ByteArray = File(cacheDir, "main_file_cache.dat").readBytes()
    private val idx: Array<ByteArray> = Array(5) { File(cacheDir, "main_file_cache.idx$it").readBytes() }

    override val legacy: Boolean get() = true

    /** region id -> (mapFileId, landFileId) */
    private val regionFiles: Map<Int, Pair<Int, Int>>

    private val locDat: ByteArray
    private val locOffsets: IntArray
    private val locSizes: IntArray
    private val floEntries: List<FloEntry>

    private val textures: Map<Int, ByteArray>
    private val sprites: Map<Int, ByteArray>

    init {
        val versionList = jag(readFile(0, 5) ?: error("versionlist.jag missing"))
        val mapIndex = versionList[jagHash("map_index")] ?: error("map_index missing")
        val regions = HashMap<Int, Pair<Int, Int>>()
        var p = 0
        while (p + 7 <= mapIndex.size) {
            val region = u16(mapIndex, p)
            regions[region] = Pair(u16(mapIndex, p + 2), u16(mapIndex, p + 4))
            p += 7
        }
        regionFiles = regions

        val config = jag(readFile(0, 2) ?: error("config.jag missing"))
        locDat = config[jagHash("loc.dat")] ?: error("loc.dat missing")
        val locIdx = config[jagHash("loc.idx")] ?: error("loc.idx missing")
        val locCount = u16(locIdx, 0)
        locOffsets = IntArray(locCount)
        locSizes = IntArray(locCount)
        var off = 2
        for (i in 0 until locCount) {
            locOffsets[i] = off
            locSizes[i] = u16(locIdx, 2 + i * 2)
            off += locSizes[i]
        }
        floEntries = parseFlo(config[jagHash("flo.dat")] ?: error("flo.dat missing"))

        val (tex, spr) = LegacyTextures.load(readFile(0, 6))
        textures = tex
        sprites = spr
        logger.info("Legacy cache loaded: ${regions.size} regions, $locCount objects, ${floEntries.size} floors")
    }

    override fun hasRegion(regionX: Int, regionY: Int): Boolean =
        regionFiles.containsKey((regionX shl 8) or regionY)

    override fun mapData(regionX: Int, regionY: Int): ByteArray? {
        val files = regionFiles[(regionX shl 8) or regionY] ?: return null
        return readFile(4, files.first)?.let(::maybeGunzip)
    }

    override fun landData(regionX: Int, regionY: Int): ByteArray? {
        val files = regionFiles[(regionX shl 8) or regionY] ?: return null
        return readFile(4, files.second)?.let(::maybeGunzip)
    }

    override fun modelData(id: Int): ByteArray? = readFile(1, id and 0xffff)?.let(::maybeGunzip)

    override fun objectData(id: Int): ByteArray? {
        if (id < 0 || id >= locOffsets.size) return null
        return try {
            translateLoc(id, locDat, locOffsets[id], locSizes[id])
        } catch (e: RuntimeException) {
            logger.warn("Could not decode legacy object $id: ${e.message}")
            null
        }
    }

    override fun underlayData(): Map<Int, ByteArray> {
        val out = LinkedHashMap<Int, ByteArray>()
        for ((i, e) in floEntries.withIndex()) {
            val b = ByteArrayOutputStream()
            b.write(1)
            writeRgb(b, e.rgb)
            b.write(0)
            out[i] = b.toByteArray()
        }
        return out
    }

    override fun overlayData(): Map<Int, ByteArray> {
        val out = LinkedHashMap<Int, ByteArray>()
        for ((i, e) in floEntries.withIndex()) {
            val b = ByteArrayOutputStream()
            b.write(1)
            writeRgb(b, e.rgb)
            if (e.texture >= 0) {
                b.write(2)
                b.write(e.texture)
            }
            if (!e.occlude) b.write(5)
            if (e.secondaryRgb >= 0) {
                b.write(7)
                writeRgb(b, e.secondaryRgb)
            }
            b.write(0)
            out[i] = b.toByteArray()
        }
        return out
    }

    override fun spriteData(): Map<Int, ByteArray> = sprites

    override fun textureData(): Map<Int, ByteArray> = textures

    // ---- container -------------------------------------------------------------------------

    /** Reads a file from the main dat via idx [index]; null when absent. */
    fun readFile(index: Int, fileId: Int): ByteArray? {
        val table = idx[index]
        if (fileId < 0 || fileId * 6 + 6 > table.size) return null
        val size = u24(table, fileId * 6)
        var sector = u24(table, fileId * 6 + 3)
        if (size == 0 || sector == 0) return null
        val out = ByteArray(size)
        var read = 0
        var part = 0
        while (read < size) {
            val o = sector.toLong() * SECTOR_SIZE
            val n = minOf(SECTOR_DATA, size - read)
            if (o + SECTOR_HEADER + n > dat.size) return null
            val oi = o.toInt()
            val fid = u16(dat, oi)
            val prt = u16(dat, oi + 2)
            val next = u24(dat, oi + 4)
            val idxId = dat[oi + 7].toInt() and 0xFF
            if (fid != fileId || prt != part || idxId != index + 1) {
                logger.warn("Corrupt sector chain for idx$index file $fileId")
                return null
            }
            System.arraycopy(dat, oi + SECTOR_HEADER, out, read, n)
            read += n
            sector = next
            part++
        }
        return out
    }

    private data class FloEntry(
        var rgb: Int = 0,
        var texture: Int = -1,
        var occlude: Boolean = true,
        var secondaryRgb: Int = -1
    )

    private fun parseFlo(b: ByteArray): List<FloEntry> {
        val count = u16(b, 0)
        var p = 2
        val list = ArrayList<FloEntry>(count)
        for (i in 0 until count) {
            val e = FloEntry()
            while (true) {
                val op = b[p++].toInt() and 0xFF
                when (op) {
                    0 -> break
                    1 -> { e.rgb = u24(b, p); p += 3 }
                    2 -> { e.texture = b[p++].toInt() and 0xFF }
                    3 -> {}
                    5 -> e.occlude = false
                    6 -> { while (b[p++].toInt() != 10) { } }
                    7 -> { e.secondaryRgb = u24(b, p); p += 3 }
                    else -> error("Unknown flo opcode $op in entry $i")
                }
            }
            list.add(e)
        }
        return list
    }

    /** Translate a legacy loc definition into the modern opcode encoding understood by ObjectLoader. */
    private fun translateLoc(id: Int, b: ByteArray, start: Int, size: Int): ByteArray {
        val out = ByteArrayOutputStream()
        var p = start
        fun copy(n: Int) {
            for (i in 0 until n) out.write(b[p + i].toInt())
            p += n
        }
        fun skipString() { while (b[p++].toInt() != 10) { } }
        fun copyString() {
            while (true) {
                val c = b[p++].toInt()
                if (c == 10) { out.write(0); break }
                out.write(c)
            }
        }
        while (true) {
            val op = b[p++].toInt() and 0xFF
            when (op) {
                0 -> break
                1 -> { out.write(1); val k = b[p].toInt() and 0xFF; copy(1 + 3 * k) }
                2 -> { out.write(2); copyString() }
                3 -> skipString()
                5 -> { out.write(5); val k = b[p].toInt() and 0xFF; copy(1 + 2 * k) }
                14, 15, 19, 28, 29, 39, 69, 75 -> { out.write(op); copy(1) }
                17, 18, 21, 22, 23, 62, 64, 73, 74 -> out.write(op)
                24 -> { out.write(24); copy(2) }
                25, 27 -> {}
                in 30..34 -> { out.write(op); copyString() }
                in 35..38 -> skipString()
                40 -> {
                    // Legacy recolours also apply to textured faces (texture id lives in the colour field),
                    // so mirror texture-range pairs as modern retextures.
                    val k = b[p].toInt() and 0xFF
                    val texPairs = ArrayList<IntArray>()
                    for (j in 0 until k) {
                        val find = u16(b, p + 1 + 4 * j)
                        val repl = u16(b, p + 3 + 4 * j)
                        if (find < MAX_LEGACY_TEXTURE && repl < MAX_LEGACY_TEXTURE) texPairs.add(intArrayOf(find, repl))
                    }
                    out.write(40)
                    copy(1 + 4 * k)
                    if (texPairs.isNotEmpty()) {
                        out.write(41)
                        out.write(texPairs.size)
                        for (pair in texPairs) {
                            out.write(pair[0] shr 8); out.write(pair[0] and 0xFF)
                            out.write(pair[1] shr 8); out.write(pair[1] and 0xFF)
                        }
                    }
                }
                60 -> p += 2
                65, 66, 67, 68, 70, 71, 72 -> { out.write(op); copy(2) }
                77 -> { out.write(77); val k = b[p + 4].toInt() and 0xFF; copy(5 + 2 * (k + 1)) }
                else -> {
                    logger.warn("Unknown legacy loc opcode $op in object $id")
                    break
                }
            }
        }
        out.write(0)
        return out.toByteArray()
    }

    companion object {
        private const val MAX_LEGACY_TEXTURE = 64
        private const val SECTOR_SIZE = 520
        private const val SECTOR_HEADER = 8
        private const val SECTOR_DATA = 512

        fun isLegacyCache(cacheDir: String): Boolean =
            File(cacheDir, "main_file_cache.dat").exists() && !File(cacheDir, "main_file_cache.dat2").exists()

        fun u16(b: ByteArray, p: Int) = ((b[p].toInt() and 0xFF) shl 8) or (b[p + 1].toInt() and 0xFF)
        fun u24(b: ByteArray, p: Int) =
            ((b[p].toInt() and 0xFF) shl 16) or ((b[p + 1].toInt() and 0xFF) shl 8) or (b[p + 2].toInt() and 0xFF)

        private fun writeRgb(o: ByteArrayOutputStream, rgb: Int) {
            o.write((rgb shr 16) and 0xFF)
            o.write((rgb shr 8) and 0xFF)
            o.write(rgb and 0xFF)
        }

        fun jagHash(name: String): Int {
            var h = 0
            for (c in name.uppercase()) h = h * 61 + (c.code - 32)
            return h
        }

        fun maybeGunzip(b: ByteArray): ByteArray {
            if (b.size > 2 && b[0] == 0x1f.toByte() && b[1] == 0x8b.toByte()) {
                return GZIPInputStream(ByteArrayInputStream(b)).use { it.readBytes() }
            }
            return b
        }

        fun bunzip(b: ByteArray): ByteArray {
            val withHeader = ByteArray(b.size + 4)
            withHeader[0] = 'B'.code.toByte()
            withHeader[1] = 'Z'.code.toByte()
            withHeader[2] = 'h'.code.toByte()
            withHeader[3] = '1'.code.toByte()
            System.arraycopy(b, 0, withHeader, 4, b.size)
            return BZip2CompressorInputStream(ByteArrayInputStream(withHeader)).use { it.readBytes() }
        }

        /** Parse a .jag archive into hash -> file bytes. */
        fun jag(data: ByteArray): Map<Int, ByteArray> {
            val unpacked = u24(data, 0)
            val packed = u24(data, 3)
            var body = data.copyOfRange(6, data.size)
            val whole = unpacked != packed
            if (whole) body = bunzip(body)
            val n = u16(body, 0)
            var p = 2 + n * 10
            val files = LinkedHashMap<Int, ByteArray>()
            for (k in 0 until n) {
                val h = ((body[2 + k * 10].toInt() and 0xFF) shl 24) or
                    ((body[3 + k * 10].toInt() and 0xFF) shl 16) or
                    ((body[4 + k * 10].toInt() and 0xFF) shl 8) or
                    (body[5 + k * 10].toInt() and 0xFF)
                val us = u24(body, 6 + k * 10)
                val cs = u24(body, 9 + k * 10)
                val raw = body.copyOfRange(p, p + cs)
                p += cs
                files[h] = if (!whole && us != cs) bunzip(raw) else raw
            }
            return files
        }
    }
}
