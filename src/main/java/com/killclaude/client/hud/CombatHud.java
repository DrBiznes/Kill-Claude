package com.killclaude.client.hud;

import com.killclaude.KcIds;
import com.killclaude.client.ClientCombatState;
import com.killclaude.client.fx.FxTuning;
import com.killclaude.client.fx.ImpactFx;
import com.killclaude.combat.ActionSlot;
import com.killclaude.combat.CombatZones;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * The combat-zone HUD: health bar, cooldown slots, crosshair-adjacent indicators and the hurt
 * vignette. Drawn with flat fills only. Animation runs on wall-clock time so it stays smooth
 * regardless of tick rate. Client thread only.
 */
final class CombatHud {
    private CombatHud() {}

    private static final String KEY_HEALTH = "hud.killclaude.health";
    private static final String KEY_SECONDARY = "hud.killclaude.slot.secondary";
    private static final ActionSlot[] BIG_SLOTS = {ActionSlot.PRIMARY, ActionSlot.SECONDARY};
    private static final ActionSlot[] SMALL_SLOTS = {ActionSlot.ABILITY, ActionSlot.TOOL, ActionSlot.MOVEMENT};
    private static final String[] SMALL_SLOT_KEYS = {"key.killclaude.ability", "key.killclaude.tool", "key.killclaude.movement"};

    // Health bar state
    private static float lastHp = -1f;
    private static float ghostHp;
    private static long ghostHoldUntil;
    private static long healthFlashStart;
    private static long lastHealthFrame;

    // Cooldown state
    private static final int SLOT_COUNT = ActionSlot.values().length;
    private static final boolean[] wasCooling = new boolean[SLOT_COUNT];
    private static final long[] readyFlashStart = new long[SLOT_COUNT];
    private static final KeyMapping[] smallSlotMappings = new KeyMapping[SMALL_SLOT_KEYS.length];

    static void reset() {
        lastHp = -1f;
        for (int i = 0; i < SLOT_COUNT; i++) {
            wasCooling[i] = false;
            readyFlashStart[i] = 0L;
        }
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

    /** Main HUD layer, above the (hidden) vanilla status layers. */
    static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!active(mc)) {
            if (lastHp >= 0f && !CombatZones.isCombatZone(mc.player)) reset();
            return;
        }
        LocalPlayer player = mc.player;
        if (player.isSpectator()) return;
        int w = g.guiWidth();
        int h = g.guiHeight();
        long now = Util.getMillis();
        float partial = delta.getGameTimeDeltaPartialTick(true);

