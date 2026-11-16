package com.killclaude;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/** Common entry point. Registries and event wiring for each module are hooked in from here. */
@Mod(KillClaude.MODID)
public final class KillClaude {
    public static final String MODID = "killclaude";
    public static final Logger LOGGER = LogUtils.getLogger();

    public KillClaude(IEventBus modBus, ModContainer container) {
        LOGGER.info("Kill Claude loaded");
    }
}
