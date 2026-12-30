package com.killclaude.items.client;

import com.killclaude.KcIds;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.ScreenPoint;
import com.killclaude.items.tool.HookAim;
import com.killclaude.items.tool.HookTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Hookshot's mark (HUD_AND_UI §2). Brackets sit on the thing the hook will take, not on the
 * crosshair, and slide from one target to the next. Teal takes you there, gold brings it here. Small diamonds
 * mark the other anchors in reach; a grey mark with a distance is an anchor that is too far.
 */
final class HookReticle {
    private HookReticle() {}

    private static final ResourceLocation GO = KcIds.id("hud/hook_go"), FETCH = KcIds.id("hud/hook_fetch");
    private static final ResourceLocation FAR = KcIds.id("hud/hook_far"), DOT = KcIds.id("hud/hook_dot");
    private static final int GOLD = 0xFFC83D, TEAL = 0x5FE0C8, GREY = 0xB0B4BC;
    private static final int MARK = 21, DOT_SIZE = 7;
    /** How much of the way to its target the mark covers per tick. */
    private static final float SLIDE = 0.75f;
    /** A fresh lock starts this much bigger and closes in. */
    private static final float SNAP = 0.7f;
    private static final float SNAP_TICKS = 4;

    private static float x, y;
    private static float age;
    private static @Nullable Object lockedOn;

    static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (ItemHud.hidden(mc) || !HookClient.holding(mc.player)) {
            lockedOn = null;
            return;
        }
        float ticks = Math.min(3, delta.getGameTimeDeltaTicks());
        RenderSystem.enableBlend();
        for (BlockPos pos : HookClient.others) {
            float[] at = ScreenPoint.of(g, HookAim.centre(mc.level, pos));
            if (at != null) sprite(g, DOT, at[0], at[1], DOT_SIZE, 1, TEAL, 0.85f);
        }
        HookAim.Target target = HookClient.aimed;
        if (target != null) {
            // The middle of an anchor, not of the face the hook lands on, so the mark doesn't hop as you move round it.
            Vec3 point = target.kind() == HookAim.Kind.ANCHOR ? HookAim.centre(mc.level, target.pos()) : target.point(mc.level);
            if (target.entity() != null) {
                Vec3 now = target.entity().getPosition(delta.getGameTimeDeltaPartialTick(false));
                // On the eye or the handle, where it says to aim, and not in the middle of it.
                point = target.entity() instanceof HookTarget part ? part.aimPoint().add(now.subtract(target.entity().position())) : now.add(0, target.entity().getBbHeight() / 2, 0);
            }
            float[] at = ScreenPoint.of(g, point);
            if (at != null) {
                Object key = target.entity() != null ? target.entity() : target.kind() == HookAim.Kind.ANCHOR ? target.pos() : HookAim.Kind.BODY;
                if (lockedOn == null) {
                    x = g.guiWidth() / 2f;
                    y = g.guiHeight() / 2f;
                }
                if (!key.equals(lockedOn)) age = 0;
                lockedOn = key;
                age += ticks;
                // Slides over when the lock is new, then stays glued however fast you turn.
                float step = age > SNAP_TICKS ? 1 : 1 - (float) Math.pow(1 - SLIDE, ticks);
                x = Mth.lerp(step, x, at[0]);
                y = Mth.lerp(step, y, at[1]);
                float scale = 1 + SNAP * Math.max(0, 1 - age / SNAP_TICKS);
                boolean comes = target.kind() == HookAim.Kind.LIGHT_ENEMY || target.kind() == HookAim.Kind.BODY;
                sprite(g, comes ? FETCH : GO, x, y, MARK, scale, comes ? GOLD : TEAL, 1);
            }
        } else {
            lockedOn = null;
            BlockPos far = HookClient.tooFar;
            float[] at = far == null ? null : ScreenPoint.of(g, HookAim.centre(mc.level, far));
            if (at != null) {
                sprite(g, FAR, at[0], at[1], MARK, 1, GREY, 0.9f);
                Component text = Fonts.small(Integer.toString((int) Math.round(HookAim.centre(mc.level, far).distanceTo(mc.player.getEyePosition()))));
                g.drawString(mc.font, text, Math.round(at[0]) - mc.font.width(text) / 2, Math.round(at[1]) + MARK / 2 + 2, GREY, true);
            }
        }
        RenderSystem.disableBlend();
    }

    private static void sprite(GuiGraphics g, ResourceLocation id, float x, float y, int size, float scale, int colour, float alpha) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.pose().translate(-size / 2f, -size / 2f, 0);
        g.setColor((colour >> 16 & 255) / 255f, (colour >> 8 & 255) / 255f, (colour & 255) / 255f, alpha);
        g.blitSprite(id, 0, 0, size, size);
        g.setColor(1, 1, 1, 1);
        g.pose().popPose();
    }
}
