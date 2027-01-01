package com.killclaude.director;

import com.killclaude.KillClaude;
import com.killclaude.combat.Luck;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.loot.LootTuning;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.loot.WeaponVersions;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.spell.staff.Staffs;
import com.killclaude.combat.spell.tome.Tomes;
import com.killclaude.combat.spell.wand.Wands;
import com.killclaude.combat.summon.SummonModule;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Hotfix;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemTuning;
import com.killclaude.items.Tier;
import com.killclaude.meta.unlock.ItemPool;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * Every loot roll in a run (docs/FIRST_PLAYABLE.md §5). Levels call {@link #roll}. Items and weapons
 * {@link #register} what can be rolled from their own modules, at mod construction or common setup.
 *
 * <p>What a source gives is a recipe of {@link Kind}s; an entry is then drawn by weight among the
 * entries of that kind whose tiers and sources fit. Same player inventory (their luck with it), source, tier and seed: same
 * result. Entries registered with {@link #fallback} are only used while a kind has no real entry,
 * so the levels work before the other modules land.
 */
public final class LootRolls {
    private LootRolls() {}

    public enum Source {
        CHEST, HIDDEN_CHEST, BIG_CHEST, SHRINE, EXAM,
        /** The main area's chests, which cost Tokens ({@link Economy}): passives, and never a weapon or something to throw. */
        SMALL_CHEST, LARGE_CHEST, GOLDEN_CHEST,
        /** Not used by a run any more (james, 2026-12-30): no chest promises a Rare weapon. Kept for the odds table and its tests. */
        FIRST_CHEST,
        /** Also for Tokens: the only chest with weapons in it, and healing without one. */
        WEAPON_CHEST, MEDICAL_CHEST,
        /** The weapon chest's two better rarities. At the end, so that no other source's seeded rolls change. */
        WEAPON_CHEST_RARE, WEAPON_CHEST_RED
    }

    /** What sort of thing an entry is. A recipe asks for kinds, so a chest never gives three utilities. */
    public enum Kind {
        /** Guns, melee, wands, books, summons: something you fight with. */
        WEAPON,
        /** Passive items. */
        ITEM,
        /** Heart Container and Heart Piece. */
        HEART,
        /** Patches and Updates for the Hotfix ({@link com.killclaude.items.Hotfix}). */
        HEALING,
        /** Utility items (docs/UTILITIES.md): used up, tiered. Only a branch's supply chests hand them out. */
        UTILITY,
        FOOD,
        AMMO,
        /** An item that gives a move, picked without a tier: only the big chest asks for one. */
        MOVE
    }

    public static final int MIN_GRADE = 1, MAX_GRADE = 3;

    /**
     * @param id      unique, for logs and to replace an earlier entry of the same id
     * @param minGrade lowest grade it appears at (1-3): how good the source is
     * @param maxGrade highest
     * @param weight  relative to the other entries of its kind, and of its tier if it has one
     * @param make    builds the stack; may return an empty one to be skipped. The player is null for the shop's shelves
     * @param tier    if set, the kind's tier is rolled first ({@link LootOdds#CARRIED}). A kind has a tier on all its entries or on none
     * @param useful  whether it would do anything for this player
     * @param tags    of a passive: it comes up more often for someone who began with that sort of weapon
     */
    public record Entry(String id, Kind kind, int minGrade, int maxGrade, double weight, Set<Source> sources,
            BiFunction<ServerPlayer, RandomSource, ItemStack> make, boolean fallback, @Nullable Tier tier, Predicate<ServerPlayer> useful, Set<BuildTag> tags) {
        public Entry(String id, Kind kind, int minGrade, int maxGrade, double weight, Set<Source> sources,
                BiFunction<ServerPlayer, RandomSource, ItemStack> make, boolean fallback) {
            this(id, kind, minGrade, maxGrade, weight, sources, make, fallback, null, player -> true, Set.of());
        }

        /** What it gives, as the unlocks know it. An entry for many weapons is none of theirs: {@link WeaponLoot} looks itself. */
        String item() {
            return id.substring(id.lastIndexOf('/') + 1);
        }
    }

    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();

    /** An entry any source can give. */
    public static void register(String id, Kind kind, int minGrade, int maxGrade, double weight, Supplier<ItemStack> make) {
        register(new Entry(id, kind, minGrade, maxGrade, weight, EnumSet.allOf(Source.class), (player, random) -> make.get(), false));
    }

    public static synchronized void register(Entry entry) {
        if (entry.minGrade() < MIN_GRADE || entry.maxGrade() > MAX_GRADE || entry.minGrade() > entry.maxGrade() || !(entry.weight() > 0)) {
            throw new IllegalArgumentException("Bad loot entry " + entry.id());
        }
        ENTRIES.put(entry.id(), entry);
    }

    private static void fallback(String id, Kind kind, double weight, Supplier<ItemStack> make) {
        register(new Entry("fallback/" + id, kind, MIN_GRADE, MAX_GRADE, weight, EnumSet.allOf(Source.class), (player, random) -> make.get(), true));
    }

    /**
     * Rolls one source's loot.
     *
     * @param player whose inventory the roll looks at: kinds and guns they lack come first
     * @param grade  1-3; clamped
     * @param seed   the run's seed mixed with something unique to the source, so a run can be replayed
     */
    public static List<ItemStack> roll(ServerPlayer player, Source source, int grade, long seed) {
        return roll(player, source, grade, seed, false, null);
    }

    /**
     * @param first the player's first weapon chest of the run: its first weapon is Rare or better
     * @param lean  a sort of weapon that is likelier than usual, or null
     */
    public static List<ItemStack> roll(ServerPlayer player, Source source, int grade, long seed, boolean first, WeaponLoot.@Nullable Kind lean) {
        return WeaponLoot.leaning(lean, () -> roll(player, source, grade, seed, first && source == Source.WEAPON_CHEST ? Source.FIRST_CHEST : source));
    }

    /** Whether {@link #boss} has given this player a weapon already. Server thread only. */
    private static boolean bossWeaponGiven, inBoss;

    /**
     * What the last boss of a layer leaves one player: passives and a Heart Container, {@code times} over (once more for every
     * Challenge of the Mountain), and among all of it one weapon at most, often none ({@link LootTuning#BOSS_WEAPON}).
     */
    public static List<ItemStack> boss(ServerPlayer player, long seed, int times) {
        List<ItemStack> out = new ArrayList<>();
        bossWeaponGiven = false;
        inBoss = true;
        try {
            for (int i = 0; i < times; i++) out.addAll(roll(player, Source.EXAM, 1, seed ^ i * 0x5EEDL));
        } finally {
            inBoss = false;
        }
        return out;
    }

    /** @param weapons where the weapon comes from: the source itself, or the promise of the first chest */
    private static List<ItemStack> roll(ServerPlayer player, Source source, int grade, long seed, Source weapons) {
        // Neighbouring seeds must not give neighbouring rolls.
        RandomSource random = RandomSource.create(seed * 0x9E3779B97F4A7C15L ^ (source.ordinal() + 1) * 0xC2B2AE3D27D4EB4FL);
        random.nextLong();
        int t = Math.max(MIN_GRADE, Math.min(MAX_GRADE, grade));
        int better = Math.min(MAX_GRADE, t + 1);
        List<ItemStack> out = new ArrayList<>();
        Set<String> used = new HashSet<>();
        switch (source) {
            case CHEST -> {
                draw(out, used, player, source, t, random, random.nextInt(100) < 45 ? Kind.WEAPON : Kind.ITEM);
                draw(out, used, player, source, t, random, random.nextBoolean() ? Kind.UTILITY : Kind.HEALING);
                draw(out, used, player, source, t, random, random.nextBoolean() ? Kind.AMMO : Kind.FOOD);
            }
            case HIDDEN_CHEST -> {
                draw(out, used, player, source, better, random, random.nextBoolean() ? Kind.ITEM : Kind.WEAPON);
                draw(out, used, player, source, better, random, random.nextInt(100) < 50 ? Kind.HEART : Kind.UTILITY);
            }
            // To choose one from: a move they don't have yet, against the best of what makes them stronger.
            case BIG_CHEST -> {
                draw(out, used, player, source, t, random, Kind.MOVE);
                if (out.isEmpty()) draw(out, used, player, source, MAX_GRADE, random, Kind.ITEM, Tier.RARE);
                draw(out, used, player, source, MAX_GRADE, random, Kind.WEAPON);
                draw(out, used, player, source, MAX_GRADE, random, Kind.ITEM, Tier.RARE);
            }
            case FIRST_CHEST -> {
                draw(out, used, player, source, t, random, Kind.WEAPON);
                draw(out, used, player, source, t, random, Kind.ITEM);
            }
            // Weapons are in the weapon chest only, and the utilities in a branch's supply chests (james, 2026-12-30).
            case SMALL_CHEST -> {
                draw(out, used, player, source, t, random, Kind.ITEM);
                // Now and then an Update for the Hotfix, never Patches: those are a branch's supplies. Whoever needs no Update finds a passive.
                if (random.nextInt(100) < LootTuning.SMALL_UPDATE) draw(out, used, player, source, t, random, Kind.HEALING);
                if (out.size() < 2) draw(out, used, player, source, t, random, Kind.ITEM);
            }
            case LARGE_CHEST -> {
                for (int i = 0; i < 3; i++) draw(out, used, player, source, better, random, Kind.ITEM, Tier.UNCOMMON);
            }
            case GOLDEN_CHEST -> {
                draw(out, used, player, source, MAX_GRADE, random, Kind.ITEM, Tier.RARE);
                draw(out, used, player, source, MAX_GRADE, random, Kind.ITEM, Tier.RARE);
                draw(out, used, player, source, MAX_GRADE, random, Kind.ITEM, Tier.UNCOMMON);
                draw(out, used, player, source, MAX_GRADE, random, Kind.HEART);
            }
            // Two to choose between, or to carry both. One entry stands for every weapon, so the second asks with a list of its own.
            // The first is what the chest's rarity promises, the second is an ordinary chest's (WeaponLoot.register).
            case WEAPON_CHEST, WEAPON_CHEST_RARE, WEAPON_CHEST_RED -> {
                draw(out, used, player, weapons, t, random, Kind.WEAPON);
                // Never the same one twice, also when the run has shown this player every weapon of the tier before.
                for (int i = 0; i < 20; i++) {
                    List<ItemStack> second = new ArrayList<>();
                    draw(second, new HashSet<>(), player, Source.WEAPON_CHEST, t, random, Kind.WEAPON);
                    if (second.isEmpty() || ItemStack.isSameItemSameComponents(second.get(0), out.get(0))) continue;
                    out.addAll(second);
                    break;
                }
            }
            case MEDICAL_CHEST -> {
                // For Tokens it is sure to make the Hotfix better, as long as it can be.
                if (Hotfix.version(player) < ItemTuning.HOTFIX_VERSIONS) out.add(new ItemStack(ItemModule.UPDATE.get()));
                else draw(out, used, player, source, t, random, Kind.HEALING);
                int before = out.size();
                // And a stack of what lies about for free, even if the first was the same.
                draw(out, new HashSet<>(), player, Source.CHEST, t, random, Kind.HEALING);
                if (out.size() > before) out.get(before).setCount(out.get(before).getCount() * LootTuning.MEDICAL_STACK);
                if (random.nextInt(100) < LootTuning.MEDICAL_HEART) draw(out, used, player, source, t, random, Kind.HEART);
            }
            case SHRINE -> draw(out, used, player, source, t, random, Kind.WEAPON);
            // Mostly passives (james, 2026-12-30): weapons come from the shop and the weapon chests. Now and then one weapon, a good one.
            case EXAM -> {
                boolean weapon = random.nextInt(100) < LootTuning.BOSS_WEAPON && !(inBoss && bossWeaponGiven);
                if (weapon) {
                    draw(out, used, player, source, MAX_GRADE, random, Kind.WEAPON);
                    bossWeaponGiven |= !out.isEmpty();
                }
                draw(out, used, player, source, better, random, Kind.ITEM, Tier.UNCOMMON);
                draw(out, used, player, source, better, random, Kind.ITEM);
                // No weapon: a third passive in its place.
                if (!weapon) draw(out, used, player, source, better, random, Kind.ITEM);
                draw(out, used, player, source, better, random, Kind.HEART);
            }
        }
        return out;
    }

    /** Utilities come at the layer's own grade: deeper in a run, better tiers (docs/UTILITIES.md §3). */
    public static int utilityGrade(int layer) {
        return Math.clamp(layer, MIN_GRADE, MAX_GRADE);
    }

    /** How many utility rolls a supply chest holds. */
    public static final int SUPPLY_UTILITIES = 2;

    /** What a branch's supply chest holds for one player: ammo for a gun user, else food; Patches; and the utilities. */
    public static List<ItemStack> supply(ServerPlayer player, int layer, long seed) {
        return LootOdds.onLayer(layer, () -> {
            boolean gun = player.getInventory().items.stream().anyMatch(GunKit::isGun);
            List<ItemStack> out = new ArrayList<>(List.of(one(player, gun ? Kind.AMMO : Kind.FOOD, 1, seed), one(player, Kind.HEALING, 1, seed)));
            for (int i = 0; i < SUPPLY_UTILITIES; i++) out.add(one(player, Kind.UTILITY, utilityGrade(layer), seed + i * 0x5EEDL));
            out.removeIf(ItemStack::isEmpty);
            return out;
        });
    }

    /** One stack of one kind, or an empty one: the Pacer's drops, and the shop's shelves with nobody in particular (null). */
    public static ItemStack one(@Nullable ServerPlayer player, Kind kind, int grade, long seed) {
        List<ItemStack> out = new ArrayList<>();
        RandomSource random = RandomSource.create(seed * 0x9E3779B97F4A7C15L);
        random.nextLong();
        draw(out, new HashSet<>(), player, Source.CHEST, Math.max(MIN_GRADE, Math.min(MAX_GRADE, grade)), random, kind);
        return out.isEmpty() ? ItemStack.EMPTY : out.get(0);
    }

    private static void draw(List<ItemStack> out, Set<String> used, @Nullable ServerPlayer player, Source source, int grade, RandomSource random, Kind kind) {
        draw(out, used, player, source, grade, random, kind, Tier.COMMON);
    }

    /** @param least of a passive: this tier or better, if there is one they can use. A chest's weapon has its own in {@link WeaponLoot} */
    private static void draw(List<ItemStack> out, Set<String> used, @Nullable ServerPlayer player, Source source, int grade, RandomSource random, Kind kind, Tier least) {
        List<Entry> pool = pool(kind, source, grade, used, false);
        if (player != null) pool.removeIf(entry -> !entry.useful().test(player));
        pool = rollTier(pool, kind, grade, Luck.of(player), random, least);
        if (pool.isEmpty()) pool = pool(kind, source, grade, used, true);
        while (!pool.isEmpty()) {
            double total = 0;
            for (Entry entry : pool) total += weight(player, entry);
            double at = random.nextDouble() * total;
            Entry picked = pool.get(pool.size() - 1);
            for (Entry entry : pool) {
                at -= weight(player, entry);
                if (at < 0) {
                    picked = entry;
                    break;
                }
            }
            used.add(picked.id());
            ItemStack stack;
            try {
                stack = WeaponVersions.found(picked.make().apply(player, random));
            } catch (RuntimeException e) {
                KillClaude.LOGGER.error("Loot entry {} failed", picked.id(), e);
                stack = ItemStack.EMPTY;
            }
            // A duplicate of something that does not stack is a wasted chest: try another.
            boolean owned = player != null && !stack.isEmpty() && !stack.isStackable() && player.getInventory().contains(stack);
            if (!stack.isEmpty() && (!owned || pool.size() == 1)) {
                out.add(stack);
                // A gun you can't feed is no find. The shrine only swaps guns, and in the big chest it comes with the gun they choose.
                if (source != Source.SHRINE && source != Source.BIG_CHEST && GunKit.isGun(stack)) out.addAll(WeaponLoot.ammoFor(stack));
                return;
            }
            pool.remove(picked);
        }
    }

    private static double weight(@Nullable ServerPlayer player, Entry entry) {
        return entry.weight() * WeaponLoot.suits(player, entry.tags());
    }

    /** Of a kind with tiers, the entries of the tier that comes up. If this player can't use any of those, one tier lower, or else higher. */
    private static List<Entry> rollTier(List<Entry> pool, Kind kind, int grade, double luck, RandomSource random, Tier least) {
        if (pool.isEmpty() || pool.get(0).tier() == null) return pool;
        Tier[] tiers = Tier.values();
        int rolled = LootOdds.atLeast(least, LootOdds.CARRIED.roll(grade, held(kind), luck, random)).ordinal();
        List<Integer> order = new ArrayList<>();
        for (int t = rolled; t >= least.ordinal(); t--) order.add(t);
        for (int t = rolled + 1; t < tiers.length; t++) order.add(t);
        for (int t = least.ordinal() - 1; t >= 0; t--) order.add(t);
        for (int t : order) {
            List<Entry> fits = new ArrayList<>(pool);
            fits.removeIf(entry -> entry.tier() != tiers[t]);
            if (!fits.isEmpty()) return fits;
        }
        return pool;
    }

    /** How many items of a kind each tier has, by its ordinal. Also what is locked, so that unlocking never changes the odds of a tier. */
    public static int[] held(Kind kind) {
        int[] held = new int[Tier.values().length];
        for (Entry entry : ENTRIES.values()) if (entry.kind() == kind && entry.tier() != null) held[entry.tier().ordinal()]++;
        return held;
    }

    private static List<Entry> pool(Kind kind, Source source, int grade, Set<String> used, boolean fallback) {
        List<Entry> pool = new ArrayList<>();
        for (Entry entry : ENTRIES.values()) {
            if (entry.kind() == kind && entry.fallback() == fallback && entry.sources().contains(source)
                    && grade >= entry.minGrade() && grade <= entry.maxGrade() && !used.contains(entry.id()) && ItemPool.allows(entry.item())) {
                pool.add(entry);
            }
        }
        return pool;
    }

    /** What already exists, at equal chances, until the items and weapons modules register the real tables. */
    public static void registerFallbacks() {
        for (GunBuilds.GunBuild build : GunBuilds.all()) fallback("gun/" + build.id(), Kind.WEAPON, 1.0, () -> GunBuilds.create(build));
        fallback("blade", Kind.WEAPON, 1.0, () -> new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(com.killclaude.KcIds.BLADE)));
        fallback("ember_wand", Kind.WEAPON, 1.0, () -> new ItemStack(Staffs.EMBER_WAND.get()));
        fallback("frost_wand", Kind.WEAPON, 1.0, () -> new ItemStack(Wands.FROST_WAND.get()));
        fallback("whistle", Kind.WEAPON, 1.0, () -> new ItemStack(SummonModule.WOLF_WHISTLE.get()));
        // A vanilla stand-in: golden apples are absorption.
        fallback("golden_apples", Kind.HEART, 1.0, () -> new ItemStack(Items.GOLDEN_APPLE, 2));
        fallback("beef", Kind.FOOD, 1.0, () -> new ItemStack(Items.COOKED_BEEF, 4));
        fallback("bread", Kind.FOOD, 1.0, () -> new ItemStack(Items.BREAD, 5));
        fallback("bullets", Kind.AMMO, 1.0, () -> GunKit.bullets(32).stream().findFirst().orElse(ItemStack.EMPTY));
    }

    /** Ids of every registered entry, for tests. */
    public static List<String> ids() {
        return List.copyOf(ENTRIES.keySet());
    }
}
