package com.killclaude.client.dev;

import com.killclaude.KillClaude;
import com.killclaude.world.Playground;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Playground dev mode on the client ({@code gradlew runPlayground}): the first time the title screen
 * shows, open the playground world, creating it if it does not exist. Quitting to the title afterwards
 * leaves the normal menu alone.
 */
public final class PlaygroundAutoJoin {
    private PlaygroundAutoJoin() {}

    private static boolean done;

    public static void init() {
        if (!Playground.DEV_MODE) return;
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post event) -> {
            if (done || !(event.getScreen() instanceof TitleScreen)) return;
            done = true;
            // Not from inside screen init: opening a world swaps the screen.
            Minecraft.getInstance().tell(PlaygroundAutoJoin::open);
        });
    }

    private static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) return;
        if (mc.getLevelSource().levelExists(Playground.WORLD_ID)) {
            KillClaude.LOGGER.info("Opening playground world '{}'", Playground.WORLD_ID);
            mc.createWorldOpenFlows().openWorld(Playground.WORLD_ID, () -> mc.setScreen(new TitleScreen()));
            return;
        }
        KillClaude.LOGGER.info("Creating playground world '{}'", Playground.WORLD_ID);
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        rules.getRule(GameRules.RULE_KEEPINVENTORY).set(true, null);
        // Creative with cheats on: the world is disposable. The overworld is a plain superflat nobody visits.
        LevelSettings settings = new LevelSettings("Kill Claude Playground", GameType.CREATIVE, false, Difficulty.NORMAL, true, rules,
                WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(Playground.WORLD_ID, settings, new WorldOptions(0L, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                mc.screen);
    }
}
