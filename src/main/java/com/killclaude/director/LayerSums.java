package com.killclaude.director;

import com.killclaude.enemy.Cast;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.level.ChestDeal;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.LocalShop;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteLoot;
import com.killclaude.rooms.sets.Layouts;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;

/**
 * What one world pays each player and what it sells, worked out from its fights as they are bought and its chests as they are dealt,
 * not played (docs/LOOT.md, "The sums"). {@link #problems} are the targets: a layer can be bought out with all three branches and
 * the combat shrine, and not before. dev/EconomyGameTests fails on any of them, and the playground's CHESTS board prints the sums.
 *
 * @param number   the layer of a run this world is, from 1
 * @param shrine   the combat shrine: its pay and its enemies' coins
 * @param stashes  Token stashes in the main area
 * @param branches every branch this world can deal
 * @param chests   all chests of the layer, on average over seeds
 * @param dealt    how many chests of each kind, on average
 * @param shop     what a player may buy at the gift shop and from the locals, at average prices
 */
public record LayerSums(String world, int number, int party, double shrine, double stashes, List<Branch> branches, double chests, Map<ChestKind, Double> dealt, double shop) {
    private static final int SEEDS = 40;

    /** A layer has three branches, and the usual run finishes two of them. */
    public static final int ALL = 3, USUAL = 2;
    /** Everything a layer pays, against all its chests: enough, with little to spare. */
    public static final double ALL_LEAST = 1.0, ALL_MOST = 1.15;
    /** Two branches and the shrine against all its chests: never enough, with Claude's bets on top neither. */
    public static final double USUAL_MOST = 0.82;
    /** The shrine and one branch: a third to half of the chests. */
    public static final double ONE_LEAST = 0.3, ONE_MOST = 0.55;
    /** Everything a layer pays, against its chests and what the shops let one player buy: a purchase there is a chest left shut. */
    public static final double WITH_SHOPS_MOST = 0.95;
    /** What a branch pays in all, of {@link Economy#BRANCH_PAY}. */
    public static final double BRANCH_LEAST = 0.95, BRANCH_MOST = 1.15;

    /**
     * One branch, taken to its wool, for each player.
     *
     * @param coins  from the enemies of its ordinary fights
     * @param rooms  for each fight won
     * @param bounty what its boss pays when it falls; 0 where the wool is all there is at the end
     * @param wool   what taking the wool pays
     */
    public record Branch(String id, double coins, double rooms, double stashes, double bounty, double wool) {
        public double all() {
            return coins + rooms + stashes + bounty + wool;
        }
    }

    /** The average branch. */
    public double branch() {
        return branches.stream().mapToDouble(Branch::all).average().orElse(0);
    }

    /** With this many branches finished, the combat shrine won and every stash found. */
    public double earned(int finished) {
        return shrine + stashes + finished * branch();
    }

    public static LayerSums of(ServerLevel level, Layer world, int number, int party) {
        Cast.Home home = new Cast.Home(number, world.id());
        Site hub = Levels.get(world.maps().getFirst()).join();
        double chests = 0, shop = 0;
        Map<ChestKind, Double> dealt = new EnumMap<>(ChestKind.class);
        for (long seed = 0; seed < SEEDS; seed++) {
            for (ChestKind kind : ChestDeal.deal(hub, seed, 0, number).values()) {
                chests += Economy.chestPrice(kind, number) / (double) SEEDS;
                dealt.merge(kind.weapon() ? ChestKind.WEAPON : kind, 1.0 / SEEDS, Double::sum);
            }
            var stock = SiteLoot.stock(hub, seed, number).values();
            int gifts = (int) stock.stream().filter(o -> o.goods().meal() == null && o.goods().shelf() == null).count();
            for (var offer : stock) {
                // Of what the locals sell each player may have one, and of the seed's things all but one (Economy.shopMost): the average of those.
                if (offer.goods().meal() == null) shop += offer.price() / (double) SEEDS * (offer.goods().shelf() == null ? Economy.shopMost(gifts) / (double) gifts : 1.0 / LocalShop.Shelf.values().length);
            }
        }
        // Halfway through the layer, at the usual pace.
        double difficulty = Economy.difficulty(1, number, 2 * number - 1, (4 * number - 2) * 1200);
        List<Branch> branches = new ArrayList<>();
        for (Wings.Wing wing : world.branches()) branches.add(branch(level, world, wing, party, home, difficulty));
        Site.Fight fight = new Site.Fight("shrine", Site.NEVER, List.of(), List.of(), hub.shrines.stream().filter(s -> s.kind() == Site.ShrineKind.COMBAT).findFirst().orElseThrow().spawns(),
                Economy.COMBAT_BUDGET, Economy.COMBAT_WAVES, false, null, null);
        double shrine = Economy.pay(Economy.COMBAT_PAY, number);
        for (long seed = 0; seed < SEEDS; seed++) shrine += Battle.of(level, hub, fight, party, Economy.difficulty(1, number, 2 * number - 2, (4 * number - 4) * 1200), Cast.everyone(home), seed).coins() / (double) SEEDS;
        return new LayerSums(world.id(), number, party, shrine, stashes(hub, number), branches, chests, dealt, shop);
    }

