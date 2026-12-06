// Added by ShaanOSRS, 2026, for the legacy-cache fork. Licensed under GPL-3.0 like the rest of this project.
package cache.legacy

import cache.legacy.LegacyCacheSource.Companion.jag
import cache.legacy.LegacyCacheSource.Companion.jagHash
import cache.legacy.LegacyCacheSource.Companion.u16
import java.io.ByteArrayOutputStream

/**
 * Converts the legacy textures.jag (index.dat + N.dat indexed sprites) into the modern
 * sprite archive + multi-file texture definition encodings used by TextureLoader/SpriteLoader.
 * Sprite archive id == texture id.
 */
object LegacyTextures {
    private const val MAX_TEXTURES = 256

    fun load(texturesJag: ByteArray?): Pair<Map<Int, ByteArray>, Map<Int, ByteArray>> {
        if (texturesJag == null) return Pair(emptyMap(), emptyMap())
        val files = jag(texturesJag)
        val index = files[jagHash("index.dat")] ?: return Pair(emptyMap(), emptyMap())
        val textures = LinkedHashMap<Int, ByteArray>()
        val sprites = LinkedHashMap<Int, ByteArray>()
        for (id in 0 until MAX_TEXTURES) {
            val dat = files[jagHash("$id.dat")] ?: continue
            val sprite = try {
                convertSprite(dat, index)
            } catch (e: Exception) {
                org.slf4j.LoggerFactory.getLogger(LegacyTextures::class.java).warn("Skipping legacy texture $id: ${e.message}")
                continue
            }
            sprites[id] = sprite
            textures[id] = textureDefinition(id)
        }
        return Pair(textures, sprites)
    }

    private fun textureDefinition(spriteId: Int): ByteArray {
        val o = ByteArrayOutputStream()
        o.write16(0) // average colour (unused)
        o.write(0) // field1778
        o.write(1) // file count
        o.write16(spriteId)
        o.write(0); o.write(0); o.write(0); o.write(0) // field1786[0]
        o.write(0) // field1783
        o.write(0) // field1782
        return o.toByteArray()
    }

    /** index.dat is shared; the sprite's header offset is stored in the first 2 bytes of its .dat. */
    private fun convertSprite(dat: ByteArray, idx: ByteArray): ByteArray {
        var ip = u16(dat, 0)
        var dp = 2
        val maxWidth = u16(idx, ip); ip += 2
        val maxHeight = u16(idx, ip); ip += 2
        val palLen = idx[ip++].toInt() and 0xFF
        val palette = ByteArray((palLen - 1) * 3)
        for (i in 0 until palLen - 1) {
            var r = idx[ip].toInt() and 0xFF
            var g = idx[ip + 1].toInt() and 0xFF
            var b = idx[ip + 2].toInt() and 0xFF
            if (r == 0 && g == 0 && b == 0) b = 1 // 0 is reserved for transparent
            palette[i * 3] = r.toByte(); palette[i * 3 + 1] = g.toByte(); palette[i * 3 + 2] = b.toByte()
            ip += 3
        }
        val offsetX = idx[ip++].toInt() and 0xFF
        val offsetY = idx[ip++].toInt() and 0xFF
        val width = u16(idx, ip); ip += 2
        val height = u16(idx, ip); ip += 2
        val type = idx[ip].toInt() and 0xFF
        val pixels = ByteArray(width * height)
        if (type == 0) {
            System.arraycopy(dat, dp, pixels, 0, width * height)
        } else {
            for (x in 0 until width) {
                for (y in 0 until height) {
                    pixels[y * width + x] = dat[dp++]
                }
            }
        }
        val o = ByteArrayOutputStream()
        o.write(0) // flags: horizontal, no alpha
        o.write(pixels)
        o.write(palette)
        o.write16(maxWidth)
        o.write16(maxHeight)
        o.write(palLen - 1)
        o.write16(offsetX)
        o.write16(offsetY)
        o.write16(width)
        o.write16(height)
        o.write16(1) // sprite count
        return o.toByteArray()
    }

    private fun ByteArrayOutputStream.write16(v: Int) {
        write((v shr 8) and 0xFF)
        write(v and 0xFF)
    }
}
