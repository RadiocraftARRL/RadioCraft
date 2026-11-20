# Plan: Leaky feeder (radiating coax) for caves and the Nether

Status: built 2026-11-20 on branch `leaky-feeder` (v1 below); needs a playtest.

**Maintainer's decisions (2026-11-20):** 1. yes, rock loss by depth and the Nether cap; 2. not glowing: thicker than
coax, base colour teal; 3. yes, an antenna alone passes signals down the feeder, with strong loss; 4. both handhelds in
hand and docked in desk chargers couple.

## As built (v1)

- `RadiatingCoaxBlock` (`radiocraft:radiating_coax`, "Radiating Coax"): a coax kind 3 px thick, joins plain coax (not
  dyed), never in a bundle (`WireBundleBlock.canAdd`). Placeholder teal art from `tools/radiating_coax_texture.py` and
  `tools/wire_assets.py`. No recipe yet.
- `LeakyFeederIndex`: per-level, per-chunk positions; place/break and chunk load/unload keep it.
- `LeakyFeeders`: every 10 ticks matches handhelds (`getPlayer() != null` or `DockedHandheld`) on the VHF network to
  the nearest radiating coax, follows the run along the cable's own links (cap 1024), looks along its coax every 2 s
  while active for antennas and radios (bare connector when a radio has no antenna), and publishes an immutable
  snapshot. Timed under `/rcdebug perf` as `leaky_feeder`; `/rcdebug feeder` lists runs and couplings.
- **No second path for one talker.** Instead of a feeder antenna on the network (which would make a receiver hear a
  talker twice: `VoiceMix` keys signals by talker and source antenna, and two frames of one key a tick play double),
  the feeder raises the strength of the path a packet already takes: `StaticAntenna` and `BareConnectorAntenna` send
  and receive (`toward`, `from`), and `HandheldRadiation` between two handhelds on one run (`between`). Only the
  passive relay makes packets of its own (`relay`, voice only): outside → handhelds down the cable, with the antenna as
  source; a coupled handheld → out of the antenna at the coupled power, leaving the run's own handhelds out
  (`skipRelayTo`), who hear the talker along the cable.
- Numbers: coupling 0.6 within 3 blocks, fading to 0 at `leaky_feeder_range` (12); out of sight 0.3 of it within 6
  blocks; loss along the run `coax_loss` × `leaky_feeder_loss_scale` (3: 6 dB/100 blocks on VHF); passive
  `leaky_feeder_passive_loss_db` (15 dB).
- Rock loss (`RockLoss`, in `TerrainPropagation.factor`, VHF line of sight only, `underground_loss`): depth below the
  atlas surface past `underground_shallow_depth` (12) costs 3 dB per 4 blocks up to 60 dB per end; both ends
  underground within 24 blocks skip it (same cave). The Nether: VHF fades linearly to nothing at `nether_vhf_range`
  (64). Needs terrain on (`terrain_enabled`).
- Not in v1: CW over the feeder, data over a passive relay, the manpack sending through it, the VHF receiver's own whip
  as an endpoint, a line amplifier, a recipe.


## What it is

Real mines and tunnels use a **leaky feeder**: coax with slots cut in its shield. It leaks a little RF along its whole
length, so radios within a few metres of the cable can talk to a base station (or repeater) at the head end, and to
each other along the tunnel, where VHF through rock would be dead. It only works on VHF and UHF; on HF it is just
lossy coax.

In RadioCraft it is a new coax wire kind, **Radiating Coax**. You lay it like coax, and it connects networks like coax.
Along any run of it, handhelds within a few blocks are coupled to whatever the coax leads to:

- **A radio or repeater on the coax.** The handhelds hear the base and the base hears them. A repeater on a feeder is
  the classic mine system.
- **Only an antenna at the far end (passive extension).** What the outside antenna hears is passed down the tunnel,
  and what handhelds in the tunnel say goes out of the antenna. It is like bringing the antenna into the cave, with
  loss.
- **Handhelds along the same run.** They hear each other through the cable, even around corners.

## The problem it needs first: rock costs almost nothing today

