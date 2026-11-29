# Needs Testing

What passes the automated tests but still needs a person in `runClient` (rendering, GUIs, audio, feel). One entry per
feature: try it in play and pass it or say what is wrong. The words in brackets are what to look at; no need to test
every case. Add an entry here when a change cannot be checked by `test` / `runGameTestServer`.

Work through it with `python tools/needs_testing.py`: `- [ ]` not tested, `- [x]` passed, `- [!]` needs work, with
`Note (date): ...` comments and `![caption](testing_shots/...)` screenshots indented under the item. Whoever picks up a
`[!]` item fixes it (or moves it to [todo.md](../todo.md)) and sets it back to `[ ]`. Passed items can be deleted (git
keeps the history).

## HF radios

- [ ] Radio horizon (2026-11-18): a 2m station on a hilltop or tall tower reaches well past 500 blocks to another high one; two handhelds on flat ground reach about half as far as two masts; /rcdebug terrain shows the "radio horizon" factor
- [ ] Multi-hop skip (2026-11-18): on 20m by day with good weather, a station 9,000-14,000 blocks away is heard faintly (two hops); PREDICT shows 20m open to it; in average weather 10m does not hop
- [ ] Skip takeoff (2026-11-18): a station in a deep valley loses long 10m/20m hops towards the valley walls but still works 80m nearby (steep hops)
- [x] Test the new HF panels: 10m, 20m, 40m, 80m, all-band (knobs, dial, mode keys, S/PO/SWR meter, AGC, 10X, QUICK, gain and mic gain)
- [x] Test the all-band radio (band knob 3-144, FM on 2m, MEMORY and VFO/MEM, lamps, power button)
- [x] Test the premium HF rigs: the Swan, TS-520R, RC-K2, RTX-100 (models, frequency on the block, panels, RIT, NB, RF gain; the Swan's dial window)
- [ ] Test the QRP radios' home-built panel (tuning knob and skirt, band-edge lamps, OFF/RECEIVE/TRANSMIT, KEY, toggles; the outline now fits the case, 2026-11-15)
  - Note (2026-11-17): the knob stops at the band edge but tuning carries on out of band; that is fine, but the knob should keep turning with it
  - Note (2026-11-18): fixed, the knob and skirt are no longer clamped to the band; tune past an edge and check they keep turning
- [x] Test the HF receiver and plain/Cheap radios (old panels still open, squelch knob)
- [x] Test squelch on every radio (opens on the S-meter reading, tails, hiss at or under band noise)
- [ ] Test CW (sidetone, no static while keying, Space/PTT keying, Left Alt, `cw_keying = CHAT_MORSE`)
- [ ] Test off-frequency signals (SSB 1-10 kHz off pitch/Donald Duck, FM off-frequency, splatter)
- [ ] Test crystal qualities (Premium/Cheap names and panels, raw crystal textures, Cheap drift by ear, sand drops)
- [ ] Test blown radios (bad SWR blows it, Cheap ones sometimes explode, mining gives the parts back)
- [x] Test out-of-band tuning and the MARS mod (OOB on HF/VHF/manpack, MARS recipe hidden, contraband tooltip, splatter)
- [x] Test the radio screen readouts on the block (frequency, S-meter, mode, TX within 8 blocks)
- [ ] Test radios on ceilings (hangs right way up, wires join)
- [x] Test scroll tuning (sneak + wheel while looking at a radio)
- [x] Test the hand mic on a cord (sneak + use, talk, snaps past 5 blocks, click sounds)
- [ ] Test the desk microphone (hold to talk, sneak to lock, level by distance, data-wired desk mic)
- [x] Test the HF manpack (wear it chest/Curios, panel, J key, handset, CW)
  - Note (2026-10-27): shift right click doesnt open ui while on curios backpack slot.
  - Note (2026-10-27): by design the key (J, Open Worn Manpack) opens a worn pack and sneak + right click with it in hand wears it. Added the same evening: sneak + right click on nothing with an empty hand while wearing it (chest or Curios) opens the panel too. In hand, a plain right click opens it; if that does nothing in creative, say so, I could not reproduce it from the code.

## VHF radios and handhelds

- [x] Test the VHF base station (panel, offset, tone, squelch, TX/RX lamps, STEP knob, 2m display)
- [ ] Test VHF base station memory channels (MW, V/M, store with offset/tone/step, survives break and relog)
- [x] Test the VHF handheld (LCD, memories and names, TXT/RXT tones, OFFSET and STEP pages, no receive while transmitting, held and inventory model, battery pack drawing)
- [ ] Test the handheld APRS module (menu, beacon settings, stations list, messages, mute)
- [x] Test handheld DTMF (# page, send codes, resend)
- [x] Test the handheld on the belt (Curios belt slot, plays what it hears, drains its battery)
- [x] Test the VHF receiver scanner (block, panel, eight channels, scan, SET/TUNE, volume/cell, whip, old saves load)
- [x] Test the desk charger (handheld in the cradle as its 3D model, charges, power wire joins, sneak-use to dock)
- [x] Test alkaline cells in the handheld and CB portable (swap either way, flat one comes back)
- [x] Test the handheld direction finder (set frequency, beeps toward the station, lamp on top)
- [ ] Hot mic (2026-11-21): hold the on-screen PTT on a radio screen, then have the radio broken, die, or disconnect: voice chat stops sending at once and the next server starts with PTT up (radio screens, VHF/marine handheld screens, HF/QRP panels)
- [ ] Belt radio PTT (2026-11-21): hold B and get kicked or have the server stop: no crash on the way out
- [ ] Handhelds after the End (2026-11-21): leave the End through the exit portal with a VHF handheld, then talk and listen: it works without a relog; a manpack and a CB portable still play after a Nether portal
- [ ] The End (2026-11-21): two radios anywhere in the End hear each other full strength whatever the distance (handhelds and block radios); nothing crosses to or from the Overworld
- [ ] Pile-ups (2026-11-21): one player calls CQ, two or three answer at the same time: no contact is logged for any of them; the CQ station answers one, that one replies alone for a second or more, and only that contact is logged (Logbook item, LOGBOOK). On FM a much stronger station still gets through

## CB radios

- [x] Test the CB mobiles 5875 and PC68 (panels, block models, channel/clock windows, volume knob on/off, FUNCTION/CLAR/RF GAIN, NB/ANL, AM/FM)
- [ ] Look at the PC68's panel again (its background was stretched, so the painted knobs sat below the live ones over the labels; the mic cord is back under the faceplate, 2026-11-18)
- [x] Test the CB portable (3D item, screen, battery, two players talking, belt slot, held size)
- [x] Test the CB ground plane antenna (five blocks, breaks as one)
- [ ] Test next-channel bleedover (19 and 20 close together)

## Commercial radios

- [x] Test the basic and upgraded commercial handhelds (models in hand, first/third person, screens, knobs, zones A-D, 64 channels, dyes, desk charger)
- [x] Test the Commercial VHF Mobile and Low Band radios (block models, panels, PWR/VOL, CH, LCD, keys, MIC jack, dyes)
- [x] Test CPS programming (menus, read/write by hand and wired, progress boxes, F9 Program radios, unit IDs, contacts, import from FREQMAN, 40-channel files on 16-channel radios)
- [ ] Test the Radio Cloner (read and write handhelds, mobiles, VHF ham radios and base stations)
- [ ] Test unit IDs on the air (data burst on key-up, caller shown on the LCD, moderation shows "FM ID n")
- [x] Test commercial frequency licenses (claim a blank, certificate in an item frame, copies, upgrade, cartographer trades, CPS License Check, `commercial_licensing` config)
- [ ] Test MURS (license-free, FCC Monitor says NO LICENSE NEEDED)
- [x] Test the passive distress receiver on commercial radios (any channel hears a beacon: mobile LCD, handheld alarm and plate, DISMISS, charger, not low band)

## Marine radios and distress

- [x] Test the Marine Radio and Marine Handheld (models and screens, channels, 16/9, HI/LO, dual watch, duplex 26, INTERNATIONAL plan)
- [x] Test DSC distress (hold DISTRESS, NAT, alarm on other radios, ACK, range)
- [x] Test the distress beacon (cover, activate, DF on 161.975 finds it, runs out, satellite relay)

## Airband and FM broadcast

- [x] Test the Airband Radio (model, screen, USE/STBY flip-flop, AM hiss, squelch/MON)
- [x] Test the aircraft VHF antenna and airband ground plane (top/underside placement, models)
- [ ] Test the FM Broadcast Transmitter (two blocks, screen, quiet carrier, mic ducking, weather alerts, forecasts and IDs, stream program with `fm_internet_streams`, panel buttons; 2026-11-15: the stream only opens while a radio in range is tuned within 1 MHz, so tune towards it and it should be playing as you land; a structure's station becomes yours when you set it up)
- [x] Test the FM Broadcast Receiver (walnut model, screen, tunes while off, scroll to tune, BASS/TREBLE, battery, pointer on the block, POWER/MUTE toggles)
- [ ] Test the FM Broadcast Antenna (2026-11-16: model against a mast or tower on each side, the arm points away and the tubes reach above and below; coax to the transmitter, its SWR near 1.1 in the middle of the band; JEI and guide pages)
- [ ] Check the new recipes in JEI and the guide (2026-11-16): Handheld Yagi, Airband Radio, Aircraft VHF Antenna, Airband Ground Plane, FM Broadcast Transmitter, Receiver and Antenna
- [ ] Test the tape player with the FM station (QUEUE mode from a hopper, no longer keys the transmitter)

## Repeaters and controllers

- [x] Test the VHF repeater (face, PRT RX/TX, CW ID, CTCSS, MIC/SPEAKER, hang time and timeout, squelch tail, sleep and ID)
- [ ] Test the duplexer (behind, on top, under; screws; no duplexer gives "psht"; desense with a TX screw on the input)
- [ ] Test the commercial repeater (four-block rack, PWR lamp needs power, no disconnect on right click)
- [x] Test the Simplex Repeat Controller "parrot" (model, LEDs, wire stub, delay cycle, echo, courtesy beep, linking)
- [ ] Test the Repeater Autopatch Controller (dial in by DTMF, phone call over the air, hang up with #)
- [x] Test a repeater loop (two repeaters on each other's frequencies howl and stop)
- [x] Test the DTMF encoder and decoder blocks (screens, models, redstone, weak-signal dropouts)

## Antennas, tuners and coax gear

- [ ] Test the wire antennas: dipole, inverted V, random wire on 9:1, OCFD on 4:1, delta loop, Moxon (Jade names, SWR, Moxon reflector strung last)
- [ ] Test improvised antennas (bent dipole reads Improvised, still works, tuner fixes it)
- [x] Test the 5-BTV (seven segments, SWR 1.3, coax runs in, hitbox)
- [ ] Test the Vertical Antenna Base (2026-11-18): model (stone pad, eight radials, ceramic insulator, coil, tap clip moving up the coil per band); right click cycles the tap 10/20/40/80 m (sneak goes back) and says poles wanted vs up; poles on it taper as they go up with collars, poles elsewhere stay straight; 3/5/6/7 poles match (1.3:1), one off about 2.5:1 and a tuner fixes it; coax runs into the base; an old 1:1 balun with poles is no longer an antenna
- [ ] Test poles with wire antennas (2026-11-18): antenna wire no longer attaches to a pole (wires already on poles in old worlds drop); an Antenna Wire Isolator (the renamed Antenna Connector) and a balun sit on top of a pole and hold wire; coax placed beside a pole runs up against it and turns into a balun on top; the guide's dipole, delta loop, Moxon, HF radio and teletype pictures show isolators on the poles
- [x] Test the J-pole, Slim Jim and Yagi (no flicker with coax, still hear after a restart, yagi aimed in 16 directions)
- [x] Test the VHF Ringo and folded dipole (models, range, lightning damage)
- [x] Test the EB-VHF eggbeater (two blocks, model, best for satellites overhead)
- [x] Test the Ionosonde Antenna (two blocks, SWR on VHF/HF, hitbox)
- [x] Test the lightning rod as an antenna (poor SWR, strikes)
- [ ] Test the manual and automatic tuners (dials, relay clicks, placed against a radio, readouts, `antenna_tuner_enabled`)
- [ ] Test the antenna analyzer (no crash, resonance and SWR by band, suggestions)
- [ ] Test the linear amplifier (on the coax between radio and antenna)
- [x] Test coax loss (long runs a little weaker)
- [ ] Test the lightning arrestor (passes signal, protects in a storm)
- [ ] Test the antenna switch (redstone step, knob pointer, on a wall: coax in from below, outputs left/top/right)
- [ ] Test the antenna splitter (both radios hear, neither transmits)
- [x] Test the dummy load (SWR 1, faint hiss, short range)
- [x] Test COAX SHARED (one antenna on two radios shows it)
- [ ] Test the baluns (4:1 and 9:1 textures, right-click names the antenna)
- [x] Test radios with no antenna (faint hiss, bare radios hear each other a few blocks)
- [ ] Yagi and dish receive (2026-11-21): aimed at a station, a yagi now hears it loud and hears little from behind (it was the other way round); the beam is the end with the short elements, also on turned (22.5 degree) yagis
- [ ] Antenna wire cost (2026-11-21): stringing a wire uses one antenna wire per 16 blocks (the message says how many), refuses past 64 blocks or with too few in the inventory (the wire stays in hand), and breaking it drops them back; creative uses and drops none
- [ ] Antenna wires drawn further (2026-11-21): strung wires show out to about 160 blocks (further than a lead) and are not drawn when behind you; no flicker at the edges of the screen; lighting right at negative coordinates

## Wires, cables and bundles

- [ ] Radiating coax, the leaky feeder (2026-11-20): it looks right (teal, thicker than coax, joins plain coax, climbs walls, will not go into a bundle) and drops itself. Down a mine or a Nether tunnel: a VHF base station (or a repeater) at the top with radiating coax running down; a handheld within about 12 blocks of the cable hears the base clearly and is heard by it, where without the cable it is not; around a corner it still works close to the cable; two handhelds along the run hear each other; a handheld in a desk charger by the cable does too. With only an antenna outside and the cable (no radio), a station outside is heard faintly in the tunnel and hears it. `/rcdebug feeder` lists the runs and couplings. Voice is not doubled or garbled near the radio
- [ ] Dyed wire as data (2026-11-18, 1.14 step 2): open a 1.13 world (Demo World, or a copy of your own) and check every dyed coax, power and data wire and every bundle looks, hugs its wall and connects as before; place, dye (and sneak-dye one), break (drops its colour) and middle-click dyed wire; a dyed run beside a plain or other-coloured one stays apart; breaking particles are the colour; a structure saved with a structure block and loaded again keeps its colours
- [x] Test coax beside a J-pole, eggbeater, 5-BTV, CB ground plane or ionosonde foot (2026-11-16): one run in to the mast, no flicker where the coax meets the antenna (Demo World -37 106 536)
- [ ] Test the upstairs coax bundles in Demo World (2026-11-16): the corner at -40 106 536 / -39 106 536 has no gap or flicker where the red strand turns east, and the bundle by the window at -40 99 545 steps into the passthrough without the strands running through each other. The 0.75 px kink in the lone red coax at -39 106 535 is still there (left as it is)
  Note (2026-11-25): still not right (it was never fully right). At -40 99 545 the bundle does not step into the passthrough: it zig-zags by the floor and ends short. On the roof at -39 106 536 the red strand at the corner sits off axis (angled, not along the run).
  ![passthrough](testing_shots/2026-11-25-bundle-passthrough.png)
  ![roof corner](testing_shots/2026-11-25-bundle-roof-offaxis.png)
  Fixed (2026-11-28): at -40 99 545 the coax now keeps to the outside wall all the way down into the passthrough (it left the wall a block up), and the red strand runs along the foot of the wall without jogging out. On the roof the red strand was only red in the bundle: a lone dyed wire lost its colour on the client after a reload (drawn plain, and lined up with the black strand). It is red all the way now, and the black strand at -39 106 536 no longer steps past and back. Your world keeps the old look on those blocks until something next to them changes: place and break a block beside the bundle at -40 99 545 to see it. Also check any other lone dyed wire keeps its colour after leaving and rejoining the world
  ![roof corner F3](testing_shots/2026-11-25-bundle-roof-offaxis-f3.png)
- [x] Test wires after the shared state tables (2026-11-16, 1.14 memory work: the game starts, Demo World's house cables, dyed coax and bundles look and connect as before; placing, dyeing and breaking wire)
- [x] Test plain, coloured, waterproof and ground wire (look, dye, separate networks, Jade names)
- [x] Test dyed coax and dyed data wire (16 colours each, stay separate, through one passthrough)
- [ ] Test data wire (look, joins devices only at its ends, teletype/fax/speaker over it, through unloaded chunks)
- [x] Test bundles (1 px gaps, 7 strands fit, red + blue wire share but plain + a colour may not, round bends, peel-off order, up lattice legs, shift-click takes the strand under the crosshair, power through a bundle)
- [ ] Test strands that must cross: bridge over the other strand (house 15,2,19 = world -40 84 536, grey and plain power wire)
- [x] Test the cable outline (2026-11-15: it now follows the drawn cable, bridges, steps and stairs included; sneak + right click on the part you see takes that strand out)
- [ ] Test the house's coax up the bunker wall (world -37 91-92 548: the lone coax on top of the bundle sits on the strand's line, no jog) and the wire into the computer at world -38 96 543 (no second riser by the wall run)
- [x] Test wires hugging walls (floor/wall corners, pillars, corridors, ceilings, passthrough at head height, jogging out to a device)
- [x] Test wires climbing (steps, trenches, posts, up stairs onto a landing (2026-11-15: no z-fighting where coax rises up a step), into the middle of a device's face, over a beam top)
- [x] Test cables to desk radios (round to the back, drop from a ceiling to the connectors, hop over into a computer)
- [ ] Test the cable fixes in Demo World's house (corner at -36 86 546/547, bundles round -33 86 547, battery top at -41 87 534; known open: -32 86 547)
- [ ] Test the cable test world (`./gradlew runClientTests`, superflat creative, `/test runall CableMatrixGameTests 1 false 0 16`; walk the rows; optional `/test run bundlepastadevicebothstrandsfeed` is a known bug)
- [x] Test the Wire Passthrough (wall looks unchanged, drops, Jade, power and coax stay separate)
- [ ] Test the Wire Junction (red in, blue out powers a radio; model)
- [ ] Test the floor cables from the Radio Interface to its station gear

## Power

- [x] Test radios drawing power (no battery = dark, brown-out PWR cycle, draw rates, state after relog)
- [x] Test batteries (share charge evenly, survive relog, fires, meter)
- [x] Test the battery meter (analog dial, UVs on every face)
- [x] Test solar panels (join by touching, Jade output, weaker in rain and AWM severe weather)
- [x] Test the charge controller (switch, 180 FE a tick)
- [ ] Test the alternator (`./gradlew runClient -PwithCreate`; model, charges a battery, goggles; only one alternator with Crafts & Additions)
- [ ] Test Forge Energy from other mods (alternator, FE cables, handheld idle drain, desk charger speed)
- [ ] Test power switches On/Off and Left/Right (floor and wall, redstone, models)
- [ ] Test the Stable Chemical Battery (inert until redstone, won't charge)
- [ ] Test electrical hazards (2x2 short, wire in water, open end in rain, battery fires, lightning)
- [ ] Test grounding (ground rod quiets noise, ground fault drains a battery)
- [ ] Charge controller panel (2026-11-21): no battery slot or inventory any more; four LEDs show the wired batteries' charge a quarter each (red, amber, green, green), the top one blinking while they charge; the screen reads FE a tick and the bank %, NO BATT with none; tooltips on the lights, LEDs and readout. Does it look right? (texture drawn from the old panel, worth a look)
- [ ] An old charge controller with a battery in its slot drops the battery on top of itself when the world loads

## Towers and microwave

- [x] Test tower beams (joins, bends without flicker, braces, reach to ground/walls/antennas, coax hugs the beam)
- [x] Test tower footholds (on walls and beams, stacked, climb, break chance)
- [x] Test the Tower Beacon and Beacon Controller (blink, redstone)
- [x] Test microwave dishes (placed level facing you, aim, ALIGN page, link maths matches the model, TOO WEAK)
- [x] Test the microwave horn (2x2x4, coax on any base block, turning, draw distance)
- [x] Test the microwave radio (terminal, SETUP, boot sounds, phones and H19 over a link, three-site relay, rejoin keeps the link)

## Phones

- [x] Test the telephone (handset up, ring, wall mount, calls, extension change)
- [ ] Test the PABX (panel, linked PABXes over wire/microwave, names, All-Call, timer)
- [ ] Test the Phone PA (call it, voice out of speakers, local-only checkbox)
- [ ] Test the TA-43 field phone (model, handset, ring, party line, dead line)

## Station gear

- [x] Test the H19 terminal (screen, boot, MAP, INBOX, LIST, MSG, SETUP, acks, whirr, APRS Map item and 2x2 walls)
- [x] Test the Radio Interface (callsign, TX ON/OFF, chain to H19 and fax)
- [x] Test APRS through the TNC (beacons, icons, messages, digipeating, `/aprs beacon` and `/aprs broadcast`)
- [ ] Test the Teletype Machine (screen, paper, typing speed, RTTY tones, garble, roll item, scroll back, SOLAR WX)
- [ ] Test the Radio Fax (model, screen, LCD, RECENT, sending books/maps/photos, tones, retries, NO ANSWER, hoppers)
- [x] Test the WEFAX receiver (model, screen, two sheets, click to take, AUTO, redstone lamp, fax tones)
- [ ] Test the Ionospheric Processor (two blocks, valves glow, terminal, SEND NOW, timed bulletins, blackout alerts with `/rcdebug solar forecast blackout`)
  - Note (2026-10-27): need to make a more obvious screen on the moel. Also, it's not finding a radio with a tuner in between it and the radio.. Also jei blocking it
  - Note (2026-10-27): fixed the same evening: a radio on the far side of a tuner or duplexer touching the rack now counts; the terminal is registered with JEI like the other station screens; the screen face is on the model bounty list.
- [ ] Test the solar weather station / teletype report (needs a radio, printed report, comparator 1-6, Jade)
- [x] Test the weather station and APRS WX (cups spin, vane follows `/awm here`, H19 symbol)
- [x] Test the direction finder (modules, DF page, FIX page, map-enabled version, lock sounds, power)
- [ ] Test ADS-B (beacon and receiver screens, live tube, squawk 7700, on Sable ships, ADS-B program)
- [ ] Test the tape player and tapes (`config/radiocraft/tapes`, `/rcdebug tapes`, reels, PLAY)
- [x] Test the commercial radio module (sealed cabinet, creative setup screen, SSB/AM, dead air hiss)
- [ ] Test speakers (desk, wall, large/premium; passband, static, music from a computer)
- [x] Test the camera and photo paper (viewfinder, zoom, color/B&W, cooldown, item frame, fax PHOTO slot, `camera_photo_cap`, `camera_enabled`)
- [ ] Check the Band Plan sheet: clicking a bar does nothing (no JEI recipes), and its tooltip gives the part of the band (e.g. 14.000 - 14.150 MHz), what it is for and its category, then markers near it (2026-11-18)
- [ ] Test the Band Plan on a wall (use the sheet on a block's side to hang it, all four ways round; right click to read; break it or the wall and the sheet drops; floor/ceiling still reads it; placeholder model, 2026-11-18)

## Radio computer

- [ ] Check the Jade box no longer shows through at the top left while the computer (or any radio panel) is open, and still shows with no screen open (2026-11-18)
- [x] Test the radio computer, monitor and scanner (Shift+Esc (or Leave in any menu) steps away with the program still on the screen; every program left on it keeps running on the monitor while you are within 18 blocks, SATTRACK and WXSAT included, games paused; models, boot, text mode, keys, live monitor in the world, power (2026-11-15: the monitor is dark with no power, and goes dark a second or two after the battery runs flat), two players at once, break and replace keeps files)
- [ ] Look at a hurricane in the WXSAT pictures (2026-11-18): spiral bands winding out of the core with tails past its edge and gaps between, curving the way it turns (counter-clockwise from above), the eye still clear; a later pass shows the arms turned a little
- [x] Test the shell and SETUP (launcher views, Program Manager icons, prompt commands, colour schemes, password, name and clock, Services page, ABOUT, launcher search)
- [x] Test menu bars in every program (click items, greyed items, keyboard still works, no icons through menus)
- [x] Test data floppies, File Manager and prompt copying (labels, DIR/COPY, A: and C:)
- [x] Test the All Applications Floppy (installs everything, stays in hand)
- [ ] Test the network (names, data wire between computers, remote sessions, background services on/off)
- [ ] Test EDIT, BOOKEDIT, LOGBOOK and FREQMAN (save with Ctrl+S, forms, grids)
- [ ] Test CPS (see Commercial radios)
- [ ] Look at the new CPS icon (2026-11-25): the basic commercial handheld simplified (top panel with grille, three lamps, battery) with the programming cable out of its side
- [x] Test RIGCTL (rig picker, waterfall, scan, remote control over wire and microwave, REMOTE audio, F6 page)
- [ ] Test FT8 (two stations, sound, reach, Scheduler CQ job)
- [ ] Test RTTY and the Packet BBS (type-ahead, SYSOP and TERMINAL pages)
- [ ] Test APRS, FAX, SSTV, WEFAX and DFIND programs (station line, send/receive, confirm before sending)
- [x] Test PREDICT, REPEATER, STUDY, BANDPLAN, SOLAR and SYSINFO (layouts at 80 columns, exam flow)
- [ ] Test Net Control, Awards, QSL Designer and QSL cards (cards in hand, item frame, album, fax and BBS QSLs)
- [ ] Test the Screensaver and Scheduler (SETUP page, monitor in the world, jobs and reminders with `/time set`)
- [x] Test MUSIC (48 tunes, volume, shuffle/repeat, visualizer, sound from the computer and speakers, keeps playing in background, no skips under lag)
- [x] Test the secret programs SNAKE, PILEUP, BIBLE and their loot (`/give` the floppies or find them in chests)
- [x] Test DISTRESS (background service, alerts bring it forward, F7 SOS, F6 map print, beacon listeners)
- [ ] Test the FCC Monitor program (direction finder, licensed vs not, MURS)
- [ ] Test ADS-B program (scope from the receiver)
- [x] Test SATTRACK (list, Details/Image/Location views, mouse in the list, modes, stealth, DEL, Close/Exit, F7)
- [x] Test the WXSAT program (live strip, mosaic, loop, save/print, storms, map zoom/drag, menus, LAN sync and Block LAN sync, geostationary frames; `/radiocraft satellite overhead` for a pass)
- [x] Test the External CRT Monitor (faces you, wall of monitors, LIVE/MOSAIC/LOOP/OFF, CRT effects, WAITING FOR SATELLITE PASS, radio waterfall on a premium radio; 2026-11-15: a pass fills in smoothly, and breaking one monitor of a wall re-forms the rest within a second or two)
- [ ] Test the Computer Redstone Block and REDSTONE / LAN REDSTONE
- [x] Test LAN RELAY and LAN EMAIL (usernames, relay server, mail)
- [x] Test the plain paper prints (DISTRESS map, Awards certificate, pictures)

- [ ] Test your own log (2026-11-21): make a two-way contact with another player, and check it lands in both logs by itself (call, MHz, mode, both reports, grid/biome/distance). The computer's LOGBOOK opens your log ("My log", V marks verified contacts); an edit or delete in the program shows in the Logbook item and the other way round, within a few seconds. F3 opens a .LOG file, and F8 comes back to your log. FT8 and Net Control contacts go into your log. The Awards count it. With `auto_log` off, contacts stay out of the log.
- [ ] Test the Logbook item (2026-11-21): placeholder texture. Check the recipe (book and quill + orange dye, burnt orange cover). The first right click makes it yours (tooltip "Log of ..."). Check the ruled pages (arrows and scroll), picking a row (notes, where), Add/Edit (form, Enter and Esc), Delete (click twice), and Write QSL with a blank card in your inventory. A friend holding it can only read it. While you carry it, each new contact plays a page turn and shows an action-bar line. Check "N new contacts since you last looked". Check the layout at GUI scale 3 and on a small window.
  Note (2026-11-25): the empty-log text ran off the page and the Add/Edit form boxes were hidden under the paper (drawn over them). Fixed in source (book drawn under the widgets, no spine on the form, shorter empty text wrapped to the left page, Sent/Rcvd columns spaced); needs a rebuild and runData to see.
  ![empty text](testing_shots/2026-11-25-logbook-empty-text.png)
  ![form](testing_shots/2026-11-25-logbook-form.png)
- [ ] Test Fill out QSL card (2026-11-21): in LOGBOOK, pick a contact, then Edit menu > Fill out QSL card (F5), then a template. The card prints filled in and unsigned, on paper, photo paper or an empty map. Check the errors for no scanner, an empty tray and no templates. The contact gets a Q.
- [ ] Test hand-written QSL cards (2026-11-21): the recipe (paper + ink sac gives 4), the name "Hand-written QSL Card", white with a thin black border, a dotted line for your call, written in black (no blue ink), the fill-in screen asks for your call, and they go in the album.
- [ ] Test the QSL background (2026-11-21): set Picture side to "behind the card", then Opacity (Left/Right slider and the picker, 0 to 100%). Check the dithered photo under the text in the preview, in the hand, in a frame, on a print and over fax.
- [ ] Check the Scanner/Printer's new name (2026-11-21) in JEI, the tooltip and the guide.
- [ ] Scanner/Printer screen (2026-11-25): looks like the model (beige case, glass under the open lid, paper tray standing at the back with a paper slot and a map slot, front with the print slot, output tray, green lamp and two buttons); no text labels, empty slots show a faint item and say what they take on hover; shift-click sends maps to the map tray; an old scanner with maps in its paper tray has them in the map tray
- [ ] MYLOG.LOG (2026-11-25): in LOGBOOK and Awards, F3 lists MYLOG.LOG first ("your own"); opening it shows your own log, the title reads MYLOG.LOG; F4 will not make a new MYLOG
- [ ] Shorter "No radio interface" messages (2026-11-25): the radio programs' station line and errors, and the H19 terminal
- [ ] PC68 CB panel (2026-11-25): VOL - SQ is now as big as MIC GAIN and HI CUT counting its squelch ring, the CHANNEL knob is smaller, no label sits on a knob, and "PC68" is in the bottom right corner. HI CUT works: turn it up on a hissy or splattery signal and the speaker gets duller (treble down, up to 10 dB); it stays set after closing the screen, breaking and replacing the radio, and reloading the world
- [ ] Data wire into the computer (2026-11-25): at Demo World -38 96 543 the grey data wire now meets the back of the computer's cabinet (it stopped a pixel short) and still turns its corner cleanly in the bundle. Also look at the Low Band Mobile's cable near -28 97 519, which was taking a detour and should now be a plain turn
- [ ] Cables beside the computer and behind the volt meter (2026-11-25, found by the cable screenshot tour): at Demo World about -38 96 542 the data strand climbing the desk now goes up and over the grey strand on the floor instead of running through it. Behind the volt meter (about -34 87 547) the light grey power wire down the stone wall makes one clear step instead of two small jogs
- [ ] Hand mic and screen PTT pick up only the talker (2026-11-25): someone keying a block radio by its hand mic or its screen's PTT goes out at full; anyone else nearby is about 30 dB down (faint in the background) and not heard at all past 16 blocks. The desk mic is unchanged (a room mic: everyone near it, fading with distance). Needs a second player to hear

## Fire alarms and SCADA

- [x] Test the fire alarm controller (RC-704 model, terminal event screen, SILENCE, ack, log, printing reports, buzzer range)
- [x] Test the radio fire alarm box (wall cabinet, programming panel MAIN MENU/SETUP/STATUS, LINK meter, alarm types, Fire Alarm Key, comparator, setup without a license)
- [x] Test pull stations, outdoor pull boxes and panic buttons (models and colours, wiring into wall devices, locations)
- [x] Test fire bells and box range (bells on the wall behind, ~110 blocks between boxes, works through unloaded chunks)
- [x] Test the FIRE ALARM program (box list, F4 map)
- [ ] Test the SCADA RTU and Master (setup, faces IN/OUT, rules from a book, COMM FAIL, power, hitbox)
- [ ] Test the SCADA console and program (boot, TUI tabs, F4 trends)

## Satellites and moonbounce

- [x] Test WXSAT as a new pass replaces old ones (2026-11-16): no ground going black or layers vanishing as it comes in (the oldest pass is folded into the next, not dropped); the CRT monitors' LOOP never shows a "WAITING FOR SATELLITE PASS" frame once anything has been seen there, and skips passes that did not cross that screen's ground
- [x] Test the WXSAT ground (2026-11-16): new passes over loaded chunks look like the ground round them (biome colours with water and hill shading, not every leaf); out past them, hills and mountains no longer show cave-biome colours. Older passes keep their old look until flown over again
- [x] Test WXSAT map (2026-11-16): a scale bar with "N blocks" in the bottom left changes with zoom; dragging slides the picture with black where nothing is painted yet, and "Painting the mosaic..." shows only after letting go, until the new picture comes
- [x] Test the CRT monitor wall's mosaic (2026-11-16): a small red + where the WXSAT computer is
- [x] Test a satellite pass on a handheld's own antenna below y 128 (2026-11-16, the maintainer's sketch): clean from just over the horizon to about 35 degrees up, hissy and dropping out above that, silent overhead; above y 128 clean higher up; the handheld Yagi on target is clean
- [ ] Test the WXSAT live pass (2026-11-16): the static on lines already shown stays put as new lines come in (it used to crawl)
- [ ] Test satellite contracts (cartographer trade, launch, amateur/commercial/geostationary, licenses show three frequencies)
- [x] Test satellites in the night sky (dot size, flash, grey dot, geostationary stays put, decommissioned glint, decay)
- [ ] Test voice through a satellite (downlink with -600 offset and tone, transit delay echo, Morse ID after the voice; `/radiocraft satellite overhead <name>`)
- [x] Test satellite modes (APRS, MAILBOX, SSTV, IMAGING, telemetry (2026-11-15: a steady carrier with a beep a second, the Morse name, and a pager-like digital buzz for each frame), Doppler with `satellite_doppler`, eclipse, decay warning)
- [x] Test the Satellite Tracking Antenna (turns with power, stops without, no flicker, weaker in aurora/storm)
- [x] Test the Handheld Yagi (model in hand, GUI, item frame and on the ground; held out along your look in third person; with a VHF handheld, a pass works while you look at the satellite and fades as you look away; the handheld in your hand (VHF, commercial, marine) shows a cable to the Yagi instead of its antenna; without the Yagi a handheld is weaker, but fine high up; `/radiocraft satellite overhead <name>`)
- [ ] Test moonbounce (MOON in SATTRACK, CW echo on 2m with the tracker at night)
- [x] Test the iambic keyer (model, dye/material variants, screen, keying)

## Sound and propagation

- [ ] The Buzzer (2026-11-20): at night, an 80m radio (all-band or HF) tunes up to 4625 kHz in AM and hears the buzz, 25 a minute, from near the world spawn (it is 3000 blocks east of it); a real voice message now and then (about every three Minecraft days; `buzzer_position` moves it); hearing it gives Numbers Station
- [ ] W1AW (2026-11-20): code practice on 3.5815/7.0475/14.0475/28.0675 MHz at 07:00, 15:00, 19:00 and 03:00 Minecraft time (`/time set 1000` a moment before) from 2500 blocks west of spawn; QST call, three speeds announced with = 5 WPM =, SK at the end; a `config/radiocraft/w1aw_practice.txt` with your own lines is sent instead, one line per speed
- [ ] Ham culture (2026-11-20): typing 73, 88, CQ, QRZ, QTH (your grid), HI or QSL at the RC-DOS prompt; three quick key-ups on a repeater get a Morse ? instead of the beep; talking past a repeater's timeout gives Alligator; SSB on 7.200 or 14.313 shows a lid line on the action bar and gives Certified Lid; a keyer renamed Old Betsy throws sparks as you key it and keeps it when broken; one renamed Wouff Hong warns lids; the Wouff Hong item hangs in an item frame; on 1 April SYSINFO is silly (set the PC clock)
- [ ] NVIS (2026-11-20): two HF stations 200-500 blocks apart with a big hill between, on 40m by day: with low dipoles (under 10 blocks up) they hear each other; with verticals (5-BTV) much worse; the same at night on 40m fails, on 80m works. A dipole 40+ blocks up does less of it. `nvis_range` and `nvis_strength` in the server config change it
- [ ] RF through blocks (2026-11-20): 2m handhelds a couple of hundred blocks apart, one in a plank or glass house (no loss), a stone house with the door shut (weaker) and open towards the other (about as outside), an iron box (almost nothing); one deep in a cave (shut in) and two in the same cave (fine); two across a Nether cavern (fine at long range) and with a netherrack wall between (weak); HF (40m) through the same stone walls loses far less; a far forest or village no longer blocks VHF like a hill; the leaky feeder through a wall; no lag spikes walking about with a handheld (`/rcdebug perf`); `/rcdebug rf` gives the loss the way you look
- [ ] Radios skip audio nobody can hear (2026-11-18, 1.14): walk or fly up to a radio playing a broadcast station from 60+ blocks away; it is playing by the time you can hear it (no gap, no lasting click or garble); same for a wired siren or PA speaker far from its radio, and a radio computer playing a rig remotely (RIGCTL REMOTE)
- [ ] Test the radio-sounding voice (band-pass, AGC, crunch, static ducking, HF skip fading)
- [ ] Test two stations at once (SSB both heard, FM capture/garble, desense, SSB S-meter following the voice)
- [ ] Test static (loops cleanly, comes back after the sound engine drops it, FM static recording, dead air hiss)
- [ ] Test solar weather on HF (blackout closes bands, `/solarweather`, `/rcdebug solar set blackout`, S-meter in a blackout)
- [x] Test the aurora (sky past Z 10000, VHF aurora contacts, crackle, `allow_aurora_at_any_z_coordinate`)
- [ ] Test sporadic E and 10m skip (`/rcdebug solar sporadic_e on`)
- [ ] Test terrain (hills on VHF, valleys on HF, indoors weaker, walls built, RF through roofs, `/rcdebug terrain`)
- [ ] Test redstone interference (receive pops and hum, transmit lights dust, RFI recordings, config switches)
- [x] Test lightning static (crash by band, `lightning_static_enabled`)
- [x] Test the new sounds (H19 whirr, bell and typing, power buttons, DSC alarm, buzzer, computer welcome chime)
- [ ] Radio sounds by distance (2026-11-21): static and CW from a radio or wired speaker stop past 80 blocks and come back when you walk near; a loudspeaker 60 blocks away still plays; many radios in loaded chunks no longer starve other sounds

## World and structures

- [x] Test the radio sites (`/locate structure radiocraft:repeater_site` and the others; sit on the ground, modules heard from afar, beacon blinks, no lag)
- [x] Test the ham shack, standalone and in villages (`/locate structure radiocraft:ham_shack`)
- [ ] Test loot (secret floppies in chests)
- [x] Test the advancements tab (Going Ham, First Contact, Grey Line, QSL ones, Handbook page)
- [ ] Test radios on Sable ships (`./gradlew runClient -PwithSable`; station works aboard, signal follows the ship, screens stay open, yagi/DF/APRS/microwave/ADS-B aboard)
- [ ] Test the guide on first join and the creative tab (released items, no dev tiles, number-word search)
- [ ] Test block drops (pickaxe, by hand, two-block items, passthrough, charger)

- [ ] Test Villages on the Air (2026-11-21): walking into a village shows "Villages on the Air: VOTA-0001" on the action bar, and a second village gets the next number. Two contacts with different stations from inside a village in one game day activate it (chat line, advancements). Contacts carry the reference in both logs (LOGBOOK and the Logbook) and in ADIF (SIG/MY_SIG). Check `/radiocraft vota` and `/radiocraft vota list`, the hunter, activator and ten-village advancements, and that `vota_contacts` and `vota_enabled` work. Check a shack on a hill just outside the village counts.

## Another Weather Mod

- [ ] Test the outdoor sirens, now in AWM (`anotherweathermod:omni_siren` etc.; models, pole-mounted, switch, redstone)
- [ ] Test siren public address from a commercial mobile on data wire
- [ ] Test the weather alert generator and receiver (models, status, `/awm approach tornado 2`, redstone pulse, silence, battery, antenna)
- [x] Test storm damage to a station (wire antennas snap in a cat 3 hurricane, mounted ones stand to cat 4; `/awm hazard hurricane`)
- [x] Test WEFAX weather charts with AWM storms (`/awm spawn supercell`, `/rcdebug wefax radar`, `/rcdebug wx`)
- [ ] Test the tropical advisories (2026-11-15; near the sea, waiting for a hurricane season or `/rcdebug wefax tropical`): the weather radio says a tropical weather statement with the chance a disturbance becomes a hurricane, then a hurricane or tropical storm watch with its category ("prepare now", new voice clips), then the warning; WX REPT prints a third sheet, the tropical outlook (tracks, dashed cones, X with % for a disturbance, H3/TS for a storm), and the forecast sheet lists them
- [ ] Test the weather alert generator's tiers (2026-11-18): with 1 weather station it goes on the air (warnings for what is at it), with 2 150+ apart it warns of storms heading in, with 3 it adds watches; right click lists every station (distance, direction, minutes ago, too close / too old / same callsign from two places: give it an SSID) and says what the next tier needs
- [ ] Test the Weather Observer (2026-11-18): placeholder model and its green lamp, the burst sounds unlike APRS (two pips and a slow warble) on a radio tuned there, right click says what is missing, a generator touching a radio on that frequency lists it as "W1ABC observer"
- [ ] Test the Headless APRS TNC (2026-11-18): model matches the screen; front lamps live (DCD on a packet, PTT while sending, STA, CON with an H19 beside it, PWR) and the ON/OFF rocker; Turn around for the callsign box, SSID wheel (click top/bottom, scroll), DIGI and BEACON switches; an H19 works through it with no Radio Interface, a radio computer next to it does not
- [ ] Test the Local Weather Station Display (2026-11-18): placeholder model, the red LCD steps TEMP / HUMIDITY / BARO / WIND FROM / WIND / GUST / RAIN every 2.5 s with the unlit segments faint, reads right all four ways round, NO STATION and dashes out of range, right click lists them all; the weather station now reads "Local Weather Station"

## Mod integrations (2026-11-29)

- [ ] Traveler's Backpack (`./gradlew runClient -PwithTravelersBackpack`): craft an HF Manpack + its Blank Upgrade into
  the Manpack Radio Upgrade, put it in a backpack's upgrade slot and wear the backpack. Sneak and use an empty hand: the
  manpack panel opens; talk on the manpack mic; it still holds items. The whip stands up from the top of the backpack
  (its place is a guess: too far forward, back or low?). Take the upgrade out and craft it alone: the manpack comes
  back with its settings, and the Blank Upgrade stays in the grid.
- [ ] EMI (`./gradlew runClient -PwithEmi`): its item list stays off the radio panels and is hidden over the radio
  computer, the Band Plan and the DTMF screens; the MARS mod has no recipe in it; the APRS module install and the
  commercial license copy and upgrade show as crafting recipes.
- [ ] Sound Physics Remastered (`-PwithSoundPhysics`): a radio's speaker behind a wall sounds muffled, in a stone room
  it echoes, and a handheld in your hand sounds as before. Nothing sounds muffled twice.
- [ ] CC: Tweaked (`-PwithCcTweaked`): a computer beside a radio: `local r = peripheral.find("radiocraft_radio")`,
  `r.setFrequency(146520000)`, `r.setOn(true)`, `print(r.getSignal())`. Beside a Headless APRS TNC:
  `peripheral.find("radiocraft_tnc").sendMessage("W1ABC", "hi")`, and `os.pullEvent("aprs_packet")` on another one.
- [ ] Lootr (`-PwithLootr`): a newly found ham shack's chest is a Lootr chest, each player gets their own loot; with
  `lootr` off in the server config, chests in newly generated RadioCraft structures are ordinary.
- [ ] Sophisticated Backpacks (`-PwithSophisticatedBackpacks`): an HF Manpack + Upgrade Base makes the Manpack Radio
  Upgrade; in a backpack worn on the back it is the manpack (panel, mic, whip drawn on top), and the backpack still
  works; a second one in the same backpack is refused.
- [ ] BlueMap (`-PwithBlueMap`, on a server with BlueMap set up): the web map has "Repeaters (RadioCraft)" with a pin
  for each repeater (frequencies and tone when clicked) and "Satellites (RadioCraft)" (hidden at first) with each
  satellite's footprint circle moving every half minute.
- [ ] Open Parties and Claims (`-PwithOpac`): make a party and claim a chunk. `/radiocraft club callsign W1CLB` (as its
  owner), then look at a radio interface or Headless TNC in the claim: `/radiocraft club station` makes it send as
  W1CLB for any member (an H19 or computer on it shows W1CLB); `/radiocraft club station off` puts your own call back.
  Make a verified contact: it is in your log and in LOGBOOK > F9 (Club log), noted "op <your call>"; editing it
  there is refused. A non-member cannot make your claim's stations club stations. `/radiocraft club` shows the club.
- [ ] Server config, Integrations section: turn `travelers_backpack` off and the worn backpack is no manpack; turn
  `curios` off and a handheld on the belt is only stored there. Back on, both work again without rejoining.

## Diagnostics (2026-11-29)

- [ ] `/radiocraft diagnose` in a world: the screen lists checks in green (OK), amber (LOOK) and red (FAIL) with
  plain words; your voice chat shows connected. Mouse wheel scrolls a long list.
- [ ] Run benchmark: ten seconds counting down, then the top line says in words whether the server, your game or the
  connection is the problem (or All fine), with the numbers below.
- [ ] Copy report pastes a readable report with both mod lists. Upload... asks first, then copies an mclo.gs link
  that opens the report and your log; as an op with "Include the server's log" ticked, the report names a second
  link with the server's log.
- [ ] Mods list > RadioCraft > Config: Settings opens the settings as before; Diagnostics opens this game's checks.

## Moderation and admin

- [x] Test the Radio Moderation Computer (Win98 window, boot, Live, Hear what they hear, Archive, Map, Links, Tapes, Proximity, Access, sorting, Freeze, Reboot, monitor in the world)
- [x] Test the moderation log (join notice, export to .opus, repeater/tape/data/commercial lines, `moderation_metadata_only`, REC on screens)
- [x] Test the FCC field gear (hat, jacket on Steve and Alex, badge on the body/belt Curios slot, banner, `/radiocraft fcc badge <player>`)
- [ ] Test `/contest` (start/stop as op, contacts counted, results book, survives restart)
- [x] Test callsigns (choose screen for new players, repeater callsigns, `/radiocraft license info <callsign>`)
- [ ] Test `/radio moderateall` (voice and RTTY/APRS readout)
- [ ] Test the Real-World Interface (needs a real radio and sound card: config, PTT never keyed on open, downlink, VOX/COS uplink, time-out, licence button, op only; 2026-11-15: on a server the licence button needs an operator, or `/radiocraft realworld licence <player> grant`; FM stations and beacons no longer go out unless `real_world_bridge_stations` is on)
- [x] Test the config screen (readable names for every setting; delete old `radiocraft-common.toml` first)
- [ ] Test the modding API example (`radiocraft_example` loads, example radio and ground plane, website `wiki/modding.html`)

## Handbook, JEI and tooltips

- [x] Read through the ARRL Radiocraft Handbook (new pages fit, links work, spotlights show items)
- [x] Check JEI stays clear of every station and computer screen
- [x] Check tooltips (no "Not Implemented" on working items, explanations on crystals/beams/tuners)
- [x] Check the Jade readouts (radios, controllers, solar weather station, coax, panels)
- [ ] Handbook pages that grew (2026-11-21): Wire Antennas (first page, wire cost) and RF Through Materials (Caves and the Nether, the End) still fit on their pages
