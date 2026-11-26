package com.voidclip.entity.mimic;

import com.voidclip.entity.BackroomsMonster;
import com.voidclip.entity.SkinStealer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * Being someone. Walks where a person would walk, the way the person it's wearing walks: stops when they'd stop,
 * looks back when they'd look back, sprints if they sprint, bunny-hops if they bunny-hop, and every so often moves
 * exactly the way they once moved, keys and mouse and all ({@link MovementHabits}). Hit it and it acts hit.
 */
public final class PlayerlikeGoal extends Goal {
    private enum Mode { WANDER, APPROACH, LINGER, HESITATE, REPLAY, BACK_OFF, FLEE, PUPPET }

    private final SkinStealer mob;
    private final PlayerMotor motor;
    private Mode mode = Mode.WANDER;
    private MovementHabits.Stats habits = new MovementHabits.Stats();
    private int timer;

    // walking
    @Nullable private Path path;
    private int node;
    @Nullable private BlockPos goal;
    private int repath, stuck;
    private Vec3 lastPos = Vec3.ZERO;
    private float lastMoveYaw = Float.NaN;

    // glances: looking somewhere other than where you're going, for a moment
    private int glance;
    @Nullable private Vec3 glanceAt;
    private float glanceYaw;

    // replay
    @Nullable private MovementHabits.Frame[] clip;
    private int clipAt;

    // linger
    private double polite = 4;
    private int fidget;
    private boolean greeted;

    // being hit
    @Nullable private Player struckBy;
    private int hits, lastHit = -1000, gone;

    public PlayerlikeGoal(SkinStealer mob, PlayerMotor motor) {
        this.mob = mob;
        this.motor = motor;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return !mob.revealed();
    }

    @Override
    public boolean canContinueToUse() {
        return !mob.revealed();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        motor.sync();
        mob.getNavigation().stop();
        refreshHabits();
    }

    @Override
    public void stop() {
        motor.release();
        motor.sneak = false;
        motor.sprint = false;
        motor.tick();
        path = null;
    }

    private byte puppetFwd, puppetStrafe;
    private boolean puppetSprint;

    /** Tests: hold these keys for this long, nothing else. */
    public void puppet(byte forward, byte strafe, boolean sprint, int ticks) {
        mode = Mode.PUPPET;
        puppetFwd = forward;
        puppetStrafe = strafe;
        puppetSprint = sprint;
        timer = ticks;
        motor.lookYaw(motor.yaw, 0);
    }

    public String modeName() {
        return mode.name();
    }

    private void refreshHabits() {
        habits = MovementHabits.stats(mob.mimic().orElse(null));
        motor.tune(habits);
        polite = 3.2 + mob.getRandom().nextDouble() * 2.2;
    }

    // ------------------------------------------------------------------------------------------------ being hit

    /** Flinch, back away, keep pretending. Never fight back. */
    public void struck(@Nullable Player by) {
        int now = mob.tickCount;
        hits = now - lastHit < 300 ? hits + 1 : 1;
        lastHit = now;
        struckBy = by;
        clip = null;
        path = null;
        // The flinch: head snaps down and away, the way a camera does when you take a hit.
        motor.nudge((float) mob.getRandom().nextGaussian() * 14f, Mth.clamp(motor.pitch + 18f, -80, 80));
        motor.sneak = false;
        boolean low = mob.getHealth() < mob.getMaxHealth() * 0.4f;
        if (hits >= 3 || low) {
            mode = Mode.FLEE;
            timer = 20 * 12;
            gone = 0;
        } else {
            mode = Mode.BACK_OFF;
            timer = 18 + mob.getRandom().nextInt(18);
        }
    }

    // ------------------------------------------------------------------------------------------------ the tick

