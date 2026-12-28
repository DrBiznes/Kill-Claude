package com.killclaude.mixin;

import java.util.List;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.TestFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The tests a game-test server is about to run, for {@link com.killclaude.dev.GameTestLog}. */
@Mixin(GameTestServer.class)
public interface GameTestServerAccess {
    @Accessor("testFunctions")
    List<TestFunction> killclaude$tests();
}
