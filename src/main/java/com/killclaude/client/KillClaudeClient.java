package com.killclaude.client;

import com.killclaude.KillClaude;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/** Client-only entry point. Never loaded on a dedicated server. */
@Mod(value = KillClaude.MODID, dist = Dist.CLIENT)
public final class KillClaudeClient {
    public KillClaudeClient(IEventBus modBus, ModContainer container) {
        KillClaude.LOGGER.info("Kill Claude client loaded");
    }
}