    @Override
    public void tick() {
        if (mob.tickCount % 200 == 0) refreshHabits();
        Player target = mob.getTarget() instanceof Player p && BackroomsMonster.targetable(p) && mob.distanceToSqr(p) < 40 * 40 ? p : null;
        if (target == null) {
            // Whoever's nearby and in view (or very close) is who it's keeping company with.
            Player near = mob.level().getNearestPlayer(mob, 32);
            if (near != null && BackroomsMonster.targetable(near) && (mob.distanceToSqr(near) < 12 * 12 || mob.hasLineOfSight(near))) target = near;
        }
        switch (mode) {
            case BACK_OFF -> backOff();
            case FLEE -> flee();
            case HESITATE -> hesitate(target);
            case REPLAY -> replay(target);
            case PUPPET -> {
                motor.keys(puppetFwd, puppetStrafe);
                motor.sprint = puppetSprint;
                if (--timer <= 0) {
                    motor.release();
                    mode = Mode.HESITATE;
                    timer = 40;
                }
            }
            default -> {
                if (bored > 0 && (target == null || mob.distanceTo(target) < 30)) bored--;
                else bored = 0;
                boolean engage = target != null && bored == 0 && (mode != Mode.WANDER || mob.distanceTo(target) < 24);
                if (engage) {
                    if (mob.distanceTo(target) > polite + 1.5) approach(target);
                    else linger(target);
                } else {
                    wander();
                }
            }
        }
        motor.tick();
        trackStuck();
    }

    private void backOff() {
        Player by = struckBy;
        if (by != null && by.isAlive()) motor.lookAt(by.getEyePosition());
        // Backing off the way you would: S held, a little A or D, a few crouches as if to say "stop".
        byte strafe = (byte) (timer % 14 < 7 ? (mob.getId() % 2 == 0 ? 1 : -1) : 0);
        motor.keys((byte) -1, strafe);
        motor.sprint = false;
        if (habits.crouchTapRate > 0.05 || mob.getRandom().nextInt(3) == 0) motor.sneak = timer % 6 < 3 && timer > 8;
        if (--timer <= 0) {
            motor.sneak = false;
            motor.release();
            mode = Mode.HESITATE;
            timer = 20 + mob.getRandom().nextInt(30);
        }
    }

    private void flee() {
        Player by = struckBy;
        motor.sneak = false;
        motor.sprint = true;
        if (path == null || path.isDone() || repath-- <= 0) {
            Vec3 away = by != null ? DefaultRandomPos.getPosAway(mob, 24, 6, by.position()) : LandRandomPos.getPos(mob, 24, 6);
            if (away != null) setGoal(BlockPos.containing(away));
            repath = 60;
        }
        if (!followPath(true)) motor.release();
        // Out of sight, far enough, nobody looking: it was never there.
        double d = by != null ? mob.distanceTo(by) : 99;
        boolean seen = by != null && mob.hasLineOfSight(by) && BackroomsMonster.isLookingAt(by, mob, 0.5);
        gone = d > 14 && !seen ? gone + 1 : 0;
        if (gone > 40 || --timer <= 0 && !seen) {
            mob.vanish();
        }
    }

    private void hesitate(@Nullable Player target) {
        motor.release();
        motor.sprint = false;
        lookAround(target, 0.03);
        if (--timer <= 0) mode = target != null ? Mode.APPROACH : Mode.WANDER;
    }

    private void approach(Player target) {
        mode = Mode.APPROACH;
        double d = mob.distanceTo(target);
        if (goal == null || repath-- <= 0 || goal.distSqr(target.blockPosition()) > 9) {
            setGoal(target.blockPosition());
            repath = 15 + mob.getRandom().nextInt(15);
            // Far away and they're a runner: run. Close: walk, like you'd walk up to a friend.
            motor.sprint = d > 12 && mob.getRandom().nextDouble() < habits.sprintFrac + 0.1;
        }
        if (d < 8) motor.sprint = false;
        if (!followPath(false)) {
            motor.release();
            lookAround(target, 0.02);
        }
        maybeHesitate();
    }

