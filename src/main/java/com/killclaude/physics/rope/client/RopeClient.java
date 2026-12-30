package com.killclaude.physics.rope.client;

import com.killclaude.physics.rope.RopeBlockEntity;
import com.killclaude.physics.rope.RopeEntity;
import com.killclaude.physics.rope.RopeModule;
import com.killclaude.physics.rope.RopeSway;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client side of the ropes: both kinds are drawn by {@link RopeDrawer}. */
public final class RopeClient {
    private RopeClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(RopeModule.BLOCK_ENTITY.get(), context -> new BuiltIn());
            event.registerEntityRenderer(RopeModule.ENTITY.get(), Tied::new);
        });
    }

    private static final class BuiltIn implements BlockEntityRenderer<RopeBlockEntity> {
        @Override
        public void render(RopeBlockEntity rope, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            RopeSway sway = rope.sway();
            if (sway != null && rope.getLevel() != null) RopeDrawer.draw(rope.getLevel(), sway, Vec3.atLowerCornerOf(rope.getBlockPos()), partial, pose, buffers, false, false);
        }

        @Override
        public AABB getRenderBoundingBox(RopeBlockEntity rope) {
            RopeSway sway = rope.sway();
            return sway == null ? new AABB(rope.getBlockPos()) : sway.bounds();
        }

        /** Its block can be out of sight while most of it is not. */
        @Override
        public boolean shouldRenderOffScreen(RopeBlockEntity rope) {
            return true;
        }

        @Override
        public int getViewDistance() {
            return 160;
        }
    }

    private static final class Tied extends EntityRenderer<RopeEntity> {
        Tied(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(RopeEntity rope, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            RopeSway sway = rope.hang(partial);
            if (sway == null) return;
            Vec3 at = new Vec3(Mth.lerp(partial, rope.xOld, rope.getX()), Mth.lerp(partial, rope.yOld, rope.getY()), Mth.lerp(partial, rope.zOld, rope.getZ()));
            RopeDrawer.draw(rope.level(), sway, at, partial, pose, buffers, rope.onBody(true), rope.onBody(false));
        }

        @Override
        public ResourceLocation getTextureLocation(RopeEntity rope) {
            return TextureAtlas.LOCATION_BLOCKS;
        }
    }
}
