package com.killclaude.mixin.client;

import net.neoforged.fml.earlydisplay.DisplayWindow;
import net.neoforged.fml.loading.progress.ProgressMeter;
import net.neoforged.neoforge.client.loading.NeoForgeLoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** NeoForge's first window and its bar, which {@code client/loading/Startup} closes in NeoForge's place. */
@Mixin(value = NeoForgeLoadingOverlay.class, remap = false)
public interface NeoForgeOverlayAccess {
    @Accessor("displayWindow")
    DisplayWindow killclaude$window();

    @Accessor("progressMeter")
    ProgressMeter killclaude$meter();
}