    private void linger(Player target) {
        if (mode != Mode.LINGER) {
            mode = Mode.LINGER;
            fidget = 20 + mob.getRandom().nextInt(40);
            timer = (int) (habits.walkLen * (1 + mob.getRandom().nextDouble() * 2)) + 200;
        }
        motor.sprint = false;
        double d = mob.distanceTo(target);
        // Mostly looking at them. Now and then at whatever they're looking at, like a friend would.
        if (glance > 0) {
            glance--;
            if (glanceAt != null) motor.lookAt(glanceAt);
            else motor.lookYaw(glanceYaw, (float) habits.pitch);
        } else {
            motor.lookAt(target.getEyePosition().add(0, -0.1, 0));
            if (mob.getRandom().nextInt(90) == 0) {
                glance = 15 + mob.getRandom().nextInt(35);
                if (mob.getRandom().nextBoolean()) {
                    HitResult hit = target.pick(20, 1f, false);
                    glanceAt = hit.getLocation();
                } else {
                    glanceAt = null;
                    glanceYaw = motor.yaw + (mob.getRandom().nextBoolean() ? 1 : -1) * (40 + mob.getRandom().nextInt(100));
                }
            }
        }
        // Keep a polite distance: a step back if they come too close, a step in if they drift.
        if (d < polite - 1.2) motor.go(yawTo(target.position()) + 180);
        else if (d > polite + 1.0) motor.go(yawTo(target.position()));
        else motor.release();

        // The greeting: crouch at them, the first time they look over.
        if (!greeted && BackroomsMonster.isLookingAt(target, mob, 0.97)) {
            greeted = true;
            fidget = 0;
            crouchTaps = 3 + mob.getRandom().nextInt(2);
        }
        if (crouchTaps > 0) {
            motor.sneak = (mob.tickCount / 3) % 2 == 0;
            if (!motor.sneak && (mob.tickCount / 3) % 2 == 1 && mob.tickCount % 3 == 0) crouchTaps--;
        } else {
            motor.sneak = false;
        }
        if (--fidget <= 0) {
            fidget = 20 + mob.getRandom().nextInt(80);
            double roll = mob.getRandom().nextDouble();
            if (roll < habits.swingRate * 3 + 0.05) mob.swing(InteractionHand.MAIN_HAND);
            else if (roll < 0.25 + habits.jumpRate) motor.jump();
            else if (roll < 0.6 && startReplay(false)) return;
        }
        // They get bored. They wander off for a while, the way people do.
        if (--timer <= 0) {
            mode = Mode.WANDER;
            goal = null;
            bored = 100 + mob.getRandom().nextInt(200);
        }
    }

    private int crouchTaps, bored;

    private void wander() {
        mode = Mode.WANDER;
        motor.sneak = false;
        if (goal == null || path == null || path.isDone() || repath-- <= 0) {
            // Down the corridor, mostly: people walk where they're already facing. If someone's around, it drifts
            // their way, the way you'd drift toward a voice.
            Vec3 ahead = mob.position().add(Vec3.directionFromRotation(0, motor.yaw).scale(12));
            Player near = mob.level().getNearestPlayer(mob, 48);
            if (near != null && BackroomsMonster.targetable(near) && bored == 0 && mob.getRandom().nextFloat() < 0.75f) ahead = near.position();
            Vec3 pos = mob.getRandom().nextFloat() < 0.7 ? LandRandomPos.getPosTowards(mob, 18, 4, ahead) : LandRandomPos.getPos(mob, 18, 4);
            if (pos != null) setGoal(BlockPos.containing(pos));
            repath = 200;
            motor.sprint = mob.getRandom().nextDouble() < habits.sprintFrac * 0.6;
            if (mob.getRandom().nextFloat() < 0.35 && startReplay(true)) return;
        }
        if (!followPath(false)) {
            motor.release();
            lookAround(null, 0.04);
            if (mob.getRandom().nextInt(40) == 0) goal = null;
        }
        maybeHesitate();
    }

