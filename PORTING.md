# Porting notes (Skript -> Java)

The plugin is a hand port of the Authority SMP Skript scripts (authorityMain, wrath, wrathUltimate, heat, sky,
skyUltimate, life, corruption, scythe, shrineTiers). These notes are the conventions every file follows.

## Conventions
- **Variables** keep their Skript names: `Vars.get("elixir::" + uuid)`, `Vars.list("skills::" + uuid)`.
  Names starting with `-` are memory only. Unset = `null`, and the helpers (`Vars.gt/ge/lt/le/eq`) are false for
  unset values, like Skript. `Vars.add` on an unset value starts from 0.
- **Health and damage are in hearts** everywhere in `U` (Skript's unit). `U.damage(e, 2)` = 2 hearts = 4 HP.
- **Text** uses the scripts' format: `&` codes and `<##RRGGBB>`. `Txt.c()` builds the component (not italic unless
  `&o`). `Txt.n()` prints numbers like Skript (no `.0`).
- **Particles**: `Fx.draw(count, particle, loc, offset, extra, data, force)` = SkBee's `draw ... with offset ... with extra ... with force`.
  `Fx.dust(count, color, size, loc, offset, extra, force)` = `draw x of dust using dustOption(color, size)`.
- **Sounds**: `Fx.sound(key, vol, pitch, loc|entity)` = `play sound ... at`; `Fx.soundTo(...)` = `play sound ... to player`.
- **Vectors**: `Vec.sph(r, yaw, pitch)` = `spherical vector with radius r, yaw y, pitch p` (Skript 2.10+ = Minecraft yaw/pitch).
  `Vec.addYaw(v, d)` = `add d to yaw of v` (changes v in place).
- **Waits**: `Sched.later(ticks, ...)`, `Sched.repeat(times, everyTicks, i -> {...; return keepGoing;}, then)`.
- **Menus**: `Gui.create(id, rows, title)`; click handlers check `Gui.is(e.getView().getTopInventory(), id)`.
- **Commands**: `Cmd.register(name, aliases, opOnly, run, tab)`.
- Skript's `attacker` = `Core.attacker(event)` (projectile shooter resolved).

## Status
See the commit history; each authority file is ported into `dev.authoritysmp.auth.<Name>`.
