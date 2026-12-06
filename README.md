# Legacy RS2 Environment Exporter

Export RuneScape 2 maps from 2004 to 2006 (game builds 243 to 377) to glTF files you can import into Blender.

![Screenshot of the application showing Varrock from the June 2004 cache (build 243)](./docs/screenshot.webp)

This is a fork of [ConnorDY/OSRS-Environment-Exporter](https://github.com/ConnorDY/OSRS-Environment-Exporter) that reads the old cache format used before late May 2006 (`main_file_cache.dat`, `idx0` to `idx4`, `.jag` archives). For modern Old School RuneScape caches, use the original project.

## Requirements
- Java 19 or newer (tested on Java 21). Check with `java --version`.
- Internet access to download a cache, or a copy of an old cache you already have. No game caches are included.

## Quick start
1. Download the zip from [Releases](https://github.com/ShaanOSRS/Legacy-RS2-Environment-Exporter/releases) and unzip it.
2. Windows: double-click `run.bat`. macOS/Linux: run `chmod +x run`, then `./run`.
3. Pick a cache from the list and click **Download** (from the [OpenRS2 Archive](https://archive.openrs2.org/), saved in `caches/`), or **Browse** to a folder that contains `cache/main_file_cache.dat`. Then click **Launch**.
4. Open **World > Location Search** and choose a place (only places that exist in that cache are listed), then click **Export**.
5. The files are written to `output/<timestamp>/`: `scene.gltf`, `data.bin` and a `Textures` folder. Keep them together.
6. In Blender, choose **File > Import > glTF 2.0** and select `scene.gltf`. The default scale is 1:128, so one game tile is one Blender unit. You can change it under **Edit > Preferences > Export scale**.

**Change Cache** in the toolbar switches to another cache; the program restarts.

For a general walkthrough, see TheSkulled's [tutorial video for the original exporter](https://www.youtube.com/watch?v=NhqLDY9QH7k). The cache chooser is different in this fork.

## What has been tested
- Varrock and Falador exported without errors from one cache of each of 49 builds. Builds 243, 289, 317 and 367 were checked by eye; other builds and areas were not.
- Some caches are missing a small share of their files, so a few regions may load without objects or show gaps.
- Not supported: builds from late May 2006 onward use a newer file format. Modern OSRS caches are untested in this fork.

## Known limitations
- Translucent faces, a few solid-blue placeholder textures (as stored in the cache) and floor texture orientation may differ from the original game.
- Location names come from the modern OSRS list; some differ or did not exist in 2004 to 2006.

## Development note
The old-cache support was largely written by Anthropic's Claude under my direction. I chose the scope and design and tested the results, but haven't read all of the code myself.

Bug reports are welcome in the [issue tracker](https://github.com/ShaanOSRS/Legacy-RS2-Environment-Exporter/issues).

## Legal
Not affiliated with or endorsed by Jagex Ltd. RuneScape and Old School RuneScape are trademarks of Jagex Ltd.
All game assets belong to Jagex. No caches are distributed with this project; they are downloaded at runtime from the OpenRS2 Archive.
Licensed under GPL-3.0, like upstream. This is a modified version of ConnorDY's OSRS-Environment-Exporter (forked from upstream `main` at commit 61d461d, 31 commits after the 2.4.2 release), modified by ShaanOSRS in 2026; the changes are listed in `CHANGELOG.md` and the git history. See `THIRD_PARTY_NOTICES.md`.

## Troubleshooting

If the application does not run, make sure you have JDK 19 or newer installed.

OpenJDK can be downloaded [here](https://learn.microsoft.com/en-us/java/openjdk/download).

To check which version of Java you have installed, open Command Prompt (or a terminal window if you're on Linux or macOS) and run the following command:
```bash
java --version
```

Other common problems:
- The model is tiny or huge in Blender: change **Edit > Preferences > Export scale** and export again.
- Textures are missing in Blender: keep the `Textures` folder next to `scene.gltf`.
- Settings are stored in `config.properties` in the program folder.

## Configuration

| Config                     | Type      | Default Value    | Description                                                                                                                                                                                                  |
|----------------------------|-----------|------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `alpha-mode`               | `Enum`    | `ORDERED_DITHER` | The type of alpha blending to use. One of `BLEND`, `CLIP`, `HASH`, `ORDERED_DITHER`, `HEX_DOTS`, `IGNORE`.                                                                                                   |
| `anti-aliasing`            | `Enum`    | `MSAA_16`        | The multisampling depth to use. One of `DISABLED`, `MSAA_2`, `MSAA_4`, `MSAA_8`, `MSAA_16`.                                                                                                                  |
| `check-for-updates`        | `Boolean` | `true`           | If enabled, will check for newer versions of the application after the cache chooser screen.                                                                                                                 |
| `debug`                    | `Boolean` | `false`          | If enabled, the cache chooser will load the most recently used cache automatically, and a small suite of debug options will be accessible from the toolbar.                                                  |
| `fov`                      | `Double`  | `90.0`           | The field of view to use for the camera, in degrees, relative to the width of the viewport.                                                                                                                  |
| `fps-cap`                  | `Int`     | `60`             | Caps the frame rate (FPS). Set to off for no cap.                                                                                                                                                              |
| `initial-radius`           | `Int`     | `1`              | The initial radius to load.                                                                                                                                                                                  |
| `initial-region-id`        | `Int`     | `12850`          | The initial region to load.                                                                                                                                                                                  |
| `last-cache-dir`           | `String`  | Empty            | The last cache that was used.                                                                                                                                                                                |
| `last-checked-for-updates` | `Long`    | `0`              | The last time an update check was performed, in unix timestamp format. Used to limit the number of requests made to GitHub's servers.                                                                        |
| `mouse-warping`            | `Boolean` | Varies           | If enabled, the mouse will warp from one edge to the other if it leaves the window while the camera is being dragged. Disabled by default on MacOS due to permissions requirements, enabled everywhere else. |
| `power-saving-mode`        | `Boolean` | `false`          | If enabled, will attempt to keep the idle frame rate as low as possible without impacting usability.                                                                                                         |
| `priority-renderer`        | `Enum`    | Varies           | The face-sorting renderer to use. May not actually sort faces. One of `GLSL`, `CPU_NAIVE`. Set to `CPU_NAIVE` on MacOS due to missing compute shader support, and `GLSL` everywhere else.                    |
| `sample-shading`           | `Boolean` | `false`          | If enabled, tells OpenGL to shade sub-samples in MSAA (OpenGL 4.0+).                                                                                                                                         |
| `scale-mode`               | `Enum`    | `SCALE_1TO128`   | The scaling mode to use. One of `SCALE_1TO1`, `SCALE_1TO100`, `SCALE_1TO128`. `SCALE_1TO128` means 1 game tile per Blender unit. See also `--scale`.                                                                                                             |

## Development

### Build

```bash
./gradlew build
```

### Run

```bash
./run
```

### Lint

```bash
./gradlew ktlintCheck # check linting
```

```bash
./gradlew ktlintFormat # apply automated linting fixes
```

## Credits

This project is a fork of [ConnorDY/OSRS-Environment-Exporter](https://github.com/ConnorDY/OSRS-Environment-Exporter) by [@ConnorDY](https://github.com/ConnorDY) and its [contributors](https://github.com/ConnorDY/OSRS-Environment-Exporter/graphs/contributors). Most of the exporter, the renderer and the glTF export are their work.

Based on [@tpetrychyn](https://github.com/tpetrychyn)'s [OSRS Map Editor](https://github.com/tpetrychyn/osrs-map-editor).

Using changes from [@partyvaper](https://github.com/partyvaper)'s [fork](https://github.com/partyvaper/osrs-map-editor).

Original idea by [Trillion](https://twitter.com/TrillionStudios).

Uses code from [RuneLite](https://runelite.net/) (BSD 2-Clause) and [Kyle Fricilone's OpenRS](https://github.com/kfricilone/OpenRS) (MIT).

Old caches come from the [OpenRS2 Archive](https://archive.openrs2.org/).

