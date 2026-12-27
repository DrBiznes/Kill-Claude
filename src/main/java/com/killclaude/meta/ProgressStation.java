package com.killclaude.meta;

import com.killclaude.layout.Wings;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** What a player keeps between runs, by hand (docs/dev/PROFILE.md). In the playground all of it is a copy, gone on leaving. */
@PlaygroundStation
public final class ProgressStation extends BasicStation {
    private static final String WORLD = "terraces";

    public ProgressStation() {
        super("progress", "YOUR PROGRESS", District.PLOTS, 60, Blocks.LIME_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                button("visit", "Visit", "The Terraces", player -> Worlds.visit(player.getUUID(), WORLD, UUID.randomUUID())),
                button("beat", "Beat", "The Terraces", player -> Worlds.beaten(player.getUUID(), WORLD)),
                button("hour", "Add an hour", "The Terraces", player -> Worlds.played(player.getUUID(), WORLD, 3600)),
                // The next one of the game's branches that isn't finished.
                button("branch", "Finish a branch", "the next one", player -> Wings.all().stream().map(Wings.Wing::id)
                        .filter(id -> !Profiles.get(player, Branches.PART).has(id)).findFirst().ifPresent(id -> Branches.finish(player.getUUID(), id))),
                button("clear", "Clear all", "only this copy", Profiles::clearCopy),
                button("show", "Show it", "in the chat", player -> {}));
    }

    private static StationButton button(String id, String label, String sub, Consumer<ServerPlayer> what) {
        return StationButton.action(id, label, sub, player -> {
            what.accept(player);
            player.sendSystemMessage(Component.literal(words(Profiles.get(player, Worlds.PART), Profiles.get(player, Branches.PART))));
        });
    }

    private static String words(Worlds worlds, Branches branches) {
        if (worlds.visited().isEmpty() && branches.finished().isEmpty()) return "Nothing yet. (A copy: your real progress is safe.)";
        StringBuilder out = new StringBuilder("A copy of your progress:");
        worlds.visited().forEach((id, w) -> out.append(String.format(Locale.ROOT, "%n%s: visited %d, beaten %d, played %d:%02d hours",
                id, w.visits(), w.beaten(), w.seconds() / 3600, w.seconds() / 60 % 60)));
        if (!branches.finished().isEmpty()) out.append(String.format("%nbranches: %s", String.join(", ", branches.finished())));
        return out.toString();
    }
}
