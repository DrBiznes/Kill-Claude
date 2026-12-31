package com.killclaude.mixin.client;

import com.killclaude.KcIds;
import com.killclaude.client.WorldTimes;
import com.killclaude.world.hub.HubDay;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.LevelTimeAccess;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The run dimension stands still at one time. A world in it can have its own: sun, sky, haze and light all ask here ({@link WorldTimes}). The hub alone has
 * days and nights ({@link HubDay}).
 */
@Mixin(ClientLevel.class)
public abstract class WorldTimeMixin implements LevelTimeAccess {
    @Override
    public float getTimeOfDay(float partialTick) {
        ClientLevel level = (ClientLevel) (Object) this;
        if (level.dimension() == KcIds.HOMESTEAD || level.dimension() == KcIds.HOMESTEAD_BEFORE) return HubDay.sun(level.getGameTime() + partialTick);
        WorldTimes.Own own = WorldTimes.own(level);
        return own == null ? dimensionType().timeOfDay(dayTime()) : own.sun();
    }

    @ModifyReturnValue(method = "getSkyColor", at = @At("RETURN"))
    private Vec3 killclaude$sky(Vec3 color) {
        WorldTimes.Own own = WorldTimes.own((ClientLevel) (Object) this);
        return own == null ? color : color.multiply(own.sky());
    }
}
