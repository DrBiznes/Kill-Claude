package com.killclaude.director;

import com.killclaude.items.Tier;
import com.killclaude.combat.Luck;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.level.Site;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * What a layer pays and what its chests cost, in Tokens, and how fast it gets harder. Mirrored in docs/LOOT.md; change both
 * together. The sums are tested in dev/EconomyGameTests, which fails when a layer can be bought out too soon.
 */
public final class Economy {
    private Economy() {}

    /**
     * The one equation: everything earned and everything sold is this many times as much on each further layer. Balance layer 1, and the
     * others follow. So every number below is for layer 1, and whatever pays or costs Tokens goes through {@link #pay} or {@link #price}.
     */
    public static final double MORE_PER_LAYER = 1.5;

    /** What something costs on this layer, if it costs that on the first: in steps of five, so that prices are easy to compare. */
    public static int price(int first, int layer) {
        return layer <= 1 ? first : (int) Math.round(more(first, layer) / 5) * 5;
    }

    /** What something pays on this layer, if it pays that on the first. */
    public static int pay(int first, int layer) {
        return (int) Math.round(more(first, layer));
    }

    private static double more(double first, int layer) {
        return first * Math.pow(MORE_PER_LAYER, Math.max(0, layer - 1));
    }

    // Chests: the price each player pays for their own loot, on layer 1. Since 0.2.2 all of a layer's chests cost a little less than
    // its three branches and the combat shrine pay together (docs/LOOT.md, "The sums"). The golden one stays under what one branch pays.
    public static final int SMALL_PRICE = 25, WEAPON_PRICE = 55, MEDICAL_PRICE = 25, LARGE_PRICE = 75, GOLDEN_PRICE = 190;

    /**
     * How often a weapon chest is a Rare one, and how often a Red one, layer 1 first; later layers use the last
     * (james, 2026-12-31). All three rarities cost the same, so a better one is a lucky find. Luck raises both.
     */
    public static final double[] RARE_WEAPON_CHEST = {0.075, 0.22, 0.31}, RED_WEAPON_CHEST = {0.005, 0.03, 0.09};

    /** Which weapon chest stands there. @param at from 0 to 1, from the run's seed */
    public static ChestKind weaponChest(double at, int layer, double luck) {
        int row = Math.clamp(layer, 1, RED_WEAPON_CHEST.length) - 1;
        double red = Luck.chance(RED_WEAPON_CHEST[row], luck);
        if (at < red) return ChestKind.WEAPON_RED;
        return at < red + Luck.chance(RARE_WEAPON_CHEST[row], luck) ? ChestKind.WEAPON_RARE : ChestKind.WEAPON;
    }

    public static int chestPrice(ChestKind kind, int layer) {
        return price(kind.price, layer);
    }

    /**
     * Chests in every layer, the best two among them (a golden and a large one, in secrets where the map has them), at a few of its
     * many spots. With a lucky party up to {@code MORE_CHESTS} more: one for each point of luck.
     */
    public static final int CHESTS = 14, MORE_CHESTS = 4;
    /** The best two: they are not dealt by share. */
    public static final int BEST = 2;
    /** Of the other chests. What is left is small, and that is three in four: nine of twelve, with one large, one weapon and one medical chest. */
    public static final double LARGE_SHARE = 1 / 12.0, WEAPON_SHARE = 1 / 12.0, MEDICAL_SHARE = 0.1;
    /** How often a second weapon chest takes the place of a small one. Never a third: a layer is for collecting items (james, 2026-12-30). */
    public static final double SECOND_WEAPON_CHEST = 0.35;
    /**
     * The Shrine of Chance, as in Risk of Rain 2 (james, 2026-12-30): how often a layer has one in place of a small chest, what a
     * player's first try costs, how much dearer each further one is, out of 100 how often a try gives nothing, and after how many
     * items it has nothing left for that player.
     */
    public static final double CHANCE_SHRINE = 0.4, CHANCE_DEARER = 1.4;
    public static final int CHANCE_PRICE = 20, CHANCE_MISS = 45, CHANCE_WINS = 2;

    /** What this player's next try at a Shrine of Chance costs, after so many. */
    public static int chancePrice(int tries, int layer) {
        return price((int) Math.round(CHANCE_PRICE * Math.pow(CHANCE_DEARER, tries)), layer);
    }

    /** How often the large one in the open is golden, on a map whose secrets hold the golden chest. */
    public static final double GOLDEN_IN_THE_OPEN = 0.05;
    /** This many small chests always stand at the open spots nearest the combat shrine. */
    public static final int STARTERS = 3;

    // The shop: you see what you get, so one thing costs about what a small or large chest does.
    // By tier, Common first.
    private static final int[] SHOP_WEAPON = {25, 40, 65, 120}, SHOP_ITEM = {20, 30, 50, 100};

