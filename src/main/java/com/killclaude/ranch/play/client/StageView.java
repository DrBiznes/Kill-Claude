package com.killclaude.ranch.play.client;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.ranch.client.RanchModel;
import com.killclaude.ranch.play.Stage;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.subagent.Ranch;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

/**
 * What is alive about the sparring stage (docs/ENEMIES.md §8, "The ranch's models"): the bell, ten straw heads on the back benches who watch the
 * ring and cheer, four lamps that sweep over it, and confetti. The bell, and whoever else calls {@link #cheer}, sets them off.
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
    private static final RanchModel BELL = new RanchModel("ranch_ring_bell");
    private static final RanchModel[] CROWD = new RanchModel[HEADS], LIGHTS = new RanchModel[LAMPS.length];

    static {
        for (int i = 0; i < HEADS; i++) {
            YAW[i] = facing(i);
            // Each its own time, or they would hop as one.
            CROWD[i] = new RanchModel("ranch_straw_head", "ranch_straw_head", i * 7.3);
        }
        for (int i = 0; i < LAMPS.length; i++) LIGHTS[i] = new RanchModel("ranch_ring_lamp", "ranch_ring_lamp", i * 11);
    }

    static void init(IEventBus modBus) {
        Stage.onCheer = cheer -> {
            if (cheer.bell()) BELL.play("ring");
            cheer(cheer.ticks());
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, StageView::onClick);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> render(event));
    }

    /**
     * Our weapons take both buttons for themselves, so with one in the hand the bell would not ring and nobody could be shoved: here the two
     * clicks go to the game as they are.
     */
    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft game = Minecraft.getInstance();
        if (event.isCanceled() || game.player == null || game.player.isSpectator() || !Ranch.at(game.player)) return;
        int stands = stands(game.level);
        BlockHitResult bell = event.isUseItem() && stands >= 2 && game.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && hit.getBlockPos().equals(HubLayout.LAND.world(Stage.BELL)) ? hit : null;
        AABB ring = HubLayout.LAND.world(Stage.RING);
        Player other = event.isAttack() && stands >= 1 && game.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player one
                && ring.contains(game.player.position()) && ring.contains(one.position()) ? one : null;
        if (bell == null && other == null) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        // The weapons read the button itself, so for them this press is over.
        event.getKeyMapping().setDown(false);
        game.player.swing(InteractionHand.MAIN_HAND);
        if (bell != null) game.gameMode.useItemOn(game.player, InteractionHand.MAIN_HAND, bell);
        else game.gameMode.attack(game.player, other);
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

    /** Whether they cheer now. For the robot. */
    public static boolean cheering() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.getGameTime() < until && level.getGameTime() >= from;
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
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = game.renderBuffers().bufferSource();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        bell(pose, buffers, level, partial);
        if (stands >= 3) {
            crowd(pose, buffers, level, time, partial, cheering);
            for (int i = 0; i < LAMPS.length; i++) lamp(pose, buffers, level, i, time, partial, cheering);
        }
        if (cheering) confetti(pose, StandIn.solid(buffers), level, time - from, stands >= 3 ? 6.5 : 4);
        buffers.endBatch();
        // The light last, as it shines through what is behind it.
        if (stands >= 3) {
            VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
            for (int i = 0; i < LAMPS.length; i++) beam(pose, glow, i, time, cheering);
            buffers.endBatch(RenderType.lightning());
        }
        pose.popPose();
    }

    /** On the block under where one clicks to ring it. */
    private static void bell(PoseStack pose, MultiBufferSource buffers, ClientLevel level, float partial) {
        Vec3 at = world(9.5, 1, -5.5);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(180));
        BELL.draw(pose, buffers, StandIn.light(level, at.add(0, 0.5, 0)), partial);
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

    private static void crowd(PoseStack pose, MultiBufferSource buffers, ClientLevel level, double time, float partial, boolean cheering) {
        List<LivingEntity> ring = level.getEntitiesOfClass(LivingEntity.class, HubLayout.LAND.world(Stage.RING), one -> !one.isSpectator() && !one.isInvisible());
        float step = (float) Mth.clamp(time - seenAt, 0, 5) * 5;
        seenAt = time;
        for (int i = 0; i < HEADS; i++) {
            Vec3 at = seat(i);
            float want = facing(i) + Mth.sin((float) time * 0.021f + i * 2.3f) * 20;
            Entity watched = nearest(ring, at);
            if (watched != null) want = (float) Math.toDegrees(Math.atan2(-(watched.getX() - at.x), watched.getZ() - at.z));
            YAW[i] = Mth.approachDegrees(YAW[i], facing(i) + Mth.clamp(Mth.wrapDegrees(want - facing(i)), -TURNS, TURNS), step);
            float turned = -Mth.wrapDegrees(YAW[i] - facing(i)) * Mth.DEG_TO_RAD;
            int hat = i * 3 % 4;
            CROWD[i].loop(cheering ? "cheer" : "idle").bones(bones -> {
                for (int k = 1; k <= 3; k++) bones.show("hat_" + k, k == hat);
                // Only to the side: the nod is the animation's.
                if (bones.get("head") != null) bones.get("head").setRotY(turned);
            });
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            // The models look north, an entity's yaw counts from the south.
            pose.mulPose(Axis.YP.rotationDegrees(180 - facing(i)));
            CROWD[i].draw(pose, buffers, StandIn.light(level, at.add(0, 0.6, 0)), partial);
            pose.popPose();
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

    // ---- The lamps ---------------------------------------------------------------------------------

    /** Where on the ring's floor that lamp points now: it goes round in its own quarter, and much faster while they cheer. */
    private static Vec3 aim(int lamp, double time, boolean cheering) {
        double t = time * (cheering ? 0.19 : 0.035) + lamp * 1.9;
        double x = (lamp % 2 == 0 ? 4.1 : 6.9) + Math.sin(t) * 1.1, z = (lamp < 2 ? -9.1 : -10.9) + Math.sin(t * 0.73 + lamp) * 1.1;
        return new Vec3(X + x, F + 1.02, Z + z);
    }

    private static void lamp(PoseStack pose, MultiBufferSource buffers, ClientLevel level, int i, double time, float partial, boolean cheering) {
        Vec3 at = HubLayout.LAND.world(LAMPS[i]), way = HubLayout.LAND.world(aim(i, time, cheering)).subtract(at);
        float down = (float) Math.atan2(-way.y, Math.hypot(way.x, way.z));
        LIGHTS[i].loop(cheering ? "flash" : "idle").bones(bones -> bones.turn("head", -down, 0, 0));
        pose.pushPose();
        // Its origin is under the hook's top, which is in the beam.
        pose.translate(at.x, at.y - 0.5, at.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(-way.x, -way.z)));
        LIGHTS[i].draw(pose, buffers, StandIn.light(level, at), partial);
        pose.popPose();
    }

    /** A soft cone from the lamp's glass, and a pale round spot where it meets the floor. */
    private static void beam(PoseStack pose, VertexConsumer to, int i, double time, boolean cheering) {
        Vec3 lamp = HubLayout.LAND.world(LAMPS[i]), spot = HubLayout.LAND.world(aim(i, time, cheering));
        // The head turns a third of a block over the lamp's origin.
        Vec3 pivot = lamp.add(0, -0.175, 0), from = pivot.add(spot.subtract(pivot).normalize().scale(0.35));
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
