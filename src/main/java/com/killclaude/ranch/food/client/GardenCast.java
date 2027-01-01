package com.killclaude.ranch.food.client;

import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.client.RanchModel;
import com.killclaude.ranch.food.Garden;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.rooms.content.hub.RanchGarden;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import software.bernie.geckolib.cache.object.GeoBone;

/**
 * The rod in its stand in the corner of the dock, and a cast from it, all of it in the player's own game: the rod swings round to where one
 * looked, the bobber flies out and dips, and the fish come flying back. The server hears of it when something bites.
 */
final class GardenCast {
    private GardenCast() {}

    /** In ticks: the line leaves the rod, the bobber lands, something pulls it under, the catch comes out, and it is in the hand. */
    private static final int LEAVES = 6, LANDS = 12, BITES = 22, OUT = 28, OVER = 44;

    private static final RanchModel ROD = new RanchModel("dock_rod").blend(2).hide(bone -> bone.equals("line")).bones(GardenCast::bend);
    private static final RanchModel[] CATCH = {fish(), fish(), fish()};
    /** Where the rod's line leaves it, in the model's pixels, as the rod is bent just now. */
    private static Vec3 tip = new Vec3(0, 23.5, -8);
    /** How far round from the dock's front the rod is turned, in radians. */
    private static float swing;

    /** The level the line is out in, or null while there is none. */
    private static ClientLevel where;
    private static Vec3 to;
    private static int age, caught;

    private static RanchModel fish() {
        return new RanchModel("ranch_fish").loop("flap");
    }

