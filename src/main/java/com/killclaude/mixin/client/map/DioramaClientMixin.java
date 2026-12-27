package com.killclaude.mixin.client.map;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.diorama.DioramaClient;
import java.util.List;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Of its keys only the one that opens the map reaches the Controls screen, and that opens ours. */
@Mixin(value = DioramaClient.class, remap = false)
public abstract class DioramaClientMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target = "Ljava/util/List;of([Ljava/lang/Object;)Ljava/util/List;"))
    private static List<KeyMapping> killclaude$noKeys(List<KeyMapping> keys) {
        return List.of(DioramaClient.OPEN_MAP);
    }
}
