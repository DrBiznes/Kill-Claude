package com.killclaude.ranch.food.client;

import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.food.Garden;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Pantry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A cast from the dock, all of it in the player's own game: the bobber flies out, dips, and the fish comes flying back. The server hears of it
 * when something bites. The rod and the bobber are stand-ins until there are models.
 */
final class GardenCast {
    private GardenCast() {}

    /** In ticks: the bobber lands, something pulls it under, the catch comes out, and it is in the hand. */
    private static final int LANDS = 9, BITES = 16, OUT = 19, OVER = 28;
    private static final ItemStack ROD = new ItemStack(Items.FISHING_ROD), COD = new ItemStack(Items.COD);

    /** The level the line is out in, or null while there is none. */
    private static ClientLevel where;
    private static Vec3 to;
    private static int age, caught;

    static void init(IEventBus bus) {
        bus.addListener((ClientTickEvent.Post event) -> tick());
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> where = null);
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
            where = null;
            return;
        }
        age++;
        if (age == LANDS) {
            splash(12);
            sound(to, SoundEvents.FISHING_BOBBER_SPLASH, 0.4f);
        }
        if (age == BITES) {
            splash(30);
            sound(to, SoundEvents.FISHING_BOBBER_SPLASH, 0.9f);
        }
        if (age == OUT) {
            caught = Math.min(3, MyProfile.get(Pantry.PART).ripe(Ingredient.FISH));
            sound(to, SoundEvents.FISHING_BOBBER_RETRIEVE, 0.8f);
            PacketDistributor.sendToServer(new Garden.Pick(Ingredient.FISH));
        }
        if (age >= OVER) where = null;
    }

    /** From one place to another, higher in the middle. */
    private static Vec3 arc(Vec3 from, Vec3 end, float share, double high) {
        return from.lerp(end, share).add(0, high * Mth.sin(share * Mth.PI), 0);
    }

    static void draw(RenderLevelStageEvent event) {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        if (where == null || game.level != where) return;
        float part = event.getPartialTick().getGameTimeDeltaPartialTick(false), t = age + part;
        Vec3 eye = player.getEyePosition(part), ahead = to.subtract(eye).multiply(1, 0, 1).normalize(), side = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 hand = eye.add(ahead.scale(0.6)).add(side.scale(0.42)).add(0, -0.4, 0), tip = hand.add(ahead.scale(0.23)).add(0, 0.23, 0);
        Vec3 bobber = arc(tip, to, Math.min(1, t / LANDS), 1.2);
        if (t > LANDS) bobber = to.add(0, t < BITES ? 0.03 * Mth.sin(t) : t < OUT ? -0.18 : 0.02, 0);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = game.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        pose.pushPose();
        pose.translate(hand.x, hand.y, hand.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(-ahead.z, ahead.x) + Mth.PI));
        pose.scale(0.55f, 0.55f, 0.55f);
        item(pose, buffers, ROD, BlockPos.containing(hand));
        pose.popPose();
        for (int i = 0; i < caught; i++) {
            float share = Mth.clamp((t - OUT - i * 1.5f) / (OVER - OUT - 3), 0, 1);
            if (share <= 0 || share >= 1) continue;
            Vec3 fish = arc(to, eye.add(ahead.scale(1.2)).add(side.scale(-0.3 + 0.3 * i)).add(0, -0.9, 0), share, 1.6 + 0.3 * i);
            pose.pushPose();
            pose.translate(fish.x, fish.y, fish.z);
            pose.mulPose(Axis.YP.rotationDegrees(i * 60));
            pose.mulPose(Axis.ZP.rotationDegrees(share * 540));
            pose.scale(0.45f, 0.45f, 0.45f);
            item(pose, buffers, COD, BlockPos.containing(fish));
            pose.popPose();
        }
        buffers.endBatch();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        int parts = 16;
        double sag = t < LANDS ? 0 : t < BITES ? 0.3 : 0.05;
        Vec3 last = tip;
        for (int i = 1; i <= parts; i++) {
            Vec3 next = arc(tip, bobber, i / (float) parts, -sag), n = next.subtract(last).normalize();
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

    private static void item(PoseStack pose, MultiBufferSource buffers, ItemStack stack, BlockPos p) {
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, LevelRenderer.getLightColor(where, p), OverlayTexture.NO_OVERLAY, pose, buffers, where, 0);
    }
}
