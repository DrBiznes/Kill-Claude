package com.killclaude.combat.loot;

import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunBuilds.GunBuild;
import com.killclaude.combat.gun.GunBuilds.Tier;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.thrown.ThrownModule;
import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.director.LootRolls;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The pool: every weapon, gun and spell item that can drop, and how one is rolled (arsenal §12). An item's
 * loot tier is its own rarity, so the colour of its name always tells the truth. A roll picks the
 * rarity first (by loot tier), then the kind, then the item, so a long list of one kind doesn't crowd out another.
 */
public final class WeaponLoot {
    private WeaponLoot() {}

    /** What an entry is, and how often that kind is rolled relative to the others. */
    public enum Kind {
        GUN(45, true, true), MELEE_THROWN(12, true, true), WAND(30, true, true), SUMMON(8, true, true),
        BOOK(13, false, true), SCROLL(60, false, false), GRENADE(40, false, false);

        final double weight;
        /** Something you fight with all the time, as opposed to one you use up or save. */
        final boolean weapon;
        /** One is enough: never offered to someone who carries it. */
        final boolean unique;

        Kind(double weight, boolean weapon, boolean unique) {
            this.weight = weight;
            this.weapon = weapon;
            this.unique = unique;
        }
    }

    public static final Set<Kind> WEAPONS = Set.of(Kind.GUN, Kind.MELEE_THROWN, Kind.WAND, Kind.SUMMON, Kind.BOOK);
    public static final Set<Kind> SUPPLIES = Set.of(Kind.SCROLL, Kind.GRENADE);

    public record Entry(String id, Kind kind, Tier tier, Supplier<ItemStack> stack) {}

    private static @Nullable List<Entry> entries;

    /** The whole pool. Built on first use, after registration. */
    public static synchronized List<Entry> all() {
        if (entries != null) return entries;
        List<Entry> out = new ArrayList<>();
        for (GunBuild build : GunBuilds.pool()) out.add(new Entry(build.id(), Kind.GUN, build.tier(), () -> GunBuilds.create(build)));

        add(out, Kind.MELEE_THROWN, () -> new ItemStack(KitRegistry.BLADE.get()));
        add(out, Kind.MELEE_THROWN, () -> new ItemStack(ThrownModule.CHAKRAM.get()));

        add(out, Kind.WAND, () -> new ItemStack(SpellModule.SPARK_WAND.get()));
        add(out, Kind.WAND, () -> new ItemStack(SpellModule.EMBER_WAND.get()));
        add(out, Kind.WAND, () -> new ItemStack(SpellModule.FROST_WAND.get()));
        add(out, Kind.WAND, () -> new ItemStack(SpellModule.ECHO_WAND.get()));
        add(out, Kind.WAND, () -> new ItemStack(SpellModule.STATIC_WAND.get()));

        // Benched for playtest two (2026-12-27): Wolf Whistle and Tagging Whip (Kind.SUMMON), and the Rate Limiter grenade.

        add(out, Kind.BOOK, () -> new ItemStack(SpellModule.BOOK_OF_FORK_BOMB.get()));
        add(out, Kind.BOOK, () -> new ItemStack(SpellModule.BOOK_OF_FIREWALL.get()));
        add(out, Kind.BOOK, () -> new ItemStack(SpellModule.BOOK_OF_COLD_STORAGE.get()));

        add(out, Kind.SCROLL, () -> new ItemStack(SpellModule.SCROLL_OF_PULSE.get(), 3));
        add(out, Kind.SCROLL, () -> new ItemStack(SpellModule.SCROLL_OF_INTERRUPT.get(), 1));
        add(out, Kind.SCROLL, () -> new ItemStack(SpellModule.SCROLL_OF_BLINK.get(), 3));
        add(out, Kind.SCROLL, () -> new ItemStack(SpellModule.SCROLL_OF_SNAPSHOT.get(), 2));

        add(out, Kind.GRENADE, () -> new ItemStack(ThrownModule.HARD_RESET.get(), 4));
        entries = List.copyOf(out);
        return entries;
    }

    private static void add(List<Entry> out, Kind kind, Supplier<ItemStack> stack) {
        ItemStack sample = stack.get();
        out.add(new Entry(BuiltInRegistries.ITEM.getKey(sample.getItem()).getPath(), kind, tierOf(sample), stack));
    }

    /** The tier an item shows by its name colour. */
    public static Tier tierOf(ItemStack stack) {
        for (Tier tier : Tier.values()) {
            if (tier.vanilla == stack.getRarity()) return tier;
        }
        return Tier.COMMON;
    }

    // --- Rolling --------------------------------------------------------------------------------------

    /**
     * Fills {@link LootRolls}' WEAPON and CONSUMABLE kinds. One entry per loot tier rather than one per
     * item, because the rarity odds change with the tier; {@link #pick} chooses the item. The shrine
     * source only ever gives guns.
     */
    static void register() {
        Set<LootRolls.Source> chests = EnumSet.complementOf(EnumSet.of(LootRolls.Source.SHRINE, LootRolls.Source.FIRST_CHEST));
        for (int tier = LootRolls.MIN_TIER; tier <= LootRolls.MAX_TIER; tier++) {
            entry("weapons", LootRolls.Kind.WEAPON, tier, chests, WEAPONS);
            entry("supplies", LootRolls.Kind.CONSUMABLE, tier, chests, SUPPLIES);
            entry("guns", LootRolls.Kind.WEAPON, tier, EnumSet.of(LootRolls.Source.SHRINE), EnumSet.of(Kind.GUN));
        }
        LootRolls.register(new LootRolls.Entry("weapons/first_find", LootRolls.Kind.WEAPON, LootRolls.MIN_TIER, LootRolls.MAX_TIER, 1.0,
                EnumSet.of(LootRolls.Source.FIRST_CHEST), (player, random) -> pick(player, roll(LootTuning.FIRST_FIND_WEIGHTS, random), random, WEAPONS).stack().get(), false));
    }

