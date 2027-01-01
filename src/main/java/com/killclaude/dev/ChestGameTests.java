package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;
import static com.killclaude.dev.TestKit.fakePlayer;
import static com.killclaude.dev.TestKit.leave;

import com.killclaude.KillClaude;
import com.killclaude.combat.Move;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.director.LootRolls;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Passive;
import com.killclaude.items.Tier;
import com.killclaude.items.Tokens;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.chest.ChestUsePayload;
import com.killclaude.rooms.chest.Chests;
import com.killclaude.rooms.level.ChestDeal;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.kits.Loadouts;
import com.killclaude.run.kits.StartingSet;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/** The run's chests (docs/CHESTS.md §3): whose loot it is, that nothing is lost or doubled, and what a level is dealt. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class ChestGameTests {
    private ChestGameTests() {}

    private static final String BATCH = "chests";
    private static final int ALL = ChestUsePayload.ALL;

    /** One chest anywhere, for these players. Each gets a stick more than the last, 40 arrows and a passive. */
    private static final class Pretend implements Chests.Host {
        final ServerLevel level;
        final List<ServerPlayer> party = new ArrayList<>();
        final Map<UUID, Integer> had = new HashMap<>();
        final Chests.Spot spot;
        int rolls;
        /** The Greed modifier: it opens once, for whoever is first. */
        boolean greed;
        @Nullable UUID first;
        Chests chests = new Chests("test", this);

        Pretend(GameTestHelper helper, ServerPlayer... players) {
            level = helper.getLevel();
            party.addAll(List.of(players));
            spot = new Chests.Spot("one", ChestKind.SMALL, helper.absolutePos(new BlockPos(0, 1, 0)), Direction.NORTH, true);
            chests.add(spot);
        }

        @Override
        public ServerLevel level() {
            return level;
        }

        @Override
        public List<ServerPlayer> party() {
            return party;
        }

        @Override
        public boolean here(ServerPlayer player) {
            return true;
        }

        @Override
        public boolean had(Chests.Spot spot, UUID player) {
            return had.containsKey(player);
        }

        @Override
        public void setHad(Chests.Spot spot, ServerPlayer player) {
            had.merge(player.getUUID(), 1, Integer::sum);
            if (first == null) first = player.getUUID();
        }

        @Override
        public boolean forOne(Chests.Spot spot) {
            return greed;
        }

        @Override
        public @Nullable UUID first(Chests.Spot spot) {
            return first;
        }

        @Override
        public int price(Chests.Spot spot) {
            return spot.kind().price;
        }

        @Override
        public @Nullable Component pay(ServerPlayer player, Chests.Spot spot) {
            return Tokens.spend(player, price(spot)) ? null : Component.literal("poor");
        }

        @Override
        public List<ItemStack> roll(ServerPlayer player, Chests.Spot spot, WeaponLoot.@Nullable Kind lean) {
            rolls++;
            return List.of(new ItemStack(ItemModule.item(Passive.HEADROOM)), new ItemStack(Items.ARROW, 40), new ItemStack(Items.STICK, rolls));
        }

        int left(ServerPlayer player) {
            return chests.left(spot, player.getUUID()).stream().mapToInt(ItemStack::getCount).sum();
        }
    }

    /** Two at one chest: each pays, each has their own, nobody pays twice, one thing or all of it, and none of it is ever in the world. */
    @GameTest(template = "empty", batch = BATCH)
    public static void everyoneHasTheirOwn(GameTestHelper helper) {
        ServerPlayer ann = fakePlayer(helper.getLevel()), ben = fakePlayer(helper.getLevel()), stranger = fakePlayer(helper.getLevel());
        Pretend one = new Pretend(helper, ann, ben);
        one.chests.use(ann, one.spot);
        check(helper, one.had.isEmpty() && one.left(ann) == 0, "opened for no Tokens");
        for (ServerPlayer p : List.of(ann, ben, stranger)) Tokens.add(p, ChestKind.SMALL.price + 15);
        for (int i = 0; i < 2; i++) for (ServerPlayer p : List.of(ann, ben, stranger)) one.chests.use(p, one.spot);
        check(helper, one.left(ann) == 42 && one.left(ben) == 43 && one.left(stranger) == 0, "in it: " + one.left(ann) + ", " + one.left(ben) + ", " + one.left(stranger));
        check(helper, Tokens.balance(ann) == 15 && Tokens.balance(ben) == 15 && Tokens.balance(stranger) == ChestKind.SMALL.price + 15, "paid twice, or for nothing");
        List<ItemStack> left = one.chests.left(one.spot, ann.getUUID());
        check(helper, ItemTiers.of(left.get(left.size() - 1)) == Tier.COMMON, "the best is not last: " + left);

        // The arrows are entry 1, whatever they are sorted to.
        one.chests.take(ann, one.spot, 1);
        one.chests.take(ann, one.spot, 1);
        one.chests.take(stranger, one.spot, ALL);
        check(helper, ann.getInventory().countItem(Items.ARROW) == 40 && one.left(ann) == 2 && one.left(ben) == 43, "one thing: " + one.left(ann) + " left, the friend's " + one.left(ben));
        one.chests.take(ann, one.spot, ALL);
        one.chests.take(ann, one.spot, ALL);
        check(helper, one.left(ann) == 0 && ann.getInventory().countItem(Items.STICK) == 1 && stranger.getInventory().isEmpty(), "all of it");
        one.chests.use(ann, one.spot);
        check(helper, one.left(ann) == 0 && Tokens.balance(ann) == 15 && one.rolls == 2, "an empty one gave again");

        one.chests.end();
        check(helper, one.left(ben) == 0, "something is left after the end");
        check(helper, one.level.getEntitiesOfClass(ItemEntity.class, new AABB(one.spot.pos()).inflate(8)).isEmpty(), "loot in the world");
        List.of(ann, ben, stranger).forEach(TestKit::leave);
        helper.succeed();
    }

    /**
     * Greed (docs/MODIFIERS.md §3): two reach for one chest. The first pays and has it, the second pays nothing, gets nothing and can't
     * have a note on it, however often they try and whatever was shown to them before; and a save changes none of that.
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void greedGivesItToOne(GameTestHelper helper) {
        ServerPlayer ann = fakePlayer(helper.getLevel()), ben = fakePlayer(helper.getLevel());
        Pretend one = new Pretend(helper, ann, ben);
        one.greed = true;
        for (ServerPlayer p : List.of(ann, ben)) Tokens.add(p, ChestKind.SMALL.price + 15);
        // The director showed Ben what he would get. Ann is faster.
        check(helper, one.chests.note("one", ben, Component.literal("For you."), null, true) && one.rolls == 1, "no note before anybody opened it");
        check(helper, !one.chests.gone(one.spot, ann.getUUID()) && !one.chests.gone(one.spot, ben.getUUID()), "gone before anybody opened it");
        one.chests.use(ann, one.spot);
        for (int i = 0; i < 3; i++) one.chests.use(ben, one.spot);
        check(helper, one.left(ann) == 43 && one.left(ben) == 0 && one.rolls == 2, "in it: " + one.left(ann) + " and " + one.left(ben) + " after " + one.rolls + " rolls");
        check(helper, Tokens.balance(ann) == 15 && Tokens.balance(ben) == ChestKind.SMALL.price + 15, "the first paid " + Tokens.balance(ann) + ", the second " + Tokens.balance(ben));
        check(helper, one.chests.gone(one.spot, ben.getUUID()) && !one.chests.gone(one.spot, ann.getUUID()) && !one.had.containsKey(ben.getUUID()), "it is not gone for the second only");
        check(helper, !one.chests.note("one", ben, Component.literal("Again."), null, true) && one.rolls == 2, "a note on a chest that is gone");
        one.chests.give(ben, one.spot, List.of(new ItemStack(Items.DIAMOND)));
        one.chests.take(ben, one.spot, ALL);
        check(helper, ben.getInventory().isEmpty() && one.left(ben) == 0, "the second got something after all");

        CompoundTag saved = one.chests.save(helper.getLevel().registryAccess());
        check(helper, !saved.getCompound("one").contains(ben.getUUID().toString()), "what the second was shown is still saved");
        Chests again = new Chests("test", one);
        again.add(one.spot);
        again.load(saved, 1, helper.getLevel().registryAccess());
        one.chests.end();
        one.chests = again;
        one.chests.use(ben, one.spot);
        check(helper, one.chests.gone(one.spot, ben.getUUID()) && Tokens.balance(ben) == ChestKind.SMALL.price + 15 && one.left(ann) == 43, "after a save: the second pays or the first lost it");
        one.chests.take(ann, one.spot, ALL);
        check(helper, one.left(ann) == 0 && ann.getInventory().countItem(Items.ARROW) == 40, "the first can't take what is theirs");

        // Without Greed the same chest is everybody's again.
        one.greed = false;
        one.chests.use(ben, one.spot);
        check(helper, one.left(ben) > 0 && Tokens.balance(ben) == 15, "without Greed the second gets nothing");
        one.chests.end();
        leave(ann);
        leave(ben);
        helper.succeed();
    }

    /** What has no room stays, and is still there for the same player after they left, came back as another body, and the run was opened again. */
    @GameTest(template = "empty", batch = BATCH)
    public static void whatIsLeftWaits(GameTestHelper helper) {
        ServerPlayer ann = fakePlayer(helper.getLevel());
        // Creative throws away what doesn't fit.
        ann.setGameMode(GameType.ADVENTURE);
        Pretend one = new Pretend(helper, ann);
        Tokens.add(ann, ChestKind.SMALL.price);
        for (int i = 0; i < ann.getInventory().items.size(); i++) ann.getInventory().items.set(i, new ItemStack(Items.DIRT, 64));
        ann.getInventory().items.set(3, new ItemStack(Items.ARROW, 50));
        ann.getInventory().offhand.set(0, new ItemStack(Items.DIRT, 64));
        one.chests.use(ann, one.spot);
        one.chests.take(ann, one.spot, ALL);
        check(helper, ann.getInventory().countItem(Items.ARROW) == 64 && one.left(ann) == 28, "a full pack took " + ann.getInventory().countItem(Items.ARROW) + " arrows and left " + one.left(ann));

        CompoundTag saved = one.chests.save(helper.getLevel().registryAccess());
        Chests again = new Chests("test", one);
        again.add(one.spot);
        again.load(saved, 1, helper.getLevel().registryAccess());
        check(helper, ItemStack.listMatches(one.chests.left(one.spot, ann.getUUID()), again.left(one.spot, ann.getUUID())), "saved " + one.chests.left(one.spot, ann.getUUID()) + ", read " + again.left(one.spot, ann.getUUID()));
        one.chests.end();
        one.chests = again;
        ann.getInventory().clearContent();
        again.take(ann, one.spot, ALL);
        check(helper, one.left(ann) == 0 && ann.getInventory().countItem(Items.ARROW) == 26, "after coming back: " + ann.getInventory().countItem(Items.ARROW));
        again.end();
        leave(ann);
        helper.succeed();
    }

    /** The director's note: shown is given, once, and nobody can have one on what they opened. */
    @GameTest(template = "empty", batch = BATCH)
    public static void aNoteShowsWhatYouGet(GameTestHelper helper) {
        ServerPlayer ann = fakePlayer(helper.getLevel()), ben = fakePlayer(helper.getLevel());
        Pretend one = new Pretend(helper, ann, ben);
        Tokens.add(ann, ChestKind.SMALL.price);
        check(helper, one.chests.note("one", ann, Component.literal("For you."), null, true), "no note");
        check(helper, one.rolls == 1 && one.left(ann) == 0, "shown counts as had");
        one.chests.take(ann, one.spot, ALL);
        check(helper, ann.getInventory().isEmpty(), "took what was only shown");
        CompoundTag saved = one.chests.save(helper.getLevel().registryAccess());
        one.chests.load(saved, 1, helper.getLevel().registryAccess());
        one.chests.use(ann, one.spot);
        check(helper, one.rolls == 1 && one.left(ann) == 42, "rolled again after it was shown");
        check(helper, !one.chests.note("one", ann, Component.literal("Again."), null, false) && !one.chests.note("two", ben, Component.literal("Where?"), null, false), "a note on a chest that can't have one");
        one.chests.end();
        leave(ann);
        leave(ben);
        helper.succeed();
    }

    /** 200 seeds, on a copy of The Terraces' chest spots with secrets for every move: the best two always take two different moves. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void secretsHoldTheBest(GameTestHelper helper) {
        Site real = Levels.get("terraces").join(), site = new Site("secret_test", BlockPos.ZERO, 1);
        site.chestSpots.addAll(real.chestSpots);
        site.shrines.addAll(real.shrines);
        site.examFloor = real.examFloor;
        site.examTrigger = real.examTrigger;
        for (Move move : Move.values()) for (int i = 0; i < 2; i++) site.secrets.add(new Site.Secret(move.name().toLowerCase(java.util.Locale.ROOT) + i, new BlockPos(500 + i, 10, 100 * move.ordinal()), Direction.NORTH, move));
        Map<ChestKind, Integer> dealt = new EnumMap<>(ChestKind.class);
        Set<String> used = new HashSet<>();
        int cost = 0, open = 0;
        for (long seed = 0; seed < 200; seed++) {
            Map<String, ChestKind> deal = new HashMap<>();
            ChestDeal.deal(site, seed, 0, 1 + (int) (seed % 3)).forEach((spot, kind) -> deal.put(spot.id(), kind));
            List<Site.Secret> secrets = site.secrets.stream().filter(s -> deal.containsKey(s.id())).toList();
            check(helper, secrets.size() == 2 && secrets.get(0).move() != secrets.get(1).move(), "seed " + seed + ": chests in " + secrets);
            check(helper, secrets.stream().map(s -> deal.get(s.id())).toList().containsAll(List.of(ChestKind.GOLDEN, ChestKind.LARGE)), "seed " + seed + ": secrets hold the wrong chests " + deal);
            secrets.forEach(s -> used.add(s.id()));
            deal.values().forEach(kind -> dealt.merge(kind, 1, Integer::sum));
            cost += deal.values().stream().mapToInt(k -> k.price).sum();
            if (deal.values().stream().filter(k -> k == ChestKind.GOLDEN).count() > 1) open++;
        }
        check(helper, used.size() == site.secrets.size(), "only ever used " + used);
        check(helper, open > 5 && open < 40, "golden chests in the open: " + open);
        KillClaude.LOGGER.info("[chests] in 200 runs {}, all of a run's cost {} Tokens, golden in the open {} times", dealt, cost / 200, open);
        helper.succeed();
    }

    /** What james asked for after playtest four: more of the weapon you began with, and a chest whose look says how good it is. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void chestsKeepTheirWord(GameTestHelper helper) {
        ServerPlayer player = fakePlayer(helper.getLevel());
        Map<ChestKind, Double> worth = new EnumMap<>(ChestKind.class);
        for (ChestKind kind : List.of(ChestKind.SMALL, ChestKind.WEAPON, ChestKind.LARGE, ChestKind.GOLDEN)) {
            Map<Tier, Integer> tiers = new EnumMap<>(Tier.class);
            int things = 0, sum = 0;
            for (int i = 0; i < 1500; i++) {
                List<ItemStack> loot = LootRolls.roll(player, kind.source, 1, i);
                List<Tier> found = loot.stream().map(ItemTiers::of).filter(java.util.Objects::nonNull).toList();
                Tier best = found.stream().max(Tier::compareTo).orElseThrow(() -> new AssertionError(kind + " gave " + loot));
                if (kind == ChestKind.LARGE) check(helper, !found.contains(Tier.COMMON), "a large chest gave " + loot);
                if (kind == ChestKind.WEAPON) check(helper, WeaponLoot.isWeapon(loot.get(0)) && ItemTiers.of(loot.get(0)) != Tier.COMMON, "a weapon chest gave " + loot);
                if (kind == ChestKind.GOLDEN) check(helper, found.stream().filter(t -> t.compareTo(Tier.RARE) >= 0).count() >= 2, "a golden chest gave " + loot);
                tiers.merge(best, 1, Integer::sum);
                things += loot.size();
                sum += best.ordinal();
            }
            worth.put(kind, sum / 1500.0);
            KillClaude.LOGGER.info("[chests] {}: best of 1500 {}, {} stacks each", kind, tiers, things / 1500.0);
        }
        check(helper, worth.get(ChestKind.SMALL) + 0.3 < worth.get(ChestKind.WEAPON) && worth.get(ChestKind.LARGE) + 0.3 < worth.get(ChestKind.GOLDEN) && worth.get(ChestKind.SMALL) + 0.3 < worth.get(ChestKind.LARGE), "dearer is not better: " + worth);

        // Nobody in particular. Whoever never picked a set is handed the Blade, and finds as its owner does.
        double[] plain = kinds(null);
        check(helper, kinds(player)[StartingSet.BLADE.sort().ordinal()] > plain[StartingSet.BLADE.sort().ordinal()] * 1.3, "the Blade nobody picked doesn't count");
        for (StartingSet set : StartingSet.values()) {
            Loadouts.choose(player, set);
            // Whatever it put in the pack: only the choice is asked about here.
            player.getInventory().clearContent();
            double[] mine = kinds(player);
            int kind = set.sort().ordinal();
            KillClaude.LOGGER.info("[chests] {}: {}% of weapons are {}, {}% for someone without a set", set, Math.round(mine[kind]), set.sort(), Math.round(plain[kind]));
            check(helper, mine[kind] > plain[kind] * 1.3 && mine[kind] < 90, set + " finds " + mine[kind] + "% of its own sort, others " + plain[kind]);
        }
        // The only Rare wand is no third of all Rare weapons, and what a chest held and they left comes back only when the tier has nothing else.
        var random = net.minecraft.util.RandomSource.create(11);
        int dark = 0, again = 0;
        for (int i = 0; i < 4000; i++) if (WeaponLoot.pick(null, 3, random, WeaponLoot.WEAPONS).id().equals("dark_mode")) dark++;
        com.killclaude.combat.loot.Offered.remember(player, "dark_mode");
        for (int i = 0; i < 4000; i++) if (WeaponLoot.pick(player, 3, random, WeaponLoot.WEAPONS).id().equals("dark_mode")) again++;
        com.killclaude.combat.loot.Offered.forget(player);
        KillClaude.LOGGER.info("[chests] dark_mode: {} of 4000 golden weapons for anybody, {} once it was left in a chest", dark, again);
        check(helper, dark > 0 && dark < 4000 * 0.67 * 0.25 && again == 0, "dark_mode came " + dark + " times, and " + again + " times again");
        leave(player);
        helper.succeed();
    }

    /** Percent of each sort among small chests' weapons. Someone with two weapons in hand, so that books count. */
    private static double[] kinds(@org.jetbrains.annotations.Nullable ServerPlayer player) {
        double[] out = new double[WeaponLoot.Kind.values().length];
        var random = net.minecraft.util.RandomSource.create(7);
        for (int i = 0; i < 4000; i++) out[WeaponLoot.pick(player, 1, random, WeaponLoot.WEAPONS).kind().ordinal()] += 100 / 4000.0;
        return out;
    }
}
