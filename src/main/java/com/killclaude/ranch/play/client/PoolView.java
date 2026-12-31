package com.killclaude.ranch.play.client;

import com.killclaude.KillClaude;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.ranch.client.RanchModel;
import com.killclaude.ranch.play.Pads;
import com.killclaude.ranch.play.PlaySpots;
import com.killclaude.ranch.play.Pool;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.subagent.Ranch;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * What is drawn at the pool: the trough of the slide, the diving boards that spring, a wooden duck in the tub and rubber rings on the water.
 * All places here are from the meadow's middle block and over the layer one stands in, as {@link PlaySpots} counts.
 */
public final class PoolView {
    private PoolView() {}

    private static final double X = HubRanch.MIDDLE.x - 0.5, F = HubRanch.MIDDLE.y, Z = HubRanch.MIDDLE.z - 0.5;
    /** Drawn while the camera is this near. */
    private static final double SEEN = 80;

    /** Where a floating thing drifts about, how far, and how much of the water it keeps to. */
    private record Float1(double x, double z, double dx, double dz, AABB water) {}

    private static final AABB TUB = new AABB(-10.7, 0, 7.4, -8.3, 0, 9.6), POOL = new AABB(-11.4, 0, 5.7, -6.7, 0, 11.3);
    private static final Float1 DUCK = new Float1(-9.5, 8.5, 0.7, 0.6, TUB);
    private static final Float1[] RINGS = {new Float1(-9.6, 8.2, 1.4, 1.7, POOL), new Float1(-8.4, 9.6, 1.5, 1.4, POOL)};
    /** How far swimmers have pushed each floating thing: the duck first, then the rings. */
    private static final double[][] PUSH = new double[3][2];
    private static final RanchModel[] FLOATS = {new RanchModel("ranch_bathing_ring"), new RanchModel("ranch_bathing_ring", "ranch_bathing_ring_teal", 23)};
    /** The low board and the high one. */
    private static final RanchModel[] BOARDS = {new RanchModel("ranch_springboard"), new RanchModel("ranch_springboard", "ranch_springboard", 7)};
    /** When each board last threw somebody, so that a new bounce is told from the last. */
    private static final long[] SPRUNG = {-1, -1};
    /** Who was in the water a tick ago. */
    private static final Set<UUID> WET = new HashSet<>();
    /** A landing this near makes a ring squeak, in blocks. */
    private static final double SQUEAKS = 2;

