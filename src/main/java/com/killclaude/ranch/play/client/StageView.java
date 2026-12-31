package com.killclaude.ranch.play.client;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.ranch.play.Stage;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

/**
 * What is alive about the sparring stage, until the models are made (docs/ENEMIES.md §8, R6 and R8): ten straw heads on the back benches who
 * watch the ring and cheer, four lamps that sweep over it, and confetti. The bell, and whoever else calls {@link #cheer}, sets them off.
 */
public final class StageView {
    private StageView() {}

    private static final double X = HubRanch.MIDDLE.x - 0.5, F = HubRanch.MIDDLE.y, Z = HubRanch.MIDDLE.z - 0.5;
    private static final double SEEN = 64;
    private static final int HEADS = 10, BITS = 90;
    /** How far a head turns from straight at the ring. */
    private static final float TURNS = 75;
    /** Where each lamp hangs: two under the front beam and two under the side rails at the back, each over its own quarter of the ring. */
    private static final Vec3[] LAMPS = {new Vec3(X + 2.5, F + 8.6, Z - 5.5), new Vec3(X + 8.5, F + 8.6, Z - 5.5), new Vec3(X + 0.5, F + 8.6, Z - 12.5), new Vec3(X + 10.5, F + 8.6, Z - 12.5)};
    private static final int[] CONFETTI = {0xFFC0392B, 0xFFF3E5C0, 0xFFE8B83A, 0xFF3AA08A};

    private static long from, until;
    private static final float[] YAW = new float[HEADS];
    private static double seenAt;

    static {
        for (int i = 0; i < HEADS; i++) YAW[i] = facing(i);
    }