    /**
     * Of the things the seed puts in a shop, each player may buy this many (james, 2026-12-29: "you should only be able to buy two of
     * the three"): all but one, and never more than two. Prices stay as they are.
     */
    public static int shopMost(int stands) {
        return Math.max(1, Math.min(2, stands - 1));
    }

    public static int shopPrice(LootRolls.Kind kind, @Nullable Tier tier, int layer) {
        int[] prices = switch (kind) {
            case WEAPON -> SHOP_WEAPON;
            default -> SHOP_ITEM;
        };
        return price(prices[tier == null ? 0 : tier.ordinal()], layer);
    }

    // The canteen: a helping costs a little less than a small chest, so you choose between the two.
    public static final int BREAD_PRICE = 15, STEAK_PRICE = 20, PATCH_PRICE = 15;

    public static int mealPrice(Meal meal, int layer) {
        return price(meal.price, layer);
    }

    // The weapon shrine: the first gamble on a layer, what each further one adds, and an update for each version it brings.
    public static final int REROLL_PRICE = 15, REROLL_STEP = 10, UPDATE_PRICE = 20;
    /**
     * What each further gamble adds in a party that plays with Greed (docs/MODIFIERS.md §3): there are fewer chests for each of them and
     * the same pay, and the spare Tokens would otherwise buy five or six gambles a layer instead of three or four.
     */
    public static final int REROLL_STEP_GREED = 20;
    /**
     * How many gambles a layer each player has at those prices (james, 2026-12-29: "three or four tries per person max and then
     * become super cost prohibitive"). The next costs {@link #REROLL_STEEP}, and each one after it that many times as much again:
     * 100, 300, 900 on layer 1, where a whole layer pays about 500.
     */
    public static final int REROLL_FAIR = 3, REROLL_STEEP = 100, REROLL_STEEPER = 3;

    /** What a gamble costs somebody who has had {@code uses} of them on this layer. */
    public static int gamblePrice(int layer, int uses, int step) {
        if (uses < REROLL_FAIR) return price(REROLL_PRICE + step * uses, layer);
        return price((int) Math.min(100_000, REROLL_STEEP * Math.pow(REROLL_STEEPER, Math.min(uses - REROLL_FAIR, 8))), layer);
    }

    // The combat shrine: with what its enemies drop, the three small chests beside it.
    public static final int COMBAT_BUDGET = 14, COMBAT_WAVES = 3, COMBAT_PAY = 25;

    // Branches: the main income. Its end, the boss and the wool together, pays at least WOOL_PAY, and more where there is less to fight.
    public static final int ROOM_PAY = 8, WOOL_PAY = 45, STASH_PAY = 15;
    /**
     * What the wool itself still pays once the branch's boss has paid its bounty: the boss hands over the rest of what the end of the
     * branch is worth, the moment it falls ({@link #bounty}).
     */
    public static final int WOOL_ALONE = 10;

    /** The most the live director may put up for one player in a layer, in bets and deals (ai/Purse). Not in the sums: it is his to give. */
    public static final int DIRECTOR_MOST = 70;

    /** What the wool of a branch without a boss pays, where the way there leaves that much: three quarters of the branch. */
    public static final int WOOL_NO_BOSS = 150;

    /** All a finished branch pays each player, whatever it is made of: rooms, stashes, coins, and the wool with whatever is left of it. */
    public static final int BRANCH_PAY = 200;

    /** The coins a fight drops for each threat of its budget, however many enemies the party and the difficulty make of that. */
    public static final int COINS_PER_THREAT = 4;

    /** What a branch pays, on layer 1. {@code threat} is what its ordinary fights ask for together. */
    private record Branch(int threat, int rooms, int stashes, int lying, boolean boss) {
        /** @param building the one it is, if it stands in a main area */
        static Branch of(Site site, @Nullable Site.Building building) {
            List<Site.Fight> fights = site.fights.stream().filter(f -> building == null || inside(building, f)).toList();
            // A stash in the main area belongs to nobody's branch.
            int stashes = building != null ? 0 : (int) site.supplies.stream().filter(s -> s.kind() == Site.SupplyKind.MONEY).count();
            return new Branch(fights.stream().filter(f -> !site.bosses.containsKey(f.id())).mapToInt(Site.Fight::budget).sum(), fights.size(), stashes, building != null ? 0 : site.lying,
                    fights.stream().anyMatch(f -> site.bosses.containsKey(f.id())));
        }

        /** Rooms, stashes and what lies about. */
        private double onTheWay() {
            return rooms * ROOM_PAY + stashes * STASH_PAY + lying;
        }

        /**
         * In coins. A branch that is all fighting reaches the limit, and each of its enemies pays less. Where no boss is the big moment
         * at the end, the wool is: the enemies there share what the way leaves of {@link #BRANCH_PAY} less {@link #WOOL_NO_BOSS}.
         */
        double coins() {
            return Math.min(COINS_PER_THREAT * threat, Math.max(0, BRANCH_PAY - (boss ? WOOL_PAY : WOOL_NO_BOSS) - onTheWay()));
        }

