package com.killclaude.motion.client.emf;

import com.killclaude.KillClaude;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import traben.entity_texture_features.ETF;
import traben.entity_texture_features.config.ETFConfig;

/**
 * Lets a player's own skin keep the pixels that are see-through (docs/MOTION.md §4a). Just Expressions reads a face from corners of
 * the skin that Minecraft fills in black, and Entity Texture Features only leaves them alone when its setting says "all skins".
 * Set at every start, like the packs that are always on.
 */
public final class EtfSkins {
    private EtfSkins() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            try {
                ETFConfig config = ETF.config().getConfig();
                if (config.skinTransparencyMode == ETFConfig.SkinTransparencyMode.ALL) return;
                config.skinTransparencyMode = ETFConfig.SkinTransparencyMode.ALL;
                ETF.config().saveToFile();
                KillClaude.LOGGER.info("Entity Texture Features: see-through pixels are kept in all skins");
            } catch (Throwable e) {
                KillClaude.LOGGER.error("Entity Texture Features took no setting: a player's own skin may have black eyes", e);
            }
        }));
    }
}
