package com.killclaude.client.hud;

import com.killclaude.KcIds;
import com.killclaude.client.ClientCombatState;
import com.killclaude.combat.Move;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/**
 * The mobility strip (HUD_AND_UI §2b): one hotbar-style slot per move, to the right of the hotbar,
 * level with it. Double Jump always; Wall Kick, Slam and
 * Leap once owned, in that fixed order so a slot never moves. Each slot is spent (dark), idle, or
 * ready (bright, teal frame, a short pop when it becomes ready) meaning "your input would do it now".
 * Client thread only.
 */
final class MobilityHud {
    private MobilityHud() {}

    private static final ResourceLocation FRAME = KcIds.id("hud/move/slot");
    private static final ResourceLocation READY = KcIds.id("hud/move/frame_ready");
    private static final ResourceLocation JUMP = KcIds.id("hud/move/jump");
    private static final ResourceLocation WALL_KICK = KcIds.id("hud/move/wall_kick");
    private static final ResourceLocation SLAM = KcIds.id("hud/move/slam");
    private static final ResourceLocation LEAP = KcIds.id("hud/move/leap");

    private enum Look { SPENT, IDLE, READY }

    /** When each slot last became ready (ms), for the pop. Index: 0 jump, 1 wall kick, 2 slam, 3 leap. */
    private static final long[] readySince = new long[4];
    private static final boolean[] wasReady = new boolean[4];

    static void reset() {
        java.util.Arrays.fill(readySince, 0);
        java.util.Arrays.fill(wasReady, false);
    }

    static void render(GuiGraphics g, LocalPlayer player, int w, int h, long now) {
        int x = w / 2 + 91 + HudTuning.MOBILITY_GAP;
        // A left-handed player's offhand slot sits right of the hotbar; go past it.
        if (player.getMainArm() == HumanoidArm.LEFT && !player.getOffhandItem().isEmpty()) x += HudTuning.OFFHAND_SLOT_WIDTH;
        int y = h - HudTuning.MOBILITY_FROM_BOTTOM;
        int step = HudTuning.MOBILITY_SLOT + HudTuning.MOBILITY_SPACING;
        int mask = ClientCombatState.moveMask;
        boolean onGround = player.onGround();
        // The slot's well is see-through, like the hotbar's.
        RenderSystem.enableBlend();

        // Double Jump: always there. Ready while airborne with jumps left; spent when they're gone.
        int max = ClientCombatState.airJumpsMax;
        int left = onGround ? max : ClientCombatState.airJumpsLeft;
        Look jump = left <= 0 ? Look.SPENT : onGround ? Look.IDLE : Look.READY;
        slot(g, 0, JUMP, x, y, jump, now);
        if (max > 1) count(g, x, y, left);
        x += step;

        if (Move.WALL_KICK.in(mask)) {
            slot(g, 1, WALL_KICK, x, y, ClientCombatState.wallKickReady ? Look.READY : Look.IDLE, now);
            x += step;
        }
        if (Move.SLAM.in(mask)) {
            slot(g, 2, SLAM, x, y, ClientCombatState.slamReady ? Look.READY : Look.IDLE, now);
            if (!onGround) heightBar(g, x, y, ClientCombatState.heightAboveFloor);
            x += step;
        }
        if (Move.LEAP.in(mask)) {
            float cooldown = ClientCombatState.leapCooldown;
            slot(g, 3, LEAP, x, y, cooldown > 0 ? Look.SPENT : ClientCombatState.leapReady ? Look.READY : Look.IDLE, now);
            if (cooldown > 0) {
                // Vanilla item-cooldown sweep: a white veil that shrinks downward.
                int in = HudTuning.MOBILITY_ICON_INSET;
                int top = y + in + Mth.floor(16 * (1f - cooldown));
                g.fill(x + in, top, x + in + 16, y + in + 16, 0x7FFFFFFF);
            }
        }
        RenderSystem.disableBlend();
    }

    private static void slot(GuiGraphics g, int index, ResourceLocation icon, int x, int y, Look look, long now) {
        boolean ready = look == Look.READY;
        if (ready && !wasReady[index]) readySince[index] = now;
        wasReady[index] = ready;

        g.blitSprite(FRAME, x, y, HudTuning.MOBILITY_SLOT, HudTuning.MOBILITY_SLOT);
        float shade = switch (look) {
            case SPENT -> HudTuning.MOBILITY_SPENT_SHADE;
            case IDLE -> HudTuning.MOBILITY_IDLE_SHADE;
            case READY -> 1f;
        };
        float pop = 0f;
        if (ready) {
            float t = (now - readySince[index]) / (float) HudTuning.MOBILITY_POP_MS;
            if (t < 1f) pop = Mth.sin(t * Mth.PI) * HudTuning.MOBILITY_POP_SCALE;
        }
        g.pose().pushPose();
        g.pose().translate(x + HudTuning.MOBILITY_SLOT / 2f, y + HudTuning.MOBILITY_SLOT / 2f, 0);
        g.pose().scale(1f + pop, 1f + pop, 1f);
        g.setColor(shade, shade, shade, 1f);
        g.blitSprite(icon, -8, -8, 16, 16);
        g.setColor(1f, 1f, 1f, 1f);
        g.pose().popPose();
        if (ready) g.blitSprite(READY, x, y, HudTuning.MOBILITY_SLOT, HudTuning.MOBILITY_SLOT);
    }

    /** Stack-count style number in the slot's bottom-right corner. */
    private static void count(GuiGraphics g, int x, int y, int n) {
        Font font = Minecraft.getInstance().font;
        String text = Integer.toString(Math.max(0, n));
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        int in = HudTuning.MOBILITY_ICON_INSET;
        g.drawString(font, text, x + in + 17 - font.width(text), y + in + 9, n > 0 ? 0xFFFFFF : 0xFF5555, true);
        g.pose().popPose();
    }

    /** Item-bar style bar along the slot's bottom: how far you'd fall, so how hard the Slam lands. */
    private static void heightBar(GuiGraphics g, int x, int y, double height) {
        float f = (float) Mth.clamp(height / Move.Tuning.SLAM_FULL_HEIGHT, 0, 1);
        int bx = x + HudTuning.MOBILITY_ICON_INSET + 2;
        int by = y + HudTuning.MOBILITY_ICON_INSET + 13;
        g.fill(bx, by, bx + 13, by + 2, 0xFF000000);
        int fill = Math.round(13 * f);
        int colour = height >= Move.Tuning.SLAM_MIN_HEIGHT ? HudTuning.TEAL : 0xFF606060;
        g.fill(bx, by, bx + fill, by + 1, colour);
    }
}