    private void maybeHesitate() {
        if (!motor.holdingKeys()) return;
        // Stopping for no reason: as often as they stop, for about as long.
        if (mob.getRandom().nextDouble() < 1.0 / Math.max(40, habits.walkLen)) {
            mode = Mode.HESITATE;
            timer = (int) Mth.clamp(habits.pauseLen * (0.4 + mob.getRandom().nextDouble()), 12, 90);
        }
    }

    private void lookAround(@Nullable Player target, double chance) {
        if (glance > 0) {
            glance--;
            return;
        }
        if (mob.getRandom().nextDouble() < chance + habits.idleTurn / 400) {
            glance = 10 + mob.getRandom().nextInt(25);
            float yaw = motor.yaw + (float) mob.getRandom().nextGaussian() * 70f;
            if (target != null && mob.getRandom().nextInt(3) == 0) yaw = yawTo(target.position());
            motor.lookYaw(yaw, (float) (habits.pitch + mob.getRandom().nextGaussian() * 12));
        }
    }

    // ------------------------------------------------------------------------------------------------ replay

    private boolean startReplay(boolean moving) {
        MovementHabits.Clip c = MovementHabits.clip(mob.mimic().orElse(null), moving);
        if (c == null) return false;
        clip = c.frames();
        clipAt = 0;
        mode = Mode.REPLAY;
        return true;
    }

    private void replay(@Nullable Player target) {
        MovementHabits.Frame[] c = clip;
        if (c == null || clipAt >= c.length) {
            endReplay(target);
            return;
        }
        MovementHabits.Frame f = c[clipAt++];
        motor.nudge(f.dYaw(), f.pitch());
        motor.keys(f.forward(), f.strafe());
        motor.sprint = f.sprint();
        motor.sneak = f.sneak();
        if (f.jump()) motor.jump();
        if (f.swing()) mob.swing(InteractionHand.MAIN_HAND);
        // Their moves, not their walls: stop before walking into one, off an edge, or into you.
        Vec3 dir = keyDirection(f.forward(), f.strafe());
        boolean bad = mob.horizontalCollision && clipAt > 3
                || dir != null && !floorAhead(dir)
                || target != null && mob.distanceTo(target) < Math.max(2.6, polite - 1) && dir != null
                        && dir.dot(target.position().subtract(mob.position())) > 0;
        if (bad) endReplay(target);
    }

    private void endReplay(@Nullable Player target) {
        clip = null;
        motor.release();
        motor.sneak = false;
        motor.sprint = false;
        mode = target != null ? Mode.LINGER : Mode.WANDER;
        if (mode == Mode.LINGER) timer = Math.max(timer, 60);
        goal = null;
    }

    @Nullable
    private Vec3 keyDirection(byte f, byte s) {
        if (f == 0 && s == 0) return null;
        double rad = Math.toRadians(motor.yaw);
        Vec3 fwd = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
        Vec3 left = new Vec3(Math.cos(rad), 0, Math.sin(rad));
        return fwd.scale(f).add(left.scale(s)).normalize();
    }