        renderHealth(g, mc.font, player, w, h, now);
        renderSlots(g, mc, player, w, h, now, partial);
        if (mc.options.getCameraType().isFirstPerson()) renderCrosshairWidgets(g, player, w, h, now);
    }

    // ---- Health bar -----------------------------------------------------------------------

    private static void renderHealth(GuiGraphics g, Font font, LocalPlayer player, int w, int h, long now) {
        float max = Math.max(1f, player.getMaxHealth());
        float hp = Mth.clamp(player.getHealth(), 0f, max);

        if (lastHp < 0f) {
            ghostHp = hp;
            healthFlashStart = 0L;
            ghostHoldUntil = 0L;
        } else if (hp < lastHp - 0.01f) {
            ghostHp = Math.max(ghostHp, lastHp);
            ghostHoldUntil = now + HudTuning.HEALTH_GHOST_HOLD_MS;
            healthFlashStart = now;
        }
        float dt = Mth.clamp((now - lastHealthFrame) / 1000f, 0f, 0.1f);
        if (now >= ghostHoldUntil) ghostHp -= HudTuning.HEALTH_GHOST_DRAIN_PER_S * max * dt;
        ghostHp = Mth.clamp(ghostHp, hp, max);
        lastHp = hp;
        lastHealthFrame = now;

        float frac = hp / max;
        int x0 = w / 2 - HudTuning.HEALTH_WIDTH / 2;
        int x1 = x0 + HudTuning.HEALTH_WIDTH;
        int y1 = h - HudTuning.HOTBAR_HEIGHT - HudTuning.HEALTH_GAP;
        int y0 = y1 - HudTuning.HEALTH_HEIGHT;
        int ix0 = x0 + 1;
        int iy0 = y0 + 1;
        int ix1 = x1 - 1;
        int iy1 = y1 - 1;
        int innerW = ix1 - ix0;

        int border = HudTuning.HEALTH_COLOR_BORDER;
        int back = HudTuning.HEALTH_COLOR_BACK;
        if (frac < HudTuning.HEALTH_LOW_FRACTION) {
            float pulse = 0.5f + 0.5f * Mth.sin((now % (long) HudTuning.HEALTH_PULSE_PERIOD_MS) / HudTuning.HEALTH_PULSE_PERIOD_MS * Mth.TWO_PI);
            border = lerpColor(border, HudTuning.HEALTH_COLOR_LOW, pulse * 0.85f);
            back = lerpColor(back, 0xE05A1010, pulse * 0.7f);
        }
        g.fill(x0, y0, x1, y1, border);
        g.fill(ix0, iy0, ix1, iy1, back);

        int fillW = Math.round(innerW * frac);
        if (hp > 0f && fillW < 1) fillW = 1;
        int ghostW = Mth.clamp(Math.round(innerW * (ghostHp / max)), fillW, innerW);

        if (ghostW > fillW) g.fill(ix0 + fillW, iy0, ix0 + ghostW, iy1, HudTuning.HEALTH_COLOR_GHOST);
        if (fillW > 0) {
            int color = healthColor(frac);
            g.fill(ix0, iy0, ix0 + fillW, iy1, color);
            g.fill(ix0, iy0, ix0 + fillW, iy0 + 1, lerpColor(color, 0xFFFFFFFF, 0.35f));
            g.fill(ix0, iy1 - 1, ix0 + fillW, iy1, lerpColor(color, 0xFF000000, 0.3f));
        }

        long sinceHit = now - healthFlashStart;
        if (healthFlashStart != 0L && sinceHit < HudTuning.HEALTH_FLASH_MS && ghostW > 0) {
            float a = HudTuning.HEALTH_FLASH_ALPHA * (1f - sinceHit / (float) HudTuning.HEALTH_FLASH_MS);
            g.fill(ix0, iy0, ix0 + ghostW, iy1, withAlpha(0xFFFFFF, a));
        }

        int segments = Mth.clamp(Math.round(max / HudTuning.HEALTH_PER_SEGMENT), 1, HudTuning.HEALTH_MAX_SEGMENTS);
        for (int i = 1; i < segments; i++) {
            int sx = ix0 + Math.round(innerW * (i / (float) segments));
            g.fill(sx, iy0, sx + 1, iy1, 0x66000000);
        }

        String text = I18n.get(KEY_HEALTH, Integer.toString(Mth.ceil(hp)), Integer.toString(Math.round(max)));
        g.drawString(font, text, w / 2 - font.width(text) / 2, iy0 + 1, HudTuning.HEALTH_COLOR_TEXT, true);
    }

    private static int healthColor(float frac) {
        if (frac >= 0.5f) {
            return lerpColor(HudTuning.HEALTH_COLOR_MID, HudTuning.HEALTH_COLOR_FULL, Mth.clamp((frac - 0.5f) * 2f, 0f, 1f));
        }
        return lerpColor(HudTuning.HEALTH_COLOR_LOW, HudTuning.HEALTH_COLOR_MID, Mth.clamp(frac * 2f, 0f, 1f));
    }

    // ---- Cooldown slots -------------------------------------------------------------------

    private static void renderSlots(GuiGraphics g, Minecraft mc, LocalPlayer player, int w, int h, long now, float partial) {
        Font font = mc.font;
        int big = HudTuning.SLOT_BIG;
        int small = HudTuning.SLOT_SMALL;
        int gap = HudTuning.SLOT_GAP;
        int bx = w / 2 + HudTuning.HOTBAR_HALF_WIDTH + HudTuning.SLOT_HOTBAR_GAP;
        int by = h - 1 - big;

        for (int i = 0; i < BIG_SLOTS.length; i++) {
            ActionSlot slot = BIG_SLOTS[i];
            int x = bx + i * (big + gap);
            slotFrame(g, x, by, big, false);
            if (slot == ActionSlot.PRIMARY) {
                ItemStack held = player.getMainHandItem();
                if (!held.isEmpty()) g.renderItem(held, x + 2, by + 2);
            }
            // Everything below sits above the item icon (items render around z = 150).
            g.pose().pushPose();
            g.pose().translate(0f, 0f, 200f);
            if (slot == ActionSlot.PRIMARY) {
                g.fill(x + 1, by + 1, x + big - 1, by + big - 1, HudTuning.SLOT_COLOR_ICON_DIM);
            } else {
                String label = font.plainSubstrByWidth(I18n.get(KEY_SECONDARY), big - 2);
                centred(g, font, label, x, by, big, HudTuning.SLOT_COLOR_LABEL, false);
            }
            slotCooldown(g, font, slot, x, by, big, now, partial);
            g.pose().popPose();
        }

        // The three future slots: right of the big pair, or stacked above it on narrow screens.
        int trioWidth = SMALL_SLOTS.length * small + (SMALL_SLOTS.length - 1) * gap;
        int sx = bx + BIG_SLOTS.length * (big + gap) - gap + HudTuning.SLOT_GROUP_GAP;
        int sy = h - 1 - small;
        if (sx + trioWidth > w - 1) {
            sx = bx;
            sy = by - gap - small;
        }
        for (int i = 0; i < SMALL_SLOTS.length; i++) {
            int x = sx + i * (small + gap);
            slotFrame(g, x, sy, small, true);
            String label = keyLabel(mc, font, i, small - 2);
            if (!label.isEmpty()) centred(g, font, label, x, sy, small, HudTuning.SLOT_COLOR_LABEL_EMPTY, false);
            slotCooldown(g, font, SMALL_SLOTS[i], x, sy, small, now, partial);
        }
    }

    private static void slotFrame(GuiGraphics g, int x, int y, int size, boolean empty) {
        g.fill(x, y, x + size, y + size, empty ? HudTuning.SLOT_COLOR_BORDER_EMPTY : HudTuning.SLOT_COLOR_BORDER);
        g.fill(x + 1, y + 1, x + size - 1, y + size - 1, empty ? HudTuning.SLOT_COLOR_BACK_EMPTY : HudTuning.SLOT_COLOR_BACK);
    }

    /** Dark sweep (bottom-anchored, shrinking as the cooldown runs out), seconds left, ready flash. */
    private static void slotCooldown(GuiGraphics g, Font font, ActionSlot slot, int x, int y, int size, long now, float partial) {
        int index = slot.ordinal();
        float frac = ClientCombatState.cooldownFraction(slot, partial);
        boolean cooling = frac > 0f;
        if (wasCooling[index] && !cooling) readyFlashStart[index] = now;
        wasCooling[index] = cooling;

        int inner = size - 2;
        if (cooling) {
            int sweep = Mth.clamp(Mth.ceil(frac * inner), 1, inner);
            g.fill(x + 1, y + size - 1 - sweep, x + size - 1, y + size - 1, HudTuning.SLOT_COLOR_SWEEP);
            float seconds = (ClientCombatState.cooldownRemainingTicks(slot) - partial) / 20f;
            if (seconds > HudTuning.SLOT_SECONDS_MIN) {
                String text = String.format(Locale.ROOT, "%.1f", seconds);
                centred(g, font, text, x, y, size, HudTuning.SLOT_COLOR_SECONDS, true);
            }
        } else {
            long since = now - readyFlashStart[index];
            if (readyFlashStart[index] != 0L && since < HudTuning.SLOT_READY_FLASH_MS) {
                float a = HudTuning.SLOT_READY_FLASH_ALPHA * (1f - since / (float) HudTuning.SLOT_READY_FLASH_MS);
                g.fill(x, y, x + size, y + size, withAlpha(0xFFFFFF, a));
            }
        }
    }

    /** Bound key name for a future slot, shortened to fit. Looked up by key name so the kit's classes are not referenced. */
    private static String keyLabel(Minecraft mc, Font font, int index, int maxWidth) {
        KeyMapping mapping = smallSlotMappings[index];
        if (mapping == null) {
            for (KeyMapping candidate : mc.options.keyMappings) {
                if (SMALL_SLOT_KEYS[index].equals(candidate.getName())) {
                    mapping = candidate;
                    smallSlotMappings[index] = candidate;
                    break;
                }
            }
            if (mapping == null) return "";
        }
        if (mapping.isUnbound()) return "";
        String name = mapping.getTranslatedKeyMessage().getString();
        if (font.width(name) <= maxWidth) return name;
        // "Left Control" -> "LC", "Button 4" -> "B4"
        StringBuilder initials = new StringBuilder();
        for (String word : name.split("\\s+")) {
            if (!word.isEmpty()) initials.appendCodePoint(Character.toUpperCase(word.codePointAt(0)));
        }
        return font.plainSubstrByWidth(initials.toString(), maxWidth);
    }

    // ---- Crosshair-adjacent ---------------------------------------------------------------

    private static void renderCrosshairWidgets(GuiGraphics g, LocalPlayer player, int w, int h, long now) {
        int cx = w / 2;
        int cy = h / 2;

        float charge = Mth.clamp(ClientCombatState.chargeProgress, 0f, 1f);
        if (charge > 0f) {
            int x0 = cx - HudTuning.CHARGE_WIDTH / 2;
            int y0 = cy + HudTuning.CHARGE_OFFSET_Y;
            g.fill(x0 - 1, y0 - 1, x0 + HudTuning.CHARGE_WIDTH + 1, y0 + HudTuning.CHARGE_HEIGHT + 1, HudTuning.CHARGE_COLOR_BACK);
            int color;
            if (charge >= 1f) {
                boolean blink = ((long) (now / HudTuning.CHARGE_FULL_BLINK_MS) & 1L) == 0L;
                color = blink ? HudTuning.CHARGE_COLOR_FULL_A : HudTuning.CHARGE_COLOR_FULL_B;
            } else {
                color = HudTuning.CHARGE_COLOR_FILL;
            }
            int fill = Math.max(1, Math.round(HudTuning.CHARGE_WIDTH * charge));
            g.fill(x0, y0, x0 + fill, y0 + HudTuning.CHARGE_HEIGHT, color);
        }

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

        int jumps = Mth.clamp(ClientCombatState.airJumpsLeft, 0, HudTuning.AIR_PIP_MAX);
        if (jumps > 0 && !player.onGround()) {
            int ps = HudTuning.AIR_PIP_SIZE;
            int total = jumps * ps + (jumps - 1) * HudTuning.AIR_PIP_GAP;
            int x0 = cx - total / 2;
            int y0 = cy + HudTuning.AIR_OFFSET_Y;
            for (int i = 0; i < jumps; i++) {
                int x = x0 + i * (ps + HudTuning.AIR_PIP_GAP);
                g.fill(x, y0, x + ps, y0 + ps, HudTuning.AIR_COLOR);
            }
        }
    }

    private static boolean holdingBlade(LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        return !held.isEmpty() && KcIds.BLADE.equals(BuiltInRegistries.ITEM.getKey(held.getItem()));
    }

    // ---- Draw helpers ---------------------------------------------------------------------

    /** Text centred in a square slot. */
    private static void centred(GuiGraphics g, Font font, String text, int x, int y, int size, int color, boolean shadow) {
        // Font widths include one trailing pixel of spacing; add it back so glyphs look centred.
        int tx = x + (size - font.width(text) + 1) / 2;
        int ty = y + (size - 8) / 2;
        g.drawString(font, text, tx, ty, color, shadow);
    }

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

    private static int withAlpha(int rgb, float alpha) {
        return (Math.round(Mth.clamp(alpha, 0f, 1f) * 255f) << 24) | (rgb & 0xFFFFFF);
    }

    private static int lerpColor(int from, int to, float t) {
        t = Mth.clamp(t, 0f, 1f);
        int a = Math.round(Mth.lerp(t, from >>> 24, to >>> 24));
        int r = Math.round(Mth.lerp(t, (from >> 16) & 0xFF, (to >> 16) & 0xFF));
        int gr = Math.round(Mth.lerp(t, (from >> 8) & 0xFF, (to >> 8) & 0xFF));
        int b = Math.round(Mth.lerp(t, from & 0xFF, to & 0xFF));
        return (a << 24) | (r << 16) | (gr << 8) | b;
    }
}
