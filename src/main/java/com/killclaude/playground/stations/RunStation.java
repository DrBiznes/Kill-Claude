package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.run.RunModifier;
import com.killclaude.run.Temperature;
import com.killclaude.run.kits.Loadouts;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** The game itself (docs/FIRST_PLAYABLE.md). */
@PlaygroundStation
public final class RunStation extends BasicStation {
    public RunStation() {
        super("run", "PLAY A RUN", District.PLAZA, 10, Blocks.WHITE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.command("start", "Start", "a whole run", "killclaude run start"),
                StationButton.action("class", "Your class", "the next one", RunStation::nextClass),
                StationButton.command("continue", "Go on", "where you left", "killclaude run continue"),
                StationButton.command("terraces", "The Terraces", "the new map", "killclaude run start terraces"),
                StationButton.command("again", "Again", "same seed", "killclaude run again"),
                StationButton.command("wool", "Wool show", "take 1, place 3", "killclaude run trial wool terraces"),
                StationButton.toggle("temperature", "Temperature", RunStation::temperature, RunStation::turn),
                StationButton.toggle("greed", "Greed", RunStation::greed, RunStation::switchGreed),
                StationButton.command("loot", "Loot run", "400 Tokens", "killclaude run trial loot terraces"),
                StationButton.command("finale", "Finale run", "ring the bell", "killclaude run trial finale terraces"));
    }

    /** A run has no place to pick a class, so the board has one. */
    private static void nextClass(ServerPlayer player) {
        StartingSet[] all = StartingSet.values();
        StartingSet next = all[(Loadouts.get(player).ordinal() + 1) % all.length];
        Loadouts.choose(player, next);
        player.sendSystemMessage(Component.translatable("killclaude.run.set", next.displayName()));
    }

    private static String greed() {
        var server = ServerLifecycleHooks.getCurrentServer();
        return server != null && RunModifier.next(server).contains(RunModifier.GREED) ? "ON" : "OFF";
    }

    /** The Greed modifier (docs/MODIFIERS.md). It counts from the next run. */
    private static void switchGreed(ServerPlayer player) {
        boolean on = RunModifier.toggle(player.server, RunModifier.GREED);
        player.sendSystemMessage(Component.translatable(on ? "killclaude.run_modifier.is_on" : "killclaude.run_modifier.is_off", RunModifier.GREED.displayName()));
        if (on) player.sendSystemMessage(RunModifier.GREED.describe());
    }

    private static String temperature() {
        var server = ServerLifecycleHooks.getCurrentServer();
        Temperature now = server == null ? Temperature.WARM : Temperature.next(server);
        return now.degrees + " " + now.displayName().getString();
    }

    /** The next level up, and round again. It counts from the next run. */
    private static void turn(ServerPlayer player) {
        Temperature[] all = Temperature.values();
        Temperature next = all[(Temperature.next(player.server).ordinal() + 1) % all.length];
        Temperature.choose(player.server, next);
        player.sendSystemMessage(next.line());
        player.sendSystemMessage(next.describe());
    }
}