Today a handheld underground pays a flat 10 dB on VHF (`terrain_indoor_vhf_loss_db`) whatever the depth. In the Nether
there is no terrain model at all (`TerrainPropagation.atlas` returns null for dimensions with a ceiling), so a Nether
handheld works across the whole band range through solid netherrack. A leaky feeder would solve a problem players
don't have. Part of the plan, behind config and for the maintainer to decide (**decision 1**):

- **Overworld, by depth:** use the overburden at each underground end, which is the TerrainAtlas surface height minus
  the antenna's y. Shallow basements (< 8 blocks) keep the flat 10 dB. Deeper costs about +3 dB per 4 blocks, up to
  about 60 dB. That leaves a deep cave out of reach of the surface, while two handhelds in the same cave still hear
  each other (see the same-cave rule below).
- **Nether:** VHF line of sight shrinks to about 64 blocks (config `nether_vhf_range`). There is no sky and no
  horizon, so this is just a range cap.
- **Same-cave rule:** two underground ends within 24 blocks of each other skip the depth loss. They are probably in
  the same space, and there is no cave geometry to check cheaply.
- HF is unchanged: ground-wave and skip are not what a leaky feeder is for.

Without this part, the feeder is still buildable, but it barely adds anything.

## Performance design (the point of this plan)

No block entity per segment, no ticking, and nothing on the antenna networks while no player is near a feeder.

1. **Index, not entities.** A per-level `LeakyFeederIndex` maps each chunk to the positions of the radiating coax in
   it, as packed longs, about 8 bytes per block.
   - It is kept up to date from `WireBlock.onPlace` and `onRemove` for the radiating kind, including strands in a
     bundle.
   - On `ChunkEvent.Load` it scans the chunk's sections. It only looks inside a section when its palette might hold
     radiating coax or a bundle (`maybeHas`), so that is almost free.
   - On `ChunkEvent.Unload` it drops the chunk, so only loaded chunks count.
   - Each chunk also keeps a counter that goes up when its radiating coax changes, used to tell when cached runs are
     stale.
2. **Activation from players.** Every 10 ticks, for each player holding or wearing a VHF handheld (also manpacks and
   CB portables, but only on VHF bands):
   - Look up the index in the chunk sections within the coupling range (`leaky_feeder_range`, default 12). The player
     positions come from the snapshot `VoiceAudience` already takes.
   - Any run with a segment that close becomes **active**. A run with no such player for 2 seconds goes **inactive**.
   - Docked handhelds in desk chargers are not counted (see decision 4).
3. **Runs, resolved on activation.** When a run activates, it is resolved once:
   - Flood fill over the connected radiating coax, capped at 1024 blocks.
   - From the run's ends, walk into plain coax with the existing `WireUtils.getConnections` to find the radios,
     repeaters, receivers and antennas it serves, plus each one's coax length.
   - The result is kept until a counter in one of the run's chunks changes, or 5 seconds pass while it is active.
4. **Coupling, on the server thread.** Every 10 ticks, for each active run and each player near it, work out a
   coupling share:
   - Find the nearest segment and the distance to it.
   - Full coupling (0.5, about −3 dB) at 0 to 3 blocks, falling linearly to 0 at the coupling range.
   - Cast one ray (`ClipContext`, colliders) from the player's eye to that segment. If it's blocked, ×0.3 within 6
     blocks and 0 beyond: around one corner of a tunnel, not through the hill.
   - Publish an immutable snapshot `Map<IAntenna, Coupling>` (coupling share and distance along the run) for the voice
     thread. The voice thread never touches the world.
5. **One antenna per active run.** While active, the run registers a single `LeakyFeederAntenna` on the VHF antenna
   network, and unregisters it when inactive.
   - For each frame, every sender adds at most one antenna per active run (usually 0 or 1 server-wide).
   - Its `receiveAudioPacket` costs one map lookup, and drops anything not from a coupled handheld. That also stops
     loops: it never takes from fixed antennas or from itself.
6. **Budget.**
   - Idle (nobody near a feeder): zero per tick and per frame; only the index's memory.
   - Active: a few chunk lookups and one raycast per player every 10 ticks, and per voice frame one map lookup per
     active run.
   - Timed under `/rcdebug perf` as `leaky_feeder`, with a GameTest asserting that the antenna network gains nothing
     while no player is near.