    private boolean floorAhead(Vec3 dir) {
        BlockPos ahead = BlockPos.containing(mob.position().add(dir.scale(0.9)));
        for (int dy = 1; dy <= 3; dy++) {
            BlockPos b = ahead.below(dy);
            if (!mob.level().getBlockState(b).getCollisionShape(mob.level(), b).isEmpty()) return true;
            if (!mob.level().getFluidState(b).isEmpty()) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------------ walking

    private void setGoal(BlockPos pos) {
        goal = pos;
        path = mob.getNavigation().createPath(pos, 1);
        node = 0;
    }

    /**
     * Steer, don't step: aim for the farthest point along the path you can see straight to, turn the view toward
     * it like a mouse would, and let the keys follow. Corners get cut, turns get rounded, the walk wanders a little.
     * @return false if there's nowhere to walk
     */
    private boolean followPath(boolean running) {
        Path p = path;
        if (p == null || p.getNodeCount() == 0) return false;
        Vec3 here = mob.position();
        while (node < p.getNodeCount() - 1 && horizontal(here, center(p.getNode(node))) < 0.7) node++;
        if (node >= p.getNodeCount() - 1 && horizontal(here, center(p.getNode(p.getNodeCount() - 1))) < 0.8) {
            path = null;
            return false;
        }
        int carrot = node;
        for (int i = node + 1; i < Math.min(p.getNodeCount(), node + 7); i++) {
            Node n = p.getNode(i);
            if (Math.abs(n.y - mob.getBlockY()) > 1 || !clearTo(center(n))) break;
            carrot = i;
        }
        Node c = p.getNode(carrot);
        Vec3 aim = center(c);
        float yaw = yawTo(aim);
        // A sharp turn coming up: ease off and look into it before going round.
        if (!Float.isNaN(lastMoveYaw) && Math.abs(Mth.wrapDegrees(yaw - lastMoveYaw)) > 55 && !running
                && mob.getRandom().nextInt(4) == 0) {
            motor.release();
            motor.lookYaw(yaw, (float) habits.pitch);
            lastMoveYaw = yaw;
            return true;
        }
        lastMoveYaw = yaw;
        motor.go(yaw);
        if (glance > 0) {
            glance--;
            if (glanceAt != null) motor.lookAt(glanceAt);
            else motor.lookYaw(glanceYaw, (float) habits.pitch);
        } else {
            motor.lookYaw(yaw + (float) mob.getRandom().nextGaussian() * 2f, (float) (habits.pitch + Math.sin(mob.tickCount * 0.05) * 4));
            // Over the shoulder. Everyone does it in here.
            if (mob.getRandom().nextDouble() < 0.006 + habits.moveTurn / 2000) {
                glance = 8 + mob.getRandom().nextInt(16);
                glanceAt = null;
                glanceYaw = yaw + (mob.getRandom().nextBoolean() ? 1 : -1) * (60 + mob.getRandom().nextInt(110));
            }
        }
        // Steps and ledges: jump when a block is in the way, or the path goes up.
        boolean up = c.y > mob.getBlockY() && horizontal(here, aim) < 1.6;
        if (mob.onGround() && (mob.horizontalCollision || up)) motor.jump();
        // For fun, the way some people never stop doing it.
        else if (mob.onGround() && motor.lastFwd > 0 && mob.getRandom().nextDouble() < habits.jumpRate / 20) motor.jump();
        return true;
    }

    private boolean clearTo(Vec3 to) {
        for (double h : new double[]{0.3, 1.5}) {
            Vec3 from = mob.position().add(0, h, 0);
            BlockHitResult hit = mob.level().clip(new ClipContext(from, to.add(0, h - 0.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
            if (hit.getType() != HitResult.Type.MISS) return false;
        }
        return true;
    }

    private void trackStuck() {
        Vec3 now = mob.position();
        if (motor.holdingKeys() && horizontal(now, lastPos) < 0.01) {
            if (++stuck > 30) {
                stuck = 0;
                path = null;
                goal = null;
                if (mode == Mode.REPLAY) endReplay(null);
                motor.jump();
            }
        } else {
            stuck = 0;
        }
        lastPos = now;
    }

    private static Vec3 center(Node n) {
        return new Vec3(n.x + 0.5, n.y, n.z + 0.5);
    }

    private static double horizontal(Vec3 a, Vec3 b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private float yawTo(Vec3 at) {
        return (float) (Mth.atan2(at.z - mob.getZ(), at.x - mob.getX()) * Mth.RAD_TO_DEG) - 90f;
    }
}