        double wool() {
            return Math.max(WOOL_PAY, BRANCH_PAY - onTheWay() - coins());
        }
    }

    /** Only a main area has chests to buy. */
    private static boolean main(Site site) {
        return !site.chestSpots.isEmpty();
    }

    private static boolean inside(Site.Building building, Site.Fight fight) {
        return fight.spawns().stream().anyMatch(s -> building.inside().stream().anyMatch(box -> box.contains(s.pos())));
    }

    /** What the enemies of an ordinary fight drop together, for each player. */
    public static int coins(Site site, Site.Fight fight, int layer) {
        double coins = COINS_PER_THREAT * fight.budget();
        if (site.fights.contains(fight)) {
            Site.Building building = main(site) ? site.buildings.values().stream().filter(b -> inside(b, fight)).findFirst().orElse(null) : null;
            // Anything else in a main area is a fight of its own, as the combat shrine is.
            if (building != null || !main(site)) {
                Branch branch = Branch.of(site, building);
                coins *= branch.coins() / Math.max(1, COINS_PER_THREAT * branch.threat());
            }
        }
        return (int) Math.round(more(coins, layer));
    }

    /**
     * What taking the wool of this branch pays: whatever its rooms, stashes and enemies leave of {@link #BRANCH_PAY}, and never less than
     * {@link #WOOL_PAY}. With no boss that is {@link #WOOL_NO_BOSS} or close to it (james, 2026-12-30).
     */
    public static int wool(Site site, String wing, int layer) {
        // A branch won out on the land, as a race is, has no rooms and no enemies: its wool is all it pays.
        if (main(site) && !site.buildings.containsKey(wing)) return (int) Math.round(more(BRANCH_PAY, layer));
        return (int) Math.round(more(Branch.of(site, main(site) ? site.buildings.get(wing) : null).wool(), layer));
    }

    /**
     * What the boss of this branch pays each player when it falls: all that the end of the branch is worth but {@link #WOOL_ALONE}. So a
     * branch that is mostly its boss pays mostly through its boss, and every branch still pays {@link #BRANCH_PAY} in all.
     */
    public static int bounty(Site site, String wing, int layer) {
        return Math.max(0, wool(site, wing, layer) - pay(WOOL_ALONE, layer));
    }

    /**
     * The branch a boss fight ends, or null: on a map the building it is fought in, in a level of its own the one whose wool lies there.
     * A level with the wools of two branches has no boss that pays for either.
     */
    public static @Nullable String branchOf(Site site, Site.Fight fight) {
        if (!site.bosses.containsKey(fight.id())) return null;
        if (main(site)) return site.buildings.entrySet().stream().filter(b -> inside(b.getValue(), fight)).map(java.util.Map.Entry::getKey).findFirst().orElse(null);
        return site.wools.size() == 1 ? site.wools.keySet().iterator().next() : null;
    }

    /** What an enemy outside of a planned fight pays, such as one that a boss calls. Little, because a boss calls as many as the fight is long. */
    public static final int STRAY_PAY = 1;

    // Difficulty, in the shape Risk of Rain 2 has it: what a run has done so far adds up, and every layer behind it multiplies the
    // sum. Where they count minutes, we count finished branches and the minutes in the main area. docs/LOOT.md compares the two.
    public static final double STEP_PER_BRANCH = 0.08, PER_MINUTE = 0.025, PER_LAYER = 1.15, MAX_DIFFICULTY = 2.5;
    /**
     * How much of the difficulty also goes into enemy health, a boss's health, and how hard they all hit. Health takes all of it
     * since 2026-12-29: with a weapon's version worth 25% (combat/loot/LootTuning), one kept up to date stays about where it was,
     * and one left at version 1 falls behind by a tenth more each layer (docs/TIERS.md §2a).
     */
    public static final double HEALTH_SHARE = 1.0, BOSS_HEALTH_SHARE = 0.4, HIT_SHARE = 0.4;

    /**
     * @param pace     how fast it rises, from the run's temperature
     * @param layer    the one the party is in, from 1
     * @param branches finished in the whole run
     * @param clock    ticks spent in the main areas of the whole run
     */
    public static double difficulty(double pace, int layer, int branches, int clock) {
        double soFar = 1 + pace * (branches * STEP_PER_BRANCH + clock / 1200.0 * PER_MINUTE);
        return Math.min(MAX_DIFFICULTY, soFar * Math.pow(PER_LAYER, layer - 1));
    }

    public static double health(double difficulty) {
        return 1 + (difficulty - 1) * HEALTH_SHARE;
    }

    /** Less than for the others: a boss should not take twice as long, only stay worth fighting. */
    public static double bossHealth(double difficulty) {
        return 1 + (difficulty - 1) * BOSS_HEALTH_SHARE;
    }

    /** What an enemy's hit on a player is multiplied by, before the temperature's own share. */
    public static double hits(double difficulty) {
        return 1 + (difficulty - 1) * HIT_SHARE;
    }
}
