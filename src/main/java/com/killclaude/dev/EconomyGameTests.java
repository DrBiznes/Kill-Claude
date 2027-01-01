package com.killclaude.dev;

import static com.killclaude.dev.TestKit.fakePlayer;
import static com.killclaude.dev.TestKit.leave;

import com.killclaude.KillClaude;
import com.killclaude.combat.loot.LootTuning;
import com.killclaude.director.Economy;
import com.killclaude.director.LayerSums;
import com.killclaude.director.LootOdds;
import com.killclaude.director.LootRolls;
import com.killclaude.director.Meal;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import com.killclaude.layout.Layers;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.level.ChestDeal;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What a layer pays against what it sells, and how rare a Legendary is (docs/LOOT.md, "The sums"; docs/TIERS.md §3b). Worked out from
 * the fights as they are bought, the chests as they are dealt and their loot as it is rolled, not played. A new world, branch, chest
 * or item that breaks the balance fails here. The numbers are in the log: look for {@code [economy]} and {@code [rarity]}.
 */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class EconomyGameTests {
    private EconomyGameTests() {}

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
            // Dearer by kind, clearly: a large chest is three small ones, a golden one more than twice a large one.
            helper.assertTrue(Economy.chestPrice(ChestKind.LARGE, layer) >= 2.5 * Economy.chestPrice(ChestKind.SMALL, layer) && Economy.chestPrice(ChestKind.GOLDEN, layer) >= 2.3 * Economy.chestPrice(ChestKind.LARGE, layer),
                    "the better chests of layer " + layer + " are not clearly dearer");
            for (Meal meal : Meal.values()) {
                double part = Economy.mealPrice(meal, layer) / (double) branch;
                helper.assertTrue(part >= 0.05 && Economy.mealPrice(meal, layer) < least, meal + " on layer " + layer + " costs " + Math.round(100 * part) + "% of a branch");
            }
        }
        helper.succeed();
    }

    /**
     * All three branches and the combat shrine buy every chest of a layer, with little to spare. Two branches don't, the shops come out
     * of the same purse, and it is the same for every party, on every layer.
     */
    @GameTest(template = "empty", batch = "levels", timeoutTicks = 400)
    public static void aLayerIsBoughtOutWithAllOfIt(GameTestHelper helper) {
        for (int number = 1; number <= Layers.ROUTE.size(); number++) {
            for (String world : Layers.ROUTE.get(number - 1)) {
                for (int party : new int[] {1, 2, 4}) {
                    LayerSums sums = LayerSums.of(helper.getLevel(), Layers.get(world), number, party);
                    sums.lines().forEach(line -> KillClaude.LOGGER.info("[economy] {}", line));
                    List<String> problems = sums.problems();
                    helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
                }
            }
        }
        helper.succeed();
    }

    /** What rolls for a layer's every chest find together, of each tier. */
    private static final int ROLLS = 3000, DEALS = 60;
    /** The most Legendaries one player may expect from opening everything a layer has: every chest, the big chest, the final boss. Layer 1 first. */
    private static final double[] LEGENDARIES_MOST = {0.15, 0.5, 1.2};
    /** And from a whole run of three layers: about one, for somebody who opens everything. */
    private static final double RUN_LEAST = 0.6, RUN_MOST = 1.8;
    /** Of what has a tier on the first layer, this much is Common or Uncommon at least. The rest is nearly all promised: the first chest, the big chest, the golden one. */
    private static final double PLAIN_LEAST = 0.7;
    /** The most often three gambles may turn a Rare weapon into a Legendary one on the first layer. */
    private static final double GAMBLED_MOST = 0.1;

    /**
     * Legendaries come late and stay rare: next to none on the first layer, few on the second, and about one in a whole run for
     * somebody who opens everything. Rolled with the real chests, so a new chest, source or row of odds is counted by itself.
     */
    @GameTest(template = "empty", batch = "levels", timeoutTicks = 400)
    public static void legendariesComeLate(GameTestHelper helper) {
        ServerPlayer player = fakePlayer(helper.getLevel());
        double run = 0;
        for (int number = 1; number <= Layers.ROUTE.size(); number++) {
            int layer = number;
            // What one of each holds, by tier.
            Map<String, double[]> holds = LootOdds.onLayer(layer, () -> {
                Map<String, double[]> out = new java.util.LinkedHashMap<>();
                for (ChestKind kind : List.of(ChestKind.SMALL, ChestKind.WEAPON, ChestKind.WEAPON_RARE, ChestKind.WEAPON_RED, ChestKind.LARGE, ChestKind.GOLDEN)) out.put(kind.getSerializedName(), tiers(player, kind.source, false, false));
                out.put("first", tiers(player, ChestKind.SMALL.source, true, false));
                // One of three is taken: the best, for whoever counts Legendaries.
                out.put("big", tiers(player, LootRolls.Source.BIG_CHEST, false, true));
                out.put("boss", tiers(player, LootRolls.Source.EXAM, false, false));
                return out;
            });
            holds.forEach((what, tiers) -> KillClaude.LOGGER.info("[rarity] layer {}, one {}: {}", layer, what, line(tiers)));
            for (String world : Layers.ROUTE.get(number - 1)) {
                Site hub = Levels.get(Layers.get(world).maps().getFirst()).join();
                double[] all = new double[Tier.values().length];
                Map<ChestKind, Double> dealt = new EnumMap<>(ChestKind.class);
                for (long seed = 0; seed < DEALS; seed++) for (ChestKind kind : ChestDeal.deal(hub, seed, 0, layer).values()) dealt.merge(kind, 1.0 / DEALS, Double::sum);
                // A medical chest holds nothing with a tier.
                dealt.forEach((kind, count) -> add(all, holds.getOrDefault(kind.getSerializedName(), new double[all.length]), count));
                add(all, holds.get("big"), 1);
                add(all, holds.get("boss"), 1);
                // The first chest of a run is one of the first layer's small ones.
                if (layer == 1) {
                    add(all, holds.get("first"), 1);
                    add(all, holds.get("small"), -1);
                }
                double tiered = 0;
                for (double count : all) tiered += count;
                double legendary = all[Tier.LEGENDARY.ordinal()], plain = (all[Tier.COMMON.ordinal()] + all[Tier.UNCOMMON.ordinal()]) / tiered;
                KillClaude.LOGGER.info("[rarity] {} (layer {}), everything opened: {}", world, layer, line(all));
                helper.assertTrue(legendary <= LEGENDARIES_MOST[Math.min(layer, LEGENDARIES_MOST.length) - 1], world + " on layer " + layer + " gives " + String.format(Locale.ROOT, "%.2f", legendary) + " Legendaries to whoever opens everything");
                if (layer == 1) helper.assertTrue(plain >= PLAIN_LEAST, world + ": only " + Math.round(100 * plain) + "% of the first layer's finds are Common or Uncommon");
                run += legendary / Layers.ROUTE.get(number - 1).size();
            }
        }
        leave(player);
        KillClaude.LOGGER.info("[rarity] a whole run, everything opened: {} Legendaries", String.format(Locale.ROOT, "%.2f", run));
        helper.assertTrue(run >= RUN_LEAST && run <= RUN_MOST, "a whole run gives " + String.format(Locale.ROOT, "%.2f", run) + " Legendaries to whoever opens everything");

        // The weapon shrine: every gamble a layer allows at its fair price, on a Rare weapon.
        for (int layer = 1; layer <= LootTuning.REROLL_LEGENDARY_CHANCE.length; layer++) {
            double gambled = 1 - Math.pow(1 - LootTuning.REROLL_LEGENDARY_CHANCE[layer - 1], Economy.REROLL_FAIR);
            KillClaude.LOGGER.info("[rarity] layer {}: {} gambles make a Rare weapon Legendary {}% of the time", layer, Economy.REROLL_FAIR, Math.round(100 * gambled));
            if (layer == 1) helper.assertTrue(gambled <= GAMBLED_MOST, "three gambles on layer 1 make a Legendary " + Math.round(100 * gambled) + "% of the time");
        }
        helper.succeed();
    }

    /**
     * How many things of each tier one roll of this source gives, on average.
     *
     * @param first the first chest of a run
     * @param best  count only the best of them, as for a chest that lets one be taken
     */
    private static double[] tiers(ServerPlayer player, LootRolls.Source source, boolean first, boolean best) {
        double[] out = new double[Tier.values().length];
        for (int i = 0; i < ROLLS; i++) {
            List<Tier> found = LootRolls.roll(player, source, 1, 7919L * i + source.ordinal(), first, null).stream().map(ItemTiers::of).filter(Objects::nonNull).toList();
            if (best) found = found.stream().max(Tier::compareTo).map(List::of).orElse(List.of());
            for (Tier tier : found) out[tier.ordinal()] += 1.0 / ROLLS;
        }
        return out;
    }

    private static void add(double[] to, double[] more, double times) {
        for (int i = 0; i < to.length; i++) to[i] += more[i] * times;
    }

    private static String line(double[] tiers) {
        StringBuilder out = new StringBuilder();
        for (Tier tier : Tier.values()) out.append(out.isEmpty() ? "" : ", ").append(String.format(Locale.ROOT, "%.3f", tiers[tier.ordinal()])).append(' ').append(tier.name().toLowerCase(Locale.ROOT));
        return out.toString();
    }
}
