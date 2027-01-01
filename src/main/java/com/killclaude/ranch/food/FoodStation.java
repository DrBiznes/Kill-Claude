package com.killclaude.ranch.food;

import com.killclaude.items.Hotfix;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Tokens;
import com.killclaude.meta.Profiles;
import com.killclaude.playground.StationButton;
import com.killclaude.ranch.Boosts;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.Sheet;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchGarden;
import com.killclaude.rooms.content.hub.RanchKitchen;
import com.killclaude.world.hub.OddPlaces;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The garden and the kitchen on the playground's ranch board, on the playground's copy of your progress. */
final class FoodStation {
    private FoodStation() {}

    private static final int RIPE = 6, STOCK = 20, TOKENS = 100;
    /** Which treat the button gives next. */
    private static int treat;
    private static int wild;

    static List<StationButton> buttons() {
        List<StationButton> all = new ArrayList<>(List.of(
                StationButton.action("grown", "A grown garden", RIPE + " ripe on every bed", FoodStation::grownGarden),
                StationButton.action("pantry", "A full pantry", STOCK + " of each, at the stove", player -> {
                    fill(player);
                    tell(player, "You have " + STOCK + " of each ingredient and nothing waits on the table.");
                    toStove(player);
                })));
        String[] opens = {"two meals, two treats", "two more of each", "the Ranch Feast"};
        for (int i = 0; i < opens.length; i++) {
            int level = i + 1;
            all.add(StationButton.action("kitchen" + level, "Kitchen level " + level, opens[i], player -> {
                Profiles.change(player, Built.PART, built -> built.at(Building.KITCHEN, level));
                fill(player);
                tell(player, "Your kitchen is level " + level + " and your pantry is full.");
                toStove(player);
            }));
        }
        all.add(StationButton.action("meal_wild", "A run with a wild dish", "the next of the five", player -> {
            List<Dish> five = Dish.meals().stream().filter(Dish::wild).toList();
            eat(player, Plate.of(five.get(Math.floorMod(wild++, five.size())), List.of()));
        }));
        for (Dish dish : Dish.meals().stream().filter(dish -> !dish.wild()).toList()) {
            List<Perk> picks = dish.picks() > 0 ? List.of(Perk.HEART, Perk.HOTFIX) : List.of();
            String sub = dish.picks() > 0 ? "heart and Hotfix" : dish.perk().title().getString();
            all.add(StationButton.action("meal_" + dish.id(), "A run with the " + dish.id(), sub, player -> eat(player, Plate.of(dish, picks))));
        }
        all.add(StationButton.action("treats", "A run with a treat", "the next of the four", player -> {
            Dish dish = Dish.treats().get(Math.floorMod(treat++, Dish.treats().size()));
            Boosts.test(player, Plate.of(dish, List.of()).onto(Sheet.NONE));
            tell(player, "Your pet has " + dish.title().getString() + ": " + dish.gives().getString() + ".");
        }));
        all.add(StationButton.action("eaten", "Eaten up", "no meal and no treat", player -> {
            Boosts.test(player, null);
            tell(player, "What you ate is used up.");
        }));
        for (int i = 0; i <= 3; i++) {
            int branches = i;
            all.add(StationButton.action("ended" + i, "A run ended: " + i, i == 1 ? "1 branch finished" : i + " branches finished", player -> ended(player, branches)));
        }
        all.add(StationButton.action("garden_new", "A new garden", "one of each is ripe", player -> {
            Profiles.change(player, Pantry.PART, old -> Pantry.NONE);
            tell(player, "Your pantry is empty, nothing waits on the table. Ripe: " + ripe(player) + ".");
        }));
        return all;
    }

    private static void tell(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal(text));
    }

    private static void fill(ServerPlayer player) {
        Pantry full = Pantry.NONE;
        for (Ingredient one : Ingredient.values()) full = full.plus(one, STOCK);
        Pantry filled = full;
        Profiles.change(player, Pantry.PART, old -> filled);
    }

    private static void grownGarden(ServerPlayer player) {
        Profiles.change(player, Pantry.PART, pantry -> pantry.ripened(RIPE));
        tell(player, "Ripe: " + ripe(player) + ".");
        OddPlaces.visit(player, "ranch", true, there -> {
            // Before the gap in the fence, looking over the wheat.
            AABB field = RanchGarden.bed(Ingredient.WHEAT);
            stand(there, new Vec3(field.minX - 1.5, field.maxY - 1, field.minZ + 2.5), -90);
        });
    }

    private static void toStove(ServerPlayer player) {
        OddPlaces.visit(player, "ranch", true, there -> stand(there, Vec3.atBottomCenterOf(RanchKitchen.STOVE.getFirst()).add(0, 0, 2), 180));
    }

    /** @param at in the hub's level coordinates */
    private static void stand(ServerPlayer player, Vec3 at, float yaw) {
        Vec3 to = HubLayout.LAND.world(at);
        player.teleportTo(player.serverLevel(), to.x, to.y, to.z, Set.of(), yaw, 25);
    }

    /** As {@link Boosts#test} means it: they have it wherever they are, and nothing is used up. */
    private static void eat(ServerPlayer player, Plate plate) {
        Boosts.test(player, plate.onto(Sheet.NONE));
        StringBuilder check = new StringBuilder("You ate " + plate.title().getString() + ".");
        for (Perk perk : plate.perks()) {
            switch (perk) {
                case HEART -> check.append(" Your health bar has one more heart.");
                case HUNGER -> check.append(" Your food bar drains a fifth slower: sprint and watch it.");
                case HOTFIX -> {
                    // The charge goes on a Hotfix, so they need one.
                    if (Hotfix.capacity(player) == 0) player.getInventory().add(new ItemStack(ItemModule.HOTFIX.get()));
                    check.append(" Your Hotfix holds one more charge.");
                }
                case TOKENS -> {
                    int had = Tokens.balance(player);
                    Tokens.add(player, TOKENS);
                    check.append(" You were paid ").append(TOKENS).append(" Tokens and got ").append(Tokens.balance(player) - had).append(".");
                }
            }
        }
        tell(player, check.toString());
    }

    /** As at the end of a run that counts. */
    private static void ended(ServerPlayer player, int branches) {
        Set<UUID> me = Set.of(player.getUUID());
        UUID run = UUID.randomUUID();
        for (int i = 0; i < branches; i++) Garden.finished(me, run, "playground." + i);
        Garden.over(player.server, me, run);
        tell(player, "A run with " + branches + (branches == 1 ? " branch" : " branches") + " is over. Ripe now: " + ripe(player) + ".");
    }

    private static String ripe(ServerPlayer player) {
        Pantry pantry = Profiles.get(player, Pantry.PART);
        String all = Stream.of(Ingredient.values()).filter(one -> pantry.ripe(one) > 0).map(one -> pantry.ripe(one) + " " + one.title().getString()).collect(Collectors.joining(", "));
        return all.isEmpty() ? "nothing" : all;
    }
}
