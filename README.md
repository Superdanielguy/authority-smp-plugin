# AuthoritySMP (Java plugin)

A Paper plugin port of the Authority SMP Skript scripts (authorityMain, wrath, wrathUltimate, heat, sky,
skyUltimate, life, corruption, scythe, shrineTiers). Private: do not redistribute (see the copyright notes in
the original scripts).

## Getting the jar
Every push builds the plugin on GitHub Actions.
1. Open the repository on GitHub and go to the **Actions** tab.
2. Click the newest run of **Build** with a green check.
3. Scroll down to **Artifacts** and download **AuthoritySMP** (a zip with `AuthoritySMP.jar` inside).

## The Authority mod (players)
`mod/` is a Fabric mod for Minecraft 26.2 that every player installs. It contains the whole resource pack
(textures, models, fonts), so no server resource pack is needed, plus the new visuals:
- **Crimson Ray**: blood torn out of the ground spirals into a glowing orb, a heartbeat speeds up and your screen
  bleeds red while it charges; the beam is a white-hot core in red light with blood twisting round it, a flash,
  screen shake, and a shockwave, blood spray, debris and smoke where it lands.
- **Blood Clots**: glowing clots fly along their curve dripping blood, then burst in a shell of blood, spikes,
  a ring and smoke.
- **Briar Prison** (original particles plus): a green ripple when cast, green light and red sparks along the wall,
  falling petals, a band of light when it seals, a burst when it ends; caught players get a green flash, shake and tint.
- **Frost Ring** (original particles plus): a frost shockwave and flying shards when cast, extra snowfall, ground mist,
  glints, a glowing rim, a cold blue screen for enemies inside, and an ice shatter when it thaws.

Players need Fabric Loader for 26.2, Fabric API and `AuthorityMod-<version>.jar` (from the **AuthorityMod**
artifact) in their `mods` folder.

## Server settings (`plugins/AuthoritySMP/config.yml`)
- `require-mod` (true): kick players who join without the mod. Give `authoritysmp.bypassmod` to let someone in anyway.
- `mod-link`: download link shown in the kick message.
- `mod-visuals` (true): use the mod visuals for Crimson Ray and Blood Clots (false = the old particles), and the extra mod effects on Briar Prison and Frost Ring.

## Installing
- Server: Paper 26.2 (Java 25).
- Put `AuthoritySMP.jar` in `plugins/`.
- **Remove the old Authority `.sk` scripts** from `plugins/Skript/scripts` (or rename them to start with `-`),
  otherwise every ability runs twice. Skript and its addons are not needed by this plugin.
- Remove the server resource pack: everything in it is inside the mod now.

## Moving the old data over (optional, once)
1. While the old scripts are still running, copy `migration/authorityExport.sk` into `plugins/Skript/scripts`
   and run `/sk reload authorityExport`.
2. Run `/authexport` as an op. It writes `plugins/Skript/logs/authority-export.log`.
3. Remove the old scripts, install the jar and restart. On startup the plugin imports that file
   (authorities, elixir, points, skills, toggles, techniques, trusted players, bloodtypes, shrine location and
   cooldowns) and renames it to `authority-export.imported.log`. `/authimport` runs the import by hand.

Shrine item tiers are not exported - set them again with `/shrine tiers`.

## Data
Variables are saved to `plugins/AuthoritySMP/variables.yml` every 5 minutes and on shutdown.

## Building yourself
`./gradlew build` (needs Java 25). The jar ends up in `build/libs/`.
