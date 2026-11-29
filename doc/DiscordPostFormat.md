# Discord release post format

Each release gets a Discord announcement in `doc/Discord-<version>.md` (e.g. `Discord-1.14.md`), posted by the
maintainer. The full changelog for GitHub and Modrinth is `doc/ReleaseNotes-<major.minor>.md`; the Discord post is
the short version of it.

## Length
- At most **4,000 characters** (a Discord Nitro message). Check with `wc -m doc/Discord-<version>.md`.
  Without Nitro the limit is 2,000.

## Layout, in this order
1. A bold first line: `**RadioCraft X.Y.Z is out!**`, a few words on what kind of release it is, and the Another
   Weather Mod version that goes with it (say "no new AWM" if unchanged).
2. `## :warning: BREAKING CHANGES`: only if there are any. Things that change existing worlds or habits: what changed and
   what the player must do. Bold the thing's name at the start of each bullet.
3. One `##` section per big feature or theme (e.g. `## Satellites`), 2-5 bullets each.
4. `## Also new`: smaller additions, one line each.
5. `## Fixed` and `## Performance` when the release has them, one line per group of fixes.
6. A short line for a point release folded in, e.g. `**1.13.1**: ...`.
7. `## Another Weather Mod X.Y.Z :thunder_cloud_rain:` when AWM has a new version.
8. `## Downloads` with one `###` link line per mod:
   `### [RadioCraft X.Y.Z:java:](https://github.com/RadiocraftARRL/RadioCraft/releases/tag/X.Y.Z) (also on Modrinth)`

## Style
- Plain player-facing words, no code names or class names. Config keys only where a server owner needs them, in
  backticks.
- Bullets are `- `, one line each, with no full stops needed on short ones.
- Wiki links go at the end of a bullet in angle brackets so Discord shows no preview:
  `<https://radiocraft.bigtimeradio.us/wiki/page.html#anchor>`. Use only anchors that exist on the live site.
- Leave out things that are not ready for players (e.g. a block with no recipe yet).