    static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(Pool.RIDE.get(), NoopRenderer::new));
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> render(event));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
    }

    /** The splash of a dive, in this game only: for the pets, which only live here. */
    public static void splash(Vec3 world, double fell) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        Pool.splash(world, fell, (what, x, y, z, dx, dy, dz) -> level.addParticle(what, x, y, z, dx, dy, dz));
        int pool = level();
        for (int i = 1; i < pool; i++) {
            double[] at = place(RINGS[i - 1], i, level.getGameTime());
            if (world(at[0], PlaySpots.WATER, at[1]).distanceTo(world) < SQUEAKS) squeak(i - 1);
        }
        float big = (float) Math.clamp(fell / 11, 0, 1);
        level.playLocalSound(world.x, world.y, world.z, fell > 6 ? SoundEvents.PLAYER_SPLASH_HIGH_SPEED : SoundEvents.PLAYER_SPLASH, SoundSource.NEUTRAL, 0.3f + big * 0.7f, 1.3f - 0.4f * big, false);
    }

    private static int level() {
        Minecraft game = Minecraft.getInstance();
        return game.level == null || game.player == null || !Ranch.at(game.player) ? 0 : RanchLook.level(game.level, Building.SWIMMING_POOL);
    }

    private static Vec3 world(double x, double y, double z) {
        return HubLayout.LAND.world(new Vec3(X + x, F + y, Z + z));
    }

    // ---- What floats ---------------------------------------------------------------------------

    private static double[] place(Float1 one, int which, double time) {
        double x = one.x + Math.sin(time / 131 + which * 2) * one.dx + PUSH[which][0], z = one.z + Math.cos(time / 173 + which * 3) * one.dz + PUSH[which][1];
        return new double[] {Mth.clamp(x, one.water.minX, one.water.maxX), Mth.clamp(z, one.water.minZ, one.water.maxZ)};
    }

    private static void tick() {
        Minecraft game = Minecraft.getInstance();
        int level = level();
        if (level == 0 || game.isPaused()) return;
        long time = game.level.getGameTime();
        for (int which = 0; which < PUSH.length; which++) {
            PUSH[which][0] *= 0.98;
            PUSH[which][1] *= 0.98;
            boolean here = which == 0 ? level == 1 : which < level;
            if (!here) continue;
            double[] at = place(which == 0 ? DUCK : RINGS[which - 1], which, time);
            Vec3 thing = world(at[0], level == 1 ? PlaySpots.TUB : PlaySpots.WATER, at[1]);
            for (Player player : game.level.players()) {
                Vec3 away = thing.subtract(player.position());
                if (!player.isInWater() || Math.abs(away.y) > 1.5 || away.horizontalDistance() > 1 || away.horizontalDistance() < 0.01) continue;
                Vec3 step = new Vec3(away.x, 0, away.z).normalize().scale(0.08);
                PUSH[which][0] = Mth.clamp(PUSH[which][0] + step.x, -2.5, 2.5);
                PUSH[which][1] = Mth.clamp(PUSH[which][1] + step.z, -2.5, 2.5);
            }
        }
        for (Player player : game.level.players()) {
            if (!player.isInWater()) WET.remove(player.getUUID());
            else if (WET.add(player.getUUID())) for (int i = 1; i < level; i++) {
                double[] at = place(RINGS[i - 1], i, time);
                if (world(at[0], PlaySpots.WATER, at[1]).distanceTo(player.position()) < SQUEAKS) squeak(i - 1);
            }
        }
        for (int i = 0; level >= 3 && i < BOARDS.length; i++) {
            long threw = Bouncing.at(Building.SWIMMING_POOL, i);
            if (threw != SPRUNG[i]) {
                BOARDS[i].play("spring");
                SPRUNG[i] = threw;
            }
        }
        // The bucket over the tub drips.
        if (level == 1 && time % 7 == 0) {
            Vec3 drip = world(-9.5 + (time % 3 - 1) * 0.15, 1.95, 8.5);
            game.level.addParticle(ParticleTypes.FALLING_WATER, drip.x, drip.y, drip.z, 0, 0, 0);
        }
    }

    private static void squeak(int which) {
        FLOATS[which].play("squeak");
        ClientLevel level = Minecraft.getInstance().level;
        double[] at = place(RINGS[which], which + 1, level.getGameTime());
        Vec3 ring = world(at[0], PlaySpots.WATER, at[1]);
        level.playLocalSound(ring.x, ring.y, ring.z, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.NEUTRAL, 0.5f, 1.9f, false);
    }

    // ---- Drawing -------------------------------------------------------------------------------

    private static void render(RenderLevelStageEvent event) {
        Minecraft game = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        int level = level();
        if (level == 0) return;
        Vec3 origin = world(0, 0, 0), camera = event.getCamera().getPosition();
        if (camera.distanceTo(world(-10, 2, 8)) > SEEN) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double time = game.level.getGameTime() + partial;
        MultiBufferSource.BufferSource buffers = game.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(origin.x - camera.x, origin.y - camera.y, origin.z - camera.z);
        // The boxes first: a model's picture ends their batch.
        VertexConsumer solid = StandIn.solid(buffers);
        if (level == 1) {
            double[] at = place(DUCK, 0, time);
            duck(pose, solid, at, PlaySpots.TUB + Math.sin(time / 11) * 0.015, (float) (time * 0.4 % 360), light(game.level, at[0], 1, at[1]));
        } else {
            trough(game.level, pose, solid);
        }
        for (int i = 1; i < level; i++) {
            double[] at = place(RINGS[i - 1], i, time);
            // It sits a third under.
            turned(pose, at, PlaySpots.WATER - 0.14 + Math.sin(time / 13 + i) * 0.02, (float) ((time * 0.3 + i * 140) % 360));
            FLOATS[i - 1].draw(pose, buffers, light(game.level, at[0], 0, at[1]), partial);
            pose.popPose();
        }
        if (level >= 3) boards(game.level, pose, buffers, partial);
        buffers.endBatch();
        if (level >= 2) {
            water(game.level, pose, buffers.getBuffer(RenderType.entityTranslucentCull(TextureAtlas.LOCATION_BLOCKS)));
            buffers.endBatch(RenderType.entityTranslucentCull(TextureAtlas.LOCATION_BLOCKS));
        }
        pose.popPose();
    }

    private static int light(ClientLevel level, double x, double y, double z) {
        return StandIn.light(level, world(x, y, z));
    }

    /** Turns the pose so that z runs from {@code a} to {@code b}, and draws what comes with it, whose length it is given. */
    private static void along(PoseStack pose, Vec3 a, Vec3 b, java.util.function.DoubleConsumer draw) {
        Vec3 way = b.subtract(a);
        pose.pushPose();
        pose.translate(a.x, a.y, a.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(way.x, way.z)));
        pose.mulPose(Axis.XP.rotation((float) -Math.asin(way.y / way.length())));
        draw.accept(way.length());
        pose.popPose();
    }

    /** Where the trough is, this far down, from the meadow's middle. */
    private static Vec3 down(double share) {
        return PlaySpots.slide(share).subtract(X, F, Z);
    }

    private static final int PIECES = 40;

    /** A teal half pipe with a white lip, and a white post under its curve over the water. */
    private static void trough(ClientLevel level, PoseStack pose, VertexConsumer solid) {
        for (int i = 0; i < PIECES; i++) {
            Vec3 a = down((double) i / PIECES), b = down((double) (i + 1) / PIECES), mid = a.lerp(b, 0.5);
            int light = light(level, mid.x, mid.y + 0.4, mid.z);
            boolean joint = i % 8 == 0;
            along(pose, a, b, length -> {
                double end = length + 0.03;
                StandIn.box(pose, solid, Blocks.CYAN_CONCRETE, -0.45, -0.18, -0.03, 0.45, -0.08, end, light);
                for (int side : new int[] {-1, 1}) {
                    double in = side < 0 ? -0.46 : 0.36, out = side < 0 ? -0.36 : 0.46;
                    StandIn.box(pose, solid, Blocks.CYAN_CONCRETE, in, -0.12, -0.03, out, 0.17, end, light);
                    StandIn.box(pose, solid, Blocks.SMOOTH_QUARTZ, in - 0.02, 0.17, -0.03, out + 0.02, 0.25, end, light);
                }
                // A yellow hoop where two lengths of it meet.
                if (joint) StandIn.box(pose, solid, Blocks.YELLOW_CONCRETE, -0.5, -0.22, 0, 0.5, -0.14, 0.14, light);
            });
        }
        Vec3 foot = down(0.88);
        int light = light(level, foot.x, foot.y - 0.4, foot.z);
        StandIn.box(pose, solid, Blocks.SMOOTH_QUARTZ, foot.x - 0.1, -3, foot.z - 0.1, foot.x + 0.1, foot.y - 0.15, foot.z + 0.1, light);
        StandIn.box(pose, solid, Blocks.WAXED_CUT_COPPER, foot.x - 0.16, foot.y - 0.3, foot.z - 0.16, foot.x + 0.16, foot.y - 0.16, foot.z + 0.16, light);
    }

    /** The water that runs down it. */
    private static void water(ClientLevel level, PoseStack pose, VertexConsumer to) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(ResourceLocation.withDefaultNamespace("block/water_still"));
        for (int i = 2; i < PIECES; i++) {
            Vec3 a = down((double) i / PIECES), b = down((double) (i + 1) / PIECES);
            int light = light(level, a.x, a.y + 0.4, a.z);
            along(pose, a, b, length -> StandIn.box(pose, to, sprite, 0xB07FE3F0, -0.36, -0.08, 0, 0.36, -0.05, length, light));
        }
    }

    /** The model's plank is three long with its top 0.4 up: its free end is the pad's north end, and the rest lies on the platform. */
    private static void boards(ClientLevel level, PoseStack pose, MultiBufferSource buffers, float partial) {
        List<Pads.Pad> pads = Pads.of(Building.SWIMMING_POOL, 3);
        for (int i = 0; i < pads.size(); i++) {
            AABB top = pads.get(i).top();
            double x = (top.minX + top.maxX) / 2 - X, y = top.maxY - F, z = top.minZ - Z + 1.5;
            pose.pushPose();
            // A hair up, or the plank and the platform's floor would flicker where they lie on each other.
            pose.translate(x, y - 0.4 + 0.003, z);
            BOARDS[i].draw(pose, buffers, light(level, x, y + 0.5, z - 1), partial);
            pose.popPose();
        }
    }

    private static void turned(PoseStack pose, double[] at, double y, float yaw) {
        pose.pushPose();
        pose.translate(at[0], y, at[1]);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
    }

    /** The wooden duck of the tub. */
    private static void duck(PoseStack pose, VertexConsumer solid, double[] at, double y, float yaw, int light) {
        turned(pose, at, y, yaw);
        StandIn.box(pose, solid, Blocks.BAMBOO_PLANKS, -0.2, -0.08, -0.24, 0.2, 0.18, 0.28, light);
        StandIn.box(pose, solid, Blocks.BAMBOO_PLANKS, -0.12, 0.18, 0.1, 0.12, 0.28, 0.34, light);
        head(pose, solid, Blocks.BAMBOO_PLANKS, 0.14, -0.14, light);
        pose.popPose();
    }

    /** A neck, a head with two eyes and an orange beak, looking north, over {@code z}. */
    private static void head(PoseStack pose, VertexConsumer solid, net.minecraft.world.level.block.Block paint, double y, double z, int light) {
        StandIn.box(pose, solid, paint, -0.08, y, z - 0.08, 0.08, y + 0.16, z + 0.08, light);
        StandIn.box(pose, solid, paint, -0.14, y + 0.14, z - 0.15, 0.14, y + 0.4, z + 0.12, light);
        StandIn.box(pose, solid, Blocks.ORANGE_CONCRETE, -0.09, y + 0.17, z - 0.29, 0.09, y + 0.24, z - 0.14, light);
        for (int side : new int[] {-1, 1}) StandIn.box(pose, solid, Blocks.BLACK_CONCRETE, side * 0.08 - 0.025, y + 0.28, z - 0.162, side * 0.08 + 0.025, y + 0.33, z - 0.14, light);
    }
}
