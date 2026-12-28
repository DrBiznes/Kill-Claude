package com.killclaude.subagent.client;

import com.killclaude.meta.client.MyProfile;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.Find;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Things;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** What the Subagents have brought home, each player's own: what they dug up, standing in the meadow, and the clothes in the wardrobe. */
final class RanchFinds {
    private RanchFinds() {}

    private static final double SEEN_FROM = 64, CLOTHES_FROM = 28;
    /** How far the trampoline goes from its middle, and how hard it throws you. High enough to see over the fence, too low to be hurt. */
    private static final double MAT = 1.3, UP = 0.64;
    private static final ItemStack NAME_TAG = new ItemStack(Items.NAME_TAG);

    /** The gnome only turns while nobody looks. */
    private static float gnome;

    /** Where nobody runs because of something dug up, from the ranch's own list and this. */
    static List<AABB> taken() {
        List<AABB> out = new ArrayList<>(HubRanch.TAKEN);
        Things things = MyProfile.get(Herd.PART).things();
        for (Find find : List.of(Find.TRAMPOLINE, Find.BONFIRE)) {
            Vec3 at = HubRanch.FINDS.get(find.ordinal());
            if (things.has(find)) out.add(AABB.ofSize(at.add(0, 1, 0), 3, 2, 3));
        }
        return out;
    }

    private static Vec3 at(Find find) {
        return RanchLife.world(HubRanch.FINDS.get(find.ordinal()));
    }

    /** Now and then one of them jumps for a while. */
    private static void jump(Vec3 at, Collection<RanchPet> home, RandomSource random) {
        boolean free = home.stream().noneMatch(pet -> pet.doing == RanchPet.Doing.JUMP);
        if (free && random.nextInt(200) == 0) {
            home.stream().filter(pet -> pet.doing == RanchPet.Doing.ROAM && pet.brings() == null && !pet.wrapped()).min(Comparator.comparingDouble(pet -> pet.from(at))).ifPresent(pet -> {
                pet.doing = RanchPet.Doing.JUMP;
                pet.rest = 300;
            });
        }
        for (RanchPet pet : home) {
            if (pet.doing != RanchPet.Doing.JUMP) continue;
            if (pet.from(at) > 0.6) pet.go(at, 0.2);
            else if (pet.onGround()) pet.hop(0.5);
            if (--pet.rest > 0) continue;
            pet.doing = RanchPet.Doing.ROAM;
            pet.stop();
        }
    }

