package com.voidclip.entity.mimic;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * How someone moves. Watched every tick while they're in the backrooms, so a Skin-Stealer wearing them can move
 * the same way: as fast, as twitchy, as fond of jumping, with the same pauses and the same habit of looking back.
 *
 * Two halves. {@link Stats} are running averages (how often they sprint, how long they stop for, how fast they turn
 * their head). {@link Clip}s are short recordings of what their keys and mouse actually did, a couple of seconds
 * each, so the stealer can play their movement back literally.
 *
 * Memory only, like the voice: nothing is saved, and it is dropped when the player logs out.
 */
public final class MovementHabits {
    /** One tick of input, in the player's own frame: which keys, how far the mouse moved. */
    public record Frame(byte forward, byte strafe, float dYaw, float pitch, boolean jump, boolean sneak, boolean sprint,
                        boolean swing) {}

    public record Clip(Frame[] frames, boolean moving) {}

    /** Running averages, starting from a generic player so a stealer always has something to go on. */
    public static final class Stats {
        public double moveFrac = 0.65;
        public double sprintFrac = 0.45;
        public double sneakFrac = 0.02;
        public double strafeFrac = 0.15;
        public double backFrac = 0.03;
        /** Jumps per second of moving. Some people bunny-hop everywhere. */
        public double jumpRate = 0.18;
        public double swingRate = 0.05;
        /** Sneak presses per second, any time: the crouch-spam people do at each other. */
        public double crouchTapRate = 0.02;
        /** Degrees of head turn per tick, standing still and on the move. */
        public double idleTurn = 2.5;
        public double moveTurn = 3.5;
        public double pitch = 8;
        /** Average length of a stop and of a walk, in ticks. */
        public double pauseLen = 35;
        public double walkLen = 140;
        /** Fraction of ticks with a sharp flick of the mouse (over 25 degrees). */
        public double flickFrac = 0.02;
        public int samples;

        Stats copy() {
            Stats s = new Stats();
            s.moveFrac = moveFrac; s.sprintFrac = sprintFrac; s.sneakFrac = sneakFrac; s.strafeFrac = strafeFrac;
            s.backFrac = backFrac; s.jumpRate = jumpRate; s.swingRate = swingRate; s.crouchTapRate = crouchTapRate;
            s.idleTurn = idleTurn; s.moveTurn = moveTurn; s.pitch = pitch; s.pauseLen = pauseLen; s.walkLen = walkLen;
            s.flickFrac = flickFrac; s.samples = samples;
            return s;
        }
    }

    private static final int CLIP_LEN = 50;
    private static final int MAX_CLIPS = 24;
    /** About two minutes of watching before the averages are mostly theirs. */
    private static final double ALPHA = 1.0 / 2400;

    private static final class Watch {
        final Stats stats = new Stats();
        final ArrayDeque<Clip> clips = new ArrayDeque<>();
        final List<Frame> recording = new ArrayList<>();
        Vec3 lastPos;
        float lastYaw;
        boolean lastGround = true, lastSneak, lastSwing, lastMoving;
        int runLen;
        int movingInClip;
    }

    private static final Map<UUID, Watch> WATCHED = new ConcurrentHashMap<>();

    private MovementHabits() {}

