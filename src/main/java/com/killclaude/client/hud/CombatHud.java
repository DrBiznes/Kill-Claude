package com.killclaude.client.hud;

import com.killclaude.KcIds;
import com.killclaude.client.ClientCombatState;
import com.killclaude.client.fx.FxTuning;
import com.killclaude.client.fx.ImpactFx;
import com.killclaude.combat.CombatZones;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * The combat-zone HUD additions: crosshair-adjacent indicators, the mobility strip beside the
 * hotbar, the locator bar in the XP bar's place, and the hurt vignette. Everything
 * else is vanilla: hearts, food, armour, air, and weapon cooldowns as the item cooldown sweep on the
 * hotbar (HUD_AND_UI §1). Animation runs on wall-clock time so it stays smooth regardless of tick
 * rate. Client thread only.
 */
final class CombatHud {
    private CombatHud() {}

    private static boolean wasActive;

    static void reset() {
        wasActive = false;
        MobilityHud.reset();
    }

    private static boolean active(Minecraft mc) {
        return mc.player != null && !mc.options.hideGui && CombatZones.isCombatZone(mc.player);
    }

    // ---- Layers ---------------------------------------------------------------------------

    /** Layer just above the camera overlays: red edge flash when the local player is hit. */
    static void renderVignette(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!active(mc)) return;
        float alpha = ImpactFx.vignetteNow();
        if (alpha <= 0.01f) return;
        int w = g.guiWidth();
        int h = g.guiHeight();
        int t = Math.max(8, Math.round(Math.min(w, h) * FxTuning.VIGNETTE_THICKNESS));
        int edge = (Math.round(Mth.clamp(alpha, 0f, 1f) * 255f) << 24) | FxTuning.VIGNETTE_RGB;
        int clear = FxTuning.VIGNETTE_RGB;
        g.fillGradient(0, 0, w, t, edge, clear);
        g.fillGradient(0, h - t, w, h, clear, edge);
        horizontalGradient(g, 0, 0, t, h, edge, clear);
        horizontalGradient(g, w - t, 0, w, h, clear, edge);
    }

    /** Main HUD layer, above the vanilla status layers. */
    static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!active(mc)) {
            if (wasActive && !CombatZones.isCombatZone(mc.player)) reset();
            return;
        }
        wasActive = true;
        LocalPlayer player = mc.player;
        if (player.isSpectator()) return;
        int w = g.guiWidth();
        int h = g.guiHeight();
        long now = Util.getMillis();

        if (mc.options.getCameraType().isFirstPerson()) renderCrosshairWidgets(g, player, w, h, now);
        MobilityHud.render(g, player, w, h, now);
    }

    /** XP bar slot (the vanilla XP bar and level are hidden in zones): the locator bar. */
    static void renderLocator(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!active(mc) || mc.player.isSpectator()) return;
        LocatorBar.render(g, mc.player, g.guiWidth(), g.guiHeight(), delta.getGameTimeDeltaPartialTick(false), Util.getMillis());
    }

    // ---- Crosshair-adjacent ---------------------------------------------------------------

    private static void renderCrosshairWidgets(GuiGraphics g, LocalPlayer player, int w, int h, long now) {
        int cx = w / 2;
        int cy = h / 2;

        int combo = Mth.clamp(ClientCombatState.comboStep, 0, 3);
        if (combo > 0 || holdingBlade(player)) {
            int pw = HudTuning.COMBO_PIP_WIDTH;
            int total = 3 * pw + 2 * HudTuning.COMBO_PIP_GAP;
            int x0 = cx - total / 2;
            int y0 = cy + HudTuning.COMBO_OFFSET_Y;
            int lit = combo >= 3 ? HudTuning.COMBO_COLOR_FINISHER : HudTuning.COMBO_COLOR_ON;
            for (int i = 0; i < 3; i++) {
                int x = x0 + i * (pw + HudTuning.COMBO_PIP_GAP);
                g.fill(x, y0, x + pw, y0 + HudTuning.COMBO_PIP_HEIGHT, i < combo ? lit : HudTuning.COMBO_COLOR_OFF);
            }
        }
    }

    private static boolean holdingBlade(LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        return !held.isEmpty() && KcIds.BLADE.equals(BuiltInRegistries.ITEM.getKey(held.getItem()));
    }

    // ---- Draw helpers ---------------------------------------------------------------------

    /** Left-to-right gradient quad ({@code GuiGraphics.fillGradient} only does top-to-bottom). */
    private static void horizontalGradient(GuiGraphics g, int x0, int y0, int x1, int y1, int colorLeft, int colorRight) {
        VertexConsumer consumer = g.bufferSource().getBuffer(RenderType.gui());
        Matrix4f matrix = g.pose().last().pose();
        consumer.addVertex(matrix, x0, y0, 0f).setColor(colorLeft);
        consumer.addVertex(matrix, x0, y1, 0f).setColor(colorLeft);
        consumer.addVertex(matrix, x1, y1, 0f).setColor(colorRight);
        consumer.addVertex(matrix, x1, y0, 0f).setColor(colorRight);
        g.flush();
    }
}
