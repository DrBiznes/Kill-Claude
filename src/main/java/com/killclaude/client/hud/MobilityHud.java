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
 * The mobility strip (HUD_AND_UI §2b): one icon per move, without a slot around it, to the right of the hotbar,
 * level with it. Double Jump always; Wall Kick, Slam and
 * Leap once owned, in that fixed order so a slot never moves. Each slot is spent (dark), idle, or
 * ready (bright, with a line under it; nothing grows or moves, it happens with every jump) meaning "your input would do it now".
 * Client thread only.
 */
final class MobilityHud {
    private MobilityHud() {}

    /** From one icon to the next. */
    private static final int STEP = 19;
    private static final ResourceLocation JUMP = KcIds.id("hud/move/jump");
    private static final ResourceLocation WALL_KICK = KcIds.id("hud/move/wall_kick");
    private static final ResourceLocation SLAM = KcIds.id("hud/move/slam");
    private static final ResourceLocation LEAP = KcIds.id("hud/move/leap");

    private enum Look { SPENT, IDLE, READY }

    static void render(GuiGraphics g, LocalPlayer player, int w, int h) {
        int x = w / 2 + 91 + HudTuning.MOBILITY_GAP;
        // The Subagent's face stands there for the right-handed.
        if (player.getMainArm() == HumanoidArm.RIGHT) x += HudLayout.abilityRoom();
        // A left-handed player's offhand slot sits right of the hotbar; go past it.
        if (player.getMainArm() == HumanoidArm.LEFT && !player.getOffhandItem().isEmpty()) x += HudTuning.OFFHAND_SLOT_WIDTH;
        // Only the icons, level with the hotbar's items: no slots (james, b6).
        int y = h - 19;
        int step = STEP;
        int mask = ClientCombatState.moveMask;
        boolean onGround = player.onGround();
        RenderSystem.enableBlend();

        // Double Jump: always there. Ready while airborne with jumps left; spent when they're gone.
        int max = ClientCombatState.airJumpsMax;
        int left = onGround ? max : ClientCombatState.airJumpsLeft;
        Look jump = left <= 0 ? Look.SPENT : onGround ? Look.IDLE : Look.READY;
        slot(g, JUMP, x, y, jump);
        if (max > 1) count(g, x, y, left);
        x += step;

        if (Move.WALL_KICK.in(mask)) {
            slot(g, WALL_KICK, x, y, ClientCombatState.wallKickReady ? Look.READY : Look.IDLE);
            x += step;
        }
        if (Move.SLAM.in(mask)) {
            slot(g, SLAM, x, y, ClientCombatState.slamReady ? Look.READY : Look.IDLE);
            if (!onGround) heightBar(g, x, y, ClientCombatState.heightAboveFloor);
            x += step;
        }
        if (Move.LEAP.in(mask)) {
            float cooldown = ClientCombatState.leapCooldown;
            slot(g, LEAP, x, y, cooldown > 0 ? Look.SPENT : ClientCombatState.leapReady ? Look.READY : Look.IDLE);
            if (cooldown > 0) {
                // Vanilla item-cooldown sweep: a white veil that shrinks downward.
                int top = y + Mth.floor(16 * (1f - cooldown));
                g.fill(x, top, x + 16, y + 16, 0x55FFFFFF);
            }
        }
        RenderSystem.disableBlend();
    }

    /** One move: its icon with a shadow, dim when it can't be done, and a clay line under it when your input would do it now. */
    private static void slot(GuiGraphics g, ResourceLocation icon, int x, int y, Look look) {
        float shade = switch (look) {
            case SPENT -> HudTuning.MOBILITY_SPENT_SHADE;
            case IDLE -> HudTuning.MOBILITY_IDLE_SHADE;
            case READY -> 1f;
        };
        g.setColor(0, 0, 0, 0.55f);
        g.blitSprite(icon, x + 1, y + 1, 16, 16);
        g.setColor(shade, shade, shade, 1f);
        g.blitSprite(icon, x, y, 16, 16);
        g.setColor(1f, 1f, 1f, 1f);
        if (look == Look.READY) {
            g.fill(x + 2, y + 17, x + 15, y + 18, 0xFF000000);
            g.fill(x + 1, y + 16, x + 15, y + 17, Ui.CLAY);
        }
    }

    /** Stack-count style number in the slot's bottom-right corner. */
    private static void count(GuiGraphics g, int x, int y, int n) {
        Font font = Minecraft.getInstance().font;
        String text = Integer.toString(Math.max(0, n));
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.drawString(font, text, x + 17 - font.width(text), y + 9, n > 0 ? 0xFFFFFF : 0xFF5555, true);
        g.pose().popPose();
    }

    /** Item-bar style bar along the slot's bottom: how far you'd fall, so how hard the Slam lands. */
    private static void heightBar(GuiGraphics g, int x, int y, double height) {
        float f = (float) Mth.clamp(height / Move.Tuning.SLAM_FULL_HEIGHT, 0, 1);
        int bx = x + 2;
        int by = y + 13;
        g.fill(bx, by, bx + 13, by + 2, 0xFF000000);
        int fill = Math.round(13 * f);
        int colour = height >= Move.Tuning.SLAM_MIN_HEIGHT ? HudTuning.TEAL : 0xFF606060;
        g.fill(bx, by, bx + fill, by + 1, colour);
    }
}
