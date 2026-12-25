package com.killclaude.combat.loot;

import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunBuilds.GunBuild;
import com.killclaude.combat.gun.GunBuilds.Tier;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.summon.SummonModule;
import com.killclaude.combat.thrown.ThrownModule;
import com.killclaude.combat.weapon.KitRegistry;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Every weapon, gun build and spell item that can drop, and how one is rolled (arsenal §12). An item's
 * loot tier is its own rarity, so the colour of its name always tells the truth. A roll picks the
 * rarity first (by loot tier), then the kind, then the item, so 40 guns don't crowd out 5 wands.
 */
public final class WeaponLoot {
    private WeaponLoot() {}

    /** What an entry is, and how often that kind is rolled relative to the others. */
    public enum Kind {
        GUN(42, true), MELEE_THROWN(12, true), WAND(16, true), SUMMON(8, true),
        BOOK(8, false), SCROLL(8, false), GRENADE(6, false);

        final double weight;
        /** Something you fight with all the time, as opposed to a supply you use up or save. */
        public final boolean weapon;

        Kind(double weight, boolean weapon) {
            this.weight = weight;
            this.weapon = weapon;
        }
    }

    public record Entry(String id, Kind kind, Tier tier, Supplier<ItemStack> stack) {}

    private static @Nullable List<Entry> entries;

    /** The whole pool. Built on first use, after registration. */
    public static synchronized List<Entry> all() {
        if (entries != null) return entries;
        List<Entry> out = new ArrayList<>();
        for (GunBuild build : GunBuilds.all()) out.add(new Entry(build.id(), Kind.GUN, build.tier(), () -> GunBuilds.create(build)));

        add(out, Kind.MELEE_THROWN, () -> new ItemStack(KitRegistry.BLADE.get()));
        add(out, Kind.MELEE_THROWN, () -> new ItemStack(ThrownModule.CHAKRAM.get()));

        add(out, Kind.WAND, () -> new ItemStack(SpellModule.SPARK_WAND.get()));
        add(out, Kind.WAND, () -> new ItemStack(SpellModule.EMBER_WAND.get()));
        add(out, Kind.WAND, () -> new ItemStack(SpellModule.FROST_WAND.get()));
        add(out, Kind.WAND, () -> new ItemStack(SpellModule.ECHO_WAND.get()));
        add(out, Kind.WAND, () -> new ItemStack(SpellModule.STATIC_WAND.get()));

        add(out, Kind.SUMMON, () -> new ItemStack(SummonModule.TAGGING_WHIP.get()));
        add(out, Kind.SUMMON, () -> new ItemStack(SummonModule.WOLF_WHISTLE.get()));

        add(out, Kind.BOOK, () -> new ItemStack(SpellModule.BOOK_OF_FORK_BOMB.get()));
        add(out, Kind.BOOK, () -> new ItemStack(SpellModule.BOOK_OF_FIREWALL.get()));
        add(out, Kind.BOOK, () -> new ItemStack(SpellModule.BOOK_OF_COLD_STORAGE.get()));

        add(out, Kind.SCROLL, () -> new ItemStack(SpellModule.SCROLL_OF_PULSE.get(), 3));
        add(out, Kind.SCROLL, () -> new ItemStack(SpellModule.SCROLL_OF_INTERRUPT.get(), 1));
        add(out, Kind.SCROLL, () -> new ItemStack(SpellModule.SCROLL_OF_BLINK.get(), 3));
        add(out, Kind.SCROLL, () -> new ItemStack(SpellModule.SCROLL_OF_SNAPSHOT.get(), 2));

        add(out, Kind.GRENADE, () -> new ItemStack(ThrownModule.HARD_RESET.get(), 4));
        add(out, Kind.GRENADE, () -> new ItemStack(ThrownModule.RATE_LIMITER.get(), 3));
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
     * One piece of weapon loot: a weapon or supply, plus bullets if it is a gun.
     *
     * @param player   who it is for (never a weapon they already carry), or null for anyone
     * @param lootTier 1 to 3
     */
    public static List<ItemStack> roll(@Nullable Player player, int lootTier, RandomSource random) {
        Entry entry = pick(player, lootTier, random);
        ItemStack stack = entry.stack().get();
        List<ItemStack> out = new ArrayList<>();
        out.add(stack);
        if (entry.kind() == Kind.GUN) out.addAll(ammoFor(stack));
        return out;
    }

    /** The bullets that come with a looted gun. */
    public static List<ItemStack> ammoFor(ItemStack gun) {
        int rounds = GunKit.magazineCapacity(gun) * LootTuning.AMMO_MAGAZINES;
        return GunKit.bullets(Math.clamp(rounds, LootTuning.AMMO_MIN, LootTuning.AMMO_MAX));
    }

    public static Entry pick(@Nullable Player player, int lootTier, RandomSource random) {
        Tier tier = pickTier(lootTier, random);
        Set<String> carried = new HashSet<>();
        int weapons = 0;
        if (player != null) {
            Map<String, Kind> kinds = new java.util.HashMap<>();
            for (Entry e : all()) kinds.put(e.id(), e.kind());
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (stack.isEmpty()) continue;
                String id = idOf(stack);
                Kind kind = kinds.get(id);
                if (GunKit.isGun(stack) || (kind != null && kind.weapon)) {
                    weapons++;
                    carried.add(id);
                } else if (kind == Kind.BOOK) {
                    carried.add(id);
                }
            }
        }
        Map<Kind, List<Entry>> byKind = new EnumMap<>(Kind.class);
        for (Entry e : all()) {
            if (e.tier() == tier && !carried.contains(e.id())) byKind.computeIfAbsent(e.kind(), k -> new ArrayList<>()).add(e);
        }
        if (byKind.isEmpty()) {
            // Someone who owns a whole tier: repeats are fine.
            for (Entry e : all()) if (e.tier() == tier) byKind.computeIfAbsent(e.kind(), k -> new ArrayList<>()).add(e);
        }
        double total = 0;
        for (Kind kind : byKind.keySet()) total += weight(kind, weapons);
        double at = random.nextDouble() * total;
        List<Entry> pool = null;
        for (Map.Entry<Kind, List<Entry>> e : byKind.entrySet()) {
            pool = e.getValue();
            at -= weight(e.getKey(), weapons);
            if (at < 0) break;
        }
        return pool.get(random.nextInt(pool.size()));
    }

    /** A gun's build id, otherwise the item's id. */
    private static String idOf(ItemStack stack) {
        String build = GunBuilds.buildId(stack);
        return build != null ? build : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    private static double weight(Kind kind, int weaponsCarried) {
        if (!kind.weapon && weaponsCarried <= LootTuning.FEW_WEAPONS) return kind.weight * LootTuning.FEW_WEAPONS_SUPPLY_FACTOR;
        if (kind.weapon && weaponsCarried >= LootTuning.MANY_WEAPONS) return kind.weight * LootTuning.MANY_WEAPONS_FACTOR;
        return kind.weight;
    }

    static Tier pickTier(int lootTier, RandomSource random) {
        int[] weights = LootTuning.RARITY_WEIGHTS[Math.clamp(lootTier, 1, LootTuning.RARITY_WEIGHTS.length) - 1];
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
        for (GunBuild build : GunBuilds.all()) {
            if (build.tier() == tier && !build.id().equals(old)) pool.add(build);
        }
        return pool.get(random.nextInt(pool.size()));
    }
}
