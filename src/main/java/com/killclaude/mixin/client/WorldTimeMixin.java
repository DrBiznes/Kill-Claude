package com.killclaude.mixin.client;

import com.killclaude.client.WorldTimes;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.LevelTimeAccess;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The run dimension stands still at one time. A world in it can have its own: sun, sky, haze and light all ask here ({@link WorldTimes}). */
@Mixin(ClientLevel.class)
public abstract class WorldTimeMixin implements LevelTimeAccess {
    @Override
    public float getTimeOfDay(float partialTick) {
        WorldTimes.Own own = WorldTimes.own((ClientLevel) (Object) this);
        return own == null ? dimensionType().timeOfDay(dayTime()) : own.sun();
    }

    @ModifyReturnValue(method = "getSkyColor", at = @At("RETURN"))
    private Vec3 killclaude$sky(Vec3 color) {
        WorldTimes.Own own = WorldTimes.own((ClientLevel) (Object) this);
        return own == null ? color : color.multiply(own.sky());
    }
}
