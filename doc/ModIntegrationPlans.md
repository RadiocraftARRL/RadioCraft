# Mod integration plans

Plans for working with other mods, kept apart from the feature plans (maintainer, 2026-11-13). Optional: every one is
a soft dependency, and RadioCraft works the same without the other mod.

These are for **1.15, the mod compatibility release** (maintainer, 2026-11-24). 1.14 is only bug fixes, feature fixes
and performance.

## Exposure: scan its photographs (1.15)

[Exposure](https://modrinth.com/mod/exposure) (mortuusars, MIT) adds cameras and photographs. Plan (maintainer,
2026-11-24): an Exposure photograph on the Scanner's glass scans like a filled map, and its `.img` keeps a tag pointing
back at the original so the PICTURE app can show it at full resolution.

**What Exposure has** (researched 2026-11-24 from its `1.21.1` branch, version 1.9.21; re-check before building):
- Maven `https://raw.githubusercontent.com/mortuusars/resources/main/maven/`,
  `io.github.mortuusars.exposure:exposure-1.21.1-neoforge:<version>`. `compileOnly` like the other compat mods, with a
  `-PwithExposure` dev-run switch.
- A photo item (`exposure:photograph`, `exposure:aged_photograph`; `exposure:stacked_photographs` holds a list of them)
  carries an `exposure:photograph_frame` component (`Frame`) with an `ExposureIdentifier`: either a string id or a
  resource-pack texture. No pixels on the item.
- Pixels are server saved data, `data/exposures/<id>.dat` (`ExposureData`: width, height, one palette index per pixel,
  a palette id). 320x320 by default (config, up to 2048). Read with `ExposureServer.exposureRepository().load(id)`;
  colours from `ColorPalettes.get(registryAccess, paletteId).value().byId(index)` (ARGB, index 255 transparent).
- Public classes but no promised API, and the formats changed a lot from 1.8 to 1.9: keep every Exposure class in one
  `compat/exposure/` class behind `ModList.isLoaded("exposure")`, and catch anything it throws (a failed read is a
  failed scan, never a crash).

**Scanning** (`ScannerBlockEntity.isScannable` / `scanImage`):
- Accept photographs, aged photographs and stacked photographs (the top one). Not albums or film.
- Read the pixels on the server, turn them to RGB, then `PhotoImage.downscale` to 128 and `PhotoImage.quantise` to map
  colours, as our own photos are made.
- Black and white is already in the pixels. **Aged** (sepia) is only added when Exposure draws the photo, so add the
  sepia tint ourselves before quantising: the scan should look like what the player sees.
- Can't read: a texture-based photo (it exists only on clients) or a new photo not yet uploaded to the server (Exposure
  waits up to 60 s for it). Both answer a "can't read this photo" error, like an empty glass.

**The `.img` tag:**
- A `.img` stays the 128x128 map picture (16,384 bytes) that every program uses. An Exposure scan adds a short tag
  after it: a marker, a format version and the Exposure id.
- `ComputerFileFormats.isImage` / `checked` accept 16,384 bytes plus a valid tag (and keep the tag when sanitising);
  saving, copying, floppies and the BBS keep it. Programs that only want the picture read the first 16,384 bytes.
- FAX, SSTV, QSL pictures and backgrounds, prints and the satellite mailbox use the 128 picture as now (FAX and SSTV
  are 128 lines, which is realistic). A FAX or SSTV picture received over the air has no tag.
- **PICTURE** shows the original through Exposure's client renderer (`ExposureClient.renderedExposures()` /
  `imageRenderer()`) when the tag is there, Exposure is installed and the photo still exists; otherwise the 128
  picture. Respect Exposure's client setting for hiding other players' photos (`Censor.isAllowedToRender`).
- Later, maybe: printing a tagged `.img` back out as a real Exposure photograph of the original.

**Tests:** a unit test for the tag (read, write, an untagged and a bad file); a GameTest scanning a photo whose
`ExposureData` the test saves itself (only when Exposure is on the GameTest classpath). Viewing in PICTURE goes in
`doc/NeedsTesting.md`.

## Map mods: JourneyMap and Xaero's World Map / Minimap

- **Satellite mapping:** a satellite pass marks the area under it explored in JourneyMap or Xaero's, when present
  (from `doc/SatellitePlan.md`). Commanded from SATTRACK on a pass, like the other satellite commands.
- **APRS map terrain:** the TNC's APRS map (and the other computer maps, which use `AprsMapPainter`) could read the
  player's explored map from these mods for terrain beyond render distance, instead of the terrain atlas.
- **Waypoints:** APRS stations, distress positions and fire alarm boxes as waypoints, when the player asks for them.
- Both mods have public APIs; each integration goes in `compat/` behind a `ModList.isLoaded` check.

## Elsewhere in todo.md

- Backpacks: Traveler's Backpack and Sophisticated Backpacks versions of the manpack.
- Serene Seasons: seasonal propagation, solar output and weather.
- Create: crystals from the mechanical press; PonderLib scenes.
- Another Weather Mod: ball lightning.
