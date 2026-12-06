# How AI was used in this fork

This document records what was written by an AI model, what was not, and how the result was checked. The git history does not show it (commits carry no AI trailers), so this file is the record.

## Who wrote what

**Original exporter (not AI):** the exporter, renderer, glTF export and most of the code come from [ConnorDY/OSRS-Environment-Exporter](https://github.com/ConnorDY/OSRS-Environment-Exporter) and its contributors. This fork starts from upstream `main` after the 2.4.2 release.

**Largely written by Claude (Anthropic), under my direction:**
- the cache source layer (`src/main/kotlin/cache/CacheSource.kt`) and the changes to the loaders so they read through it
- the old-cache reader and translators (`src/main/kotlin/cache/legacy/LegacyCacheSource.kt`, `LegacyTextures.kt`)
- the cache chooser changes (it now lists and downloads only old 2004-2006 caches from OpenRS2; modern caches can only be opened by path), the Change Cache button and cache label, the location-search filter, the update checker fixes, and the About dialog text
- the README, CHANGELOG, third-party notices and these docs (I edited and approved them)
- the fixes to shared upstream code: texture orientation for faces that use their own corners, unsigned byte overlay ids, and a guard for empty texture lists
- door recolour handling (legacy-only code)
- project setup: the rename and versioning (`settings.gradle.kts`, run scripts, `package-release`, the CI workflow), LWJGL 3.3.6 and the jsoup removal, `CliExporter`, issue templates, the default start region (Lumbridge) and the download timeouts

**Mine:** the idea and scope, the project name, which years and builds to support, the UI decisions (what the buttons say and where they go), the publishing choices, and running the app to see whether things looked right.

## How it was checked
- **Real caches, not guesses.** The format decoders were checked against actual archived caches from the [OpenRS2 Archive](https://archive.openrs2.org/): object and floor data had to consume every record to its exact size, model footers had to decode to the file length, map files had to parse to their end, and so on.
- **Exports across builds.** Varrock and Falador were exported from one cache of each of 49 builds (243 to 377) with no errors (missing-file warnings aside). Builds 243, 289, 317 and 367 were also inspected visually.
- **Separate AI reviews.** A second Claude model was asked, several times, to look for bugs and mistakes in the format handling, textures, UI changes and release setup. Several real bugs were found and fixed this way; the git history is squashed, so the fixes can't be traced commit by commit (missing mirrored models, wrong door textures, upside-down textures, a stale-cache launch bug, unsafe download handling).
- **Existing tests.** The upstream test suite (two `ParamsManager` tests) still passes. It does not cover cache loading.

## What was not done
- I have not read all of the code line by line.
- No new automated tests were added for the old-cache code.
- Modern OSRS caches were not tested after the changes.
- Only four builds were checked by eye, and only a few areas.
- Format knowledge comes from inspecting the caches and from general public knowledge of how these old formats work. It was not copied from other projects, but I can't prove that for AI-written code, so please report anything that looks familiar.

If you find a bug or something that looks wrong, please open an [issue](https://github.com/ShaanOSRS/Legacy-RS2-Environment-Exporter/issues). Including the cache build, the region and a screenshot helps a lot.
