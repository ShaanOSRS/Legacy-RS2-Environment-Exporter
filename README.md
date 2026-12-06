# Legacy RS2 Environment Exporter

Tool for exporting 2004 to 2006 RuneScape 2 maps from legacy caches so that they can be used in 3D modeling programs like Blender.

![Screenshot of the application showing Varrock from the June 2004 cache (build 243)](./docs/screenshot.webp)

## 2004 to May 2006 RuneScape cache support (fork)

This is a fork of [ConnorDY/OSRS-Environment-Exporter](https://github.com/ConnorDY/OSRS-Environment-Exporter)
that focuses on pre-JS5 RuneScape 2 caches (`main_file_cache.dat` + `idx0-4`, `.jag` archives), such as
those from June 2004 to May 2006.

**Supported:** old-format caches from the [OpenRS2 Archive](https://archive.openrs2.org/), builds 243 to 377. The download list offers the complete ones (about 60 caches). In testing, Varrock and Falador exported without errors from one cache of every build I tried (49 builds in that range), but only a handful of builds (243, 289, 317, 367) were inspected by eye, and other areas have not been checked. Some caches are missing a small share of their files, so a few regions may load without objects or show gaps. Builds from late May 2006 onward use a newer file format and are not supported.
This fork is built for those old caches. Modern OSRS caches are not offered in the download list and are untested here; use the original project for them.

### Usage
1. Install Java 19 or newer (tested on Java 21).
2. Run `run.bat` (Windows) or `./run` (macOS/Linux).
3. Pick a cache from the "2004 to May 2006 caches available from OpenRS2" list and click Download, or Browse to a folder that contains `cache/main_file_cache.dat`. Then Launch.
4. Use World > Location Search (only places that exist in that cache are listed), then Export.
   Use **Change Cache** in the toolbar to switch caches (this restarts the program).

### Known limitations
- Translucent faces may render or export incorrectly.
- A few textures are solid blue placeholders in the original cache data.
- Floor texture orientation may differ from the original client.
- Location names come from the modern list; some differ or did not exist in 2004-2006.

### Development note
The old-cache support in this fork was developed with the help of AI coding tools (Anthropic's Claude), with the author directing the work, reviewing and testing the results. Bug reports are welcome.

### Legal
Not affiliated with or endorsed by Jagex Ltd. RuneScape and Old School RuneScape are trademarks of Jagex Ltd.
All game assets belong to Jagex. No caches are distributed with this project; they are downloaded at runtime from the OpenRS2 Archive.
Licensed under GPL-3.0, like upstream. This is a modified version of OSRS-Environment-Exporter 2.4.2, modified by ShaanOSRS in 2026; the changes are listed in `CHANGELOG.md` and the git history. See `THIRD_PARTY_NOTICES.md`.

## Downloading

Please visit the Releases page of this repository (or the [original project](https://github.com/ConnorDY/OSRS-Environment-Exporter/releases) for modern-cache builds) to download the application.

We recommend using the latest release unless you are having problems with it.

## How to use

If you're on Windows, double click `run.bat` to launch the application.

If you're on macOS or Linux, open a terminal window, change directory to where you extracted the application, then execute the following command: `./run`.

[TheSkulled](https://www.youtube.com/channel/UC3NPPMYWrCH4oCFeKRf9Ltw) made a lovely [tutorial video for the original exporter](https://www.youtube.com/watch?v=NhqLDY9QH7k) for the exporter. Give it a watch! 👀

## Troubleshooting

If the application does not run, make sure you have JDK 19 or newer installed.

OpenJDK can be downloaded [here](https://learn.microsoft.com/en-us/java/openjdk/download).

To check which version of Java you have installed, open Command Prompt (or a terminal window if you're on Linux or macOS) and run the following command:
```bash
java --version
```

## Configuration

| Config                     | Type      | Default Value    | Description                                                                                                                                                                                                  |
|----------------------------|-----------|------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `alpha-mode`               | `Enum`    | `ORDERED_DITHER` | The type of alpha blending to use. One of `BLEND`, `CLIP`, `HASH`, `ORDERED_DITHER`, `HEX_DOTS`, `IGNORE`.                                                                                                   |
| `anti-aliasing`            | `Enum`    | `MSAA_16`        | The multisampling depth to use. One of `DISABLED`, `MSAA_2`, `MSAA_4`, `MSAA_8`, `MSAA_16`.                                                                                                                  |
| `check-for-updates`        | `Boolean` | `true`           | If enabled, will check for newer versions of the application after the cache chooser screen.                                                                                                                 |
| `debug`                    | `Boolean` | `false`          | If enabled, the cache chooser will load the most recently used cache automatically, and a small suite of debug options will be accessible from the toolbar.                                                  |
| `fov`                      | `Double`  | `90.0`           | The field of view to use for the camera, in degrees, relative to the width of the viewport.                                                                                                                  |
| `fps-cap`                  | `Int`     | `0`              | Caps the frame rate (FPS) to the provided value. A value of `0` means no cap.                                                                                                                                |
| `initial-radius`           | `Int`     | `1`              | The initial radius to load.                                                                                                                                                                                  |
| `initial-region-id`        | `Int`     | `12850`          | The initial region to load.                                                                                                                                                                                  |
| `last-cache-dir`           | `String`  | Empty            | The last cache that was used.                                                                                                                                                                                |
| `last-checked-for-updates` | `Long`    | `0`              | The last time an update check was performed, in unix timestamp format. Used to limit the number of requests made to GitHub's servers.                                                                        |
| `mouse-warping`            | `Boolean` | Varies           | If enabled, the mouse will warp from one edge to the other if it leaves the window while the camera is being dragged. Disabled by default on MacOS due to permissions requirements, enabled everywhere else. |
| `power-saving-mode`        | `Boolean` | `false`          | If enabled, will attempt to keep the idle frame rate as low as possible without impacting usability.                                                                                                         |
| `priority-renderer`        | `Enum`    | Varies           | The face-sorting renderer to use. May not actually sort faces. One of `GLSL`, `CPU_NAIVE`. Set to `CPU_NAIVE` on MacOS due to missing compute shader support, and `GLSL` everywhere else.                    |
| `sample-shading`           | `Boolean` | `false`          | If enabled, tells OpenGL to shade sub-samples in MSAA (OpenGL 4.0+).                                                                                                                                         |
| `scale-mode`               | `Enum`    | `SCALE_1TO128`   | The scaling mode to use. One of `SCALE_1TO1`, `SCALE1TO100`, `SCALE_1TO128`. See also `--scale`.                                                                                                             |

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

