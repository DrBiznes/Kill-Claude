package com.killclaude.items.fx.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Your own guard in first person: the edge of the screen on the side a hit came from lights up in the player's colour for a
 * moment. Ahead is the top, behind is the bottom.
 */
final class EdgeFlash {
    private EdgeFlash() {}

    private static final int TICKS = 7, STEPS = 8;
    /** The player's teal (§3d). */
    private static final int TEAL = 0x1FD4C0;

    private static Vec3 way = Vec3.ZERO;
    private static float strength;
    private static int left;

    static void init() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (left > 0) left--;
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> draw(e.getGuiGraphics(), e.getPartialTick().getGameTimeDeltaPartialTick(false)));
    }

    static void clear() {
        left = 0;
    }

    static void from(Vec3 toward, double share) {
        way = new Vec3(toward.x, 0, toward.z);
        strength = (float) Mth.clamp(share, 0, 1);
        left = TICKS;
    }

    private static void draw(GuiGraphics gui, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (left <= 0 || mc.player == null || mc.options.hideGui || way.lengthSqr() < 1.0e-4) return;
        double turned = Mth.wrapDegrees((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90 - mc.player.getViewYRot(partial));
        float fade = Mth.clamp((left - partial) / TICKS, 0, 1);
        int w = gui.guiWidth(), h = gui.guiHeight(), deep = Math.max(STEPS, (int) (Math.min(w, h) * (0.04 + 0.04 * strength)));
        boolean side = Math.abs(turned) > 45 && Math.abs(turned) < 135;
        for (int i = 0; i < STEPS; i++) {
            // Strongest at the very edge.
            int alpha = (int) (170 * fade * (0.5f + 0.5f * strength) * (1 - i / (float) STEPS));
            int colour = alpha << 24 | TEAL, a = i * deep / STEPS, b = (i + 1) * deep / STEPS;
            if (side && turned > 0) gui.fill(w - b, h / 5, w - a, h * 4 / 5, colour);
            else if (side) gui.fill(a, h / 5, b, h * 4 / 5, colour);
            else if (Math.abs(turned) <= 45) gui.fill(w / 5, a, w * 4 / 5, b, colour);
            else gui.fill(w / 5, h - b, w * 4 / 5, h - a, colour);
        }
    }
}
