package com.voidclip.client;

import com.voidclip.network.BlackoutPayload;
import com.voidclip.network.GrabPayload;
import com.voidclip.network.NoclipPayload;
import com.voidclip.network.SyncTraumaPayload;

public final class ClientPayloads {
    private ClientPayloads() {}

    public static void sync(SyncTraumaPayload p) {
        ClientState.stacks = p.stacks();
        ClientState.bled = p.bled();
        ClientState.depth = p.depth();
        ClientState.backroomsTicks = p.backroomsTicks();
    }

    public static void noclip(NoclipPayload p) {
        NoclipClient.start(p.entityId());
    }

    public static void grab(GrabPayload p) {
        GrabClient.update(p);
    }

    public static void blackout(BlackoutPayload p) {
        NoclipClient.blackout(p.ticks());
    }
}
