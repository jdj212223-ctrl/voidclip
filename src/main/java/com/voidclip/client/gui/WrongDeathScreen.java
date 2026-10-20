package com.voidclip.client.gui;

import com.voidclip.client.ClientState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/** Replaces "You Died!". It doesn't say that. */
public class WrongDeathScreen extends Screen {
    private static final String[] TITLES = {
            "you were never here", "you woke up. you didn't.", "the hum continues without you",
            "level 0 remembers your shape", "nobody heard it", "that wasn't the exit",
            "you are still standing in the hallway", "it was you the whole time", "again",
            "the carpet is still wet where you were", "someone is wearing your face now", "no one is coming",
    };
    private static final String[] SUBTITLES = {
            "you have been here before", "don't count the doors", "it didn't follow you. it didn't have to.",
            "everything echoed except this", "the lights stayed on", "you can still hear it, can't you",
            "there is no body", "the footsteps stopped one step after you did",
    };

    private final Component subtitle;
    private int age;

    public WrongDeathScreen() {
        super(Component.literal(TITLES[RandomSource.create().nextInt(TITLES.length)]));
        RandomSource r = RandomSource.create();
        String sub = SUBTITLES[r.nextInt(SUBTITLES.length)];
        if (ClientState.inBackrooms() && ClientState.level != null && r.nextBoolean()) {
            sub = "last seen: " + ClientState.level.displayName().toLowerCase();
        }
        this.subtitle = Component.literal(sub);
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("wake up"), b -> {
            if (minecraft.player != null) minecraft.player.respawn();
            minecraft.setScreen(null);
        }).bounds(width / 2 - 100, height / 4 + 72, 200, 20).build()).active = false;
        addRenderableWidget(Button.builder(Component.literal("stay"), b -> {
            if (minecraft.level != null) minecraft.level.disconnect();
            minecraft.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel")));
            minecraft.setScreen(new TitleScreen());
        }).bounds(width / 2 - 100, height / 4 + 96, 200, 20).build()).active = false;
    }

    @Override
    public void tick() {
        age++;
        if (age == 40) children().forEach(c -> {
            if (c instanceof Button b) b.active = true;
        });
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fill(0, 0, width, height, 0xF0000000);
        boolean stutter = (age / 2) % 23 == 0;
        g.pose().pushPose();
        g.pose().scale(2f, 2f, 2f);
        int color = stutter ? 0xFF3A3A3A : 0xFFC9B458;
        g.drawCenteredString(font, title, width / 4, 30, color);
        g.pose().popPose();
        g.drawCenteredString(font, subtitle, width / 2, 100, 0xFF7A7A7A);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
