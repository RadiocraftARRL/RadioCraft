# RF through blocks (2026-11-20)

Maintainer: VHF line of sight should work better, every band should pass through nearby blocks better or worse by
what they are (planks, glass, stairs fine; metal, logs, rock not), in the Overworld and the Nether. Replaces the
depth-based underground loss and the Nether's flat 64-block VHF fade (both from earlier the same day, never released)
and, wherever a station has a profile, the flat indoor loss.

## As built

- **Classes** (`RfMaterial`): clear, wood (logs), earth, rock, water, metal. From the `radiocraft:rf_*` tags first
  (`rf_transparent`, `rf_wood`, `rf_earth`, `rf_rock`, `rf_metal`; all but the first empty, for datapacks), then
  vanilla's log and leaf tags, then the block's sound (modded machines that clank count as metal). Anything else
  solid is rock. A block that is not a full cube costs its share (a slab half, iron bars a quarter). Barriers,
  structure voids, light blocks, Radiocraft antennas and coax never count.
- **Losses** (server config, per block on 2m): wood 1.5, earth 3, rock 4, water 5 dB; metal 25 dB on every band.
  Other bands lose `sqrt(f / 146 MHz)` of the 2m loss (80m about 0.16, 40m 0.22, 10m 0.44, clamped 0.15 to 1.5).
- **Rays** (`MaterialMath`, `Clutter`): 9 rings of 24 rays (every 15 degrees, -60 to +60) plus straight up and down,
  `terrain_material_range` (24) blocks long, 48 in the Nether. A Amanatides-Woo march adds each block's loss for the
  length inside it; unloaded chunks end a ray.
- **One end of a path** costs the easiest ray plus a bend cost to the path's way: 3 dB per 15 degrees on 2m (scaled
  like the losses), the first 15 degrees free since the rays are that far apart. Capped at 60 dB an end. Line of sight
  uses the straight line's elevation; skip the hop's takeoff angle.
- **Profiles** are per antenna, made on the server thread: a voice-thread miss queues it (8 a tick at most), the server
  thread makes a missing one at once. A handheld's is redone when it is in another block (at most every 0.5 s) or after
  5 s standing; a fixed station's every 30 s; one unused for 60 s is dropped. About 0.3 ms each (GameTest). Ends are
  memoised per 5 degree direction and band.
- **Terrain map**: with materials on, only natural ground (stone, dirt, sand, terracotta, snow, ice, ores, water's
  surface...) is a hill: trees and buildings are left to the rays. The knife-edge leaves the first 24 blocks of each end
  to the rays (it was 8).
- **Leaky feeder**: the coupling's in-sight ray and corner rule became the straight line's material loss on 2m.
- `isIndoors` stays for satellites (open sky) and as the fallback until a station has a profile.

## Not in it

- The middle of a long Nether path (past 48 blocks from both ends) is not looked at: no terrain map there.
- `/bandcalculate` and `/rcdebug terrain` paths use no profiles (no antennas).

## NVIS (built the same day)

Maintainer: 600 blocks, adjustable; 40m none at night as in real life; a manpack whip tilt later (todo).

- `Nvis` (pure) and `NonDirectionalAntennaType#nvisStrength`: HF only, a dimension with sky, while the band's skip
  window starts within `nvis_max_window_start` (200) blocks: 80m day and night, 40m by day. Strength
  `nvis_strength` (0.5) x the antenna's skip efficiency and solar condition x the window's fade x coverage (full to
  three quarters of `nvis_range`, 600, then fading) x both ends' shares, then the terrain factor of a steep skip hop
  (sky view, the blocks round each end looking up). Each path takes the stronger of it and line of sight.
- Shares: horizontal wires (dipole, inverted V, OCF, end-fed, random wire, horizontal loop, improvised) by height over
  natural ground: 0.6 lying on it, 1 from 0.1 to 0.3 wavelength, 0.3 from half a wavelength; vertical loops 0.5, beams
  0.4, verticals and whips 0.1; a handheld receiver a whip's; unknown height counts as ideal.
- On 80m line of sight bends over most hills anyway, so NVIS matters most on 40m by day and behind big terrain.