    static void init(IEventBus modBus) {
        Stage.onCheer = cheer -> cheer(cheer.ticks());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> render(event));
    }

    /**
     * The crowd cheers, the lamps flash and confetti falls, for so long. In this game only. Without a stage it does nothing to be seen; a ring
     * without one has the confetti.
     */
    public static void cheer(int ticks) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        long now = level.getGameTime();
        // A cheer on top of a cheer goes on, without starting over.
        if (now >= until || now < from) {
            from = now;
            until = now + ticks;
        } else until = Math.max(until, now + ticks);
    }

    private static int stands(ClientLevel level) {
        return level != null && HubLayout.of(level) == HubLayout.LAND ? RanchLook.level(level, Building.SPARRING_STAGE) : 0;
    }

    private static Vec3 world(double x, double y, double z) {
        return HubLayout.LAND.world(new Vec3(X + x, F + y, Z + z));
    }

    // ---- Sound -------------------------------------------------------------------------------------

    /** A little fanfare: when, how many semitones over the lowest, and whether on the bell or the xylophone. */
    private static final int[][] TUNE = {{2, 6}, {5, 10}, {8, 13}, {12, 18}, {18, 13}, {22, 18}};

    private static void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        if (stands(level) < 3 || Minecraft.getInstance().isPaused()) return;
        long now = level.getGameTime();
        if (now >= until || now < from) return;
        int at = (int) (now - from);
        // A shove only gets hands clapping.
        if (until - from > Stage.SHOVE + 10) {
            for (int[] note : TUNE) {
                if (note[0] != at) continue;
                play(level, SoundEvents.NOTE_BLOCK_BELL.value(), 0.5f, pitch(note[1]));
                play(level, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 0.5f, pitch(note[1]));
            }
            if (at == 14) play(level, SoundEvents.GOAT_HORN_SOUND_VARIANTS.getFirst().value(), 0.25f, 1.2f);
        }
        if (at % 3 == 0 && until - now > 12) play(level, SoundEvents.NOTE_BLOCK_HAT.value(), 0.35f, 0.8f + level.random.nextFloat() * 0.6f);
        if (at % 10 == 4) play(level, SoundEvents.NOTE_BLOCK_SNARE.value(), 0.3f, 1.1f);
    }

    private static float pitch(int semitones) {
        return (float) Math.pow(2, (semitones - 12) / 12.0);
    }

    private static void play(ClientLevel level, SoundEvent sound, float volume, float pitch) {
        Vec3 at = world(5.5, 3, -10);
        level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.RECORDS, volume, pitch, false);
    }

    // ---- Drawing -----------------------------------------------------------------------------------

    private static void render(RenderLevelStageEvent event) {
        Minecraft game = Minecraft.getInstance();
        ClientLevel level = game.level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        int stands = stands(level);
        if (stands < 2) return;
        Vec3 camera = event.getCamera().getPosition();
        if (camera.distanceTo(world(5.5, 1, -10)) > SEEN) return;
        double time = level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        boolean cheering = time < until && time >= from;
        if (stands < 3 && !cheering) return;
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = game.renderBuffers().bufferSource();
        VertexConsumer solid = StandIn.solid(buffers);
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        if (stands >= 3) {
            crowd(pose, solid, level, time, cheering);
            for (int i = 0; i < LAMPS.length; i++) lamp(pose, solid, level, i, time, cheering);
        }
        if (cheering) confetti(pose, solid, level, time - from, stands >= 3 ? 6.5 : 4);
        buffers.endBatch(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
        // The light last, as it shines through what is behind it.
        if (stands >= 3) {
            VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
            for (int i = 0; i < LAMPS.length; i++) beam(pose, glow, i, time, cheering);
            buffers.endBatch(RenderType.lightning());
        }
        pose.popPose();
    }

    // ---- The crowd ---------------------------------------------------------------------------------

    /** The first five sit on the west bench and look east, the others the other way. */
    private static float facing(int head) {
        return head < 5 ? -90 : 90;
    }

    private static Vec3 seat(int head) {
        return world(head < 5 ? 0.5 : 10.5, 1.5, -12 + head % 5 * 1.25);
    }

    private static void crowd(PoseStack pose, VertexConsumer to, ClientLevel level, double time, boolean cheering) {
        List<LivingEntity> ring = level.getEntitiesOfClass(LivingEntity.class, HubLayout.LAND.world(Stage.RING), one -> !one.isSpectator() && !one.isInvisible());
        float step = (float) Mth.clamp(time - seenAt, 0, 5) * 5;
        seenAt = time;
        for (int i = 0; i < HEADS; i++) {
            Vec3 at = seat(i);
            float want = facing(i) + Mth.sin((float) time * 0.021f + i * 2.3f) * 20;
            Entity watched = nearest(ring, at);
            if (watched != null) want = (float) Math.toDegrees(Math.atan2(-(watched.getX() - at.x), watched.getZ() - at.z));
            YAW[i] = Mth.approachDegrees(YAW[i], facing(i) + Mth.clamp(Mth.wrapDegrees(want - facing(i)), -TURNS, TURNS), step);
            double hop = cheering ? Math.abs(Math.sin(time * 0.42 + i * 2.1)) * 0.28 : Math.sin(time * 0.11 + i * 1.7) * 0.02;
            head(pose, to, StandIn.light(level, at.add(0, 0.6, 0)), i, at, hop, YAW[i], cheering, time);
        }
    }

    /** Whoever moves and is nearest, or else whoever is nearest. */
    private static Entity nearest(List<LivingEntity> ring, Vec3 to) {
        Entity best = null;
        double least = Double.MAX_VALUE;
        for (LivingEntity one : ring) {
            boolean moves = one.distanceToSqr(one.xo, one.yo, one.zo) > 0.0004;
            double far = one.position().distanceToSqr(to) + (moves ? 0 : 1000);
            if (far < least) {
                least = far;
                best = one;
            }
        }
        return best;
    }

    /** A sack of straw on a stick, with two mittens, a face and one of four hats. It faces south where the pose is, and is turned from there. */
    private static void head(PoseStack pose, VertexConsumer to, int light, int i, Vec3 at, double hop, float yaw, boolean cheering, double time) {
        pose.pushPose();
        pose.translate(at.x, at.y + hop, at.z);
        // The body keeps to the ring, the head alone looks about.
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-facing(i)));
        box(pose, to, Blocks.STRIPPED_SPRUCE_LOG, -0.04, -hop, -0.04, 0.04, 0.1, 0.04, light);
        box(pose, to, Blocks.HAY_BLOCK, -0.2, 0.08, -0.14, 0.2, 0.42, 0.14, light);
        box(pose, to, Blocks.BROWN_WOOL, -0.21, 0.14, -0.15, 0.21, 0.19, 0.15, light);
        box(pose, to, i % 3 == 0 ? Blocks.RED_WOOL : i % 3 == 1 ? Blocks.MANGROVE_PLANKS : Blocks.WHITE_WOOL, -0.09, 0.34, 0.14, 0.09, 0.42, 0.16, light);
        for (int side : new int[] {-1, 1}) {
            pose.pushPose();
            pose.translate(side * 0.2, 0.38, 0);
            float wave = cheering ? side * (150 + Mth.sin((float) time * 0.9f + i + side) * 20) : side * (22 + Mth.sin((float) time * 0.11f + i) * 4);
            pose.mulPose(Axis.ZP.rotationDegrees(wave));
            box(pose, to, Blocks.HAY_BLOCK, -0.05, -0.24, -0.05, 0.05, 0.03, 0.05, light);
            box(pose, to, Blocks.SMOOTH_SANDSTONE, -0.065, -0.33, -0.065, 0.065, -0.22, 0.065, light);
            pose.popPose();
        }
        pose.popPose();
        pose.translate(0, 0.42, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        box(pose, to, Blocks.SMOOTH_SANDSTONE, -0.18, 0, -0.17, 0.18, 0.33, 0.17, light);
        for (int side : new int[] {-1, 1}) {
            box(pose, to, Blocks.BLACK_WOOL, side * 0.08 - 0.035, 0.17, 0.17, side * 0.08 + 0.035, 0.24, 0.185, light);
        }
        double mouth = cheering ? 0.07 : 0.025;
        box(pose, to, Blocks.BROWN_WOOL, -0.07, 0.1 - mouth, 0.17, 0.07, 0.1, 0.18, light);
        hat(pose, to, i * 3 % 4, light);
        pose.popPose();
    }

    private static void hat(PoseStack pose, VertexConsumer to, int which, int light) {
        switch (which) {
            // Straw, with a red band.
            case 0 -> {
                box(pose, to, Blocks.HAY_BLOCK, -0.29, 0.31, -0.28, 0.29, 0.36, 0.28, light);
                box(pose, to, Blocks.RED_WOOL, -0.17, 0.36, -0.16, 0.17, 0.4, 0.16, light);
                box(pose, to, Blocks.HAY_BLOCK, -0.16, 0.4, -0.15, 0.16, 0.48, 0.15, light);
            }
            // A bowler.
            case 1 -> {
                box(pose, to, Blocks.BLACK_WOOL, -0.23, 0.31, -0.22, 0.23, 0.35, 0.22, light);
                box(pose, to, Blocks.BLACK_WOOL, -0.15, 0.35, -0.14, 0.15, 0.49, 0.14, light);
            }
            // A cap with its peak to the front.
            case 2 -> {
                box(pose, to, Blocks.RED_WOOL, -0.19, 0.3, -0.18, 0.19, 0.4, 0.18, light);
                box(pose, to, Blocks.RED_WOOL, -0.12, 0.3, 0.18, 0.12, 0.34, 0.3, light);
            }
            // None: what the sack was stuffed with sticks out.
            default -> {
                for (int k = -1; k <= 1; k++) box(pose, to, Blocks.HAY_BLOCK, k * 0.09 - 0.025, 0.33, -0.03, k * 0.09 + 0.025, 0.42 - Math.abs(k) * 0.03, 0.03, light);
            }
        }
    }

    private static void box(PoseStack pose, VertexConsumer to, Block block, double x0, double y0, double z0, double x1, double y1, double z1, int light) {
        StandIn.box(pose, to, block, x0, y0, z0, x1, y1, z1, light);
    }

    // ---- The lamps ---------------------------------------------------------------------------------

    /** Where on the ring's floor that lamp points now: it goes round in its own quarter, and much faster while they cheer. */
    private static Vec3 aim(int lamp, double time, boolean cheering) {
        double t = time * (cheering ? 0.19 : 0.035) + lamp * 1.9;
        double x = (lamp % 2 == 0 ? 4.1 : 6.9) + Math.sin(t) * 1.1, z = (lamp < 2 ? -9.1 : -10.9) + Math.sin(t * 0.73 + lamp) * 1.1;
        return new Vec3(X + x, F + 1.02, Z + z);
    }

    private static void lamp(PoseStack pose, VertexConsumer to, ClientLevel level, int i, double time, boolean cheering) {
        Vec3 at = HubLayout.LAND.world(LAMPS[i]), way = HubLayout.LAND.world(aim(i, time, cheering)).subtract(at);
        int light = StandIn.light(level, at);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        // The hook up into the beam.
        box(pose, to, Blocks.IRON_BLOCK, -0.03, 0, -0.03, 0.03, 0.4, 0.03, light);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(way.x, way.z)));
        pose.mulPose(Axis.XP.rotation((float) Math.atan2(-way.y, Math.hypot(way.x, way.z))));
        box(pose, to, Blocks.GRAY_CONCRETE, -0.24, -0.22, -0.28, 0.24, 0.22, 0.16, light);
        box(pose, to, Blocks.WAXED_COPPER_BLOCK, -0.28, -0.26, 0.16, 0.28, 0.26, 0.24, light);
        box(pose, to, Blocks.GRAY_CONCRETE, -0.14, -0.13, -0.36, 0.14, 0.13, -0.28, light);
        box(pose, to, Blocks.OCHRE_FROGLIGHT, -0.19, -0.18, 0.24, 0.19, 0.18, 0.26, 0xF000F0);
        pose.popPose();
    }

    /** A soft cone from the lamp's glass, and a pale round spot where it meets the floor. */
    private static void beam(PoseStack pose, VertexConsumer to, int i, double time, boolean cheering) {
        Vec3 lamp = HubLayout.LAND.world(LAMPS[i]), spot = HubLayout.LAND.world(aim(i, time, cheering));
        Vec3 from = lamp.add(spot.subtract(lamp).normalize().scale(0.3));
        boolean gold = cheering && ((int) (time / 6) + i) % 2 == 0;
        float r = 1, g = gold ? 0.72f : 0.9f, b = gold ? 0.3f : 0.65f;
        float air = cheering ? 0.09f : 0.04f, floor = cheering ? 0.3f : 0.16f;
        int parts = 14;
        for (int k = 0; k < parts; k++) {
            Vec3 one = round(spot, 0.9, k, parts), two = round(spot, 0.9, k + 1, parts);
            // Both ways round, so that it shows from inside as well.
            triangle(pose, to, from, one, two, r, g, b, air, 0.005f);
            triangle(pose, to, from, two, one, r, g, b, air, 0.005f);
            triangle(pose, to, spot, two, one, r, g, b, floor, 0);
        }
    }

    private static Vec3 round(Vec3 middle, double far, int part, int parts) {
        double a = part * Math.PI * 2 / parts;
        return middle.add(Math.cos(a) * far, 0, Math.sin(a) * far);
    }

    private static void triangle(PoseStack pose, VertexConsumer to, Vec3 tip, Vec3 one, Vec3 two, float r, float g, float b, float inner, float outer) {
        point(pose, to, tip, r, g, b, inner);
        point(pose, to, one, r, g, b, outer);
        point(pose, to, two, r, g, b, outer);
        point(pose, to, tip, r, g, b, inner);
    }

    private static void point(PoseStack pose, VertexConsumer to, Vec3 at, float r, float g, float b, float a) {
        Vector3f v = new Vector3f((float) at.x, (float) at.y, (float) at.z);
        to.addVertex(pose.last(), v.x, v.y, v.z).setColor(r, g, b, a);
    }

    // ---- Confetti ----------------------------------------------------------------------------------

    /** Paper over the ring, each piece with its own place, start and flutter, which lies where it lands until the cheer is over. */
    private static void confetti(PoseStack pose, VertexConsumer to, ClientLevel level, double age, double high) {
        TextureAtlasSprite white = StandIn.sprite(Blocks.WHITE_WOOL);
        int light = StandIn.light(level, world(5.5, 3, -10));
        for (int i = 0; i < BITS; i++) {
            double fell = age - rand(i, 1) * 30;
            if (fell < 0) continue;
            double y = Math.max(1.02 + rand(i, 5) * 0.02, high + rand(i, 2) - fell * (0.06 + rand(i, 3) * 0.04));
            boolean lies = y < 1.05;
            double sway = lies ? 0 : Math.sin(fell * 0.2 + i) * 0.2;
            Vec3 at = world(2.3 + rand(i, 0) * 6.4 + sway, y, -12.7 + rand(i, 4) * 5.4);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotation((float) (i + (lies ? 0 : fell * 0.15))));
            if (!lies) pose.mulPose(Axis.XP.rotation((float) (fell * 0.3 + i)));
            StandIn.box(pose, to, white, CONFETTI[i % CONFETTI.length], -0.05, 0, -0.07, 0.05, 0.012, 0.07, light);
            pose.popPose();
        }
    }

    private static double rand(int i, int salt) {
        return com.killclaude.rooms.kit.Mix.unit(com.killclaude.rooms.kit.Mix.hash(salt, i, 7, 13));
    }
}
