package com.killclaude.mixin.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The key that "Reset" in the controls screen gives back, for {@link com.killclaude.client.FirstOptions}. */
@Mixin(KeyMapping.class)
public interface KeyDefaultAccess {
    @Mutable
    @Accessor("defaultKey")
    void killclaude$setDefaultKey(InputConstants.Key key);
}
