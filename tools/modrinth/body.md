# VoidClip

*You noclipped out of reality. It is quiet here. It is never quiet here.*

A liminal horror mod built on the Backrooms. It doesn't rely on jumpscares: the dread comes from silence, echo, and things being slightly wrong.

## Getting in
You can't walk in. Every so often reality gets thin and you **noclip**: on a random step, after sprinting too long, after standing still too long, or while swimming. You glitch through the floor, spin, hit the ground hard, and stand up on a wet carpet you've never seen before.

Each noclip takes you **one level deeper**, never back up.

## The levels
Level 0, 0.2, 1 to 11, 13, 14, 18, 19, 20, 21, 37, 52, 64, 94, 188, 283, 324, 999, 3999, Level !, the Hub that connects them through its doors, and, if you're unlucky, **Level Fun =)**: balloons, cake, smiley faces on the walls, a party in the next room, and Partygoers who only move when you aren't looking. Do not eat the cake. Finding the way out is the hard part. Or **Level Brick**: a sunny, studded, plastic world from an old building game that nobody has joined in years, full of Noobs that never move. Don't stay too long. Infinite apartments with one door left open, an empty hospital ward, a nursery built for something much bigger than you, an attic, a parking garage, an airport after the last flight, school halls, a dead mall, endless waiting rooms. Every ceiling is a little too high and every corridor a little too wide. There's no sky and no day or night. Just the fluorescent hum, and sounds from rooms you aren't in: a door closing far away, footsteps two rooms over, someone talking too far off to make out. Never music.

## Everything echoes
Footsteps, eating, opening your inventory, getting hurt. Every level has its own acoustics, from the wet echo of Level 0 to Level 324, where sounds come back seconds later from behind you. Your footsteps keep going for one more step after you stop.

With **Simple Voice Chat**, your own voice echoes back too, from the wrong direction, a little different the longer you stay. Whispering still echoes. There is no quiet.

## Things live here
Most levels have something in it: Bacteria, Smilers, Crawlers, Skin-Stealers, Hounds, Deathmoths and more. Some hunt by sound, some freeze when you look at them, some only turn toward you when you look away, and some stand facing the wall. Level 324 has nothing in it. That's the point.

The **Skin-Stealer** looks like someone on your server, walks like them, holds what they're holding and crouches at you the way they do. With Simple Voice Chat it can say something they said.

## Voice mimicry and privacy
With Simple Voice Chat, the server keeps at most 10 seconds of each speaking player's voice while they're inside the backrooms, so a Skin-Stealer can borrow it. It's kept **in memory only**, never written to disk or logged, and dropped when you leave the backrooms or disconnect. Server owners can turn it off with `skinStealerVoiceMimic = false` in `config/voidclip-common.toml`; any player can refuse for their own voice with `/voidclip voicemimic off`.

## You bring it home
Getting out costs you. Trauma stacks, survives death, and stays with you. After your first visit, the overworld is never the same: it's silent, nothing spawns near you, and sometimes there's a hum in the distance or a shape in a dark corner.

## Requirements
- Minecraft 1.21.1, NeoForge 21.1.x
- Optional: Simple Voice Chat (voice echo, Skin-Stealer voice mimicry), Veil (full post-processing shaders)

## Accessibility
Getting grabbed makes the screen flash black and white. Set `reduceFlashing = true` in `config/voidclip-client.toml` to replace it with a slow pulse.

## Disclosure
VoidClip was made with the help of AI (Anthropic's Claude), working from my design and direction, then played and tested by me.

Source (MIT): https://github.com/jdj212223-ctrl/voidclip
