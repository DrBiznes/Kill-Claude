package com.killclaude.rooms.sets;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.rooms.content.sets.firework.FireworkShed;
import com.killclaude.rooms.content.sets.sand.SandWorks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Layouts of a set: a new one, the same again, one by its number, or straight to a boss. */
abstract class SetStation extends BasicStation {
    private final RoomSet set;
    /** The number the four digit buttons spell. */
    private final int[] digits = new int[4];

    SetStation(RoomSet set, String id, String label, int order, Block block) {
        super(id, label, District.WORLDS, order, block);
        this.set = set;
    }

    @PlaygroundStation
    public static final class Shed extends SetStation {
        public Shed() {
            super(FireworkShed.SET, "room_sets", "FIREWORK SHED", 13, Blocks.BAMBOO_PLANKS);
        }
    }

    @PlaygroundStation
    public static final class Sand extends SetStation {
        public Sand() {
            super(SandWorks.SET, "sand_works", "SAND WORKS", 23, Blocks.ACACIA_PLANKS);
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
