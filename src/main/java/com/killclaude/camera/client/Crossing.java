package com.killclaude.camera.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.jetbrains.annotations.Nullable;

/**
 * From one layer to the next (docs/CAMERA.md §4d). Sparks gather round each of the party, one after the other they are drawn thin into a beam
 * and are gone, and light closes over the screen. On the other side the light opens and they come down the same way. The server only says
 * who and when ({@code camera.Films#leave}); everything seen and heard is made here.
 */
final class Crossing {
    private Crossing() {}

    private enum Veil { NONE, CLOSING, SHUT, OPENING }

    /** How long somebody is thin and tall before they are gone, and after they are back. */
    private static final long STRETCH_MILLIS = 300;
    private static final long OPEN_MILLIS = 900;
    /** After the light begins to open, the first of them lands, and the others this far apart. */
    private static final long LAND_AFTER_MILLIS = 250, APART_MILLIS = 200;
    /** The land around may take longer than the ground under your feet, but nobody waits for it for long. */
    private static final long LAND_MILLIS = 1500;
    /** The next layer never took us: the light opens on wherever we are. */
    private static final long STUCK_MILLIS = 8000;
    /** The light of the game's gates, at its brightest. */
    private static final int LIGHT = 0xFAF1E4;

    /** Who goes, by entity, and when they are gone. They stay unseen until they land. */
    private static final Map<Integer, Long> goes = new HashMap<>();
    /** Who has had their flash. */
    private static final Set<Integer> gone = new HashSet<>();
    /** Who stands on the other side and waits for our eyes to open, and how many land before them. */
    private static final Map<Integer, Integer> comes = new HashMap<>();
    /** When each of them lands. */
    private static final Map<Integer, Long> lands = new HashMap<>();
    private static final Set<Integer> landed = new HashSet<>();

    private static Veil veil = Veil.NONE;
    /** Since when the veil is as it is; while it closes, from when to when. */
    private static long since, closesFrom, shutAt;
    /** When the server said we stand in the next layer, or 0. */
    private static long there;
    private static @Nullable ClientLevel level;
    /** How many of our own pushes are on the stack of the player that is drawn now. */
    private static boolean pushed;

    static void reset() {
        goes.clear();
        gone.clear();
        comes.clear();
        lands.clear();
        landed.clear();
        veil = Veil.NONE;
        there = 0;
        pushed = false;
    }

    /** Whether the screen is under the light, so that nothing written on it could be read. */
    static boolean covered() {
        return shut() > 0.2;
    }

