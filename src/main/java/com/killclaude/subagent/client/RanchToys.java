package com.killclaude.subagent.client;

import com.killclaude.physics.toys.ToysModule;
import com.killclaude.ranch.life.Ball;
import com.killclaude.ranch.life.Barrel;
import com.killclaude.ranch.life.Seesaw;
import com.killclaude.ranch.life.Toy;
import com.killclaude.rooms.content.hub.HubRanch;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/** Draws the ball, the seesaw and the barrel of the ranch, out of blocks. */
final class RanchToys extends EntityRenderer<Toy> {
    /** How each ball has rolled: only its way comes from the server. */
    private static final Map<Toy, Roll> ROLLS = new WeakHashMap<>();

    private static final class Roll {
        private Vec3 at;
        private final Quaternionf turn = new Quaternionf();
    }

    RanchToys(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Toy toy) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    /** Where whoever holds it has it in this frame, and not at the last tick. */
    @Override
    public Vec3 getRenderOffset(Toy toy, float part) {
        Vec3 at = carried(toy, part);
        return at == null ? super.getRenderOffset(toy, part) : at.subtract(toy.getPosition(part));
    }

    /** The same for a pet that sits in it. Null for a toy that nobody carries. */
    static @Nullable Vec3 carried(Toy toy, float part) {
        Minecraft game = Minecraft.getInstance();
        return toy.carried(part, toy.holder() == game.getCameraEntity() && game.options.getCameraType().isFirstPerson());
    }

    @Override
    public void render(Toy toy, float yaw, float part, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        switch (toy.kind()) {
            case BALL -> ball(toy, part, pose, buffers, light);
            case SEESAW -> seesaw(toy, part, pose, buffers, light);
            case BARREL -> barrel(toy, part, pose, buffers, light);
            case HAND, SEAT, RIDE -> {}
        }
        pose.popPose();
    }

    private static void ball(Toy toy, float part, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 held = carried(toy, part), now = held == null ? toy.getPosition(part) : held;
        Roll roll = ROLLS.computeIfAbsent(toy, t -> new Roll());
        Vec3 went = roll.at == null ? Vec3.ZERO : now.subtract(roll.at).multiply(1, 0, 1);
        roll.at = now;
        double far = went.length();
        if (held == null && far > 1.0e-4 && far < 2) roll.turn.premul(new Quaternionf().rotateAxis((float) (far / Ball.SIZE), (float) (went.z / far), 0, (float) (-went.x / far)));
        pose.mulPose(roll.turn);
        // As round as blocks get.
        double l = Ball.SIZE * 2, m = l * 0.72, s = l * 0.44;
        box(pose, buffers, Blocks.ORANGE_WOOL, l, s, s, light);
        box(pose, buffers, Blocks.WHITE_WOOL, s, l, s, light);
        box(pose, buffers, Blocks.ORANGE_WOOL, s, s, l, light);
        box(pose, buffers, Blocks.WHITE_WOOL, l * 0.9, m * 0.9, m * 0.9, light);
        box(pose, buffers, Blocks.ORANGE_WOOL, m * 0.9, l * 0.9, m * 0.9, light);
        box(pose, buffers, Blocks.WHITE_WOOL, m * 0.9, m * 0.9, l * 0.9, light);
    }

    private static void seesaw(Toy toy, float part, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.translate(0, Seesaw.AXLE, 0);
        pose.mulPose(Axis.ZP.rotation(-toy.drawn(part)));
        box(pose, buffers, Blocks.OAK_PLANKS, HubRanch.SEESAW_HALF * 2, 0.12, 0.8, light);
        for (int side : new int[] {-1, 1}) {
            pose.pushPose();
            pose.translate(side * (HubRanch.SEESAW_HALF - 0.8), 0.16, 0);
            box(pose, buffers, side < 0 ? Blocks.RED_TERRACOTTA : Blocks.YELLOW_TERRACOTTA, 0.1, 0.24, 0.8, light);
            pose.popPose();
        }
    }

    private static void barrel(Toy toy, float part, PoseStack pose, MultiBufferSource buffers, int light) {
        float along = toy.drawn(part);
        pose.translate(0, Barrel.SIZE, along);
        pose.mulPose(Axis.XP.rotation((float) (along / Barrel.SIZE)));
        pose.translate(-0.5, -0.5, -0.5);
        block(pose, buffers, ToysModule.BARREL.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), light);
    }

    /** A block squeezed to this size, round the middle. */
    static void box(PoseStack pose, MultiBufferSource buffers, Block block, double x, double y, double z, int light) {
        pose.pushPose();
        pose.scale((float) x, (float) y, (float) z);
        pose.translate(-0.5, -0.5, -0.5);
        block(pose, buffers, block.defaultBlockState(), light);
        pose.popPose();
    }

    private static void block(PoseStack pose, MultiBufferSource buffers, BlockState state, int light) {
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
    }
}
