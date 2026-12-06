# Old cache format (2004 to May 2006, builds 243-377)

Notes on the old RuneScape 2 cache layout as this fork reads it, and how the data is fed into the exporter's existing loaders. The code is in `src/main/kotlin/cache/legacy/`. Everything here was checked against real archived caches, but it is a working description, not an official specification.

## Files
A cache is a folder `cache/` containing `main_file_cache.dat` and `main_file_cache.idx0` to `idx4`. (Builds from late May 2006 onward use `main_file_cache.dat2` and many more indexes; they are not supported.)

- **`main_file_cache.dat`** is a sequence of 520-byte sectors. Each has an 8-byte header (file id: 2 bytes, part number: 2, next sector: 3, index id plus 1: 1 byte) followed by 512 bytes of data.
- **`idxN`** has one 6-byte entry per file: size (3 bytes) and first sector (3 bytes). The file id is the entry's position.

What each index holds (as used by this fork):

| Index | Contents |
|---|---|
| 0 | `.jag` archives: archive 2 = `config.jag`, archive 5 = `versionlist.jag`, archive 6 = `textures.jag` |
| 1 | Models, one per file id (gzip) |
| 4 | Map and land files, one per file id (gzip) |

## Jag archives
A `.jag` file starts with a 3-byte unpacked size and a 3-byte packed size. If they differ, the whole archive body is bzip2-compressed (the `BZh1` header is missing and has to be added). The body is a file count (2 bytes), then a 10-byte table entry per file (name hash 4, unpacked size 3, packed size 3), then all file data in table order. If the whole archive was not compressed, each file may be compressed on its own with the same rule.

File names are hashed: uppercase the name, then `h = h * 61 + (char - 32)` with 32-bit wraparound (for example `loc.dat`).

## Maps
`versionlist.jag` contains `map_index`: 7-byte entries of region id (2 bytes, `x << 8 | y`), map file id (2), land file id (2) and a flag byte (0 or 1, not used here). The map and land file ids are file ids in index 4.

- **Map file (terrain):** per tile, a list of opcodes: 0 = end, 1 = height byte (also ends the tile), 2-49 = overlay (id as an unsigned byte, shape and rotation in the opcode; ids above 127 occur from about build 350), 50-81 = tile settings, 82 and up = underlay (id = opcode minus 81).
- **Land file (objects):** object id as a smart-encoded delta, then position deltas (smart), each followed by one byte holding object type and orientation.

## Config data (`config.jag`)
- **`loc.idx` / `loc.dat`** hold object definitions. `loc.idx` has the count (2 bytes) then a 2-byte size per object; `loc.dat` is the records back to back, starting at byte 2. Records are opcode streams (models, name, size, flags, recolours, offsets, and so on). Names and actions end with a newline byte, not a zero.
- **`flo.dat`** holds floor definitions, used for both underlays and overlays: count (2 bytes), then records with opcodes 1 = RGB colour, 2 = texture id (byte), 3 = no payload, 5 = do not hide the underlay (no payload), 6 = name, 7 = secondary colour.

## Models
Gzip-compressed model and map files in index 1 and 4 end with 2 extra bytes (a version number) after the gzip data; they are ignored.

Models are standard old-style models: an 18-byte footer (vertex count, face count, texture-triangle count, flags, and data lengths). Faces can be textured, and in that case the face's colour field holds the **texture id** instead of an HSL colour.

## Textures
`textures.jag` contains `index.dat` and `0.dat` to `49.dat` (50 textures). Each is an indexed-colour sprite (usually 128x128) with a palette; palette index 0 is transparent.

## How it is fed to the exporter
The exporter's loaders already know the modern opcode encodings. Instead of writing new loaders, `LegacyCacheSource` rewrites old data into the modern encodings:
- **Objects (`translateLoc`)** become modern opcode streams; these opcodes are dropped: 3 (description), 25 and 27 (flags), 35-38 (extra actions) and 60 (map function icon). Names and actions are re-terminated with a zero byte. An unknown opcode stops that object with a warning.
- **Floors** are rewritten as separate underlay and overlay definitions. Underlays keep only the RGB colour; the texture, hide flag and secondary colour go to overlays only.
- **Textures** are converted to modern sprite archives plus texture definitions (`LegacyTextures.kt`). Each `N.dat` starts with a 2-byte offset into `index.dat`; its pixel-order byte is 0 = row by row, 1 = column by column. Black palette entries become (0, 0, 1) so they do not turn transparent.
- The loaders check `CacheSource.legacy` for the few differences that matter, such as the lighting contrast scale (5 for old caches instead of 25) and overlay ids, which are always one byte in old caches (now read as unsigned for every cache that uses byte ids; this is a shared fix).

## Quirks worth knowing
- **Recolours also hit textures.** An object's recolour list (find -> replace values) is applied to both colours and texture ids in old models, because textured faces store the texture id in the colour field. The translator mirrors pairs where both values are below 64 as retextures (opcode 41) so doors and similar objects get the right texture. This is legacy-only code.
- **Mirrored models** are requested with `id + 65536`; the model id is masked back to 16 bits.
- **Missing files.** Some archived caches have a small share of their files missing, so a region may have terrain but no objects.
- **Builds 243 to 377 share this layout.** Format scans of builds 298, 330, 350 and 377 (done during development; only 350 and 377 were re-checked later) found the same object, floor, model and map formats as 243, 289 and 317.
