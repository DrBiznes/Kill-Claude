package com.killclaude.mixin;

import java.util.Queue;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stops the game from freezing at "Saving world" when you quit (docs/TECH_ARCHITECTURE.md §4).
 *
 * <p>A chunk that cannot be unloaded yet, because it is still being generated, puts itself back in the unload queue.
 * While a server stops, vanilla empties that queue without a time limit, so it takes the same chunk out forever and never
 * gets to the work the chunk is waiting for. Here one pass handles each waiting chunk once; the rest is for the next pass.
 */
@Mixin(ChunkMap.class)
public abstract class UnloadQueueMixin {
    @Shadow
    @Final
    private Queue<Runnable> unloadQueue;

    @Unique
    private int killclaude$left;

    @Inject(method = "processUnloads", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(II)I"))
    private void killclaude$countWaiting(BooleanSupplier hasMoreTime, CallbackInfo ci) {
        killclaude$left = unloadQueue.size();
    }

    @Redirect(method = "processUnloads", at = @At(value = "INVOKE", target = "Ljava/util/Queue;poll()Ljava/lang/Object;"))
    private Object killclaude$onePass(Queue<Runnable> queue) {
        if (killclaude$left-- > 0) return queue.poll();
        return null;
    }
}
