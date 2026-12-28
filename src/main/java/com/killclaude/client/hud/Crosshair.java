package com.killclaude.client.hud;

import com.killclaude.KcIds;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.client.GunCrosshair;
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
 * Our crosshair (HUD_AND_UI §2l), in place of Minecraft's and Iron's Arms': a dot, and round it a frame that says what is in your hand.
 * It stays Minecraft's own layer, so whatever moves or hides that one goes for ours too (camera/client/ShoulderAim).
 */
final class Crosshair {
    private Crosshair() {}

    private enum Frame {
        NONE(null), GUN(null), BLADE("blade"), SPELL("spell"), THROW("throw"), TOOL("tool"), HOOK(null);

        final ResourceLocation sprite;

        Frame(String name) {
            sprite = name == null ? null : id(name);
        }
    }

    private static final ResourceLocation DOT = id("dot"), POINT = id("point"), HIT = id("hit");
    private static final ResourceLocation TICK_SIDE = id("tick_side"), TICK_DOWN = id("tick_down");
    private static final int DOT_SIZE = 5, POINT_SIZE = 3, TICK_SIZE = 5, FRAME_SIZE = 17, THROW_SIZE = 21;
    /** From the middle to the middle of a gun's tick when every bullet goes straight, and the farthest it goes. */
    private static final float TICK_NEAR = 5, TICK_FAR = 40;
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
            // F3 shows the axes there.
            if (mc.getDebugOverlay().showDebugScreen() && !mc.player.isReducedDebugInfo() && !mc.options.reducedDebugInfo().get()) vanilla.render(g, delta);
            else if (!mc.player.isSpectator()) render(g, mc.player, delta);
            else if (mc.hitResult instanceof EntityHitResult) drawAlone(g);
        };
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
            case GUN -> gun(g, player, held, partial, open);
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
        if (ArtificeBridge.isGun(held)) return Frame.GUN;
        Item item = held.getItem();
        if (item instanceof MeleeItem || item instanceof KitWeaponItem || item instanceof WhipItem) return Frame.BLADE;
        if (item instanceof SpellItems.WandItem || item instanceof SpellItems.SpellbookItem || item instanceof SpellItems.ScrollItem) return Frame.SPELL;
        if (item instanceof GrenadeItem) return Frame.THROW;
        if (item instanceof ToolUseItem) return Frame.TOOL;
        return item instanceof HookshotItem ? Frame.HOOK : Frame.NONE;
    }

    /** The ticks stand where the outermost bullets go. Through a scope there is a fourth, on top. */
    private static void gun(GuiGraphics g, LocalPlayer player, ItemStack held, float partial, float open) {
        float away = Math.min(TICK_FAR, TICK_NEAR + GunCrosshair.spread(g.guiHeight(), partial)) * (0.5f + 0.5f * open);
        // Nothing to shoot with yet.
        float alpha = open * (GunCrosshair.reloading(held, partial) >= 0 ? 0.45f : 1);
        sprite(g, POINT, 0, 0, POINT_SIZE, 1, Ui.IVORY, 1);
        sprite(g, TICK_SIDE, -away, 0, TICK_SIZE, 1, Ui.IVORY, alpha);
        sprite(g, TICK_SIDE, away, 0, TICK_SIZE, 1, Ui.IVORY, alpha);
        sprite(g, TICK_DOWN, 0, away, TICK_SIZE, 1, Ui.IVORY, alpha);
        if (ArtificeBridge.isScoping(player)) sprite(g, TICK_DOWN, 0, -away, TICK_SIZE, 1, Ui.IVORY, alpha);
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
        if (frame == Frame.GUN) return GunCrosshair.reloading(held, partial);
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
