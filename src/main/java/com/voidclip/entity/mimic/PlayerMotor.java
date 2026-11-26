package com.voidclip.entity.mimic;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

/**
 * A keyboard and a mouse for a mob. Mobs normally glide from node to node with their body turned toward wherever
 * they're going; players don't. A player has eight directions of keys relative to where they're looking, a mouse that
 * turns their whole view with a little lag and a little shake, sprint that only works going forwards, and the same
 * walking physics as everything else. So this drives the mob with exactly those: the same speed a player walks at,
 * the same 30% sprint boost, the same 0.3 sneak, keys quantised to W/A/S/D, the head and body turning like a player's.
 */
public final class PlayerMotor {
    /** Player walking speed (the attribute), and what sprint adds. */
    public static final float WALK = 0.1f, SPRINT = 1.3f, SNEAK = 0.3f;

    private final Mob mob;
    private final Drive drive;
    public float yaw, pitch;
    private float targetYaw, targetPitch;
    private float yawVel;
    /** World direction to go, or NaN for no keys. */
    private float moveYaw = Float.NaN;
    private boolean rawKeys;
    private byte rawFwd, rawStrafe;
    public boolean sprint, sneak;
    private boolean jumpQueued;
    /** How quickly this "hand" moves the mouse: fraction of the remaining turn per tick, and a cap in degrees. */
    private double gain = 0.3, maxTurn = 24, shake = 0.25;
    public byte lastFwd, lastStrafe;

    public PlayerMotor(Mob mob, Drive drive) {
        this.mob = mob;
        this.drive = drive;
        this.yaw = this.targetYaw = mob.getYRot();
        this.pitch = this.targetPitch = mob.getXRot();
    }

    /** Hand speed from what's known about the player: twitchy players flick, calm ones drift. */
    public void tune(MovementHabits.Stats s) {
        double turn = Math.max(s.idleTurn, s.moveTurn);
        gain = Mth.clamp(0.16 + turn / 30.0 + s.flickFrac * 2, 0.14, 0.62);
        maxTurn = Mth.clamp(turn * 7 + s.flickFrac * 400, 10, 70);
    }

    public void sync() {
        yaw = targetYaw = mob.getYRot();
        pitch = targetPitch = mob.getXRot();
        yawVel = 0;
    }

    public void lookYaw(float y, float p) {
        targetYaw = y;
        targetPitch = Mth.clamp(p, -80, 85);
    }

    public void lookAt(Vec3 at) {
        Vec3 eye = mob.getEyePosition();
        double dx = at.x - eye.x, dy = at.y - eye.y, dz = at.z - eye.z;
        double h = Math.sqrt(dx * dx + dz * dz);
        lookYaw((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f, (float) -(Mth.atan2(dy, h) * Mth.RAD_TO_DEG));
    }

    /** Turn the view by this much, the way a mouse would. */
    public void nudge(float dYaw, float p) {
        targetYaw = yaw + dYaw;
        targetPitch = p;
        yaw += dYaw; // replayed mouse movement is already human; don't smooth it twice
        pitch = Mth.lerp(0.5f, pitch, p);
    }

    public float targetYaw() {
        return targetYaw;
    }

    /** Hold whichever keys take you this way (world yaw) from where you're looking. */
    public void go(float worldYaw) {
        moveYaw = worldYaw;
        rawKeys = false;
    }

    public void keys(byte forward, byte strafe) {
        rawKeys = true;
        rawFwd = forward;
        rawStrafe = strafe;
        moveYaw = Float.NaN;
    }

    public void release() {
        moveYaw = Float.NaN;
        rawKeys = false;
    }

    public boolean holdingKeys() {
        return rawKeys ? (rawFwd != 0 || rawStrafe != 0) : !Float.isNaN(moveYaw);
    }

    public void jump() {
        jumpQueued = true;
    }

    public void tick() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        // The mouse: most of the way there each tick, never more than a wrist's worth, never perfectly still.
        float err = Mth.wrapDegrees(targetYaw - yaw);
        float step = (float) Mth.clamp(err * gain, -maxTurn, maxTurn);
        yawVel = yawVel * 0.35f + step * 0.65f;
        yaw += yawVel + (float) (r.nextGaussian() * shake);
        float perr = targetPitch - pitch;
        pitch += (float) Mth.clamp(perr * gain * 0.8, -maxTurn * 0.6, maxTurn * 0.6) + (float) (r.nextGaussian() * shake * 0.5);
        pitch = Mth.clamp(pitch, -85, 88);
        mob.setYRot(yaw);
        mob.setYHeadRot(yaw);
        mob.setXRot(pitch);

        byte f = 0, s = 0;
        if (rawKeys) {
            f = rawFwd;
            s = rawStrafe;
        } else if (!Float.isNaN(moveYaw)) {
            double a = Math.toRadians(Mth.wrapDegrees(moveYaw - yaw));
            double c = Math.cos(a), sn = Math.sin(a);
            if (Math.abs(c) > 0.38) f = (byte) Math.signum(c);
            if (Math.abs(sn) > 0.38) s = (byte) -Math.signum(sn);
        }
        lastFwd = f;
        lastStrafe = s;
        boolean sprinting = sprint && f > 0 && !sneak && !mob.isInWater();
        if (mob.isSprinting() != sprinting) mob.setSprinting(sprinting);
        float mul = sneak ? SNEAK : 1f;
        drive.drive(f * mul, s * mul, WALK * (sprinting ? SPRINT : 1f));
        if (jumpQueued && (mob.onGround() || mob.isInWater())) mob.getJumpControl().jump();
        jumpQueued = false;

        if (mob.isShiftKeyDown() != sneak) mob.setShiftKeyDown(sneak);
        Pose want = sneak ? Pose.CROUCHING : Pose.STANDING;
        if (mob.getPose() != want && (mob.getPose() == Pose.STANDING || mob.getPose() == Pose.CROUCHING)) mob.setPose(want);
    }

    /** Movement keys applied exactly the way a player's are; ordinary mob movement the rest of the time. */
    public static final class Drive extends MoveControl {
        private boolean driving;
        private float fwd, strafe, speed;

        public Drive(Mob mob) {
            super(mob);
        }

        void drive(float forward, float strafe, float speed) {
            this.driving = true;
            this.fwd = forward;
            this.strafe = strafe;
            this.speed = speed;
        }

        @Override
        public void tick() {
            if (driving) {
                driving = false;
                operation = Operation.WAIT;
                mob.setSpeed(speed);
                mob.setZza(fwd);
                mob.setXxa(strafe);
                return;
            }
            if (operation == Operation.WAIT) mob.setXxa(0);
            super.tick();
        }
    }

    /** Leaves the head alone while the motor has it. */
    public static final class Look extends LookControl {
        private final java.util.function.BooleanSupplier manual;

        public Look(Mob mob, java.util.function.BooleanSupplier manual) {
            super(mob);
            this.manual = manual;
        }

        @Override
        public void tick() {
            if (!manual.getAsBoolean()) super.tick();
        }
    }
}
