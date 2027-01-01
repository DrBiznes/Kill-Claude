package com.killclaude.mixin.client;

import net.minecraft.client.renderer.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Somebody who has come apart into cubes has no shadow on the ground either (camera.client.Crossing). */
@Mixin(EntityRenderer.class)
public interface ShadowAccess {
    @Accessor("shadowRadius")
    float killclaude$shadow();

    @Accessor("shadowRadius")
    void killclaude$shadow(float radius);
}
