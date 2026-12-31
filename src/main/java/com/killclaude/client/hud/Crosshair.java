package com.killclaude.client.hud;

import com.killclaude.KcIds;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.spell.SpellItems;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.summon.WhipItem;
import com.killclaude.combat.thrown.GrenadeItem;
import com.killclaude.combat.weapon.KitWeaponItem;
import com.killclaude.items.tool.HookshotItem;
import com.killclaude.net.HitFeedbackPayload;
import com.killclaude.net.ToolGripPayload.Grip;
import com.killclaude.physics.ToolUseItem;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Our crosshair (HUD_AND_UI §2l), in place of Minecraft's: a dot, and round it a frame that says what is in your hand.
 * A gun keeps the one Iron's Arms draws for it, with nothing of ours on it.
 * It stays Minecraft's own layer, so whatever moves or hides that one goes for ours too (camera/client/ShoulderAim).
 */
public final class Crosshair {
    private Crosshair() {}

    private enum Frame {
        NONE(null), BLADE("blade"), SPELL("spell"), THROW("throw"), TOOL("tool"), HOOK(null);

        final ResourceLocation sprite;

        Frame(String name) {
            sprite = name == null ? null : id(name);
        }
    }

    private static final ResourceLocation DOT = id("dot"), POINT = id("point"), HIT = id("hit");
    private static final int DOT_SIZE = 5, POINT_SIZE = 3, FRAME_SIZE = 17, THROW_SIZE = 21;
    /** A new frame opens out of the dot. */
    private static final float OPEN_MS = 110;
    private static final float HIT_MS = 160, KILL_MS = 300;
    /** The bar for something that comes back: its size, how far below the middle it is, and the shortest wait it shows, in ticks. */
    private static final int BAR_WIDTH = 13, BAR_DOWN = 12;
    private static final float BAR_MIN_WAIT = 16;

    private static Frame frame = Frame.NONE;
    private static long opened;
    private static Grip grip = Grip.NOTHING;
    private static long hitAt;
    private static boolean hitCrit, hitKill;
    /** How much of the held item's cooldown was left a tick ago, and how many ticks all of it takes. */
    private static Item waitingFor;
    private static float left, wait;

    private static ResourceLocation id(String name) {
        return KcIds.id("hud/crosshair/" + name);
    }

    static void reset() {
        grip = Grip.NOTHING;
        hitAt = 0;
        waitingFor = null;
        left = wait = 0;
    }

    static void grip(Grip now) {
        grip = now;
    }

    /** Something of ours was hit. A kill isn't covered by the next small hit. */
    static void onHit(HitFeedbackPayload p, int me) {
        if (p.attackerId() != me || p.targetId() == me) return;
        long now = Util.getMillis();
        if (hitKill && !p.killed() && now - hitAt < KILL_MS) return;
        hitAt = now;
        hitCrit = p.crit();
        hitKill = p.killed();
    }

