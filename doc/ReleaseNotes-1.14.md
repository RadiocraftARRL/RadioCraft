# RadioCraft alpha 1.14

Minecraft 1.21.1, NeoForge. Needs Simple Voice Chat and GeckoLib;
[Another Weather Mod](https://github.com/RadiocraftARRL/AnotherWeatherMod) is optional (1.13.0 or later).
Everything below is explained in the in-game ARRL Radiocraft Handbook and on the [wiki](https://radiocraft.bigtimeradio.us/wiki/).

## 1.14.0

1.14 is mostly fixes and performance, plus a few things that make the radio feel more real.

### Changed (read before updating)
- **Antenna wire is used up when you string it**: one wire item for each 16 blocks started, at most 64 blocks per
  span (`antenna_wire_blocks_per_item`, `antenna_wire_max_length`). Taking the wire down gives the items back.
  Creative mode is free.
- **Pile-ups**: two stations talking at once reach a receiver garbled, and neither is copied there. Only a station
  replying alone for half a second makes a verified contact. On FM a clearly stronger station still gets through
  (capture).
- **Blocks matter to signals**: each station looks at the real blocks round it (24 blocks, 48 in the Nether). Planks,
  glass, wool and leaves let signals through; logs take a little, earth, rock and water more, and metal most. Lower
  bands lose less and bend round corners more easily. This replaces the old flat indoor loss and the Nether's VHF
  fade. Far trees and towns no longer block line of sight; only natural ground counts as hills. `/rcdebug rf` shows
  the loss in the direction you look.
- **Charge controller**: the battery slot is gone (it never charged anything). A battery left in one drops on top of
  the block. The panel now shows the wired batteries' charge on four LEDs, the top one blinking while charging.
- Dyed wire is stored differently. Worlds from 1.13 are converted as their chunks load, keeping every wire's
  connections and look.

### New
- **Your own logbook**: each player has a log on the server (4,000 contacts). Verified two-way contacts go in by
  themselves (`auto_log`). FT8, Net Control and the Awards use it, and LOGBOOK opens it as MYLOG.LOG.
- The **Logbook** item (book and quill + orange dye): your log in your hand, with add, edit, delete and Write QSL.
- **QSL cards**: fill one out from LOGBOOK (F5), or write one by hand (paper + ink sac gives 4). A picture can go
  behind the whole card, with an opacity slider. Cards print on empty maps too.
- **Villages on the Air (VOTA)**: villages get a reference number when first visited. Two contacts in a day from one
  activates it. Hunters, `/radiocraft vota`, three advancements, and ADIF SIG/MY_SIG.
- **NVIS**: low horizontal wires on 80m, and 40m by day, cover close range all round (to 600 blocks, `nvis_range`),
  even over hills.
- **Ham culture**: the Buzzer on 4625 kHz AM (80m now tunes to 4.7 MHz), W1AW code practice on 80/40/20/10m four
  times a day, RC-DOS answers 73, 88, CQ, QRZ, QTH, HI and QSL, repeater kerchunks, lids, Old Betsy, the Wouff Hong,
  Straight Key Night, and something on 1 April. New advancements: Numbers Station, Alligator, Certified Lid,
  Straight Key Night.
- The Scanner is now the **Scanner/Printer**. Its screen looks like the block, with an empty map tray; pictures print
  on photo paper, then a map, then plain paper.
- PC68 CB Mobile: a working HI CUT knob, and its panel labels clear of the knobs.

### Fixed
- Yagis and dishes hear best where they point (receive had the ends swapped); dishes aim as placed.
- A closed screen, death or disconnect can no longer leave a mic keyed.
- A block radio's hand mic and the screen PTT pick up only the player talking at full volume; others nearby are about
  30 dB down.
- Handhelds use the volume of the radio that hears them, and work again after leaving the End. Manpack and CB audio
  follow you through a portal. Every radio in the End hears every other one there.
- Breaking a desk charger or radio fax takes it off the power network (placing a radio there crashed).
- Signing a QSL card keeps the contact's date; a long QSO stays one log line; a full log says so.
- FT8 at a shared computer logs for the player working the station, not the computer's owner.
- Setting or resetting a callsign needs op or the single player host (LAN guests could change anyone's).
- Antenna wires draw out to 160 blocks; a far end in an unloaded chunk is no longer loaded.
- Cables: coax keeps to its wall down into a passthrough, strands cross cleanly by the computer, and lone dyed wire
  keeps its colour after rejoining a world.
- Logbook screen, CPS icon, shorter "No radio interface" messages.

### Performance
- Radios no longer mix and encode audio when no player is close enough to hear it.
- Broadcast and commercial stations stopped working out every path every tick (85 ms a tick down to 0.4 ms in tests).
- Dyed wires use 15,408 block states instead of 199,680: about 63 MB less server memory.
- Laying cable in long bundles is about 2.5 times faster.
- The voice thread no longer waits on the server thread every frame.
