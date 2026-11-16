# AuthoritySMP (Java plugin)

A Paper plugin port of the Authority SMP Skript scripts (authorityMain, wrath, wrathUltimate, heat, sky,
skyUltimate, life, corruption, scythe, shrineTiers). Private: do not redistribute (see the copyright notes in
the original scripts).

## Getting the jar
Every push builds the plugin on GitHub Actions.
1. Open the repository on GitHub and go to the **Actions** tab.
2. Click the newest run of **Build** with a green check.
3. Scroll down to **Artifacts** and download **AuthoritySMP** (a zip with `AuthoritySMP.jar` inside).

## Installing
- Server: Paper 26.2 (Java 25).
- Put `AuthoritySMP.jar` in `plugins/`.
- **Remove the old Authority `.sk` scripts** from `plugins/Skript/scripts` (or rename them to start with `-`),
  otherwise every ability runs twice. Skript and its addons are not needed by this plugin.
- The resource pack is unchanged - keep serving it the way you do now.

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
