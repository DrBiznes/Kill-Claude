package com.killclaude.mixin.client;

import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What our own screen ({@code client/loading/Loading}) takes over from Minecraft's "Loading terrain": how it knows the land is there. */
@Mixin(ReceivingLevelScreen.class)
public interface ReceivingLevelAccess {
    @Accessor("levelReceived")
    BooleanSupplier killclaude$received();

    @Accessor("reason")
    ReceivingLevelScreen.Reason killclaude$reason();
}