    /** Server thread, every tick, for players inside. */
    public static void observe(ServerPlayer p) {
        if (p.isSpectator() || p.isPassenger() || p.getAbilities().flying || p.isFallFlying()) return;
        Watch w = WATCHED.computeIfAbsent(p.getUUID(), u -> new Watch());
        Vec3 pos = p.position();
        float yaw = p.getYRot();
        if (w.lastPos == null || pos.distanceToSqr(w.lastPos) > 4) { // first tick, or a teleport
            w.lastPos = pos;
            w.lastYaw = yaw;
            w.recording.clear();
            return;
        }
        double dx = pos.x() - w.lastPos.x, dz = pos.z() - w.lastPos.z, dy = pos.y - w.lastPos.y;
        float dYaw = Mth.wrapDegrees(yaw - w.lastYaw);
        double speed = Math.sqrt(dx * dx + dz * dz);
        boolean moving = speed > 0.03;

        // Which keys would have done that: the motion in the player's own frame, quantised like a keyboard.
        byte fwd = 0, str = 0;
        if (moving) {
            double rad = Math.toRadians(yaw);
            double f = -Math.sin(rad) * dx + Math.cos(rad) * dz;
            double l = Math.cos(rad) * dx + Math.sin(rad) * dz;
            double m = Math.max(Math.abs(f), Math.abs(l));
            if (Math.abs(f) > m * 0.4) fwd = (byte) Math.signum(f);
            if (Math.abs(l) > m * 0.4) str = (byte) Math.signum(l);
        }
        boolean ground = p.onGround();
        boolean jump = w.lastGround && !ground && dy > 0.2;
        boolean sneak = p.isShiftKeyDown();
        boolean swing = p.swinging && !w.lastSwing;
        boolean sprint = p.isSprinting();

        Stats s = w.stats;
        s.samples++;
        s.moveFrac = ema(s.moveFrac, moving ? 1 : 0);
        s.sneakFrac = ema(s.sneakFrac, sneak ? 1 : 0);
        s.swingRate = ema(s.swingRate, swing ? 20 : 0);
        s.crouchTapRate = ema(s.crouchTapRate, sneak && !w.lastSneak ? 20 : 0);
        s.pitch = ema(s.pitch, p.getXRot());
        s.flickFrac = ema(s.flickFrac, Math.abs(dYaw) > 25 ? 1 : 0);
        if (moving) {
            s.sprintFrac = ema(s.sprintFrac, sprint ? 1 : 0);
            s.strafeFrac = ema(s.strafeFrac, str != 0 ? 1 : 0);
            s.backFrac = ema(s.backFrac, fwd < 0 ? 1 : 0);
            s.jumpRate = ema(s.jumpRate, jump ? 20 : 0);
            s.moveTurn = ema(s.moveTurn, Math.min(45, Math.abs(dYaw)));
        } else {
            s.idleTurn = ema(s.idleTurn, Math.min(45, Math.abs(dYaw)));
        }
        if (moving == w.lastMoving) {
            w.runLen++;
        } else {
            // A stop or a walk just ended: how long did it last?
            if (w.lastMoving) s.walkLen = s.walkLen + (Math.min(w.runLen, 1200) - s.walkLen) * 0.08;
            else s.pauseLen = s.pauseLen + (Math.min(w.runLen, 600) - s.pauseLen) * 0.08;
            w.runLen = 1;
        }

        // Clips: a couple of seconds at a time, kept if anything happened in them.
        w.recording.add(new Frame(fwd, str, dYaw, p.getXRot(), jump, sneak, sprint, swing));
        if (moving) w.movingInClip++;
        if (w.recording.size() >= CLIP_LEN) {
            boolean interesting = w.movingInClip > 10 || w.recording.stream().anyMatch(f -> f.sneak || f.swing || Math.abs(f.dYaw) > 8);
            if (interesting) {
                synchronized (w.clips) {
                    if (w.clips.size() >= MAX_CLIPS) w.clips.pollFirst();
                    w.clips.addLast(new Clip(w.recording.toArray(new Frame[0]), w.movingInClip > 25));
                }
            }
            w.recording.clear();
            w.movingInClip = 0;
        }

        w.lastPos = pos;
        w.lastYaw = yaw;
        w.lastGround = ground;
        w.lastSneak = sneak;
        w.lastSwing = p.swinging;
        w.lastMoving = moving;
    }

    private static double ema(double avg, double v) {
        return avg + (v - avg) * ALPHA * 4; // faster than ALPHA at first; see Stats.samples for confidence
    }

    /** A copy of what's known about how this player moves. Generic if they've never been watched. */
    public static Stats stats(@Nullable UUID player) {
        Watch w = player == null ? null : WATCHED.get(player);
        return w == null ? new Stats() : w.stats.copy();
    }

    /** One of their recorded clips, or null. {@code moving}: a walk rather than standing about. */
    @Nullable
    public static Clip clip(@Nullable UUID player, boolean moving) {
        Watch w = player == null ? null : WATCHED.get(player);
        if (w == null) return null;
        synchronized (w.clips) {
            List<Clip> match = w.clips.stream().filter(c -> c.moving == moving).toList();
            if (match.isEmpty()) return null;
            return match.get(ThreadLocalRandom.current().nextInt(match.size()));
        }
    }

    public static int clipCount(@Nullable UUID player) {
        Watch w = player == null ? null : WATCHED.get(player);
        if (w == null) return 0;
        synchronized (w.clips) {
            return w.clips.size();
        }
    }

    public static void forget(UUID player) {
        WATCHED.remove(player);
    }
}
