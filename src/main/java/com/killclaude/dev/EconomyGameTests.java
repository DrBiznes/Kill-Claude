package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.director.Battle;
import com.killclaude.enemy.Cast;
import com.killclaude.director.Economy;
import com.killclaude.director.Meal;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.level.ChestDeal;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.LocalShop;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteLoot;
import com.killclaude.rooms.sets.Layouts;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What a layer pays against what it sells (docs/LOOT.md, "The sums"). Worked out from the fights as they are bought, not played. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class EconomyGameTests {
    private EconomyGameTests() {}

    private static final int SEEDS = 40, BRANCHES = 2;

    /** One branch, taken to its wool: coins, then all that is paid. */
    private static double[] branch(ServerLevel level, Layer world, Wings.Wing wing, int party, Cast.Home home, double difficulty, long seed) {
        int layer = home.layer();
        // Where one spot has two buildings to choose from, each stands on a map of its own.
        Site site = wing.building() ? world.maps().stream().map(map -> Levels.get(map).join()).filter(map -> map.buildings.containsKey(wing.id())).findFirst().orElseGet(() -> Levels.get(world.maps().getFirst()).join()) : wing.made() ? Layouts.get(wing.id()).join() : Levels.get(wing.id()).join();
        Site.Building building = wing.building() ? site.buildings.get(wing.id()) : null;
        // Won out on the land, with no door and no rooms (The Frontier's race and its shooting gallery): the wool alone.
        if (wing.building() && building == null) return new double[] {0, Economy.wool(site, wing.id(), layer)};
        double coins = 0, paid = Economy.wool(site, wing.id(), layer);
        for (Site.Fight fight : site.fights) {
            if (building != null && fight.spawns().stream().noneMatch(s -> building.inside().stream().anyMatch(box -> box.contains(s.pos())))) continue;
            paid += Economy.pay(Economy.ROOM_PAY, layer);
            if (!site.bosses.containsKey(fight.id())) coins += Battle.of(level, site, fight, party, difficulty, Cast.everyone(home), seed).coins();
        }
        if (building == null) paid += stashes(site, layer) + Economy.pay(site.lying, layer);
        return new double[] {coins, paid};
    }

    private static int wool(Layer world, Wings.Wing wing, int layer) {
        Site site = wing.building() ? world.maps().stream().map(map -> Levels.get(map).join()).filter(map -> map.buildings.containsKey(wing.id())).findFirst().orElseGet(() -> Levels.get(world.maps().getFirst()).join()) : wing.made() ? Layouts.get(wing.id()).join() : Levels.get(wing.id()).join();
        return Economy.wool(site, wing.id(), layer);
    }

    private static double stashes(Site site, int layer) {
        return site.supplies.stream().filter(s -> s.kind() == Site.SupplyKind.MONEY).count() * Economy.pay(Economy.STASH_PAY, layer);
    }

    /** Whatever is sold once: nobody has to save for longer than one branch, so what a layer's leftover coins lose on the next one never costs anybody the big thing. */
    @GameTest(template = "empty")
    public static void oneBranchBuysAnything(GameTestHelper helper) {
        // The gamble: three tries a layer that a branch pays for many times over, and then none that anybody would pay for twice.
        int[] gambles = {15, 25, 35, 100, 300, 900};
        for (int i = 0; i < gambles.length; i++) helper.assertTrue(Economy.gamblePrice(1, i, Economy.REROLL_STEP) == gambles[i], "gamble " + (i + 1) + " costs " + Economy.gamblePrice(1, i, Economy.REROLL_STEP));
        helper.assertTrue(Economy.gamblePrice(4, 40, Economy.REROLL_STEP) > 0, "the price of a late gamble ran over");
        for (int layer = 1; layer <= 4; layer++) {
            int branch = Economy.pay(Economy.BRANCH_PAY, layer), least = Economy.pay(Economy.WOOL_PAY, layer);
            for (ChestKind kind : ChestKind.values()) helper.assertTrue(Economy.chestPrice(kind, layer) < branch, kind + " on layer " + layer + " costs more than a branch pays");
            for (Meal meal : Meal.values()) {
                double part = Economy.mealPrice(meal, layer) / (double) branch;
                helper.assertTrue(part >= 0.05 && Economy.mealPrice(meal, layer) < least, meal + " on layer " + layer + " costs " + Math.round(100 * part) + "% of a branch");
            }
        }
        helper.succeed();
    }

    /** Two branches and the combat shrine buy most of a layer's chests but not all of them, on every layer and for every party. */
    @GameTest(template = "empty", batch = "levels", timeoutTicks = 400)
    public static void aLayerPaysForMostOfIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int number = 1; number <= Layers.ROUTE.size(); number++) {
            for (String world : Layers.ROUTE.get(number - 1)) paysForMostOfIt(helper, level, Layers.get(world), number);
        }
        helper.succeed();
    }

    private static void paysForMostOfIt(GameTestHelper helper, ServerLevel level, Layer layer, int number) {
        Cast.Home home = new Cast.Home(number, layer.id());
        Site hub = Levels.get(layer.maps().getFirst()).join();
        double chests = 0, shop = 0;
        for (long seed = 0; seed < SEEDS; seed++) {
            for (var kind : ChestDeal.deal(hub, seed, 0).values()) chests += Economy.chestPrice(kind, number) / (double) SEEDS;
            var stock = SiteLoot.stock(hub, seed, number).values();
            int gifts = (int) stock.stream().filter(o -> o.goods().meal() == null && o.goods().shelf() == null).count();
            for (var offer : stock) {
                // Of what the locals sell each player may have one, and of the seed's things all but one (Economy.shopMost): the average of those.
                if (offer.goods().meal() == null) shop += offer.price() / (double) SEEDS * (offer.goods().shelf() == null ? Economy.shopMost(gifts) / (double) gifts : 1.0 / LocalShop.Shelf.values().length);
            }
        }
        // Halfway through the layer, at the usual pace.
        double difficulty = Economy.difficulty(1, number, 2 * number - 1, (4 * number - 2) * 1200);
        Site.Fight shrine = new Site.Fight("shrine", Site.NEVER, List.of(), List.of(), hub.shrines.stream().filter(s -> s.kind() == Site.ShrineKind.COMBAT).findFirst().orElseThrow().spawns(),
                Economy.COMBAT_BUDGET, Economy.COMBAT_WAVES, false, null, null);
        for (int party : new int[] {1, 2, 4}) {
            double coins = 0, paid = 0;
            for (Wings.Wing wing : layer.branches()) {
                double[] one = {0, 0};
                for (long seed = 0; seed < SEEDS; seed++) {
                    double[] got = branch(level, layer, wing, party, home, difficulty, seed);
                    for (int i = 0; i < 2; i++) one[i] += got[i] / SEEDS;
                }
                KillClaude.LOGGER.info("[economy] {} {}, party of {}: {} in coins, {} paid, the wool {}", layer.id(), wing.id(), party, Math.round(one[0]), Math.round(one[1]), wool(layer, wing, number));
                double worth = (one[0] + one[1]) / Economy.pay(Economy.BRANCH_PAY, number);
                helper.assertTrue(worth > 0.95 && worth < 1.15, layer.id() + " " + wing.id() + ", party of " + party + ": pays " + Math.round(100 * worth) + "% of what a branch should");
                coins += one[0] / layer.branches().size();
                paid += one[1] / layer.branches().size();
            }
            double start = Economy.pay(Economy.COMBAT_PAY, number);
            for (long seed = 0; seed < SEEDS; seed++) start += Battle.of(level, hub, shrine, party, Economy.difficulty(1, number, 2 * number - 2, (4 * number - 4) * 1200), Cast.everyone(home), seed).coins() / (double) SEEDS;
            double shrinePays = start;
            // What the main area keeps for whoever solves something there.
            start += stashes(hub, number);
            double all = start + BRANCHES * (coins + paid);
            KillClaude.LOGGER.info("[economy] {}, party of {}: shrine {}, a branch {} + {}, a layer {}; chests cost {}, the shop {}: it pays for {}", layer.id(), party, Math.round(shrinePays),
                    Math.round(coins), Math.round(paid), Math.round(all), Math.round(chests), Math.round(shop), Math.round(100 * all / (chests + shop)) + "%");
            helper.assertTrue(all > 0.7 * (chests + shop) && all < 1.1 * (chests + shop), layer.id() + ", party of " + party + ": earns " + Math.round(all) + " of " + Math.round(chests + shop));
            helper.assertTrue(shrinePays >= Economy.STARTERS * Economy.chestPrice(ChestKind.SMALL, number), layer.id() + ": the shrine doesn't pay for the chests beside it");
        }
    }
}