    private static void entry(String id, LootRolls.Kind kind, int tier, Set<LootRolls.Source> sources, Set<Kind> kinds) {
        LootRolls.register(new LootRolls.Entry("weapons/" + id + tier, kind, tier, tier, 1.0, sources,
                (player, random) -> pick(player, tier, random, kinds).stack().get(), false));
    }

    /** The bullets that come with a looted gun. */
    public static List<ItemStack> ammoFor(ItemStack gun) {
        int rounds = GunKit.magazineCapacity(gun) * LootTuning.AMMO_MAGAZINES;
        return GunKit.bullets(Math.clamp(rounds, LootTuning.AMMO_MIN, LootTuning.AMMO_MAX));
    }

    /**
     * One item of these kinds.
     *
     * @param player   who it is for (never a weapon or book they already carry, unless nothing else fits), or null for anyone
     * @param lootTier 1 to 3
     */
    public static Entry pick(@Nullable Player player, int lootTier, RandomSource random, Set<Kind> kinds) {
        return pick(player, pickTier(lootTier, random), random, kinds);
    }

    private static Entry pick(@Nullable Player player, Tier rolled, RandomSource random, Set<Kind> kinds) {
        Set<String> carried = new HashSet<>();
        int weapons = 0;
        if (player != null) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (stack.isEmpty()) continue;
                String id = idOf(stack);
                carried.add(id);
                if (GunKit.isGun(stack) || all().stream().anyMatch(e -> e.kind().weapon && e.id().equals(id))) weapons++;
            }
        }
        boolean books = player == null || weapons > LootTuning.FEW_WEAPONS;
        // A tier with nothing left to offer passes to the one above, then to the ones below: a small pool should never punish a roll.
        Tier[] tiers = Tier.values();
        List<Tier> order = new ArrayList<>();
        for (int t = rolled.ordinal(); t < tiers.length; t++) order.add(tiers[t]);
        for (int t = rolled.ordinal() - 1; t >= 0; t--) order.add(tiers[t]);
        for (Tier tier : order) {
            Entry entry = draw(random, e -> e.tier() == tier && kinds.contains(e.kind()) && (books || e.kind() != Kind.BOOK)
                    && (!e.kind().unique || !carried.contains(e.id())));
            if (entry != null) return entry;
        }
        // Someone who owns everything: repeats are fine.
        return java.util.Objects.requireNonNull(draw(random, e -> kinds.contains(e.kind())), "no weapon loot of kinds " + kinds);
    }

    /** By kind weight first, then evenly within the kind. */
    private static @Nullable Entry draw(RandomSource random, Predicate<Entry> fits) {
        Map<Kind, List<Entry>> byKind = new EnumMap<>(Kind.class);
        double total = 0;
        for (Entry e : all()) {
            if (!fits.test(e)) continue;
            if (!byKind.containsKey(e.kind())) total += e.kind().weight;
            byKind.computeIfAbsent(e.kind(), k -> new ArrayList<>()).add(e);
        }
        double at = random.nextDouble() * total;
        List<Entry> pool = null;
        for (Map.Entry<Kind, List<Entry>> e : byKind.entrySet()) {
            pool = e.getValue();
            at -= e.getKey().weight;
            if (at < 0) break;
        }
        return pool == null ? null : pool.get(random.nextInt(pool.size()));
    }

    /** A gun's build id, otherwise the item's id. */
    private static String idOf(ItemStack stack) {
        String build = GunBuilds.buildId(stack);
        return build != null ? build : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    static Tier pickTier(int lootTier, RandomSource random) {
        return roll(LootTuning.RARITY_WEIGHTS[Math.clamp(lootTier, 1, LootTuning.RARITY_WEIGHTS.length) - 1], random);
    }

    private static Tier roll(int[] weights, RandomSource random) {
        int total = 0;
        for (int w : weights) total += w;
        int at = random.nextInt(total);
        for (Tier tier : Tier.values()) {
            at -= weights[tier.ordinal()];
            if (at < 0) return tier;
        }
        return Tier.COMMON;
    }

    // --- Reroll Shrine --------------------------------------------------------------------------------

    /** The shrine takes any gun that isn't a starting weapon. */
    public static boolean canReroll(ItemStack gun) {
        return GunKit.isGun(gun) && !GunKit.isStarter(gun);
    }

    /** A different gun, of the same tier or one higher (COMBAT §2.2a). */
    public static GunBuild reroll(ItemStack offered, int layer, RandomSource random) {
        double[] chances = LootTuning.REROLL_UPGRADE_CHANCE;
        Tier tier = tierOf(offered);
        Tier[] tiers = Tier.values();
        if (tier.ordinal() + 1 < tiers.length && random.nextDouble() < chances[Math.clamp(layer, 1, chances.length) - 1]) {
            tier = tiers[tier.ordinal() + 1];
        }
        String old = GunBuilds.buildId(offered);
        List<GunBuild> pool = new ArrayList<>();
        // The only gun of its tier goes one up instead.
        for (int t = tier.ordinal(); t < tiers.length && pool.isEmpty(); t++) {
            for (GunBuild build : GunBuilds.pool()) {
                if (build.tier() == tiers[t] && !build.id().equals(old)) pool.add(build);
            }
        }
        if (pool.isEmpty()) pool.addAll(GunBuilds.pool());
        return pool.get(random.nextInt(pool.size()));
    }
}
