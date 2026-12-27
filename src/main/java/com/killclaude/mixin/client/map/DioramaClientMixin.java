package com.killclaude.mixin.client.map;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.diorama.DioramaClient;
import java.util.List;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Minimap only: its keys for the world map, waypoints and settings never reach the Controls screen. */
@Mixin(value = DioramaClient.class, remap = false)
public abstract class DioramaClientMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target = "Ljava/util/List;of([Ljava/lang/Object;)Ljava/util/List;"))
    private static List<KeyMapping> killclaude$noKeys(List<KeyMapping> keys) {
        return List.of();
    }
}
