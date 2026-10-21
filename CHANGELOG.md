# Changelog

## 2.0.0

More levels, more quiet, more wrong.

### Levels
- Ten new levels: **0.2** (Level 0 gone off: stained wallpaper, rotten carpet, missing ceiling tiles, a lower
  ceiling), **13** (infinite apartments; some doors are open and every apartment is the same), **14** (an empty
  hospital ward), **18** (childhood memories: a nursery at the wrong scale, tables you can stand under), **19**
  (an attic, gable after gable), **20** (a parking garage), **21** (an airport terminal at night, PA announcements
  nobody can understand), **52** (school halls, lockers, classrooms), **64** (a dead mall under black skylights) and
  **283** (the last room: waiting rooms, chairs facing a door that doesn't open).
- **Level Fun =)**: bright party rooms that are wrong. Colourful carpet, balloons against the ceiling, bunting,
  cakes with candles nobody lit, smiley faces on the walls, every light working, and a party playing in the next
  room: upbeat, four to the floor, a little out of tune, muffled through the wall. It is off the noclip chain:
  you get there rarely, by noclipping out of Level 0 (`levelFunChance`, default 4%) or through one hub door. There
  are no exit signs. The only exit is a door papered over in the same wallpaper, about one per few hundred rooms;
  noclipping out takes you on to Level 0.2. Its inhabitants are the **Partygoers**: smiling yellow figures that
  hold perfectly still while you look at them and come closer while you don't, and talk to you in chat as
  `<=)>`: "Hey! :D let's party!".
- They sit in the noclip chain between the old levels in numeric order; Level ! is still last. The hub has a second
  wall of doors, so every level has one.
- Level 0 and 4 sometimes open out into halls with no inner walls at all.
- **Existing worlds:** nothing moves. The original twenty levels keep their X positions (`BAND` is still 2^20); the
  new ones live on negative X. The "deepest level reached" saved on each player is a position in the noclip chain,
  and the chain gained stops (0.2 after 0, 13 to 21 after 11, 52 after 37, 283 after 188), so for 0.1 players it
  now points at the same level or a few stops earlier. That only affects where noclipping out of the hub sends you.

### Skin-Stealer
- Uses the real player model, arm shape included, and moves like a player: walks, strolls, looks around, follows
  at a polite distance, holds and wears copies of what its target has, crouches at you once when you look at it,
  and shows its name like a player. The frozen arms and head snaps only appear once it reveals itself (turn your
  back on it up close, hit it, or keep it company long enough). Also spawns on Level 13.
- **Voice mimicry** (Simple Voice Chat): it replays a few seconds of something the mimicked player actually said,
  from its own position, slowed, lowered and garbled. The server keeps at most 10 s of each speaking player's voice
  in memory only, never on disk or in logs, dropped on leaving the backrooms, disconnecting, opting out or server
  stop. Server toggle `skinStealerVoiceMimic` in `voidclip-common.toml` (default on); per player
  `/voidclip voicemimic off` (no op needed). Without SVC nothing changes.

### Entities
- The gaunt body (Bacteria, Duller, Phantom, Faceling, Clown, Librarian, [REDACTED], apparitions) has a neck, a
  small high head, sloping shoulders and arms past the knees. It doesn't sway; the head jumps between angles instead
  of tracking, tips over too far now and then, and the arms never swing. New skins.
- Duller faces the wall when idle. Faceling turns toward you only while you aren't looking. Librarian shushes
  runners and comes for them. Bacteria stands and listens longer. The Smiler's grin widens as you get close.
- New sounds: Skin-Stealer reveal, Librarian shush, wet breathing under the Bacteria, a whisper in vowel shapes for
  the Phantom.

### Blocks and feel
- Block textures rebuilt from tileable noise: carpet pile, grout, water stains with tide marks, cracks, mould.
- New blocks: stained ceiling tile, ceiling vent, stained wallpaper, rotten carpet, apartment wallpaper and carpet,
  linoleum, ward wall, nursery wallpaper, playroom carpet, cardboard box, parking line, terminal carpet, mall tile,
  waiting room wall, locker, chalkboard, and wall fixtures: outlet, wall vent and a lit exit sign.
- Per-level ambience from rooms you aren't in: distant doors, vents, footsteps, murmuring, relays, knocking,
  creaking, lockers, a shopping cart, a TV between channels, PA chimes. Never music.

### Fixes
- Payloads are only sent to connections that support them (fake players no longer throw).

### Commands
- `/voidclip voicemimic [on|off]` is available to everyone; the other subcommands still need op.

## 0.1.0

First release.