## Signal paths (VHF bands only; on HF radiating coax is plain coax with extra loss)

Loss along the cable: radiating coax loses 3× plain coax on VHF, 6 dB per 100 blocks (config scale). It is counted from
the head end to the segment nearest the handheld. Below a minimum strength (0.02) a packet is dropped rather than sent.

| Path | Where it hooks in | Strength |
|---|---|---|
| Radio or repeater → handheld | `RadioBlockEntity` voice, CW and data send: after the antenna or bare-connector dispatch, `LeakyFeeders.radiate(...)` for active runs on its coax | power × coax to run × run loss × coupling |
| Handheld → radio or repeater | `LeakyFeederAntenna.receiveAudioPacket` → the radios on the run, through any duplexer's receive cavities | coupling × run loss × coax |
| Outside antenna → handheld (passive) | `AntennaNetworkObject.receiveAudioPacket` also passes to active runs on its coax | received strength × run loss × coupling |
| Handheld → outside antenna (passive) | `LeakyFeederAntenna` → that antenna's `StaticAntenna.transmitAudioPacket` at power = coupling × run loss | as the antenna sends |
| Handheld → handheld on one run | `LeakyFeederAntenna` straight to the other coupled handhelds | coupling A × run loss between them × coupling B |

A radio whose coax holds radiating coax but no antenna uses the feeder in place of the bare connector. It is not
"overdrawn": a feeder is not a second antenna. A radio with an antenna and a feeder uses both, which is the real "feeder
with an antenna at the end" layout.

**Check before building:** a receiver can now hear one talker by two paths in the same frame: the outside antenna
through the rock, and the feeder. `VoiceMix` keys signals by talker and source antenna, and both copies carry the
handheld as the source. Confirm whether that doubles or garbles the voice. If it does, add a per-frame strongest-path
pick per talker at the receiver. The same applies to a handheld hearing a base both directly and through the feeder.

## Blocks, items and art

- `radiating_coax`: a new `WireBlock` kind on the coax network, listed in `WireUtils.coaxWires()`, and allowed in
  bundles (bundled strands radiate too, which is simpler to explain).
- Dyed variants: optional. They cost almost nothing now that dyed colours are data (1.14 step 2).
- **Model and texture: the maintainer's** (Model Design Bounty). The placeholder is the coax model with a slotted
  texture.
- **"Emissive":** see decision 2. A full-bright (emissive) texture costs nothing in lighting. Giving off real light
  would mean a light level per state and lighting updates along long runs, so I'd avoid that.
- Recipe: I'll propose 3 in full when you want them (recipe flow).
- Later, not in v1: a powered **feeder line amplifier** block that resets the run loss, as real mines place every few
  hundred metres. It is the way to go past about 200 blocks.

## Build order

1. `LeakyFeederIndex` + the `radiating_coax` block (plain coax behaviour), with unit tests for the index.
2. Activation and runs + coupling snapshot (no audio yet). `/rcdebug feeder` shows the active runs, coupled players
   and coupling.
3. Paths: radio ↔ handheld, then handheld ↔ handheld, then passive antenna. Data and CW follow voice.
4. Rock loss (if decision 1 is yes), behind config.
5. GameTests:
   - A handheld beside the feeder hears the radio; 20 blocks off it does not.
   - A handheld → radio and → repeater through the feeder.
   - Passive antenna extension.
   - Breaking a segment splits the run.
   - Unloaded segments don't count.
   - No antenna is registered without a player near.
   - Rock loss by depth, plus the Nether cap.
6. NeedsTesting items for audio and the look of the cable; Patchouli page and website wiki.

## Decisions for the maintainer

1. **Rock loss:** add depth-based underground loss and the Nether VHF cap (needed for the feeder to matter), or keep
   today's flat 10 dB?
2. **"Emissive":** a glowing (full-bright) texture, or just "radiating" with a normal texture?
3. **Passive extension:** with no radio on the coax, should an outside antenna pass signals down the feeder (as
   above), or should a feeder need a radio or repeater at the head?
4. **Who couples:** players' handhelds only (cheapest), or also handhelds docked in desk chargers?
