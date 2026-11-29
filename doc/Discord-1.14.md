**RadioCraft 1.14.0 is out!** Mostly fixes and performance, plus a few things that make the radio feel more real. Works with **Another Weather Mod 1.13.0** (no new AWM this time).
## :warning: BREAKING CHANGES
- **Antenna wire gets used up**: 1 wire per 16 blocks strung, 64 blocks max per span. You get it back when you take the wire down.
- **Pile-ups**: two stations talking at once garble each other at a receiver and neither counts as a contact. Reply alone for half a second. On FM the much stronger station still wins.
- **Blocks block signals now**: planks, glass, wool and leaves are fine; logs a little, dirt, stone and water more, metal most. Lower bands get through and round corners better. Far trees and towns no longer block line of sight. <https://radiocraft.bigtimeradio.us/wiki/propagation.html#materials>
- **Charge controller** lost its battery slot (it never charged anything). A battery left in it drops on top.
## Your logbook
- Every player has their own log on the server. Verified contacts go in by themselves.
- New **Logbook** item (book and quill + orange dye) to read and edit it, and write QSLs from it.
- Fill out a QSL card from LOGBOOK (F5), or write one by hand (paper + ink sac). Put a picture behind the card.
- **Villages on the Air**: each village gets a reference. 2 contacts in a day activates it. <https://radiocraft.bigtimeradio.us/wiki/getting_started.html#vota>
## Also new
- **NVIS**: low wire antennas on 80m (and 40m by day) cover close range all round, even over hills.
- **Ham culture**: the Buzzer on 4625 kHz, W1AW code practice, RC-DOS answers 73/88/QRZ, repeater kerchunks, lids, Old Betsy, the Wouff Hong, and new advancements. <https://radiocraft.bigtimeradio.us/wiki/propagation.html#distant_stations>
- The Scanner is now the **Scanner/Printer**, with an empty map tray.
- PC68 CB: working HI CUT knob.
## Fixed
- Yagis and dishes hear best where they point (it was backwards).
- No more stuck-open mics after closing a screen, dying or disconnecting.
- Block radio hand mic and screen PTT: only the talker at full volume, others nearby much quieter.
- Handhelds after the End, manpack and CB audio through portals, radios in the End.
- QSL dates, long QSOs, FT8 logging at a shared computer, callsign changes by LAN guests, a desk charger crash.
- Cleaner cables by passthroughs and computers; lone dyed wire keeps its colour after rejoining.
## Performance
- Radios skip audio work when nobody is close enough to hear.
- Broadcast stations stopped recalculating every path every tick.
- About 63 MB less server memory from dyed wire.
- Faster cable bundles and a lighter voice thread.
## Downloads
### [RadioCraft 1.14.0:java:](https://github.com/RadiocraftARRL/RadioCraft/releases/tag/1.14.0) (also on Modrinth)
### [Another Weather Mod (AWM) 1.13.0:java:](https://github.com/RadiocraftARRL/AnotherWeatherMod/releases/tag/1.13.0) (unchanged)
