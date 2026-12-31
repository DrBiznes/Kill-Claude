package com.killclaude.subagent;

import com.killclaude.meta.Profiles;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.world.hub.OddPlaces;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** The ranch with as many Subagents as you like, on the playground's copy of your progress. The green button at the landing leads back. */
@PlaygroundStation
public final class RanchStation extends BasicStation {
    public RanchStation() {
        super("ranch", "THE RANCH", District.HUB, 26, Blocks.HAY_BLOCK);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("new", "Nobody yet", "a new player", player -> go(player, 0, false)),
                StationButton.action("few", "Three", "of them", player -> go(player, 3, false)),
                StationButton.action("many", "Twenty", "and all paints", player -> go(player, 20, true)),
                StationButton.action("bundles", "Three bundles", "to unpack", player -> {
                    fill(player, 0, false);
                    for (int i = 0; i < 3; i++) {
                        Herd.find(player.getUUID(), player.getRandom().nextLong(), "terraces", null);
                    }
                    OddPlaces.visit(player, "ranch", true);
                }),
                StationButton.action("errands", "Back home", "from errands", player -> {
                    fill(player, 8, false);
                    Herd.errandsOfEachKind(player.getUUID(), player.getRandom().nextLong());
                    OddPlaces.visit(player, "ranch", true);
                }),
                StationButton.action("everything", "Everything", "dressed, with tricks", player -> {
                    fill(player, 20, true);
                    Herd.everything(player.getUUID());
                    Herd.dressAll(player.getUUID());
                    Herd.seasoned(player.getUUID());
                    OddPlaces.visit(player, "ranch", true);
                }),
                StationButton.action("lesson", "First visit", "Claude explains", player -> {
                    fill(player, 3, false);
                    RanchBook.again(player);
                    OddPlaces.visit(player, "ranch", true);
                }),
                StationButton.action("tailor", "Scraps", "for the tailor", player -> {
                    fill(player, 3, false);
                    Profiles.change(player, Gear.PART, gear -> Gear.NONE);
                    for (GearSet set : GearSet.values()) Carving.give(player.getUUID(), set, 11, 1);
                    OddPlaces.visit(player, "ranch", true);
                }),
                StationButton.action("before", "The first hub", "twenty", player -> {
                    fill(player, 20, true);
                    OddPlaces.visit(player, "ranch", false);
                }));
    }

    private static void go(ServerPlayer player, int count, boolean paints) {
        fill(player, count, paints);
        OddPlaces.visit(player, "ranch", true);
    }

    /** Each kind in turn, each time in another skin. */
    private static void fill(ServerPlayer player, int count, boolean paints) {
        Subagents.sendHome(player);
        Profiles.change(player, Herd.PART, old -> Herd.NONE);
        for (int i = 0; i < count; i++) {
            int kinds = SubagentKind.values().length;
            // The nine they are found in, spread over the kinds.
            Herd.give(player.getUUID(), SubagentKind.byNumber(i), SubagentSkin.byNumber((i * 2 + i / kinds) % SubagentSkin.GOLD.ordinal()));
        }
        if (paints) Ranch.PAINTS.forEach(paint -> Herd.givePaint(player.getUUID(), paint));
    }
}
