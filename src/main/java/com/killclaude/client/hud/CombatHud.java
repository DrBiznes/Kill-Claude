package com.killclaude.client.hud;

import com.killclaude.world.hub.opening.client.OpeningClient;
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
 * else is vanilla: hearts, food, air, and weapon cooldowns as the item cooldown sweep on the
 * hotbar (HUD_AND_UI §1). Animation runs on wall-clock time so it stays smooth regardless of tick
 * rate. Client thread only.
 */
final class CombatHud {
    private CombatHud() {}

    private static boolean wasActive;

    static void reset() {
        wasActive = false;
    }

    static boolean active(Minecraft mc) {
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
        // Somebody who is down still wants to see how the others do.
        boolean covered = HudClient.covered();
        if (!covered) {
            // The first walk's cards stand where the friends' frames do.
            int under = 6, below = 6;
            if (!OpeningClient.teaching()) {
                HudLayout.Part.PARTY.begin(g);
                under = PartyHud.frames(g, mc);
                HudLayout.Part.PARTY.end(g);
                HudLayout.Part.VOICE.begin(g);
                below = PartyHud.voice(g, mc, PartyHud.voiceTop(under));
                HudLayout.Part.VOICE.end(g);
            }
            if (!player.isSpectator()) {
                HudLayout.Part.ITEMS.begin(g);
                ProcHud.render(g, mc, ProcHud.top(under, below));
                HudLayout.Part.ITEMS.end(g);
            }
        }
        if (!covered) {
            HudLayout.Part.GOAL.begin(g);
            GoalLine.render(g, DifficultyFace.underMap());
            HudLayout.Part.GOAL.end(g);
            HudLayout.Part.CLAUDE.begin(g);
            DifficultyFace.render(g);
            ClaudeBox.render(g, mc, DifficultyFace.shown() ? DifficultyFace.top() + DifficultyFace.HEIGHT : DifficultyFace.top());
            HudLayout.Part.CLAUDE.end(g);
            HudLayout.Part.OFFER.begin(g);
            if (!RunOver.shown()) OfferHud.render(g, mc);
            HudLayout.Part.OFFER.end(g);
            GhostHud.render(g, mc);
        }
        RunOver.render(g);
        if (player.isSpectator()) return;
        HudLayout.Part.MOVES.begin(g);
        MobilityHud.render(g, player, g.guiWidth(), g.guiHeight());
        HudLayout.Part.MOVES.end(g);
    }

    /** XP bar slot (the vanilla XP bar and level are hidden in zones): the locator bar. */
    static void renderLocator(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!active(mc) || mc.player.isSpectator()) return;
        HudLayout.Part.LOCATOR.begin(g);
        LocatorBar.render(g, mc.player, g.guiWidth(), g.guiHeight(), delta.getGameTimeDeltaPartialTick(false), Util.getMillis());
        HudLayout.Part.LOCATOR.end(g);
    }

    /** Our party list in place of the vanilla one, which is hidden in zones. Works alone too, to look at your own build. */
    static void renderPartyList(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (active(mc) && mc.options.keyPlayerList.isDown()) PartyHud.list(g, mc);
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
