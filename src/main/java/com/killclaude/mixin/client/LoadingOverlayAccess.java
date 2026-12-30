package com.killclaude.mixin.client;

import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What our own screen ({@code client/loading/Startup}) takes over from Mojang's red one: what is loading, and whom to tell when it has. */
@Mixin(LoadingOverlay.class)
public interface LoadingOverlayAccess {
    @Accessor("reload")
    ReloadInstance killclaude$reload();

    @Accessor("onFinish")
    Consumer<Optional<Throwable>> killclaude$onFinish();
}
