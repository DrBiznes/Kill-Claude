package com.killclaude.mixin.client;

import com.killclaude.combat.melee.client.StasisClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** What is held in time doesn't move between two ticks either, and what is slowed takes two ticks for one. */
@Mixin(LevelRenderer.class)
public abstract class StasisRenderMixin {
    @ModifyVariable(method = "renderEntity", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float killclaude$still(float partial, Entity entity, double x, double y, double z, float same, PoseStack pose, MultiBufferSource buffers) {
        return StasisClient.partial(entity, partial);
    }
}
