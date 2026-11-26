# Changelog

## 2.4.0

The biggest one yet: six new levels, a Skin-Stealer that really passes for a person, a far better borrowed voice, and
a second edition of the mod for **NeoForge 26.1.2**.

### Six new levels
All in the noclip chain, all behind a hub door, all with their own fog, colour grade, echo and distant ambience.
- **Level 15, the Laundromat.** Miles of it. Rows of washing machines stacked two high, folding tables, plastic
  chairs facing the machines as if someone's waiting for a load. Every machine sounds like it's running. Someone you
  know is doing their laundry here.
- **Level 22, the Stairwells.** Concrete stairwells side by side, connected at the bottom. Stairs spiral up past
  painted-shut landing doors (a few aren't), a waist-high rail, and a shaft down the middle with something flat and
  black at the bottom. Up has no top. A friend's voice, a few flights up, is coming down.
- **Level 26, the Drowned Offices.** The offices again, the floor gone soft under standing water, the ceiling stained
  from years of dripping. Something lives in the deeper puddles.
- **Level 33, the Server Farm.** Aisles of server racks with blinking lights on a raised floor, cable trays overhead,
  cold blue, the hum of fans serving nobody.
- **Level 40, the Cinema.** Auditoriums between showings: a lit screen with nothing on it, rows of red seats raked up
  into the dark, velvet walls, side doors onto the next screen along. Some of the faces in the seats turn round.
- **Level 55, the Tunnels.** Service tunnels barely tall enough, pipes overhead, emergency lights, your own footsteps
  coming back from both ends.
- New blocks: Laundromat Tile, Washing Machine, Stairwell Wall, Raised Floor, Server Rack, Theatre Carpet, Velvet
  Curtain, Projector Screen. New ambience: an empty washing machine spinning, a projector running without film.

### The Skin-Stealer, rebuilt
- **It moves like a player, because it uses a player's controls.** It has a virtual keyboard and mouse: W/A/S/D keys
  relative to where it's looking, a mouse that turns with a little lag and a little shake, sprint only going forwards,
  sneaking at a player's sneak speed, and exactly a player's walking physics (4.3 blocks a second walking, it's
  measured in the tests). No more gliding from block to block: it steers, cuts corners, rounds turns, glances into
  side passages, looks over its shoulder, stops for no reason and looks around, jumps up steps and sometimes just for
  fun.
- **It copies how you move.** VoidClip watches how each player moves: how often they sprint, strafe, jump, crouch-spam
  and swing, how long they stop for, how fast they flick their mouse. A Skin-Stealer wearing you moves with your
  habits, and every so often replays a couple of seconds of exactly what your keys and mouse did. (Memory only, never
  saved, gone when you log out.)
- **Hit it and it doesn't fight back.** It flinches, backs away from you holding S with a few crouches, the way a
  person would, and keeps pretending. Keep hitting it and it runs, and when nobody's looking it's gone. Being hit no
  longer makes it reveal itself; for 30 seconds after a hit it won't reveal at all, so it never looks like
  retaliation. (It still drops the act if you turn your back on it up close.)
- It keeps company with you at a polite distance, looks where you're looking, gets bored and wanders off and drifts
  back, and its name tag shows like a player's (hidden while it crouches, gone when it stops pretending).
- Turning your back is now judged by where you're facing, not by whether a washing machine is in the way.

### Its voice (Simple Voice Chat)
- **Whole phrases.** Your speech is kept as whole phrases, cut at your pauses, with the pauses between words kept,
  instead of random slices. Same privacy rules as before: at most 10 seconds per player, memory only, never on disk or
  in a log, dropped when you leave the backrooms, log out or opt out (`/voidclip voicemimic off`), server-wide switch
  `skinStealerVoiceMimic`.
- **At the right moments.** It answers you a moment after you stop talking (never with what you just said), calls
  you from around a corner when it's out of sight, makes small talk when you're looking at it, yelps when you hit it,
  and its voice goes with it when it stops pretending. It never talks over you.
- **Distance and echo, per listener.** Everyone near it hears their own version: far voices lose their highs and
  gain more of the room; through a wall or round a corner it's muffled; every level's echo is applied (the stairwells
  ring, the tunnels flutter, the cinema swallows it). Close up and in plain sight it's very nearly just you: the
  "garbling" is now rare and subtle, a hair of pitch and the odd caught syllable.

### NeoForge 26.1.2 edition
- VoidClip now also builds for **NeoForge 26.1.2** (Java 25), from `neoforge-26.1.2/`, with everything above.
  Differences: Veil isn't available on 26.1, so that edition uses the vanilla "wrongness" post effect only; spawn
  eggs have their own textures (26.1 dropped tinted eggs).
- GitHub Actions builds and tests both editions on every push.

### For testers (op)
- `/voidclip mimic spawn` puts a Skin-Stealer wearing you six blocks ahead; `/voidclip mimic info` shows what it has
  learnt about how you move and what it's doing; `/voidclip mimic testvoice` feeds it a made-up synthetic voice (not
  yours) so the voice path can be heard without a microphone.