    private static Branch branch(ServerLevel level, Layer world, Wings.Wing wing, int party, Cast.Home home, double difficulty) {
        int layer = home.layer();
        // Where one spot has two buildings to choose from, each stands on a map of its own.
        Site site = wing.building() ? world.maps().stream().map(map -> Levels.get(map).join()).filter(map -> map.buildings.containsKey(wing.id())).findFirst().orElseGet(() -> Levels.get(world.maps().getFirst()).join())
                : wing.made() ? Layouts.get(wing.id()).join() : Levels.get(wing.id()).join();
        Site.Building building = wing.building() ? site.buildings.get(wing.id()) : null;
        double end = Economy.wool(site, wing.id(), layer);
        // Won out on the land, with no door and no rooms (The Frontier's race and its shooting gallery): the wool alone.
        if (wing.building() && building == null) return new Branch(wing.id(), 0, 0, 0, 0, end);
        double coins = 0, rooms = 0;
        boolean boss = false;
        for (Site.Fight fight : site.fights) {
            if (building != null && fight.spawns().stream().noneMatch(s -> building.inside().stream().anyMatch(box -> box.contains(s.pos())))) continue;
            rooms += Economy.pay(Economy.ROOM_PAY, layer);
            boss |= wing.id().equals(Economy.branchOf(site, fight));
            if (site.bosses.containsKey(fight.id())) continue;
            for (long seed = 0; seed < SEEDS; seed++) coins += Battle.of(level, site, fight, party, difficulty, Cast.everyone(home), seed).coins() / (double) SEEDS;
        }
        double bounty = boss ? Economy.bounty(site, wing.id(), layer) : 0;
        return new Branch(wing.id(), coins, rooms, building == null ? stashes(site, layer) + Economy.pay(site.lying, layer) : 0, bounty, end - bounty);
    }

    private static double stashes(Site site, int layer) {
        return site.supplies.stream().filter(s -> s.kind() == Site.SupplyKind.MONEY).count() * Economy.pay(Economy.STASH_PAY, layer);
    }

    /** Where this world misses a target; empty if the sums are right. */
    public List<String> problems() {
        List<String> out = new ArrayList<>();
        String who = world + ", party of " + party + ": ";
        for (Branch branch : branches) {
            double worth = branch.all() / Economy.pay(Economy.BRANCH_PAY, number);
            if (worth < BRANCH_LEAST || worth > BRANCH_MOST) out.add(who + branch.id() + " pays " + Math.round(100 * worth) + "% of what a branch should");
            if (branch.bounty() > 0 && branch.bounty() < branch.wool()) out.add(who + "the boss of " + branch.id() + " pays " + Math.round(branch.bounty()) + ", less than its wool");
        }
        double all = earned(ALL), usual = earned(USUAL), one = earned(1);
        if (all < ALL_LEAST * chests) out.add(who + "all three branches and the shrine earn " + Math.round(all) + ", and its chests cost " + Math.round(chests) + ": nobody can open them all");
        if (all > ALL_MOST * chests) out.add(who + "all three branches and the shrine earn " + Math.round(all) + " for chests that cost " + Math.round(chests) + ": too much is left over");
        if (usual > USUAL_MOST * chests) out.add(who + "two branches and the shrine earn " + Math.round(usual) + " of the " + Math.round(chests) + " its chests cost: a third branch is not needed");
        if (usual + Economy.pay(Economy.DIRECTOR_MOST, number) >= chests) out.add(who + "two branches, the shrine and Claude's bets buy every chest");
        if (one < ONE_LEAST * chests || one > ONE_MOST * chests) out.add(who + "the shrine and one branch earn " + Math.round(one) + " of the " + Math.round(chests) + " its chests cost, not a third to half");
        if (all > WITH_SHOPS_MOST * (chests + shop)) out.add(who + "everything it pays, " + Math.round(all) + ", buys the chests and the shops too (" + Math.round(chests) + " + " + Math.round(shop) + ")");
        if (shrine < Economy.STARTERS * Economy.chestPrice(ChestKind.SMALL, number)) out.add(who + "the shrine pays " + Math.round(shrine) + ", not enough for the chests beside it");
        return out;
    }

    /** For the log and the chat: the world in one line, then a line for each branch. */
    public List<String> lines() {
        List<String> out = new ArrayList<>();
        StringBuilder kinds = new StringBuilder();
        dealt.forEach((kind, count) -> kinds.append(kinds.isEmpty() ? "" : ", ").append(String.format(Locale.ROOT, "%.1f", count)).append(' ').append(kind.getSerializedName()));
        out.add(String.format(Locale.ROOT, "%s (layer %d, party of %d): shrine %.0f, stashes %.0f, a branch %.0f. Chests cost %.0f (%s), the shops %.0f. "
                + "One branch buys %.0f%% of the chests, two %.0f%%, all three %.0f%%; with the shops %.0f%%",
                world, number, party, shrine, stashes, branch(), chests, kinds, shop, 100 * earned(1) / chests, 100 * earned(USUAL) / chests, 100 * earned(ALL) / chests, 100 * earned(ALL) / (chests + shop)));
        for (Branch branch : branches) {
            out.add(String.format(Locale.ROOT, "  %s: enemies %.0f, rooms %.0f, stashes %.0f, boss %.0f, wool %.0f = %.0f", branch.id(), branch.coins(), branch.rooms(), branch.stashes(), branch.bounty(), branch.wool(), branch.all()));
        }
        return out;
    }
}
