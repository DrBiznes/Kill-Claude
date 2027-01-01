package com.killclaude.camera.client;

import com.killclaude.camera.Films;
import com.killclaude.mixin.client.ShadowAccess;
import com.killclaude.world.miniature.ShownWorld;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.jetbrains.annotations.Nullable;

/**
 * From one layer to the next (docs/CAMERA.md §4d). One after the other the party comes apart into cubes that fly into the little world the Keeper
 * shows ({@link Cubes}), and the screen goes black. On the other side it opens, and they are put together again from the feet up. The server only
 * says who and when ({@code camera.Films#leave}); everything seen and heard is made here.
 */
final class Crossing {
    private Crossing() {}

    private enum Veil { NONE, CLOSING, SHUT, OPENING }

    private static final long OPEN_MILLIS = 900;
    /** After the black begins to open, the cubes of the first gather, and those of the others this far apart. */
    private static final long LAND_AFTER_MILLIS = 250, APART_MILLIS = 200;
    /** The land around may take longer than the ground under your feet, but nobody waits for it for long. */
    private static final long LAND_MILLIS = 1500;
    /** The next layer never took us: the screen opens on wherever we are. */
    private static final long STUCK_MILLIS = 8000;
    /** A model farther from the player than this is not the one they go into. */
    private static final double MODEL_RANGE = 24;

    /** Who goes, by entity. They stay unseen until they land. */
    private static final Map<Integer, Cubes> goes = new HashMap<>();
    /** Who stands on the other side and waits for our eyes to open, and how many land before them. */
    private static final Map<Integer, Integer> comes = new HashMap<>();
    private static final Map<Integer, Cubes> lands = new HashMap<>();
    /** The renderers whose shadow we have made smaller, and how big it was. All players of one build share one. */
    private static final Map<ShadowAccess, Float> shadows = new HashMap<>();

    private static Veil veil = Veil.NONE;
    /** Since when the veil is as it is; while it closes, from when to when. */
    private static long since, closesFrom, shutAt;
    /** When the server said we stand in the next layer, or 0. */
    private static long there;
    private static @Nullable ClientLevel level;

    static void reset() {
        goes.clear();
        comes.clear();
        lands.clear();
        Cubes.forget();
        veil = Veil.NONE;
        there = 0;
    }

    /** Whether the screen is under the black, so that nothing written on it could be read. */
    static boolean covered() {
        return shut() > 0.2;
    }

    /**
     * @param entity who
     * @param ticks  until they begin to come apart
     * @param all    until the whole party is gone, and the server takes it away
     */
    static void leave(Minecraft mc, int entity, int ticks, int all) {
        long now = Util.getMillis();
        goes.put(entity, new Cubes(entity, true, now + ticks * 50L));
        comes.remove(entity);
        lands.remove(entity);
        if (mc.player == null || entity != mc.player.getId()) return;
        veil = Veil.CLOSING;
        since = now;
        closesFrom = now + (ticks + Films.DISSOLVE_TICKS + Films.FLIGHT_TICKS) * 50L;
        shutAt = Math.max(closesFrom + 200, now + all * 50L - 100);
        there = 0;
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
        int before = mc.player == null ? 0 : comes.getOrDefault(mc.player.getId(), 0);
        comes.forEach((entity, order) -> lands.put(entity, new Cubes(entity, false, now + LAND_AFTER_MILLIS + order * APART_MILLIS)));
        comes.clear();
        // Whoever never came along is seen again.
        goes.clear();
        if (!shown || mc.player == null) return;
        if (!mc.player.isSpectator()) Projector.play(new ArrivalFilm(0.75 + before * APART_MILLIS / 1000.0));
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

        for (Cubes cubes : both()) if (level.getEntity(cubes.entity) instanceof AbstractClientPlayer player) cubes.sounds(player);
        goes.values().removeIf(cubes -> cubes.doneFor() > STUCK_MILLIS + LAND_MILLIS);
        lands.values().removeIf(cubes -> cubes.doneFor() > 200);
        if (goes.isEmpty() && lands.isEmpty()) Cubes.forget();
    }

    private static List<Cubes> both() {
        List<Cubes> all = new ArrayList<>(goes.values());
        all.addAll(lands.values());
        return all;
    }

    /** The little world this player goes into: the nearest one shown, if there is any. */
    static @Nullable ShownWorld model(Entity player) {
        ShownWorld best = null;
        double near = MODEL_RANGE * MODEL_RANGE;
        for (ShownWorld shown : player.level().getEntitiesOfClass(ShownWorld.class, player.getBoundingBox().inflate(MODEL_RANGE))) {
            double far = shown.distanceToSqr(player);
            if (far >= near) continue;
            near = far;
            best = shown;
        }
        return best;
    }

    /** Everybody who goes and can be seen going. */
    static List<AbstractClientPlayer> party() {
        List<AbstractClientPlayer> party = new ArrayList<>();
        if (level != null) for (int id : goes.keySet()) if (level.getEntity(id) instanceof AbstractClientPlayer player && !player.isSpectator()) party.add(player);
        return party;
    }

    /** Last of all who listen: the body is drawn by us, as far as there is any. */
    static void before(RenderPlayerEvent.Pre event) {
        if (Cubes.drawing) return;
        shadows();
        if (goes.isEmpty() && comes.isEmpty() && lands.isEmpty() || !(event.getEntity() instanceof AbstractClientPlayer player)) return;
        if (comes.containsKey(player.getId())) {
            event.setCanceled(true);
            shadow(event, 0);
            return;
        }
        Cubes cubes = goes.containsKey(player.getId()) ? goes.get(player.getId()) : lands.get(player.getId());
        if (cubes == null || (cubes.leaves ? !cubes.begun() : cubes.done())) return;
        event.setCanceled(true);
        shadow(event, cubes.whole());
        if (!cubes.begun() || cubes.done()) return;
        prepare(cubes, player, event.getPartialTick());
        cubes.body(event.getRenderer(), player, event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
    }

    /** The game draws the shadow after the body, whoever drew that. */
    private static void shadow(RenderPlayerEvent.Pre event, float part) {
        ShadowAccess renderer = (ShadowAccess) event.getRenderer();
        shadows.put(renderer, renderer.killclaude$shadow());
        renderer.killclaude$shadow(renderer.killclaude$shadow() * part);
    }

    private static void shadows() {
        shadows.forEach(ShadowAccess::killclaude$shadow);
        shadows.clear();
    }

    private static void prepare(Cubes cubes, AbstractClientPlayer player, float partialTick) {
        ShownWorld model = cubes.leaves ? model(player) : null;
        cubes.prepare(player, partialTick, model == null ? null : model.intake());
    }

    static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        shadows();
        if (level == null || goes.isEmpty() && lands.isEmpty()) return;
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (Cubes cubes : both()) {
            if (!cubes.begun() || cubes.done() || !(level.getEntity(cubes.entity) instanceof AbstractClientPlayer player)) continue;
            prepare(cubes, player, partialTick);
            cubes.draw(player, partialTick, event.getCamera().getPosition(), buffers);
        }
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
        if (alpha > 0) g.fill(0, 0, g.guiWidth(), g.guiHeight(), alpha << 24);
    }
}
