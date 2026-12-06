// Added by ShaanOSRS, 2026, for the legacy-cache fork. Licensed under GPL-3.0 like the rest of this project.
package cache

import com.displee.cache.CacheLibrary
import org.slf4j.LoggerFactory

/**
 * Abstraction over the cache container so the exporter can read both modern (js5/dat2) caches and
 * legacy (2004/2005 era, dat/idx0-4 + jag archives) caches. Legacy sources translate their data into
 * the modern opcode streams, so the definition loaders stay shared.
 */
interface CacheSource {
    /** True for pre-js5 caches (affects lighting scale, texture handling, etc). */
    val legacy: Boolean

    /** Whether map data exists for this region (used to filter the location list). */
    fun hasRegion(regionX: Int, regionY: Int): Boolean = true

    fun mapData(regionX: Int, regionY: Int): ByteArray?
    fun landData(regionX: Int, regionY: Int): ByteArray?
    fun modelData(id: Int): ByteArray?
    fun objectData(id: Int): ByteArray?

    /** Underlay definition id -> modern-encoded definition bytes. */
    fun underlayData(): Map<Int, ByteArray>

    /** Overlay definition id -> modern-encoded definition bytes. */
    fun overlayData(): Map<Int, ByteArray>

    /** Sprite archive id -> raw sprite archive bytes (modern format). */
    fun spriteData(): Map<Int, ByteArray>

    /** Texture definition id -> raw texture definition bytes (modern format). */
    fun textureData(): Map<Int, ByteArray>
}

class Js5CacheSource(
    private val library: CacheLibrary,
    private val xtea: XteaManager
) : CacheSource {
    private val logger = LoggerFactory.getLogger(Js5CacheSource::class.java)

    override val legacy: Boolean get() = false

    override fun mapData(regionX: Int, regionY: Int): ByteArray? =
        library.data(IndexType.MAPS.id, "m${regionX}_$regionY")

    override fun landData(regionX: Int, regionY: Int): ByteArray? {
        val id = (regionX shl 8) or regionY
        val keys = xtea.getKeys(id)
        if (keys == null) {
            logger.warn("Could not get xtea keys for region $id ($regionX, $regionY)")
            return null
        }
        return library.data(IndexType.MAPS.id, "l${regionX}_$regionY", keys)
    }

    override fun modelData(id: Int): ByteArray? {
        val index = library.index(IndexType.MODELS.id)
        val archive = index.archive(id and 0xffff) ?: return null
        val data = archive.files[0]!!.data
        archive.restore() // Drop cached archive
        return data
    }

    override fun objectData(id: Int): ByteArray? =
        library.index(IndexType.CONFIGS.id).archive(ConfigType.OBJECT.id)?.file(id)?.data

    private fun configFiles(type: ConfigType): Map<Int, ByteArray> {
        val index = library.index(IndexType.CONFIGS.id)
        val archive = index.archive(type.id)
        val out = LinkedHashMap<Int, ByteArray>()
        for (file in archive!!.fileIds()) {
            val data = library.data(IndexType.CONFIGS.id, type.id, file) ?: continue
            out[file] = data
        }
        return out
    }

    override fun underlayData(): Map<Int, ByteArray> = configFiles(ConfigType.UNDERLAY)

    override fun overlayData(): Map<Int, ByteArray> = configFiles(ConfigType.OVERLAY)

    override fun spriteData(): Map<Int, ByteArray> {
        val out = LinkedHashMap<Int, ByteArray>()
        for (archive in library.index(IndexType.SPRITES.id).archiveIds()) {
            val data = library.data(IndexType.SPRITES.id, archive) ?: continue
            out[archive] = data
        }
        library.index(IndexType.SPRITES.id).unCache() // free memory
        return out
    }

    override fun textureData(): Map<Int, ByteArray> {
        val index = library.index(IndexType.TEXTURES.id)
        val archive = index.archive(0)
        val out = LinkedHashMap<Int, ByteArray>()
        for (file in archive!!.fileIds()) {
            val data = library.data(IndexType.TEXTURES.id, 0, file) ?: continue
            out[file] = data
        }
        index.unCache() // free memory
        return out
    }
}
