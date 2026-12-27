package com.killclaude.director;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.summon.SummonModule;
import com.killclaude.combat.thrown.ThrownModule;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Every loot roll in a run (docs/FIRST_PLAYABLE.md §5). Levels call {@link #roll}. Items and weapons
 * {@link #register} what can be rolled from their own modules, at mod construction or common setup.
 *
 * <p>What a source gives is a recipe of {@link Kind}s; an entry is then drawn by weight among the
 * entries of that kind whose tiers and sources fit. Same player inventory, source, tier and seed: same
 * result. Entries registered with {@link #fallback} are only used while a kind has no real entry,
 * so the levels work before the other modules land.
 */
public final class LootRolls {
    private LootRolls() {}

    public enum Source {
        CHEST, HIDDEN_CHEST, BIG_CHEST, SHRINE, EXAM,
        /** The main area's chests, which cost Tokens ({@link Economy}). */
        SMALL_CHEST, LARGE_CHEST, GOLDEN_CHEST,
        /** The first of those a player opens in a run, whatever its size: a weapon worth building on. */
        FIRST_CHEST
    }

    /** What sort of thing an entry is. A recipe asks for kinds, so a chest never gives three scrolls. */
    public enum Kind {
        /** Guns, melee, wands, books, the Chakram, summons: something you fight with. */
        WEAPON,
        /** Passive items. */
        ITEM,
        ACCESSORY,
        /** Heart Container and Heart Piece. */
        HEART,
        /** Hotfix, Patch. */
        HEALING,
        /** Scrolls, grenades: used up. */
        CONSUMABLE,
        FOOD,
        AMMO
    }

    public static final int MIN_TIER = 1, MAX_TIER = 3;

    /**
     * @param id      unique, for logs and to replace an earlier entry of the same id
     * @param minTier lowest loot tier it appears at (1-3)
     * @param maxTier highest
     * @param weight  relative to the other entries of its kind
     * @param make    builds the stack; may return an empty one to be skipped
     */
    public record Entry(String id, Kind kind, int minTier, int maxTier, double weight, Set<Source> sources,
            BiFunction<ServerPlayer, RandomSource, ItemStack> make, boolean fallback) {}

    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();

    /** An entry any source can give. */
    public static void register(String id, Kind kind, int minTier, int maxTier, double weight, Supplier<ItemStack> make) {
        register(new Entry(id, kind, minTier, maxTier, weight, EnumSet.allOf(Source.class), (player, random) -> make.get(), false));
    }

    public static synchronized void register(Entry entry) {
        if (entry.minTier() < MIN_TIER || entry.maxTier() > MAX_TIER || entry.minTier() > entry.maxTier() || !(entry.weight() > 0)) {
            throw new IllegalArgumentException("Bad loot entry " + entry.id());
        }
        ENTRIES.put(entry.id(), entry);
    }

    private static void fallback(String id, Kind kind, double weight, Supplier<ItemStack> make) {
        register(new Entry("fallback/" + id, kind, MIN_TIER, MAX_TIER, weight, EnumSet.allOf(Source.class), (player, random) -> make.get(), true));
    }

    /**
     * Rolls one source's loot.
     *
     * @param player whose inventory the roll looks at: kinds and guns they lack come first
     * @param tier   1-3; clamped
     * @param seed   the run's seed mixed with something unique to the source, so a run can be replayed
     */
    public static List<ItemStack> roll(ServerPlayer player, Source source, int tier, long seed) {
        // Neighbouring seeds must not give neighbouring rolls.
        RandomSource random = RandomSource.create(seed * 0x9E3779B97F4A7C15L ^ (source.ordinal() + 1) * 0xC2B2AE3D27D4EB4FL);
        random.nextLong();
        int t = Math.max(MIN_TIER, Math.min(MAX_TIER, tier));
        int better = Math.min(MAX_TIER, t + 1);
        List<ItemStack> out = new ArrayList<>();
        Set<String> used = new HashSet<>();
        switch (source) {
            case CHEST -> {
                draw(out, used, player, source, t, random, random.nextInt(100) < 45 ? Kind.WEAPON : random.nextInt(100) < 75 ? Kind.ITEM : Kind.ACCESSORY);
                draw(out, used, player, source, t, random, random.nextBoolean() ? Kind.CONSUMABLE : Kind.HEALING);
                draw(out, used, player, source, t, random, random.nextBoolean() ? Kind.AMMO : Kind.FOOD);
            }
            case HIDDEN_CHEST -> {
                draw(out, used, player, source, better, random, random.nextBoolean() ? Kind.ITEM : Kind.WEAPON);
                draw(out, used, player, source, better, random, random.nextInt(100) < 50 ? Kind.HEART : Kind.CONSUMABLE);
            }
            case BIG_CHEST -> {
                draw(out, used, player, source, better, random, Kind.WEAPON);
                draw(out, used, player, source, better, random, Kind.ITEM);
                draw(out, used, player, source, t, random, Kind.HEALING);
            }
            case FIRST_CHEST -> {
                draw(out, used, player, source, t, random, Kind.WEAPON);
                draw(out, used, player, source, t, random, Kind.ITEM);
            }
            case SMALL_CHEST -> {
                draw(out, used, player, source, t, random, random.nextInt(100) < 45 ? Kind.WEAPON : Kind.ITEM);
                draw(out, used, player, source, t, random, random.nextInt(100) < 40 ? Kind.ACCESSORY : random.nextBoolean() ? Kind.CONSUMABLE : Kind.HEALING);
            }
            case LARGE_CHEST -> {
                draw(out, used, player, source, better, random, Kind.WEAPON);
                draw(out, used, player, source, better, random, Kind.ITEM);
                draw(out, used, player, source, better, random, random.nextBoolean() ? Kind.ACCESSORY : Kind.CONSUMABLE);
            }
            case GOLDEN_CHEST -> {
                draw(out, used, player, source, MAX_TIER, random, Kind.WEAPON);
                draw(out, used, player, source, MAX_TIER, random, Kind.ITEM);
                draw(out, used, player, source, MAX_TIER, random, Kind.ITEM);
                draw(out, used, player, source, MAX_TIER, random, Kind.HEART);
            }
            case SHRINE -> draw(out, used, player, source, t, random, Kind.WEAPON);
            case EXAM -> {
                draw(out, used, player, source, better, random, Kind.WEAPON);
                draw(out, used, player, source, better, random, Kind.ITEM);
                draw(out, used, player, source, better, random, Kind.HEART);
            }
        }
        return out;
    }

    /** One stack of one kind, or an empty one: the Pacer's drops. */
    public static ItemStack one(ServerPlayer player, Kind kind, int tier, long seed) {
        List<ItemStack> out = new ArrayList<>();
        RandomSource random = RandomSource.create(seed * 0x9E3779B97F4A7C15L);
        random.nextLong();
        draw(out, new HashSet<>(), player, Source.CHEST, Math.max(MIN_TIER, Math.min(MAX_TIER, tier)), random, kind);
        return out.isEmpty() ? ItemStack.EMPTY : out.get(0);
    }

    private static void draw(List<ItemStack> out, Set<String> used, ServerPlayer player, Source source, int tier, RandomSource random, Kind kind) {
        List<Entry> pool = pool(kind, source, tier, used, false);
        if (pool.isEmpty()) pool = pool(kind, source, tier, used, true);
        while (!pool.isEmpty()) {
            double total = 0;
            for (Entry entry : pool) total += entry.weight();
            double at = random.nextDouble() * total;
            Entry picked = pool.get(pool.size() - 1);
            for (Entry entry : pool) {
                at -= entry.weight();
                if (at < 0) {
                    picked = entry;
                    break;
                }
            }
            used.add(picked.id());
            ItemStack stack;
            try {
                stack = picked.make().apply(player, random);
            } catch (RuntimeException e) {
                KillClaude.LOGGER.error("Loot entry {} failed", picked.id(), e);
                stack = ItemStack.EMPTY;
            }
            // A duplicate of something that does not stack is a wasted chest: try another.
            boolean owned = !stack.isEmpty() && !stack.isStackable() && player.getInventory().contains(stack);
            if (!stack.isEmpty() && (!owned || pool.size() == 1)) {
                out.add(stack);
                // A gun you can't feed is no find. The shrine only swaps guns, so it adds nothing.
                if (source != Source.SHRINE && GunKit.isGun(stack)) out.addAll(WeaponLoot.ammoFor(stack));
                return;
            }
            pool.remove(picked);
        }
    }

    private static List<Entry> pool(Kind kind, Source source, int tier, Set<String> used, boolean fallback) {
        List<Entry> pool = new ArrayList<>();
        for (Entry entry : ENTRIES.values()) {
            if (entry.kind() == kind && entry.fallback() == fallback && entry.sources().contains(source)
                    && tier >= entry.minTier() && tier <= entry.maxTier() && !used.contains(entry.id())) {
                pool.add(entry);
            }
        }
        return pool;
    }

    /** What already exists, at equal chances, until the items and weapons modules register the real tables. */
    public static void registerFallbacks() {
        for (GunBuilds.GunBuild build : GunBuilds.pool()) fallback("gun/" + build.id(), Kind.WEAPON, 1.0, () -> GunBuilds.create(build));
        fallback("blade", Kind.WEAPON, 1.0, () -> new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(com.killclaude.KcIds.BLADE)));
        fallback("chakram", Kind.WEAPON, 1.0, () -> new ItemStack(ThrownModule.CHAKRAM.get()));
        fallback("ember_wand", Kind.WEAPON, 1.0, () -> new ItemStack(SpellModule.EMBER_WAND.get()));
        fallback("frost_wand", Kind.WEAPON, 1.0, () -> new ItemStack(SpellModule.FROST_WAND.get()));
        fallback("echo_wand", Kind.WEAPON, 1.0, () -> new ItemStack(SpellModule.ECHO_WAND.get()));
        fallback("static_wand", Kind.WEAPON, 1.0, () -> new ItemStack(SpellModule.STATIC_WAND.get()));
        fallback("book_cold", Kind.WEAPON, 1.0, () -> new ItemStack(SpellModule.BOOK_OF_COLD_STORAGE.get()));
        fallback("book_fork", Kind.WEAPON, 1.0, () -> new ItemStack(SpellModule.BOOK_OF_FORK_BOMB.get()));
        fallback("book_fire", Kind.WEAPON, 1.0, () -> new ItemStack(SpellModule.BOOK_OF_FIREWALL.get()));
        fallback("whistle", Kind.WEAPON, 1.0, () -> new ItemStack(SummonModule.WOLF_WHISTLE.get()));
        fallback("interrupt", Kind.CONSUMABLE, 2.0, () -> new ItemStack(SpellModule.SCROLL_OF_INTERRUPT.get(), 2));
        fallback("pulse", Kind.CONSUMABLE, 1.0, () -> new ItemStack(SpellModule.SCROLL_OF_PULSE.get(), 2));
        fallback("blink", Kind.CONSUMABLE, 1.0, () -> new ItemStack(SpellModule.SCROLL_OF_BLINK.get(), 2));
        fallback("snapshot", Kind.CONSUMABLE, 1.0, () -> new ItemStack(SpellModule.SCROLL_OF_SNAPSHOT.get(), 1));
        fallback("hard_reset", Kind.CONSUMABLE, 1.0, () -> new ItemStack(ThrownModule.HARD_RESET.get(), 3));
        fallback("rate_limiter", Kind.CONSUMABLE, 1.0, () -> new ItemStack(ThrownModule.RATE_LIMITER.get(), 3));
        // Vanilla stand-ins: armour is damage reduction in a zone, golden apples are absorption.
        fallback("iron_helmet", Kind.ITEM, 1.0, () -> new ItemStack(Items.IRON_HELMET));
        fallback("iron_chestplate", Kind.ITEM, 1.0, () -> new ItemStack(Items.IRON_CHESTPLATE));
        fallback("iron_leggings", Kind.ITEM, 1.0, () -> new ItemStack(Items.IRON_LEGGINGS));
        fallback("iron_boots", Kind.ITEM, 1.0, () -> new ItemStack(Items.IRON_BOOTS));
        fallback("shield", Kind.ACCESSORY, 1.0, () -> new ItemStack(Items.SHIELD));
        fallback("golden_apple", Kind.HEALING, 1.0, () -> new ItemStack(Items.GOLDEN_APPLE));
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
