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

## Create: Cosmonautics: build and launch satellites (feasibility, 2026-11-24)

Players asked to build satellites and launch them, to a geostationary spot or an orbit. This would be the one exception
to "satellites come by contract only" (`doc/SatellitePlan.md`, 2026-11-13): contracts stay, and a launch is a second
way up when [Create: Cosmonautics](https://modrinth.com/mod/create-cosmonatics) is installed and enabled. Design ideas
below, not final.

**What Cosmonautics has** (researched 2026-11-24 from its GitHub main, 1.4.0.rc1 / Modrinth 26.08.307 beta; re-check):
- Mod id `rocketnautics`, GPL-3.0 (same as RadioCraft), NeoForge 1.21.1 only. No Maven: `maven.modrinth` or Curse
  Maven. Needs Create 6.0.11, Create Aeronautics 1.2.1 and Sable 2.0.3+. Young (first release 2026-06) and beta; its
  own notes warn old builds break.
- Rockets are Sable sub-levels (real blocks and block entities, as on an airship; RadioCraft already handles these
  through `compat/sable/Sublevels`). Above Y=20,000 in the overworld a ship and the players near it move into one
  `rocketnautics:deep_space` dimension (there is also `rocketnautics:moon`).
- **Real orbits:** each ship in space is a `DeepSpaceInstance` (saved data, its own patch of chunks in deep_space) with
  a position and velocity propagated every tick (Orekit) around a body. It keeps moving with nobody near, but its
  chunks unload (no force-loading). Thrust changes the orbit; an orbit that comes low enough re-enters. The overworld
  turns once a Minecraft day (1,200 s), so a geostationary orbit is physically there (a 1,200 s circular equatorial
  orbit) but there is no geostationary slot as such.
- Planets are cubes whose six faces map onto the overworld; their code converts between overworld and orbital
  positions (`DeepSpaceHelper.localPositionToGlobalPositionAndRotation` and back, `getInstanceForPos`).
- No events and no stable API: public classes only (`DeepSpaceHelper.isDeepSpace(level)`,
  `DeepSpaceData.getInstance(server)`). Its own Sputnik flight computer passes numbers between satellites by channel
  (no range or delay) and has an unfinished "radio" class nothing uses; no RF.

- **No orbit decay:** in deep space an orbit is pure two-body Kepler (point gravity, `DeepSpacePosition.propagate`);
  drag only acts inside a planet's atmosphere dimension. A satellite stays up forever unless thrust lowers it into
  re-entry. Being analytic, an orbit can also be asked where it will be at any future time (for SATTRACK passes).

**Maintainer's design (2026-11-24, ideas, not final):**
- A server config option, **Use Create: Cosmonautics for satellites**, off by default. It does nothing unless
  Cosmonautics (and so Create Aeronautics and Sable) is installed. Off or missing: satellites work exactly as now
  (contracts). On: satellites are built and launched. To decide: whether contracts are still sold then.
- A satellite is built from **component blocks**, all on the same ship (same Sable sub-level); no coax or wires, it all
  just works together:
  - **Satellite telemetry** block: the beacon and telemetry every satellite sends (its ID, battery, temperature...).
    Probably also what makes the ship a satellite at all.
  - **Satellite radio**: the payload, set to whichever mode the owner picks (repeater, APRS digipeater, mailbox, SSTV).
  - A **weather imager** needs a **radar module** and a **camera module** as well.
  - **Satellite battery**: high density, low power. Power from solar panels, so eclipses matter as now.
  - New blocks need art: add them to `doc/ModelDesignBounty.md`.
- Open: is any spacecraft with a telemetry block a satellite, crew and all (a crewed station would then be an ISS-like
  satellite), or should a satellite be uncrewed? Maintainer is unsure whether satellites and spacecraft should differ.
- **Ageing instead of decay** (as Cosmonautics orbits never decay): a launched satellite ages, much more slowly than
  our 90-day decay. With age come chances of a component failing and its power falling off (solar efficiency, battery
  capacity). It burns up only if its orbit is really brought down into re-entry.

**How it could be built** (our satellites are saved records whose position is arithmetic, so a launched one does not
need its blocks kept loaded):
- **Reaching orbit:** while a telemetry block is in deep_space on an instance whose orbit does not come back down
  (lowest point above the transfer height), it registers a satellite tied to that instance id, with what its
  components can do. The record keeps working while the ship is unloaded; when the ship loads again (someone visits)
  the components are read afresh, so adding a camera or swapping the battery takes effect. Breaking the telemetry
  block or the ship coming apart ends it; re-entry ends it with our usual burnout streak.
- **Where it is:** every few seconds read the instance's position and turn it into the overworld point under it; that
  drives coverage, passes and the sky dot instead of our made-up orbit. Close to a 1,200 s period with low inclination
  and eccentricity it counts as **geostationary** (stays put, half the delay, as now). Maybe coverage grows with
  height. SATTRACK's passes come from propagating a copy of the orbit ahead.
- **In space** (`isDeepSpace`): radios there reach satellites with **no transit delay**. Possibly also ground to space
  contacts, ISS style: a radio in deep space counts as above the point under its instance, heard in that coverage.
- Everything in `compat/cosmonautics/` behind `ModList.isLoaded("rocketnautics")` and the config option, every call
  guarded, a `-PwithCosmonautics` dev-run switch (it pulls in Create, Aeronautics and Sable).

**Risks:** beta with no API, so updates may break us (pin a tested version, fail soft); three heavy required mods
(dev runs and GameTests need all of them; Create and Sable we already set up); 1.21.1 only for now, which matters for
the Minecraft 26 port (`doc/PortingReview-MC26.md`); the cube-planet mapping to overworld X/Z must be checked in game;
and a sub-level's block entities only tick while loaded, which is why the satellite itself lives in our record.

**Verdict:** feasible, a medium-large job (bigger than Exposure). First step: a small in-game prototype that reads a
launched ship's instance from deep_space and prints the overworld point under it and its period, before building any
of the above.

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
