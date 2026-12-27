package com.killclaude.rooms.sets;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.rooms.content.sets.firework.FireworkShed;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** Layouts of The Firework Shed: a new one, the same again, one by its number, or straight to either boss. */
@PlaygroundStation
public final class SetStation extends BasicStation {
    private static final RoomSet SET = FireworkShed.SET;
    /** The number the four digit buttons spell. */
    private static final int[] DIGITS = new int[4];

    public SetStation() {
        super("room_sets", "FIREWORK SHED", District.PLOTS, 25, Blocks.BAMBOO_PLANKS);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        out.add(StationButton.action("new", "New layout", "other rooms", player -> SetPlay.fresh(player.server, SET)));
        out.add(StationButton.action("again", "Same again", "from the door", player -> play(player, held(), false)));
        for (RoomSet.Room boss : SET.bosses()) {
            out.add(StationButton.action(boss.id(), "Boss " + (SET.bosses().indexOf(boss) + 1), boss.id().replace('_', ' '), player -> play(player, held().with(boss), true)));
        }
        out.add(StationButton.toggle("number", "Play number", () -> String.format("%04d", number()), player -> play(player, Layout.plan(SET, number(), null), false)));
        for (int i = 0; i < DIGITS.length; i++) {
            int at = i;
            out.add(StationButton.toggle("digit" + (i + 1), "Digit " + (i + 1), () -> "now " + DIGITS[at], player -> DIGITS[at] = (DIGITS[at] + 1) % 10));
        }
        return out;
    }

    private static int number() {
        int out = 0;
        for (int digit : DIGITS) out = out * 10 + digit;
        return out;
    }

    private static Layout.Plan held() {
        Layout.Plan plan = Layouts.held(SET);
        return plan != null ? plan : Layout.plan(SET, 0, null);
    }

    private static void play(ServerPlayer player, Layout.Plan plan, boolean toBoss) {
        SetPlay.play(player.server, SET, plan, toBoss);
    }
}
