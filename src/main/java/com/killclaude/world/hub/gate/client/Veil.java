package com.killclaude.world.hub.gate.client;

import com.killclaude.KcIds;
import com.killclaude.camera.client.ArrivalFilm;
import com.killclaude.camera.client.CameraClient;
import com.killclaude.camera.client.GateFilm;
import com.killclaude.client.hud.Ui;
import com.killclaude.net.GatePayload.Phase;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.world.hub.gate.GateCall;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.BooleanSupplier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Going through: the light closes over the screen from its edges, stays while the game changes worlds, where Minecraft would show its loading
 * screen, and opens from the middle onto the run.
 */
final class Veil {
    private Veil() {}

    private enum State { NONE, CLOSING, SHUT, OPENING }

    /** Squares of the screen's height. */
    private static final int ROWS = 34;
    private static final long CLOSE_MILLIS = (GateCall.LEAVE_TICKS - 6) * 50L, OPEN_MILLIS = 1100;
    /** The camera steps out of the player first, and nothing covers that. */
    private static final long BEFORE_MILLIS = 1300;
    /** The land around may take longer than the ground under your feet, but nobody waits for it for long. */
    private static final long LAND_MILLIS = 1500, STUCK_MILLIS = 8000;

    private static State state = State.NONE;
    private static long since;
    /** When the new world let us in, or 0. */
    private static long arrived;

    static boolean on() {
        return state != State.NONE;
    }

    static void reset() {
        set(State.NONE);
    }

    private static void set(State next) {
        state = next;
        since = Util.getMillis();
        arrived = 0;
    }

    /** The gate reaches for the party. */
    static void close() {
        if (state != State.NONE) return;
        set(State.CLOSING);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.PORTAL_TRIGGER, 1.15f, 0.5f));
        CameraClient.play(new GateFilm(HubLayout.LAND.world(HubLayout.LAND.gateMiddle()), new Vec3(0, 0, 1), () -> state == State.CLOSING || state == State.SHUT));
    }

    static void tick(Minecraft mc) {
        long gone = Util.getMillis() - since;
        if (state == State.CLOSING && gone > CLOSE_MILLIS) set(State.SHUT);
        if (state != State.SHUT) {
            if (state == State.OPENING && gone > OPEN_MILLIS) set(State.NONE);
            return;
        }
        // The name of the world comes with arriving there, and should be read after it.
        mc.gui.setTimes(8, 45, 15);
        boolean there = mc.level != null && mc.level.dimension() == KcIds.RUN;
        if (there && !(mc.screen instanceof Through)) {
            if (arrived == 0) arrived = Util.getMillis();
            if (mc.levelRenderer.hasRenderedAllSections() || Util.getMillis() - arrived > LAND_MILLIS) open(mc);
        } else if (!there && GateClient.now().phase() == Phase.QUIET && gone > STUCK_MILLIS) {
            // It did not take us after all.
            open(mc);
        }
    }

    private static void open(Minecraft mc) {
        set(State.OPENING);
        mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.PORTAL_TRAVEL, 1.4f, 0.12f));
        if (mc.level != null && mc.level.dimension() == KcIds.RUN) CameraClient.play(new ArrivalFilm());
    }

    /** 0 nothing covered, 1 all of it. */
    private static double shut() {
        double t = Util.getMillis() - since;
        return switch (state) {
            case NONE -> 0;
            case CLOSING -> Math.pow(Math.clamp((t - BEFORE_MILLIS) / (CLOSE_MILLIS - BEFORE_MILLIS), 0, 1), 1.4);
            case SHUT -> 1;
            case OPENING -> Math.pow(1 - Math.min(1, t / OPEN_MILLIS), 1.4);
        };
    }

    static boolean overCorners() {
        return shut() > 0.35;
    }

    static void render(GuiGraphics g) {
        if (state == State.NONE || shut() <= 0) return;
        double shut = shut(), time = Util.getMillis() % 1_000_000 / 1000.0;
        int w = g.guiWidth(), h = g.guiHeight(), columns = (int) Math.ceil((double) ROWS * w / h);
        // Beyond this from the middle it is covered; 1 is a corner.
        double hole = (1 - shut) * 1.15 - 0.08, power = state == State.CLOSING ? shut * 0.25 : state == State.OPENING ? 0.25 : 0.1;
        VertexConsumer quads = g.bufferSource().getBuffer(RenderType.gui());
        Matrix4f matrix = g.pose().last().pose();
        double aspect = (double) w / h, corner = Math.sqrt(aspect * aspect + 1);
        for (int i = 0; i < columns; i++) {
            for (int k = 0; k < ROWS; k++) {
                double x = ((i + 0.5) / columns * 2 - 1) * aspect / corner, y = ((k + 0.5) / ROWS * 2 - 1) / corner, d = Math.sqrt(x * x + y * y);
                int cell = i * 131 + k;
                double edge = hole + 0.05 * Swirl.noise(cell, (int) (time * 8));
                if (d < edge) continue;
                int rgb = shut < 1 && d < edge + 0.06 ? Swirl.rim(cell, time) : Swirl.colour(x * 1.3, y * 1.3, cell, time, power);
                float x0 = (float) i * w / columns, x1 = (float) (i + 1) * w / columns, y0 = (float) k * h / ROWS, y1 = (float) (k + 1) * h / ROWS;
                quads.addVertex(matrix, x0, y0, 0).setColor(0xFF000000 | rgb);
                quads.addVertex(matrix, x0, y1, 0).setColor(0xFF000000 | rgb);
                quads.addVertex(matrix, x1, y1, 0).setColor(0xFF000000 | rgb);
                quads.addVertex(matrix, x1, y0, 0).setColor(0xFF000000 | rgb);
            }
        }
        g.flush();
    }

    /** In place of Minecraft's loading screen, if the gate brought us. */
    static ReceivingLevelScreen screen(BooleanSupplier received, ReceivingLevelScreen.Reason reason) {
        if (state == State.NONE) return new ReceivingLevelScreen(received, reason);
        if (state != State.SHUT) set(State.SHUT);
        return new Through(received, reason);
    }

    private static final class Through extends ReceivingLevelScreen {
        private final long opened = Util.getMillis();

        Through(BooleanSupplier received, Reason reason) {
            super(received, reason);
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            Veil.render(g);
            // Something moves anyway, so only a slow machine is told to wait.
            if (Util.getMillis() - opened > 2500) Ui.thinking(g, width / 2 - 3, height - 24, Ui.IVORY);
        }

        @Override
        public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {}
    }
}
