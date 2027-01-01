package com.killclaude.playground.stations;

import com.killclaude.layout.FinalBoss;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.Station;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.WeatherSwitch;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.run.RunManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * One world of a run, as a whole: play it, its last boss, and the way on into the next. A new world has one by itself
 * ({@link #missing}); it only needs a class of these, marked {@code @PlaygroundStation}, for buttons of its own. Its branches need none, see {@link BranchBoards}.
 */
public class WorldStation extends BasicStation {
    private final Layer layer;

    protected WorldStation(Layer layer, Block colour) {
        super(layer.id(), layer.title().getString().toUpperCase(Locale.ROOT), District.WORLDS, order(layer), colour);
        this.layer = layer;
    }

    /** Ten apart, so that what belongs to one world alone stands right after it. */
    public static int order(Layer layer) {
        return 10 + 10 * Layers.ALL.indexOf(layer);
    }

    /** Plain pages for the worlds that have no class of their own among these. */
    public static List<Station> missing(List<Station> found) {
        return Layers.ALL.stream().filter(layer -> found.stream().noneMatch(s -> s instanceof WorldStation world && world.layer == layer)).<Station>map(layer -> new WorldStation(layer, Blocks.GRASS_BLOCK)).toList();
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
                StationButton.command("locals", "Play it", "at the locals", "killclaude run trial locals " + map),
                StationButton.command("monument", "Its monument", "with three wools", "killclaude run trial monument " + map)));
        for (FinalBoss boss : layer.finals()) out.add(lastBoss(boss));
        for (String next : Layers.after(layer.id())) {
            // The ending's stages have no name of their own for a sign.
            String title = Layers.ALL.stream().anyMatch(l -> l.id().equals(next)) ? Layers.get(next).title().getString() : "the way home";
            out.add(StationButton.command("on_" + next, "On to " + title, "as if won", "killclaude run won " + layer.id() + " " + next));
        }
        if (Ingredient.of(map) != null) out.add(place("grove", "Its wild grove", "a run beside it"));
        out.add(WeatherSwitch.button());
        out.addAll(more());
        return out;
    }

    /** Buttons only this world has. */
    protected List<StationButton> more() {
        return List.of();
    }

    /** A run that starts at one of the land's own places: an arrival of that name (Run.PLACE). */
    protected final StationButton place(String id, String label, String sub) {
        return place(id, id, label, sub);
    }

    /** @param where the arrival, and with "+1" after it the first wool is placed there before their eyes */
    protected final StationButton place(String id, String where, String label, String sub) {
        return StationButton.action(id, label, sub, player -> {
            Component problem = RunManager.start(player.server, player.server.getPlayerList().getPlayers(), layer.maps().getFirst(), null, null, "place/" + where);
            if (problem != null) player.displayClientMessage(problem, true);
        });
    }

    static StationButton lastBoss(FinalBoss boss) {
        return StationButton.command("final_" + boss.id(), BranchBoards.boss(boss.entity()), "ring the bell", "killclaude run final " + boss.id());
    }
}
