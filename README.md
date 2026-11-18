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
- **Briar Prison** (the original vine particles plus): cracks of green light shoot out along the ground, each part of
  the wall bursts out of the ground with dirt, sparks and a flash, pulses of light run up the wall once it seals,
  pollen and petals drift; caught players get a burst of thorns, a green flash, shake and tint.
- **Frost Ring**: the original particles, plus a crown of ice spikes erupting round the rim with shards inside, a frost
  wave and ice cracks spreading over the ground, a swirling blizzard, aurora light rising off the rim, mist, glints,
  frost and fogged breath on enemies caught in it, a cold blue screen that closes in the longer enemies stay inside,
  and the ice shattering when it thaws.
- Both have heavier, layered sounds.
- **Infernal Body**: your whole body is made of flame (orange, with blue soul fire and orbiting wisps), embers fly,
  smoke rolls off your head, it ignites with a fire ring and burns hotter and whiter as it nears burning out, with an
  orange screen glow for you; the left-click shot is a jet of fire with a fireball bloom.
- **Blazing Jets**: lift-off blast ring and debris, then two glowing thrusters on your back blasting fire, soul fire,
  sparks and smoke behind you, with a light shake and orange glow for you.
- **Judgment Tempest / Storm Sovereign** (lighter original particles underneath): real glowing lightning (white-hot cores in blue light that branch and
  flicker, with a flash and shake), crackling arcs, blue shockwaves, sparks and smoke where bolts land, a crown and
  mantle of lightning in the Zeus form, a bright streak on every flash step, and a dark, turning storm cloud with
  lightning flickering inside it that darkens the screen of everyone under it.
- **Sanguine Siphoning** (original particles and sounds, plus): a faint crimson ring to its reach, a soft glow in
  your chest, a small blood burst on each victim and a thin glowing stream of blood flowing from them into you.
- **Scarlet Undulation** (original sounds): a small ember in the red eye that leaves a thin streak, a red haze and crimson afterimages; the blink
  leaves a crimson silhouette and a streak, jumps and hits burst with blood.
- **Bloodflow Reversal**: eight arms of blood spiral out over a spreading pool, then snap into a turning ring where
  the blood falls upwards; everyone caught has their blood pulled out of them in a dark helix.
- **Skill tree** (`/skilltree`): a star map instead of the chest menu. A glowing core with a branch for every
  authority, every skill an orb (paths are diamonds, techniques circles, upgrades triangles, ultimates hexagons, the
  authority a star): unlocked orbs glow, ones you can unlock are outlined, locked ones show a lock, and lit links run
  between them. Drag to move, scroll to zoom, R to recenter. The world goes quiet while it is open and the tree plays
  its own ambience. Every page is shown, both paths included, each path branching off to its own side (the one you didn't pick stays
  locked). It shows the same pages as the old menu and clicks run the same code, so costs, requirements,
  paths, toggles and ability slots are unchanged; only your own authority can be unlocked. `/skilltree old` opens the
  old chest menu.
- **Choosing an authority**: players without one get the star map with every authority's star glowing and click the one
  they want (same as the old chest menu). `/patron [player] old` uses the old chest menu (players without the mod
  always get the chest menu).
- **Switching authority**: click another authority's star twice on the star map. It costs `authority-switch-cost`
  skill points (config, default 50) and resets your skills like /patron.
- **Boons**: small star orbs on each tree, hanging off a skill. Each takes 2s off your ability cooldowns (stacking,
  never below half the cooldown), costs 10 skill points and needs the skill it hangs off. Each path has its own.

Players need Fabric Loader for 26.2, Fabric API and `AuthorityMod-<version>.jar` (from the **AuthorityMod**
artifact) in their `mods` folder.

## Server settings (`plugins/AuthoritySMP/config.yml`)
- `require-mod` (true): kick players who join without the mod. Give `authoritysmp.bypassmod` to let someone in anyway.
- `mod-link`: download link shown in the kick message.
- `mod-visuals` (true): use the mod visuals for Crimson Ray, Blood Clots, Frost Ring, Infernal Body and Blazing Jets (false = the old particles), and the extra mod effects on Briar Prison.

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