    /**
     * @param entity who
     * @param ticks  until they are gone
     * @param all    until the whole party is, and the server takes it away
     */
    static void leave(Minecraft mc, int entity, int ticks, int all) {
        long now = Util.getMillis();
        goes.put(entity, now + ticks * 50L);
        gone.remove(entity);
        lands.remove(entity);
        if (mc.player == null || entity != mc.player.getId()) return;
        veil = Veil.CLOSING;
        since = now;
        closesFrom = now + ticks * 50L;
        shutAt = Math.max(closesFrom + 200, now + all * 50L - 100);
        there = 0;
        mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.PORTAL_TRIGGER, 1.3f, 0.45f));
        if (!mc.player.isSpectator()) Projector.play(new LeaveFilm(() -> veil == Veil.CLOSING || veil == Veil.SHUT));
    }

    /** @param order how many of the party land before them */
    static void land(Minecraft mc, int entity, int order) {
        comes.put(entity, order);
        goes.remove(entity);
        if (mc.player == null || entity != mc.player.getId()) return;
        there = Util.getMillis();
        if (veil == Veil.NONE || veil == Veil.OPENING) open(mc);
        else if (veil == Veil.CLOSING) set(Veil.SHUT);
    }

    private static void set(Veil next) {
        veil = next;
        since = Util.getMillis();
    }

    private static void open(Minecraft mc) {
        boolean shown = veil != Veil.NONE;
        long now = Util.getMillis();
        if (veil != Veil.OPENING) set(shown ? Veil.OPENING : Veil.NONE);
        there = 0;
        comes.forEach((entity, order) -> lands.put(entity, now + LAND_AFTER_MILLIS + order * APART_MILLIS));
        landed.removeAll(comes.keySet());
        comes.clear();
        // Whoever never came along is seen again.
        goes.clear();
        gone.clear();
        if (!shown || mc.player == null) return;
        mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.PORTAL_TRAVEL, 1.4f, 0.1f));
        if (!mc.player.isSpectator()) Projector.play(new ArrivalFilm());
        else Projector.stop();
    }

    static void tick(Minecraft mc) {
        if (mc.level != level) {
            // Another world altogether: whatever was going on belongs to the one before.
            level = mc.level;
            reset();
        }
        if (level == null || mc.isPaused()) return;
        long now = Util.getMillis();
        if (veil == Veil.CLOSING && now >= shutAt) set(Veil.SHUT);
        if (veil == Veil.SHUT) {
            // The name of the layer comes with arriving there, and should be read after it.
            mc.gui.setTimes(8, 45, 15);
            if (there > 0 && (mc.levelRenderer.hasRenderedAllSections() || now - there > LAND_MILLIS) || now - since > STUCK_MILLIS) open(mc);
        } else if (veil == Veil.OPENING && now - since > OPEN_MILLIS) set(Veil.NONE);
        else if (veil == Veil.NONE && !comes.isEmpty()) open(mc);

        for (Map.Entry<Integer, Long> go : goes.entrySet()) {
            Entity entity = level.getEntity(go.getKey());
            if (entity == null) continue;
            long left = go.getValue() - now;
            if (left > 0) gather(entity, left);
            else if (gone.add(go.getKey())) beam(entity, true);
        }
        goes.values().removeIf(at -> now - at > STUCK_MILLIS + LAND_MILLIS);
        for (Map.Entry<Integer, Long> land : lands.entrySet()) {
            Entity entity = level.getEntity(land.getKey());
            if (entity != null && now >= land.getValue() && landed.add(land.getKey())) beam(entity, false);
        }
        lands.values().removeIf(at -> now - at > STRETCH_MILLIS + 1000);
    }

    /** Sparks out of the ground around them, more and faster as it comes nearer. */
    private static void gather(Entity entity, long left) {
        RandomSource random = level.random;
        double near = 1 - Math.min(1, left / 1500.0);
        for (int i = 0; i < 1 + (int) (near * 4); i++) {
            double a = random.nextDouble() * Math.PI * 2, r = 0.9 - 0.4 * near;
            level.addParticle(i % 2 == 0 ? ParticleTypes.WAX_ON : ParticleTypes.END_ROD, entity.getX() + Math.cos(a) * r, entity.getY() + random.nextDouble() * 0.4, entity.getZ() + Math.sin(a) * r,
                    -Math.sin(a) * 0.04, 0.08 + near * 0.3, Math.cos(a) * 0.04);
        }
    }

    /** The flash and the beam: up when they go, down when they come. */
    private static void beam(Entity entity, boolean up) {
        RandomSource random = level.random;
        double x = entity.getX(), y = entity.getY(), z = entity.getZ();
        level.addParticle(ParticleTypes.FLASH, x, y + 1, z, 0, 0, 0);
        for (int i = 0; i < 36; i++) {
            double high = random.nextDouble() * (up ? 2.2 : 9);
            level.addParticle(ParticleTypes.END_ROD, x + (random.nextDouble() - 0.5) * 0.3, y + high, z + (random.nextDouble() - 0.5) * 0.3, 0, up ? 0.5 + random.nextDouble() * 0.9 : -high / 14, 0);
        }
        for (int i = 0; i < 14; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            level.addParticle(ParticleTypes.WAX_ON, x, y + (up ? 1 : 0.2), z, Math.cos(a) * 3, up ? 1 : 0.5, Math.sin(a) * 3);
        }
        sound(entity, up ? SoundEvents.CHORUS_FRUIT_TELEPORT : SoundEvents.ENDERMAN_TELEPORT, up ? 1.5f : 0.7f);
        sound(entity, SoundEvents.BEACON_POWER_SELECT, up ? 1.7f : 1.2f);
    }

    private static void sound(Entity at, SoundEvent sound, float pitch) {
        level.playLocalSound(at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, 0.9f, pitch, false);
    }

    /** 1 as they are, 0 not there, and thin and tall between. */
    private static double shape(int entity) {
        long now = Util.getMillis();
        Long go = goes.get(entity), land = lands.get(entity);
        if (comes.containsKey(entity)) return 0;
        if (go != null) return Mth.clamp((go - now) / (double) STRETCH_MILLIS, 0, 1);
        if (land != null) return Mth.clamp((now - land) / (double) STRETCH_MILLIS, 0, 1);
        return 1;
    }

    /** Last of all who listen, so that nobody stops the player from being drawn after the stack was pushed. */
    static void before(RenderPlayerEvent.Pre event) {
        if (goes.isEmpty() && comes.isEmpty() && lands.isEmpty()) return;
        double shape = shape(event.getEntity().getId());
        if (shape >= 1) return;
        if (shape <= 0) {
            event.setCanceled(true);
            return;
        }
        float wide = (float) shape, tall = (float) (1 + (1 - shape) * (1 - shape) * 3);
        event.getPoseStack().pushPose();
        event.getPoseStack().scale(wide, tall, wide);
        pushed = true;
    }

    static void after(RenderPlayerEvent.Post event) {
        if (!pushed) return;
        pushed = false;
        event.getPoseStack().popPose();
    }

    /** 0 nothing covered, 1 all of it. */
    private static double shut() {
        long now = Util.getMillis();
        return switch (veil) {
            case NONE -> 0;
            case CLOSING -> Math.pow(Mth.clamp((now - closesFrom) / (double) Math.max(1, shutAt - closesFrom), 0, 1), 1.6);
            case SHUT -> 1;
            case OPENING -> Math.pow(1 - Math.min(1, (now - since) / (double) OPEN_MILLIS), 1.6);
        };
    }

    static void veil(GuiGraphics g) {
        int alpha = (int) Math.round(shut() * 255);
        if (alpha > 0) g.fill(0, 0, g.guiWidth(), g.guiHeight(), alpha << 24 | LIGHT);
    }
}
