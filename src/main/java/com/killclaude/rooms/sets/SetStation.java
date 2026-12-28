package com.killclaude.rooms.sets;

import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Station;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.Stations;
import com.killclaude.playground.stations.WorldStation;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;

/** Layouts of a set: a new one, the same again, one by its number, or straight to a boss. */
final class SetStation extends BasicStation {
    private final RoomSet set;
    /** The number the four digit buttons spell. */
    private final int[] digits = new int[4];

    private SetStation(RoomSet set) {
        super(set.id(), Wings.get(set.id()).title().getString().toUpperCase(Locale.ROOT).replaceFirst("^THE ", ""), District.WORLDS, after(Wings.get(set.id())), Wings.get(set.id()).wool());
        this.set = set;
    }

    /** Right after its world, or after all of them while no world deals it yet. */
    private static int after(Wings.Wing wing) {
        return Layers.ALL.stream().filter(layer -> layer.branches().contains(wing)).findFirst().map(layer -> WorldStation.order(layer) + 3).orElse(60);
    }

    /** A page for every one of {@link Layouts#SETS}. */
    @PlaygroundStation
    public static final class All implements Stations.Many {
        @Override
        public List<? extends Station> stations() {
            return Layouts.SETS.stream().map(SetStation::new).toList();
        }
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        out.add(StationButton.action("new", "New layout", "other rooms", player -> SetPlay.fresh(player.server, set)));
        out.add(StationButton.action("again", "Same again", "from the door", player -> play(player, held(), false)));
        for (RoomSet.Room boss : set.bosses()) {
            out.add(StationButton.action(boss.id(), "Boss " + (set.bosses().indexOf(boss) + 1), boss.id().replace('_', ' '), player -> play(player, held().with(boss), true)));
        }
        out.add(StationButton.toggle("number", "Play number", () -> String.format("%04d", number()), player -> play(player, Layout.plan(set, number(), null), false)));
        for (int i = 0; i < digits.length; i++) {
            int at = i;
            out.add(StationButton.toggle("digit" + (i + 1), "Digit " + (i + 1), () -> "now " + digits[at], player -> digits[at] = (digits[at] + 1) % 10));
        }
        return out;
    }

    private int number() {
        int out = 0;
        for (int digit : digits) out = out * 10 + digit;
        return out;
    }

    private Layout.Plan held() {
        Layout.Plan plan = Layouts.held(set);
        return plan != null ? plan : Layout.plan(set, 0, null);
    }

    private void play(ServerPlayer player, Layout.Plan plan, boolean toBoss) {
        SetPlay.play(player.server, set, plan, toBoss);
    }
}