## 2.3.0

- **It grabs back.** When you struggle free of a Bacteria, there's a 1 in 4 chance it isn't done with you and grabs
  you straight back: a second grab, second trauma stack and all. Unless you're wearing
  Chromeflesh's exoskeleton: then there's a snap, a burst of black, the Bacteria dies, and
  everyone within 32 blocks reads "The Bacteria tried again. Its hands did not survive the exoskeleton." (Chromeflesh
  is not required; VoidClip just looks for `chromeflesh:exoskeleton` in your chest slot.)

## 2.2.1

### Fixes
- **Grabs can be escaped again.** Filling the struggle bar (Bacteria, the Thing on Level 9) never let you go: the
  grip tightened a little every tick before the bar was checked, so a full bar was never quite full and every grab
  ended with you being taken. A full bar now frees you on the next tick.
- Fake players from other mods (deployers, turtles and the like) no longer crash VoidClip's packet sending.

## 2.2.0

### Level Fun: do not eat the cake
- Level Fun's cakes are now their own block. It looks exactly like a candle cake, and it's the only cake this
  applies to; vanilla cakes are untouched.
- Take a bite and you start turning into cake. You have a minute (a "frosting..." countdown over the hotbar,
  Partygoers cheering you on in chat, slowness and then nausea as it goes). Get out of Level Fun in time, by the
  hidden door or by noclipping, and it stops. Don't, and you die as "<you> became the cake =)", leaving a fresh cake
  where you stood.
- Partygoers' hits now count as the party's: if one kills you, "<you> is part of the party now =)", and there's a
  cake where you fell. Items drop as usual.

## 2.1.0

### Level Brick
- A new off-chain level in the style of a 2008-2013 brick-building game (original art and sounds; no real game's
  name, logo or assets). Studded plastic in primary colours on a grey studded baseplate, a flat pale-blue sky far
  overhead, everything evenly lit from everywhere like noon in a game with no shadows. Mostly huge empty flats; here
  and there a row of spawn pads for players who aren't coming, an empty obby rising to a flag nobody will see, an
  abandoned "free model" house, half-built walls, and unanchored parts hanging in the air where they were dropped.
- Quiet: a plastic figure toppling somewhere far off with a round little grunt, and the hum of a server nobody is on.
- Reached rarely: noclipping out of Level 0.2 (`levelBrickChance`, default 3%) or through a hub door. Exits: exit
  doors inside some houses and in free-standing frames near the spawn pads; noclipping out leads on to Level 1.
- **Noobs** stand around the map in the default colours. They never move and can't be hurt.
- **The hatch.** Stay too long (`brickHatchSeconds`, default 9 minutes, 40 s less per trauma stack, never under 4)
  and, a minute before, the Noobs' heads start turning to follow you. Five seconds before, one of them shakes and
  splits. Then **the Dither** comes out: black and white only, dithered, three blocks tall, six arms, a head set off
  to one side, its parts slipping out of place like a bad signal. It is fast and it hurts. It can't fit through a
  door, so get inside a house or behind something: out of its sight for six seconds and it loses you; alone for
  thirty it comes apart. Peek out while it's looking and it has you again. Or run for an exit, or noclip.
- The 60 s arrival grace applies to Noobs as to everything else; the hatch clock can't run out within it.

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