    /** Minecraft only tells how much of a cooldown is left, not how long it is. */
    static void tick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        Item item = player.getMainHandItem().getItem();
        float now = player.getCooldowns().getCooldownPercent(item, 0);
        if (item != waitingFor || now <= 0) wait = 0;
        else if (left > now) wait = 1 / (left - now);
        waitingFor = item;
        left = now;
    }

    static LayeredDraw.Layer over(LayeredDraw.Layer vanilla) {
        return (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui || !mc.options.getCameraType().isFirstPerson()) return;
            // F3 shows the axes there. Iron's Arms draws a gun's inside Minecraft's.
            boolean axes = mc.getDebugOverlay().showDebugScreen() && !mc.player.isReducedDebugInfo() && !mc.options.reducedDebugInfo().get();
            if (axes || !mc.player.isSpectator() && ArtificeBridge.isGun(mc.player.getMainHandItem())) vanilla.render(g, delta);
            else if (!mc.player.isSpectator()) render(g, mc.player, delta);
            else if (mc.hitResult instanceof EntityHitResult) drawAlone(g);
        };
    }

    /** Seen from behind, something is in the way of the player's eyes that the camera sees past: where their shot would end, in gui pixels. */
    public static void stopped(GuiGraphics g, float x, float y) {
        if (Math.abs(x - g.guiWidth() / 2f) < 3 && Math.abs(y - g.guiHeight() / 2f) < 3) return;
        RenderSystem.enableBlend();
        sprite(g, POINT, x - g.guiWidth() / 2f, y - g.guiHeight() / 2f, POINT_SIZE, 1, Ui.RED, 0.9f);
        RenderSystem.disableBlend();
    }

    private static void drawAlone(GuiGraphics g) {
        RenderSystem.enableBlend();
        sprite(g, DOT, 0, 0, DOT_SIZE, 1, Ui.IVORY, 1);
        RenderSystem.disableBlend();
    }

    private static void render(GuiGraphics g, LocalPlayer player, DeltaTracker delta) {
        ItemStack held = player.getMainHandItem();
        float partial = delta.getGameTimeDeltaPartialTick(true);
        long now = Util.getMillis();
        Frame wanted = frameOf(held);
        if (wanted != frame) {
            frame = wanted;
            opened = now;
        }
        float open = Mth.clamp((now - opened) / OPEN_MS, 0, 1);
        open = 1 - (1 - open) * (1 - open);

        RenderSystem.enableBlend();
        switch (frame) {
            // The Hookshot's marks are on its targets (items/client/HookReticle).
            case HOOK -> sprite(g, POINT, 0, 0, POINT_SIZE, 1, Ui.IVORY, 1);
            case TOOL -> tool(g, open);
            case NONE -> sprite(g, DOT, 0, 0, DOT_SIZE, 1, Ui.IVORY, 1);
            default -> {
                sprite(g, DOT, 0, 0, DOT_SIZE, 1, Ui.IVORY, 1);
                sprite(g, frame.sprite, 0, 0, frame == Frame.THROW ? THROW_SIZE : FRAME_SIZE, 0.5f + 0.5f * open, Ui.IVORY, open);
            }
        }
        hit(g, now);
        float ready = ready(held, partial);
        if (ready >= 0) bar(g, ready);
        RenderSystem.disableBlend();
    }

    private static Frame frameOf(ItemStack held) {
        Item item = held.getItem();
        if (item instanceof MeleeItem || item instanceof KitWeaponItem || item instanceof WhipItem) return Frame.BLADE;
        if (item instanceof SpellItems.WandItem || item instanceof SpellItems.SpellbookItem || item instanceof SpellItems.ScrollItem) return Frame.SPELL;
        if (item instanceof GrenadeItem) return Frame.THROW;
        if (item instanceof ToolUseItem) return Frame.TOOL;
        return item instanceof HookshotItem ? Frame.HOOK : Frame.NONE;
    }

    /** Faint with nothing in reach, teal on what it can take, and closed round what it holds. */
    private static void tool(GuiGraphics g, float open) {
        int colour = grip == Grip.NOTHING ? Ui.IVORY : HudTuning.TEAL;
        sprite(g, DOT, 0, 0, DOT_SIZE, 1, colour, 1);
        sprite(g, Frame.TOOL.sprite, 0, 0, FRAME_SIZE, (grip == Grip.HELD ? 0.75f : 1) * (0.5f + 0.5f * open), colour, open * (grip == Grip.NOTHING ? 0.45f : 1));
    }

    private static void hit(GuiGraphics g, long now) {
        float age = (now - hitAt) / (hitKill ? KILL_MS : HIT_MS);
        if (age >= 1) return;
        int colour = hitKill ? HudTuning.RED : hitCrit ? HudTuning.CRIT : Ui.IVORY;
        sprite(g, HIT, 0, 0, FRAME_SIZE, 1 + (hitKill ? 0.5f : 0.2f) * age, colour, 1 - age * age);
    }

    /** How far whatever is in the hand has come back, 0 to 1, or -1 when there is nothing to wait for. */
    private static float ready(ItemStack held, float partial) {
        SpellItems.Recharge recharge = held.get(SpellModule.RECHARGE.get());
        if (recharge != null) {
            long ticks = SpellItems.left(held, SpellItems.clientTime.getAsLong());
            return ticks <= 0 ? -1 : 1 - Math.max(0, ticks - partial) / recharge.total();
        }
        return wait < BAR_MIN_WAIT || held.getItem() != waitingFor ? -1 : 1 - left;
    }

    private static void bar(GuiGraphics g, float full) {
        g.pose().pushPose();
        g.pose().translate(Ui.snap(g.guiWidth() / 2f - BAR_WIDTH / 2f), Ui.snap(g.guiHeight() / 2f + BAR_DOWN), 0);
        g.fill(-1, -1, BAR_WIDTH + 1, 2, 0xAA1F1E1D);
        g.fill(0, 0, Math.round(BAR_WIDTH * full), 1, Ui.IVORY);
        g.pose().popPose();
    }

    /**
     * Seen from the side the crosshair is a pointer that moves over the picture (docs/CAMERA.md §3b). Four corners round it make it easy to
     * find again, and three pips lead to it from whoever aims, so that the way they face is read at a glance. In gui pixels.
     *
     * @param fromX,fromY where the player's eyes are in the picture, or NaN
     */
    public static void pointer(GuiGraphics g, float x, float y, float fromX, float fromY) {
        int cx = Math.round(x), cy = Math.round(y);
        for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) {
            int ox = cx + sx * 9, oy = cy + sy * 9;
            // Dark under light, so that it shows on a white screen and on a black shadow alike.
            g.fill(Math.min(ox, ox - sx * 5) - 1, oy - 1, Math.max(ox, ox - sx * 5) + 2, oy + 2, 0xB0000000);
            g.fill(ox - 1, Math.min(oy, oy - sy * 5) - 1, ox + 2, Math.max(oy, oy - sy * 5) + 2, 0xB0000000);
            g.fill(Math.min(ox, ox - sx * 5), oy, Math.max(ox, ox - sx * 5) + 1, oy + 1, 0xFFFFFFFF);
            g.fill(ox, Math.min(oy, oy - sy * 5), ox + 1, Math.max(oy, oy - sy * 5) + 1, 0xFFFFFFFF);
        }
        if (Float.isNaN(fromX)) return;
        float dx = x - fromX, dy = y - fromY, far = (float) Math.sqrt(dx * dx + dy * dy);
        if (far < 44) return;
        for (int i = 0; i < 3; i++) {
            float at = 16 + i * 7;
            int px = Math.round(fromX + dx / far * at), py = Math.round(fromY + dy / far * at);
            g.fill(px - 1, py - 1, px + 2, py + 2, 0x90000000);
            g.fill(px, py, px + 1, py + 1, 0xFFFFFFFF);
        }
    }

    /** @param dx how far from the middle of the screen its own middle is */
    private static void sprite(GuiGraphics g, ResourceLocation id, float dx, float dy, int size, float scale, int colour, float alpha) {
        g.pose().pushPose();
        g.pose().translate(Ui.snap(g.guiWidth() / 2f + dx - size * scale / 2f), Ui.snap(g.guiHeight() / 2f + dy - size * scale / 2f), 0);
        g.pose().scale(scale, scale, 1);
        g.setColor((colour >> 16 & 255) / 255f, (colour >> 8 & 255) / 255f, (colour & 255) / 255f, alpha);
        g.blitSprite(id, 0, 0, size, size);
        g.setColor(1, 1, 1, 1);
        g.pose().popPose();
    }
}
