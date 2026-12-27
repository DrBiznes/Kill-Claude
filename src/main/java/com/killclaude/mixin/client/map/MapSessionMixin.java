package com.killclaude.mixin.client.map;

import com.killclaude.client.map.Minimap;
import dev.diorama.MapSession;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Our levels say whether the map looks inside (HUD_AND_UI §3). Diorama would go by the light, and our roofs are glass. */
@Mixin(value = MapSession.class, remap = false)
public abstract class MapSessionMixin {
    @Shadow
    private boolean underground;

    @Inject(method = "updateUnderground", at = @At("HEAD"), cancellable = true)
    private void killclaude$levelDecides(Entity viewer, CallbackInfo ci) {
        underground = Minimap.inside();
        ci.cancel();
    }
}
