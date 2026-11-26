package com.voidclip.client;

import com.voidclip.level.BackroomsLevel;
import com.voidclip.level.EchoProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/** What the client knows about the local player's condition. Echo fields are read from the sound thread. */
public final class ClientState {
    public static int stacks;
    public static boolean bled;
    public static int depth = -1;
    public static long backroomsTicks;

    /** Ticks since the client last arrived in the backrooms. */
    public static long visitTicks;
    public static long clientTicks;
    @Nullable
    public static BackroomsLevel level;

    public static volatile EchoProfile echoProfile;
    public static volatile boolean overworldSteps;

    private ClientState() {}

    public static boolean inBackrooms() {
        return level != null;
    }

    public static boolean inBledOverworld() {
        Minecraft mc = Minecraft.getInstance();
        return bled && mc.level != null && mc.level.dimension() == Level.OVERWORLD;
    }

    /** Called every client tick before anything else reads the state. */
    public static void update() {
        Minecraft mc = Minecraft.getInstance();
        clientTicks++;
        BackroomsLevel now = mc.player != null && BackroomsLevel.isBackrooms(mc.level) ? BackroomsLevel.at(mc.player.getX()) : null;
        if (now == null) visitTicks = 0;
        else if (level == null) visitTicks = 0;
        else visitTicks++;
        level = now;
        echoProfile = now == null ? null : now.echo();
        overworldSteps = now == null && inBledOverworld();
    }

    public static void reset() {
        stacks = 0;
        bled = false;
        depth = -1;
        backroomsTicks = 0;
        visitTicks = 0;
        level = null;
        echoProfile = null;
        overworldSteps = false;
    }
}