    static void init(IEventBus bus) {
        bus.addListener((ClientTickEvent.Post event) -> tick());
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> stop());
    }

    private static void stop() {
        if (where == null) return;
        where = null;
        swing = 0;
        ROD.loop("idle").restart();
    }

    static boolean out() {
        return where != null;
    }

    static void start(Vec3 at) {
        Minecraft game = Minecraft.getInstance();
        where = game.level;
        to = at;
        age = 0;
        caught = 0;
        Vec3 way = to.subtract(GardenArt.world(RanchGarden.ROD));
        swing = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-way.x, -way.z)) - 180) * Mth.DEG_TO_RAD;
        ROD.loop("wait").once("cast");
        sound(game.player.position(), SoundEvents.FISHING_BOBBER_THROW, 0.7f);
    }

    private static void sound(Vec3 at, SoundEvent sound, float volume) {
        Minecraft.getInstance().level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, 1, false);
    }

    private static void splash(int drops) {
        for (int i = 0; i < drops; i++) {
            where.addParticle(ParticleTypes.SPLASH, to.x + where.random.nextGaussian() * 0.15, to.y + 0.05, to.z + where.random.nextGaussian() * 0.15, 0, 0.1, 0);
        }
    }

    private static void tick() {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        if (where == null || game.isPaused()) return;
        // Walking off before anything bites takes the line in.
        if (player == null || game.level != where || age < BITES && !Garden.near(player, Ingredient.FISH)) {
            stop();
            return;
        }
        age++;
        if (age == LANDS) {
            splash(12);
            sound(to, SoundEvents.FISHING_BOBBER_SPLASH, 0.4f);
        }
        if (age == BITES) {
            ROD.play("bite");
            splash(30);
            sound(to, SoundEvents.FISHING_BOBBER_SPLASH, 0.9f);
        }
        if (age == OUT) {
            caught = Math.min(3, MyProfile.get(Pantry.PART).ripe(Ingredient.FISH));
            ROD.loop("idle").play("pull");
            sound(to, SoundEvents.FISHING_BOBBER_RETRIEVE, 0.8f);
            PacketDistributor.sendToServer(new Garden.Pick(Ingredient.FISH));
        }
        if (age >= OVER) {
            where = null;
            swing = 0;
        }
    }

    /** From one place to another, higher in the middle. */
    private static Vec3 arc(Vec3 from, Vec3 end, float share, double high) {
        return from.lerp(end, share).add(0, high * Mth.sin(share * Mth.PI), 0);
    }

    /** The rod's bend is its animation's. Which way it points is set here, and where its tip has got to is read. */
    private static void bend(RanchModel.Bones bones) {
        GeoBone rod = bones.get("rod_1");
        if (rod == null) return;
        double y = 25.4, z = 1;
        // Each part turns about its own foot, the outermost first: y and z of the foot.
        String[] parts = {"rod_3", "rod_2", "rod_1"};
        double[][] feet = {{19, 1}, {13, 1}, {5, 1}};
        for (int i = 0; i < parts.length; i++) {
            GeoBone bone = bones.get(parts[i]);
            if (bone == null) return;
            double turn = bone.getRotX(), dy = y - feet[i][0], dz = z - feet[i][1];
            y = feet[i][0] + dy * Math.cos(turn) - dz * Math.sin(turn);
            z = feet[i][1] + dy * Math.sin(turn) + dz * Math.cos(turn);
        }
        rod.updateRotation(rod.getRotX(), swing, 0);
        tip = new Vec3((z - 1) * Math.sin(swing), y, 1 + (z - 1) * Math.cos(swing));
    }

    static void draw(RenderLevelStageEvent event) {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        float part = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 stand = GardenArt.world(RanchGarden.ROD);
        // Its front is to the south, over the water.
        ROD.draw(event, stand, 180, stand.add(0, 0.5, 0));
        if (where == null || game.level != where) return;
        float t = age + part;
        // Turned half round with the stand.
        Vec3 end = stand.add(-tip.x / 16, tip.y / 16, -tip.z / 16);
        Vec3 bobber = arc(end, to, Mth.clamp((t - LEAVES) / (LANDS - LEAVES), 0, 1), 0.7);
        if (t > LANDS) bobber = to.add(0, t < BITES ? 0.03 * Mth.sin(t) : t < OUT ? -0.18 : 0.02, 0);
        Vec3 feet = player.getPosition(part), ahead = to.subtract(feet).multiply(1, 0, 1).normalize(), side = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = game.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        for (int i = 0; i < caught; i++) {
            float share = Mth.clamp((t - OUT - 2 - i * 2) / (OVER - OUT - 6), 0, 1);
            if (share <= 0 || share >= 1) continue;
            Vec3 hand = feet.add(ahead.scale(0.9)).add(side.scale(-0.45 + 0.45 * i)).add(0, 0.9, 0);
            Vec3 fish = arc(to, hand, share, 1.6 + 0.3 * i), way = hand.subtract(to);
            pose.pushPose();
            pose.translate(fish.x, fish.y, fish.z);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(-way.x, -way.z)));
            // Head first up out of the water, and down into the hand.
            pose.mulPose(Axis.XP.rotationDegrees(60 - 110 * share));
            pose.mulPose(Axis.ZP.rotationDegrees(20 * Mth.sin(t * 1.3f + i * 2)));
            pose.translate(0, -0.2, 0);
            CATCH[i].draw(pose, buffers, LevelRenderer.getLightColor(where, BlockPos.containing(fish)), part);
            pose.popPose();
        }
        buffers.endBatch();
        if (t < LEAVES) {
            pose.popPose();
            return;
        }
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        int parts = 16;
        double sag = t < LANDS ? 0 : t < BITES ? 0.3 : 0.05;
        Vec3 last = end;
        for (int i = 1; i <= parts; i++) {
            Vec3 next = arc(end, bobber, i / (float) parts, -sag), n = next.subtract(last).normalize();
            for (Vec3 v : new Vec3[] {last, next}) {
                lines.addVertex(pose.last(), (float) v.x, (float) v.y, (float) v.z).setColor(0xFFE8E4DA).setNormal(pose.last(), (float) n.x, (float) n.y, (float) n.z);
            }
            last = next;
        }
        buffers.endBatch(RenderType.lines());
        // White below and red on top.
        for (int half = 0; half < 2; half++) {
            double y = bobber.y - 0.07 + half * 0.09;
            LevelRenderer.addChainedFilledBoxVertices(pose, buffers.getBuffer(RenderType.debugFilledBox()), bobber.x - 0.08, y, bobber.z - 0.08, bobber.x + 0.08, y + 0.09, bobber.z + 0.08,
                    half == 0 ? 0.95f : 0.85f, half == 0 ? 0.95f : 0.15f, half == 0 ? 0.92f : 0.12f, 1);
            buffers.endBatch(RenderType.debugFilledBox());
        }
        if (t > LANDS && t < OUT) {
            GardenArt.ring(buffers.getBuffer(RenderType.debugQuads()), pose, to.x, to.y + 0.02, to.z, 0.2 + (t - LANDS) % 7 * 0.09, 0x90E8F4FF);
            buffers.endBatch(RenderType.debugQuads());
        }
        pose.popPose();
    }
}