    static void tick(ClientLevel level, LocalPlayer player, Collection<RanchPet> home) {
        Things things = MyProfile.get(Herd.PART).things();
        if (things.has(Find.TRAMPOLINE)) {
            Vec3 at = at(Find.TRAMPOLINE), from = player.position().subtract(at);
            jump(at, home, level.random);
            if (Math.abs(from.x) < MAT && Math.abs(from.z) < MAT && from.y > -0.1 && from.y < 0.4 && player.getDeltaMovement().y <= 0 && !player.isCrouching() && !player.isSpectator()) {
                player.setDeltaMovement(player.getDeltaMovement().x, UP, player.getDeltaMovement().z);
                player.resetFallDistance();
                level.playLocalSound(at.x, at.y, at.z, SoundEvents.SLIME_BLOCK_FALL, SoundSource.NEUTRAL, 0.8f, 1.2f, false);
            }
        }
        if (things.has(Find.BONFIRE) && level.random.nextInt(4) == 0) {
            Vec3 at = at(Find.BONFIRE);
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x + level.random.nextDouble() * 0.6 - 0.3, at.y + 0.9, at.z + level.random.nextDouble() * 0.6 - 0.3, 0, 0.05, 0);
            if (level.random.nextInt(12) == 0) level.playLocalSound(at.x, at.y, at.z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.NEUTRAL, 0.7f, 1, false);
        }
        if (things.has(Find.GNOME)) {
            Vec3 to = player.getEyePosition().subtract(at(Find.GNOME));
            if (player.getViewVector(1).dot(to.normalize()) > -0.2) gnome = (float) Math.toDegrees(Math.atan2(to.x, to.z));
        }
    }

    static void render(RenderLevelStageEvent event, ClientLevel level) {
        Vec3 camera = event.getCamera().getPosition();
        float age = level.getGameTime() % 100000 + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Things things = MyProfile.get(Herd.PART).things();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (Find find : Find.values()) {
            Vec3 at = at(find);
            if (!things.has(find) || !camera.closerThan(at, SEEN_FROM)) continue;
            pose.pushPose();
            pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            draw(find, pose, buffers, age, LevelRenderer.getLightColor(level, BlockPos.containing(at.add(0, 0.5, 0))));
            pose.popPose();
        }
        if (camera.closerThan(RanchLife.world(Vec3.atCenterOf(HubRanch.TAG)), CLOTHES_FROM)) wardrobe(things, pose, buffers, camera, level, age);
        buffers.endBatch(Sheets.solidBlockSheet());
        buffers.endBatch(Sheets.cutoutBlockSheet());
        buffers.endBatch();
    }

    private static void wardrobe(Things things, PoseStack pose, MultiBufferSource buffers, Vec3 camera, ClientLevel level, float age) {
        for (int i = 0; i < HubRanch.HATS.size(); i++) {
            BlockPos top = HubLayout.LAND.world(HubRanch.HATS.get(i)).above();
            int light = LevelRenderer.getLightColor(level, top);
            Clothes hat = Clothes.all(true)[i], scarf = Clothes.all(false)[i];
            pose.pushPose();
            pose.translate(top.getX() + 0.5 - camera.x, top.getY() - camera.y, top.getZ() + 0.45 - camera.z);
            if (things.has(hat)) {
                pose.pushPose();
                // Turned to whoever stands before it.
                pose.mulPose(Axis.YP.rotationDegrees(180));
                ClothesArt.hat(pose, buffers, hat, 0, light);
                pose.popPose();
            }
            pose.translate(0, 1.72, -0.45);
            box(pose, buffers, Blocks.STRIPPED_SPRUCE_WOOD, 0, 0.04, 0.05, 0.08, 0.08, 0.12, light);
            if (things.has(scarf)) ClothesArt.hanging(pose, buffers, scarf, light);
            pose.popPose();
        }
        BlockPos tag = HubLayout.LAND.world(HubRanch.TAG);
        pose.pushPose();
        pose.translate(tag.getX() + 0.5 - camera.x, tag.getY() + 1.35 + Math.sin(age * 0.08) * 0.04 - camera.y, tag.getZ() + 0.5 - camera.z);
        pose.scale(0.6f, 0.6f, 0.6f);
        Minecraft.getInstance().getItemRenderer().renderStatic(NAME_TAG, ItemDisplayContext.FIXED, LevelRenderer.getLightColor(level, tag.above()), OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
        pose.popPose();
    }

    /** Standing on the origin. */
    private static void draw(Find find, PoseStack pose, MultiBufferSource buffers, float age, int light) {
        switch (find) {
            case TRAMPOLINE -> {
                box(pose, buffers, Blocks.SLIME_BLOCK, 0, 0.22, 0, 2.3, 0.08, 2.3, light);
                for (int side : new int[] {-1, 1}) {
                    box(pose, buffers, Blocks.ORANGE_WOOL, side * 1.25, 0.22, 0, 0.22, 0.16, 2.72, light);
                    box(pose, buffers, Blocks.ORANGE_WOOL, 0, 0.22, side * 1.25, 2.28, 0.16, 0.22, light);
                    for (int end : new int[] {-1, 1}) box(pose, buffers, Blocks.IRON_BLOCK, side * 1.25, 0.08, end * 1.25, 0.12, 0.16, 0.12, light);
                }
            }
            case BONFIRE -> {
                for (int i = 0; i < 9; i++) {
                    double a = Math.PI * 2 * i / 9;
                    box(pose, buffers, i % 2 == 0 ? Blocks.COBBLESTONE : Blocks.ANDESITE, Math.cos(a) * 0.85, 0.11, Math.sin(a) * 0.85, 0.36, 0.24 + i % 3 * 0.05, 0.36, light);
                }
                pose.pushPose();
                pose.translate(-0.6, 0, -0.6);
                pose.scale(1.2f, 1.2f, 1.2f);
                Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Blocks.CAMPFIRE.defaultBlockState(), pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
            case GNOME -> {
                pose.mulPose(Axis.YP.rotationDegrees(gnome));
                box(pose, buffers, Blocks.SPRUCE_PLANKS, 0, 0.05, 0.03, 0.34, 0.1, 0.36, light);
                box(pose, buffers, Blocks.BLUE_WOOL, 0, 0.28, 0, 0.42, 0.38, 0.34, light);
                box(pose, buffers, Blocks.TERRACOTTA, 0, 0.58, 0, 0.36, 0.26, 0.32, light);
                box(pose, buffers, Blocks.WHITE_WOOL, 0, 0.42, 0.17, 0.34, 0.26, 0.1, light);
                box(pose, buffers, Blocks.TERRACOTTA, 0, 0.58, 0.19, 0.09, 0.09, 0.1, light);
                for (int side : new int[] {-1, 1}) box(pose, buffers, Blocks.BLACK_CONCRETE, side * 0.09, 0.65, 0.16, 0.05, 0.07, 0.02, light);
                box(pose, buffers, Blocks.RED_WOOL, 0, 0.78, 0, 0.42, 0.16, 0.38, light);
                box(pose, buffers, Blocks.RED_WOOL, 0, 0.93, 0, 0.28, 0.16, 0.26, light);
                box(pose, buffers, Blocks.RED_WOOL, 0, 1.08, 0, 0.14, 0.18, 0.13, light);
            }
            case FOSSIL -> {
                // Somebody very big was tidy here once. The skull looks to where you come in.
                pose.mulPose(Axis.YP.rotationDegrees(20));
                box(pose, buffers, Blocks.BONE_BLOCK, 0, 0.35, 0, 3, 0.2, 0.2, light);
                for (int i = 0; i < 4; i++) {
                    double high = 0.85 - Math.abs(i - 1.2) * 0.14;
                    for (int side : new int[] {-1, 1}) {
                        box(pose, buffers, Blocks.BONE_BLOCK, 0.9 - i * 0.55, high, side * 0.5, 0.14, 0.14, 0.75, light);
                        box(pose, buffers, Blocks.BONE_BLOCK, 0.9 - i * 0.55, high / 2, side * 0.86, 0.14, high, 0.14, light);
                    }
                    box(pose, buffers, Blocks.BONE_BLOCK, 0.9 - i * 0.55, high, 0, 0.16, 0.16, 0.4, light);
                }
                box(pose, buffers, Blocks.BONE_BLOCK, -1.95, 0.5, 0, 0.95, 0.66, 0.8, light);
                box(pose, buffers, Blocks.BONE_BLOCK, -2.35, 0.1, 0, 0.5, 0.2, 0.6, light);
                for (int side : new int[] {-1, 1}) box(pose, buffers, Blocks.BLACK_CONCRETE, -2.2, 0.62, side * 0.39, 0.2, 0.26, 0.06, light);
                for (int side : new int[] {-1, 1}) box(pose, buffers, Blocks.BLACK_CONCRETE, -2.42, 0.62, side * 0.2, 0.04, 0.26, 0.16, light);
            }
            case CRYSTALS -> {
                int[][] shards = {{0, 0, 0, 12}, {-5, 2, 18, 8}, {5, -1, -20, 9}, {1, 5, -8, 6}, {-2, -5, 10, 5}};
                for (int[] shard : shards) {
                    pose.pushPose();
                    pose.translate(shard[0] / 16.0, -0.1, shard[1] / 16.0);
                    pose.mulPose(Axis.ZP.rotationDegrees(shard[2]));
                    double high = shard[3] / 9.0;
                    box(pose, buffers, Blocks.AMETHYST_BLOCK, 0, high / 2, 0, 0.3, high, 0.3, LightTexture.pack(11, 15));
                    box(pose, buffers, Blocks.AMETHYST_BLOCK, 0, high + 0.06, 0, 0.16, 0.16, 0.16, LightTexture.FULL_BRIGHT);
                    pose.popPose();
                }
                box(pose, buffers, Blocks.CALCITE, 0, 0.05, 0, 1.1, 0.14, 0.9, light);
            }
            case PINWHEEL -> {
                box(pose, buffers, Blocks.STRIPPED_BIRCH_WOOD, 0, 0.9, 0, 0.1, 1.8, 0.1, light);
                // It faces the middle of the meadow.
                Vec3 to = HubRanch.MIDDLE.subtract(HubRanch.FINDS.get(find.ordinal()));
                pose.translate(0, 1.75, 0);
                pose.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(Math.atan2(to.x, to.z))));
                pose.translate(0, 0, 0.12);
                pose.mulPose(Axis.ZP.rotationDegrees(age * 5 + Mth.sin(age * 0.03f) * 60));
                Block[] vanes = {Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.WHITE_WOOL};
                for (Block vane : vanes) {
                    pose.mulPose(Axis.ZP.rotationDegrees(90));
                    box(pose, buffers, vane, 0.14, 0.4, 0, 0.34, 0.6, 0.04, light);
                    box(pose, buffers, vane, 0.06, 0.18, 0.02, 0.16, 0.3, 0.05, light);
                }
                box(pose, buffers, Blocks.GOLD_BLOCK, 0, 0, 0.04, 0.14, 0.14, 0.1, light);
            }
        }
    }

    private static void box(PoseStack pose, MultiBufferSource buffers, Block block, double x, double y, double z, double wide, double high, double deep, int light) {
        pose.pushPose();
        pose.translate(x, y, z);
        RanchToys.box(pose, buffers, block, wide, high, deep, light);
        pose.popPose();
    }
}
