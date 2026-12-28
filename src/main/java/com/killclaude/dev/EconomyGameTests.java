package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.director.Battle;
import com.killclaude.enemy.Cast;
import com.killclaude.director.Economy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.mod.Modifiers;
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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What a layer pays against what it sells (docs/LOOT.md, "The sums"). Worked out from the fights as they are bought, not played. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class EconomyGameTests {
    private EconomyGameTests() {}

    private static final int SEEDS = 40, BRANCHES = 2;

    /** What one player gets out of one fight, with every coin picked up. */
    private static double coins(ServerLevel level, Site site, Site.Fight fight, int party, Cast.Home home, double difficulty, long seed) {
        double sum = 0;
        for (List<String> wave : Battle.of(level, site, fight, party, difficulty, Cast.everyone(home), seed).plan()) {
            for (String name : wave) {
                String id = name.replaceAll("[*+].*", "");
                var enemy = EnemyEntities.all().stream().filter(e -> e.id().equals(KcIds.id(id))).findFirst().orElseThrow();
                double health = DefaultAttributes.getSupplier(enemy.get()).getBaseValue(Attributes.MAX_HEALTH) * Economy.health(difficulty);
                if (!name.equals(id)) health = Math.max(Modifiers.LEAST_HEALTH, health * Modifiers.HEALTH);
                sum += Economy.worth(health * Economy.share(site), party, home.layer());
            }
        }
        return sum;
    }

    /** One branch, taken to its wool: coins, then all that is paid. */
    private static double[] branch(ServerLevel level, Site hub, Wings.Wing wing, int party, Cast.Home home, double difficulty, long seed) {
        int layer = home.layer();
        Site site = wing.building() ? hub : wing.made() ? Layouts.get(wing.id()).join() : Levels.get(wing.id()).join();
        Site.Building building = wing.building() ? hub.buildings.get(wing.id()) : null;
        double coins = 0, paid = Economy.pay(Economy.WOOL_PAY, layer);
        for (Site.Fight fight : site.fights) {
            if (building != null && fight.spawns().stream().noneMatch(s -> building.inside().stream().anyMatch(box -> box.contains(s.pos())))) continue;
            paid += Economy.pay(Economy.ROOM_PAY, layer);
            if (!site.bosses.containsKey(fight.id())) coins += coins(level, site, fight, party, home, difficulty, seed);
        }
        if (building == null) paid += stashes(site, layer);
        return new double[] {coins, paid};
    }

    private static double stashes(Site site, int layer) {
        return site.supplies.stream().filter(s -> s.kind() == Site.SupplyKind.MONEY).count() * Economy.pay(Economy.STASH_PAY, layer);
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
            for (var offer : SiteLoot.stock(hub, seed, number).values()) {
                // Of what the locals sell each player may have one.
                if (offer.goods().meal() == null) shop += offer.price() / (double) SEEDS / (offer.goods().shelf() == null ? 1 : LocalShop.Shelf.values().length);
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
                    double[] got = branch(level, hub, wing, party, home, difficulty, seed);
                    for (int i = 0; i < 2; i++) one[i] += got[i] / SEEDS;
                }
                if (party == 1) KillClaude.LOGGER.info("[economy] {} {}: {} in coins, {} paid", layer.id(), wing.id(), Math.round(one[0]), Math.round(one[1]));
                coins += one[0] / layer.branches().size();
                paid += one[1] / layer.branches().size();
            }
            double start = Economy.pay(Economy.COMBAT_PAY, number);
            for (long seed = 0; seed < SEEDS; seed++) start += coins(level, hub, shrine, party, home, Economy.difficulty(1, number, 2 * number - 2, (4 * number - 4) * 1200), seed) / SEEDS;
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
