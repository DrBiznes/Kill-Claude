package com.killclaude.ranch.food.client;

import com.killclaude.client.hud.KeyCaps;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.client.Holo;
import com.killclaude.ranch.food.Kitchen;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.ranch.food.Plate;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchKitchen;
import com.killclaude.subagent.Ranch;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/**
 * The player's own waiting meal and their pet's treat on the long table, in their own game only, and what floats over them and over the
 * stove. Stand-ins until the dishes have models (docs/ENEMIES.md §8, batch R3).
 */
final class TableArt {
    private TableArt() {}

    /** How far off the dishes are still drawn, and from where one reads about them. */
    private static final double SEEN = 24, READ = 4, AIM = 0.6;
    private static final float PLATE = 0.5f, DISH = 0.55f;
    private static final int STEAM_EVERY = 7;

    static void init() {
        NeoForge.EVENT_BUS.addListener(TableArt::render);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> steam());
    }

    private static @Nullable LocalPlayer near() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && Ranch.at(player) && player.position().distanceTo(HubLayout.LAND.world(RanchKitchen.MEAL)) < SEEN ? player : null;
    }

    private static @Nullable Plate waiting(boolean forPet) {
        return MyProfile.get(Pantry.PART).waiting(forPet).filter(plate -> plate.isA() != null).orElse(null);
    }

    private static Vec3 place(boolean forPet) {
        return HubLayout.LAND.world(forPet ? RanchKitchen.TREAT : RanchKitchen.MEAL);
    }

    private static void steam() {
        Minecraft game = Minecraft.getInstance();
        if (near() == null || game.isPaused() || game.level.getGameTime() % STEAM_EVERY != 0 || waiting(false) == null) return;
        Vec3 at = place(false).add((game.level.random.nextDouble() - 0.5) * 0.15, 0.45, (game.level.random.nextDouble() - 0.5) * 0.15);
        Particle wisp = game.particleEngine.createParticle(ParticleTypes.WHITE_SMOKE, at.x, at.y, at.z, 0, 0.005, 0);
        if (wisp != null) wisp.scale(0.6f);
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        LocalPlayer player = near();
        if (player == null) return;
        Plate meal = waiting(false), treat = waiting(true);
        if (meal != null) dish(event, place(false), meal);
        if (treat != null) dish(event, place(true), treat);
        aimed(event, player, meal, treat);
        stove(event);
    }

    /** A small plate with what was cooked standing on it, turned to whoever looks. */
    private static void dish(RenderLevelStageEvent event, Vec3 at, Plate plate) {
        Minecraft game = Minecraft.getInstance();
        Vec3 camera = event.getCamera().getPosition(), to = at.subtract(camera);
        int light = LevelRenderer.getLightColor(game.level, BlockPos.containing(at));
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = game.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(to.x, to.y, to.z);
        pose.pushPose();
        pose.scale(PLATE, PLATE, PLATE);
        pose.translate(-0.5, 0, -0.5);
        game.getBlockRenderer().renderSingleBlock(Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE.defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(-to.x, -to.z)));
        pose.translate(0, DISH * 0.45, 0);
        pose.mulPose(Axis.XP.rotationDegrees(-20));
        pose.scale(DISH, DISH, DISH);
        game.getItemRenderer().renderStatic(new ItemStack(plate.isA().icon()), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, game.level, 0);
        pose.popPose();
        buffers.endBatch();
    }

    /** What the dish under the crosshair is and gives: one panel at a time, so that two never cover each other. */
    private static void aimed(RenderLevelStageEvent event, LocalPlayer player, @Nullable Plate meal, @Nullable Plate treat) {
        Vec3 eye = player.getEyePosition(), look = player.getViewVector(1);
        Plate best = null;
        Vec3 over = null;
        double least = AIM;
        for (boolean forPet : new boolean[] {false, true}) {
            Plate plate = forPet ? treat : meal;
            Vec3 at = place(forPet).add(0, 0.2, 0), to = at.subtract(eye);
            if (plate == null || to.length() > READ) continue;
            double off = to.subtract(look.scale(Math.max(0, to.dot(look)))).length();
            if (off >= least) continue;
            least = off;
            best = plate;
            over = at.add(0, 0.45, 0);
        }
        if (best != null) Holo.panel(event, over, Holo.Panel.of(best.title()).row(best.gives()));
    }

    private static void stove(RenderLevelStageEvent event) {
        Minecraft game = Minecraft.getInstance();
        if (!(game.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK || !Kitchen.stoveAt(game.level, hit.getBlockPos())) return;
        // Between the two fires, out from under the hood.
        Vec3 over = HubLayout.LAND.world(Vec3.atBottomCenterOf(RanchKitchen.STOVE.getFirst())).add(-0.5, 1.85, 0.6);
        Component cook = Component.empty().append(KeyCaps.of(game.options.keyUse)).append(" ").append(Component.translatable("killclaude.ranch.kitchen.open"));
        Holo.panel(event, over, Holo.Panel.of(Component.translatable("killclaude.ranch.building.kitchen")).row(cook));
    }
}
