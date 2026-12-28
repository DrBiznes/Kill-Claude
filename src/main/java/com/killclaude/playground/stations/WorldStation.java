package com.killclaude.playground.stations;

import com.killclaude.layout.FinalBoss;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.StationButton;
import com.killclaude.run.RunManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;

/**
 * One world of a run, as a whole: play it, its last boss, and the way on into the next. A new world makes a class of these and
 * marks it {@code @PlaygroundStation}. Its branches need none, see {@link BranchBoards}.
 */
public abstract class WorldStation extends BasicStation {
    private final Layer layer;

    /** @param order tens, one for each world: what belongs to this one alone stands right after it */
    protected WorldStation(Layer layer, int order, Block colour) {
        super(layer.id(), layer.title().getString().toUpperCase(Locale.ROOT), District.WORLDS, order, colour);
        this.layer = layer;
    }

    public Layer layer() {
        return layer;
    }

    @Override
    public final List<StationButton> buttons() {
        String map = layer.maps().getFirst();
        List<StationButton> out = new ArrayList<>(List.of(
                StationButton.command("run", "Play it", "only this layer", "killclaude run start " + map),
                StationButton.command("loot", "Play it", "with 400 Tokens", "killclaude run trial loot " + map),
                StationButton.command("moves", "Play it", "with every move", "killclaude run trial moves " + map),
                StationButton.command("shop", "Play it", "in the shop", "killclaude run trial shop " + map),
                StationButton.command("locals", "Play it", "at the locals", "killclaude run trial locals " + map)));
        for (FinalBoss boss : layer.finals()) out.add(lastBoss(boss));
        for (String next : Layers.after(layer.id())) {
            // The ending's stages have no name of their own for a sign.
            String title = Layers.ALL.stream().anyMatch(l -> l.id().equals(next)) ? Layers.get(next).title().getString() : "the way home";
            out.add(StationButton.command("on_" + next, "On to " + title, "as if won", "killclaude run won " + layer.id() + " " + next));
        }
        out.addAll(more());
        return out;
    }

    /** Buttons only this world has. */
    protected List<StationButton> more() {
        return List.of();
    }

    /** A run that starts at one of the land's own places: an arrival of that name (Run.PLACE). */
    protected final StationButton place(String id, String label, String sub) {
        return StationButton.action(id, label, sub, player -> {
            Component problem = RunManager.start(player.server, player.server.getPlayerList().getPlayers(), layer.maps().getFirst(), null, null, "place/" + id);
            if (problem != null) player.displayClientMessage(problem, true);
        });
    }

    static StationButton lastBoss(FinalBoss boss) {
        return StationButton.command("final_" + boss.id(), BranchBoards.boss(boss.entity()), "ring the bell", "killclaude run final " + boss.id());
    }
}
