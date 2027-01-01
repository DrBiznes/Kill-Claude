package com.killclaude.subagent;

import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.Materials;
import com.killclaude.ranch.RanchTuning;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.world.hub.OddPlaces;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The ranch with as many Subagents and as much to build with as you like, on the playground's copy of your progress. The green button at the
 * landing leads back.
 */
@PlaygroundStation
public final class RanchStation extends BasicStation {
    private static final List<Supplier<List<StationButton>>> MORE = new CopyOnWriteArrayList<>();
    /** Which outfit's world the next won branch and boss are of. */
    private static int next;

    public RanchStation() {
        super("ranch", "THE RANCH", District.HUB, 26, Blocks.HAY_BLOCK);
    }

    /** For a side of the ranch with something of its own to try: call it in its module's {@code init}. */
    public static void more(Supplier<List<StationButton>> buttons) {
        MORE.add(buttons);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> all = new ArrayList<>(List.of(
                StationButton.action("new", "A new player", "no pet, nothing learned", player -> {
                    fresh(player);
                    go(player, 0, false);
                }),
                StationButton.action("step_quests", "Step: quests", "first visit, no pet yet", player -> {
                    fresh(player);
                    fill(player, 0, false);
                    RanchBook.upTo(player, RanchBook.Step.QUESTS);
                    beside(player);
                }),
                StationButton.action("lesson", "The first visit", "Claude explains, 3 pets", player -> {
                    fill(player, 3, false);
                    RanchBook.again(player);
                    OddPlaces.visit(player, "ranch", true);
                }),
                StationButton.action("many", "Twenty pets", "and all three paints", player -> go(player, 20, true)),
                StationButton.action("bundles", "Three new pets", "in bundles, to unpack", player -> {
                    fill(player, 0, false);
                    for (int i = 0; i < 3; i++) Herd.find(player.getUUID(), player.getRandom().nextLong(), "terraces", null);
                    OddPlaces.visit(player, "ranch", true);
                }),
                StationButton.action("everything", "Everything there is", "pets, clothes, tricks", player -> {
                    fill(player, 20, true);
                    Herd.allClothes(player.getUUID());
                    for (GearSet set : GearSet.values()) for (Clothes piece : set.pieces()) Profiles.change(player, Gear.PART, gear -> gear.given(piece, ClothesTier.GRAND));
                    Herd.dressAll(player.getUUID());
                    Herd.seasoned(player.getUUID());
                    OddPlaces.visit(player, "ranch", true);
                }),
                StationButton.action("some", "Some to build with", "+3 timber, +3 cloth each", player -> {
                    stock(player, 3, 3, 0, 1);
                    tell(player, "You have " + Profiles.get(player, Built.PART).timber() + " timber now. The book's Ranch page shows the rest.");
                }),
                StationButton.action("rich", "Rich in everything", "timber, cloth, crests", player -> {
                    stock(player, 60, 30, 9, 20);
                    tell(player, "Rich. The book's Ranch page shows all of it.");
                }),
                StationButton.action("wild", "Wild finds", "every grove's, for all", player -> {
                    for (GearSet set : GearSet.values()) Profiles.change(player, Gear.PART, gear -> gear.plusFinds(set, 20));
                    for (Ingredient one : Ingredient.values()) if (one.wild()) Profiles.change(player, Pantry.PART, pantry -> pantry.plus(one, 12));
                    tell(player, "Every grove has given. The Ranch page, the sewing machine and the stove show it.");
                }),
                StationButton.action("trip", "A run passes", "for the pets at home", player -> {
                    if (Profiles.get(player, Herd.PART).all().size() < 2) fill(player, 3, false);
                    Materials.expeditions(player.server, UUID.randomUUID(), Set.of(player.getUUID()));
                    tell(player, "Those at home have been out for one run. Timber: " + Profiles.get(player, Built.PART).timber());
                }),
                StationButton.action("bosses", "Every world beaten", "opens levels 2 and 3", player -> {
                    for (GearSet set : GearSet.values()) Worlds.beaten(player.getUUID(), set.world());
                    tell(player, "Layer bosses you have beaten: " + Built.bosses(Profiles.get(player, Worlds.PART)));
                }),
                StationButton.action("no_bosses", "No world beaten", "levels 2 and 3 are shut", player -> {
                    Profiles.change(player, Worlds.PART, old -> Worlds.NONE);
                    tell(player, "Layer bosses you have beaten: 0");
                }),
                StationButton.action("pay_branch", "Win a branch", "what it pays, in chat", player -> pay(player, "wool.test", RanchTuning.WOOL)),
                StationButton.action("pay_boss", "Beat a world's boss", "what it pays, in chat", player -> pay(player, "boss", RanchTuning.BOSS)),
                StationButton.action("page", "The book's Ranch page", "what can be built", player -> {
                    if (Profiles.get(player, Herd.PART).all().isEmpty()) fill(player, 3, false);
                    OddPlaces.visit(player, "ranch", true, there -> RanchBook.open(there, RanchBook.RANCH));
                }),
                StationButton.action("before", "The first hub", "twenty pets", player -> {
                    fill(player, 20, true);
                    OddPlaces.visit(player, "ranch", false);
                })));
        MORE.forEach(more -> all.addAll(more.get()));
        return all;
    }

    private static void tell(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal(text));
    }

    private static void go(ServerPlayer player, int count, boolean paints) {
        go(player, count, paints, there -> {});
    }

    /** Nothing learned, nothing saved up, no world beaten. The pets are {@link #fill}'s. */
    private static void fresh(ServerPlayer player) {
        RanchBook.again(player);
        Profiles.change(player, Gear.PART, old -> Gear.NONE);
        Profiles.change(player, Pantry.PART, old -> Pantry.NONE);
        Profiles.change(player, Built.PART, old -> Built.NONE);
        Profiles.change(player, Wanted.PART, old -> Wanted.NONE);
        Profiles.change(player, Worlds.PART, old -> Worlds.NONE);
    }

    /** To the ranch, beside the rancher, where the first visit's steps show. */
    public static void beside(ServerPlayer player) {
        OddPlaces.visit(player, "ranch", true, there -> {
            Vec3 at = HubLayout.LAND.world(Vec3.atBottomCenterOf(HubRanch.BOOK)).add(2, 0, 3);
            there.teleportTo(there.serverLevel(), at.x, at.y, at.z, Set.of(), 180, 5);
        });
    }

    /** To the ranch with that many of every kind. @param then once they stand there */
    public static void go(ServerPlayer player, int count, boolean paints, Consumer<ServerPlayer> then) {
        fill(player, count, paints);
        OddPlaces.visit(player, "ranch", true, then);
    }

    private static void stock(ServerPlayer player, int timber, int cloth, int crests, int food) {
        Profiles.change(player, Built.PART, built -> built.plus(timber));
        for (GearSet set : GearSet.values()) Profiles.change(player, Gear.PART, gear -> gear.carved(set, cloth, crests));
        for (Ingredient one : Ingredient.values()) Profiles.change(player, Pantry.PART, pantry -> pantry.plus(one, food));
    }

    /** As in a run, each time in the next world. */
    private static void pay(ServerPlayer player, String what, RanchTuning.Pay pay) {
        GearSet set = GearSet.values()[Math.floorMod(next++, GearSet.values().length)];
        Materials.pay(player.server, UUID.randomUUID(), Set.of(player.getUUID()), what, set.world(), pay);
    }

    /** This many at home in place of any others, each kind in turn, each time in another skin. */
    public static void fill(ServerPlayer player, int count, boolean paints) {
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
