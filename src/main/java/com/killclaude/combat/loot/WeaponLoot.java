package com.killclaude.combat.loot;

import com.killclaude.combat.Luck;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunBuilds.GunBuild;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.reply.ReplyModule;
import com.killclaude.combat.spell.SpellItems;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.thrown.ThrownModule;
import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.director.LootOdds;
import com.killclaude.director.LootRolls;
import com.killclaude.items.BuildTag;
import com.killclaude.items.ItemServer;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Passive;
import com.killclaude.items.Tier;
import com.killclaude.meta.unlock.ItemPool;
import com.killclaude.run.kits.Loadouts;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The pool: every weapon, gun and spell item that can drop, and how one is rolled (docs/TIERS.md §3). A roll picks
 * the tier first ({@link LootOdds}), then the kind, then the item, so a long list of one kind doesn't crowd out another.
 */
public final class WeaponLoot {
    private WeaponLoot() {}

    /** What an entry is, and how often that kind is rolled relative to the others. */
    public enum Kind {
        GUN(45, true, BuildTag.GUN), MELEE_THROWN(12, true, BuildTag.MELEE), WAND(30, true, BuildTag.WAND),
        SUMMON(8, true, BuildTag.MELEE), BOOK(13, false, BuildTag.BOOK);

        final double weight;
        /** Something you fight with all the time, as opposed to one you use up or save. */
        final boolean weapon;
        /** The tag every weapon of the kind has. */
        final BuildTag tag;

        Kind(double weight, boolean weapon, BuildTag tag) {
            this.weight = weight;
            this.weapon = weapon;
            this.tag = tag;
        }
    }

    public static final Set<Kind> WEAPONS = Set.of(Kind.GUN, Kind.MELEE_THROWN, Kind.WAND, Kind.SUMMON, Kind.BOOK);

    /** What a weapon chest, a shop or a boss gives: no books, which wait in a branch's supply chests (docs/CHESTS.md §2). */
    public static final Set<Kind> FIGHTING = Set.of(Kind.GUN, Kind.MELEE_THROWN, Kind.WAND, Kind.SUMMON);

    /** @param tags what it is: its kind, and what it says for itself (docs/TIERS.md §6a) */
    public record Entry(String id, Kind kind, Tier tier, Set<BuildTag> tags, Supplier<ItemStack> stack) {}

    private static @Nullable List<Entry> entries;

    /** The whole pool. Built on first use, after registration. */
    public static synchronized List<Entry> all() {
        if (entries != null) return entries;
        List<Entry> out = new ArrayList<>();
        for (GunBuild build : GunBuilds.all()) out.add(new Entry(build.id(), Kind.GUN, build.tier(), with(Kind.GUN, build.tags()), () -> GunBuilds.create(build)));

        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.RAPID), () -> new ItemStack(KitRegistry.BLADE.get()));
        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.RAPID), () -> new ItemStack(MeleeModule.POINTER.get()));
        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.RAPID, BuildTag.AREA), () -> new ItemStack(MeleeModule.TAB_AND_SHIFT.get()));
        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), () -> new ItemStack(MeleeModule.LEGACY_CODE.get()));
        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.RAPID, BuildTag.AREA), () -> new ItemStack(ReplyModule.REPLY_ALL.get()));
        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.AREA), () -> new ItemStack(MeleeModule.GIT_PULL.get()));
        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), () -> new ItemStack(MeleeModule.BAN_HAMMER.get()));
        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.RAPID, BuildTag.AREA), () -> new ItemStack(MeleeModule.ZERO_LATENCY.get()));
        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), () -> new ItemStack(MeleeModule.SINGULARITY.get()));
        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.RAPID, BuildTag.AREA), () -> new ItemStack(MeleeModule.HARD_FORK.get()));
        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.RAPID), () -> new ItemStack(MeleeModule.BACKSLASH.get()));
        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.HEAVY), () -> new ItemStack(MeleeModule.BRUTE_FORCE.get()));
        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.AREA), () -> new ItemStack(MeleeModule.CRON_JOB.get()));
        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.RAPID), () -> new ItemStack(MeleeModule.PING.get()));
        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.HEAVY), () -> new ItemStack(MeleeModule.FORCE_QUIT.get()));
        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.AREA), () -> new ItemStack(MeleeModule.DAISY_CHAIN.get()));

        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.RAPID), () -> new ItemStack(ThrownModule.CHERRY_PICKS.get()));
        add(out, Kind.MELEE_THROWN, BuildTag.of(BuildTag.HEAVY), () -> new ItemStack(ThrownModule.THROW_EXCEPTION.get()));

        add(out, Kind.WAND, BuildTag.of(BuildTag.RAPID), () -> new ItemStack(SpellModule.SPARK_WAND.get()));
        add(out, Kind.WAND, BuildTag.of(BuildTag.AREA, BuildTag.HEAVY, BuildTag.EFFECT), () -> new ItemStack(SpellModule.EMBER_WAND.get()));
        add(out, Kind.WAND, BuildTag.of(BuildTag.AREA, BuildTag.EFFECT), () -> new ItemStack(SpellModule.FROST_WAND.get()));
        add(out, Kind.WAND, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), () -> new ItemStack(SpellModule.HEAVY_LOAD.get()));
        add(out, Kind.WAND, BuildTag.of(BuildTag.RAPID, BuildTag.AREA, BuildTag.EFFECT), () -> new ItemStack(SpellModule.DARK_MODE.get()));
        add(out, Kind.WAND, BuildTag.of(BuildTag.RAPID), () -> new ItemStack(SpellModule.PROMPT_WAND.get()));
        add(out, Kind.WAND, BuildTag.of(BuildTag.RAPID, BuildTag.AREA, BuildTag.CHANCE), () -> new ItemStack(SpellModule.STACK_OVERFLOW.get()));
        add(out, Kind.WAND, BuildTag.of(BuildTag.RAPID, BuildTag.AREA), () -> new ItemStack(SpellModule.CALLBACK.get()));
        add(out, Kind.WAND, BuildTag.of(BuildTag.RAPID, BuildTag.AREA), () -> new ItemStack(SpellModule.BUBBLE_SORT.get()));
        add(out, Kind.WAND, BuildTag.of(BuildTag.HEAVY), () -> new ItemStack(SpellModule.EXTENDED_THINKING.get()));
        add(out, Kind.WAND, BuildTag.of(BuildTag.RAPID, BuildTag.AREA, BuildTag.EFFECT), () -> new ItemStack(SpellModule.SPIN_LOCK.get()));
        add(out, Kind.WAND, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA, BuildTag.EFFECT), () -> new ItemStack(SpellModule.FLOATING_POINT.get()));
        add(out, Kind.WAND, BuildTag.of(BuildTag.RAPID, BuildTag.AREA, BuildTag.EFFECT), () -> new ItemStack(SpellModule.OVERCLOCK.get()));
        add(out, Kind.WAND, BuildTag.of(BuildTag.HEAVY, BuildTag.AREA), () -> new ItemStack(SpellModule.CUTTING_EDGE.get()));

        // Benched for playtest two (2026-12-27): Wolf Whistle and Tagging Whip (Kind.SUMMON).

        add(out, Kind.BOOK, BuildTag.of(BuildTag.AREA), () -> new ItemStack(SpellModule.BOOK_OF_GARBAGE_COLLECTION.get()));
        add(out, Kind.BOOK, BuildTag.of(BuildTag.AREA, BuildTag.RAPID), () -> new ItemStack(SpellModule.BOOK_OF_FULL_ATTENTION.get()));

        entries = List.copyOf(out);
        return entries;
    }

    private static void add(List<Entry> out, Kind kind, Set<BuildTag> tags, Supplier<ItemStack> stack) {
        ItemStack sample = stack.get();
        out.add(new Entry(BuiltInRegistries.ITEM.getKey(sample.getItem()).getPath(), kind, java.util.Objects.requireNonNull(ItemTiers.byRarity(sample.getRarity()), "tier"), with(kind, tags), stack));
    }

    private static Set<BuildTag> with(Kind kind, Set<BuildTag> tags) {
        EnumSet<BuildTag> all = EnumSet.of(kind.tag);
        all.addAll(tags);
        return Collections.unmodifiableSet(all);
    }

    /** What a weapon is. A gun that is no build is just a gun; none for what is no weapon. Use {@link BuildTag#of(ItemStack)}. */
    public static Set<BuildTag> tags(ItemStack stack) {
        String id = idOf(stack);
        for (Entry entry : all()) if (entry.id().equals(id)) return entry.tags();
        return GunKit.isGun(stack) ? BuildTag.of(BuildTag.GUN) : Set.of();
    }

    private static @Nullable Set<String> ids;

    /** Any gun, or a weapon or spell item of the pool. */
    public static synchronized boolean isWeapon(ItemStack stack) {
        if (ids == null) ids = all().stream().map(Entry::id).collect(java.util.stream.Collectors.toUnmodifiableSet());
        return !stack.isEmpty() && (GunKit.isGun(stack) || ids.contains(idOf(stack)));
    }

    /** How many weapons someone carries. Books don't count: they can't carry a fight. */
    public static int carried(Player player) {
        int weapons = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (isWeapon(stack) && !(stack.getItem() instanceof SpellItems.SpellbookItem)) weapons++;
        }
        return weapons;
    }

    /** How many weapons each tier has, by its ordinal. Also what is locked, so that unlocking never changes the odds of a tier. */
    static int[] held() {
        int[] held = new int[Tier.values().length];
        for (Entry entry : all()) held[entry.tier().ordinal()]++;
        return held;
    }

    // --- Rolling --------------------------------------------------------------------------------------

    /**
     * Fills {@link LootRolls}' WEAPON and CONSUMABLE kinds. Weapons are one entry per grade rather than one per
     * item, because {@link #pick} chooses the item. The shrine source only ever gives guns. Supplies have no tier:
     * a better grade gives more of them.
     */
    static void register() {
        Set<LootRolls.Source> good = EnumSet.of(LootRolls.Source.LARGE_CHEST), chests = EnumSet.complementOf(EnumSet.of(LootRolls.Source.SHRINE, LootRolls.Source.FIRST_CHEST, LootRolls.Source.EXAM,
                LootRolls.Source.WEAPON_CHEST, LootRolls.Source.WEAPON_CHEST_RARE, LootRolls.Source.WEAPON_CHEST_RED));
        chests.removeAll(good);
        // The weapon chests go by their rarity, not by a grade's row (docs/CHESTS.md §2).
        chest("plain", LootRolls.Source.WEAPON_CHEST, (player, random) -> {
            double rare = LootTuning.PLAIN_CHEST_RARE[Math.clamp(LootOdds.layer(), 1, LootTuning.PLAIN_CHEST_RARE.length) - 1];
            return Luck.best(random, Math.min(Luck.of(player), LootOdds.MOST_LUCK)) >= 1 - rare ? Tier.RARE : Tier.UNCOMMON;
        });
        chest("rare", LootRolls.Source.WEAPON_CHEST_RARE, (player, random) -> Tier.RARE);
        chest("red", LootRolls.Source.WEAPON_CHEST_RED, (player, random) -> Tier.LEGENDARY);
        for (int grade = LootRolls.MIN_GRADE; grade <= LootRolls.MAX_GRADE; grade++) {
            entry("weapons", grade, chests, FIGHTING, Tier.COMMON);
            entry("good_weapons", grade, good, FIGHTING, Tier.UNCOMMON);
            entry("guns", grade, EnumSet.of(LootRolls.Source.SHRINE), EnumSet.of(Kind.GUN), Tier.COMMON);
            supply("hard_reset", grade, 40, ThrownModule.HARD_RESET, 2 + grade);
            supply("rate_limiter", grade, 30, ThrownModule.RATE_LIMITER, 1 + grade);
            supply("zip_bomb", grade, 30, ThrownModule.ZIP_BOMB, 1 + grade);
            supply("scroll_of_interrupt", grade, 30, SpellModule.SCROLL_OF_INTERRUPT, grade == 3 ? 2 : 1);
            supply("scroll_of_undo", grade, 20, SpellModule.SCROLL_OF_UNDO, grade == 3 ? 2 : 1);
            supply("scroll_of_firewall", grade, 20, SpellModule.SCROLL_OF_FIREWALL, 2);
            supply("scroll_of_meteor_shower", grade, 15, SpellModule.SCROLL_OF_METEOR_SHOWER, grade == 1 ? 1 : 2);
        }
        // A last boss's weapon is a rare event, so a rarer weapon: Uncommon or better on the first layer, Rare or better after it.
        LootRolls.register(new LootRolls.Entry("weapons/boss", LootRolls.Kind.WEAPON, LootRolls.MIN_GRADE, LootRolls.MAX_GRADE, 1.0, EnumSet.of(LootRolls.Source.EXAM),
                (player, random) -> pick(player, LootOdds.atLeast(LootOdds.layer() <= 1 ? Tier.UNCOMMON : Tier.RARE, LootOdds.WEAPON.roll(LootRolls.MAX_GRADE, held(), Luck.of(player), random)), random, FIGHTING).stack().get(), false));
        LootRolls.register(new LootRolls.Entry("weapons/first_find", LootRolls.Kind.WEAPON, LootRolls.MIN_GRADE, LootRolls.MAX_GRADE, 1.0,
                EnumSet.of(LootRolls.Source.FIRST_CHEST), (player, random) -> pick(player, LootOdds.FIRST_WEAPON.roll(1, held(), Luck.of(player), random), random, FIGHTING).stack().get(), false));
    }

    /** A spellbook this player doesn't carry, for a supply chest, or an empty stack for somebody who has them all. */
    public static ItemStack book(Player player, RandomSource random) {
        Set<String> carried = carriedIds(player);
        List<Entry> books = all().stream().filter(e -> e.kind() == Kind.BOOK && !carried.contains(e.id()) && ItemPool.allows(e.id())).toList();
        return books.isEmpty() ? ItemStack.EMPTY : WeaponVersions.found(books.get(random.nextInt(books.size())).stack().get());
    }

    private static void entry(String id, int grade, Set<LootRolls.Source> sources, Set<Kind> kinds, Tier least) {
        LootRolls.register(new LootRolls.Entry("weapons/" + id + grade, LootRolls.Kind.WEAPON, grade, grade, 1.0, sources,
                (player, random) -> pick(player, LootOdds.atLeast(least, LootOdds.WEAPON.roll(grade, held(), Luck.of(player), random)), random, kinds).stack().get(), false));
    }

    private static void chest(String id, LootRolls.Source source, java.util.function.BiFunction<ServerPlayer, RandomSource, Tier> tier) {
        LootRolls.register(new LootRolls.Entry("weapons/chest_" + id, LootRolls.Kind.WEAPON, LootRolls.MIN_GRADE, LootRolls.MAX_GRADE, 1.0, EnumSet.of(source),
                (player, random) -> pick(player, tier.apply(player, random), random, FIGHTING).stack().get(), false));
    }

    private static void supply(String id, int grade, double weight, Supplier<? extends Item> item, int count) {
        LootRolls.register("supply/" + id + grade, LootRolls.Kind.CONSUMABLE, grade, grade, weight, () -> new ItemStack(item.get(), count));
    }

    /** The bullets that come with a looted gun. */
    public static List<ItemStack> ammoFor(ItemStack gun) {
        int rounds = GunKit.magazineCapacity(gun) * LootTuning.AMMO_MAGAZINES;
        return GunKit.bullets(Math.clamp(rounds, LootTuning.AMMO_MIN, LootTuning.AMMO_MAX));
    }

    /**
     * One item of these kinds.
     *
     * @param player who it is for (never a weapon or book they already carry, unless nothing else fits), or null for anyone
     * @param grade  1 to 3
     */
    public static Entry pick(@Nullable Player player, int grade, RandomSource random, Set<Kind> kinds) {
        return pick(player, LootOdds.WEAPON.roll(grade, held(), Luck.of(player), random), random, kinds);
    }

    private static Entry pick(@Nullable Player player, Tier rolled, RandomSource random, Set<Kind> kinds) {
        Set<String> carried = carriedIds(player), offered = Offered.of(player);
        boolean books = player == null || carried(player) > LootTuning.FEW_WEAPONS;
        Kind sort = pulled(player, random, true);
        boolean mine = sort != null;
        // Someone who has all of a tier gets the one above, or else one below: finding much should never punish a roll.
        Tier[] tiers = Tier.values();
        List<Tier> order = new ArrayList<>();
        for (int t = rolled.ordinal(); t < tiers.length; t++) order.add(tiers[t]);
        for (int t = rolled.ordinal() - 1; t >= 0; t--) order.add(tiers[t]);
        for (Tier tier : order) {
            Predicate<Entry> fits = e -> e.tier() == tier && kinds.contains(e.kind()) && (books || e.kind() != Kind.BOOK) && !carried.contains(e.id());
            // What a chest held before and they left there comes again only when the tier has nothing else for them.
            for (Predicate<Entry> now : List.of(fits.and(e -> !offered.contains(e.id())), fits)) {
                Entry entry = mine ? draw(random, now.and(e -> e.kind() == sort)) : null;
                if (entry == null) entry = draw(random, now);
                if (entry != null) return offer(player, entry);
            }
        }
        // Someone who owns everything: repeats are fine.
        return offer(player, java.util.Objects.requireNonNull(draw(random, e -> kinds.contains(e.kind())), "no weapon loot of kinds " + kinds));
    }

    private static Entry offer(@Nullable Player player, Entry entry) {
        Offered.note(player, entry.id());
        return entry;
    }

    private static Set<String> carriedIds(@Nullable Player player) {
        Set<String> carried = new HashSet<>();
        if (player == null) return carried;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty()) carried.add(idOf(stack));
        }
        return carried;
    }

    /** The sort of weapon this player begins with: the Blade's for whoever never picked a set, since that is what they are handed. Null for nobody in particular. */
    private static @Nullable Kind favourite(@Nullable Player player) {
        return player instanceof ServerPlayer p ? Loadouts.get(p).sort() : null;
    }

    /**
     * The sort this roll goes to outright, or null for one that comes up as for anyone. The starting set pulls, and so does each of the
     * three items that say so ({@link Passive#pulls}): the items first, the set from what they leave. Takes one number from
     * {@code random} for a player, whatever they carry. Not on a chest the director leans.
     *
     * @param set whether what they began with counts. Not at the weapon shrine, which is how one gets away from it
     */
    private static @Nullable Kind pulled(@Nullable Player player, RandomSource random, boolean set) {
        if (!(player instanceof ServerPlayer p)) return null;
        double at = random.nextDouble();
        if (lean != null) return null;
        double[] pull = pulls(p, set);
        for (Kind kind : Kind.values()) {
            at -= pull[kind.ordinal()];
            if (at < 0) return kind;
        }
        return null;
    }

    /**
     * How often a weapon is of each sort outright, by {@link Kind}'s ordinal. The items go first, and share the roll if they ask for
     * more than all of it. The starting set takes its part of what they leave: that is how an item for another sort gets one away from it.
     */
    public static double[] pulls(ServerPlayer player, boolean set) {
        double[] out = new double[Kind.values().length];
        double items = 0;
        for (Passive passive : Passive.values()) {
            Kind kind = passive.pulls();
            if (kind == null) continue;
            out[kind.ordinal()] += LootTuning.PULL * passive.strength(ItemServer.count(player, passive));
            items += out[kind.ordinal()];
        }
        if (items > 1) {
            for (int i = 0; i < out.length; i++) out[i] /= items;
            items = 1;
        }
        Kind began = set ? favourite(player) : null;
        if (began != null) out[began.ordinal()] += (1 - items) * LootTuning.KIT_WEAPON;
        return out;
    }

    /** What a passive with these tags counts for with this player: more if it goes with what they began with. */
    public static double suits(@Nullable Player player, Set<BuildTag> tags) {
        Kind sort = favourite(player);
        return sort != null && tags.contains(sort.tag) ? LootTuning.KIT_PASSIVE : 1;
    }

    private static @Nullable Kind lean;

    /** Rolls with one sort of weapon likelier than usual; null for none. The odds of a tier stay as they are. Server thread only. */
    public static <T> T leaning(@Nullable Kind towards, Supplier<T> roll) {
        lean = towards;
        try {
            return roll.get();
        } finally {
            lean = null;
        }
    }

    /** @param items how many of the kind fit. A kind with one would hand out that one every time its turn comes. */
    private static double weight(Kind kind, int items) {
        return (kind == lean ? kind.weight * LootTuning.LEAN : kind.weight) * (items == 1 ? LootTuning.LONE : 1);
    }

    /** By kind weight first, then evenly within the kind. */
    private static @Nullable Entry draw(RandomSource random, Predicate<Entry> fits) {
        Map<Kind, List<Entry>> byKind = new EnumMap<>(Kind.class);
        for (Entry e : all()) {
            if (!ItemPool.allows(e.id()) || !fits.test(e)) continue;
            byKind.computeIfAbsent(e.kind(), k -> new ArrayList<>()).add(e);
        }
        double total = 0;
        for (Map.Entry<Kind, List<Entry>> e : byKind.entrySet()) total += weight(e.getKey(), e.getValue().size());
        double at = random.nextDouble() * total;
        List<Entry> pool = null;
        for (Map.Entry<Kind, List<Entry>> e : byKind.entrySet()) {
            pool = e.getValue();
            at -= weight(e.getKey(), pool.size());
            if (at < 0) break;
        }
        return pool == null ? null : pool.get(random.nextInt(pool.size()));
    }

    /** A gun's build id, otherwise the item's id. */
    public static String idOf(ItemStack stack) {
        String build = GunBuilds.buildId(stack);
        return build != null ? build : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    // --- Weapon shrine --------------------------------------------------------------------------------

    /** What the shrine takes and gives: anything you can fight with all the time. */
    public static final Set<Kind> GAMBLED = Set.of(Kind.GUN, Kind.MELEE_THROWN, Kind.WAND, Kind.SUMMON);

    /** The shrine gambles any weapon that isn't a starting one, and no books. */
    public static boolean canReroll(ItemStack weapon) {
        return isWeapon(weapon) && !GunKit.isStarter(weapon) && !(weapon.getItem() instanceof SpellItems.SpellbookItem);
    }

    /** A different weapon, of the same tier or one higher (COMBAT §2.2a), and none they carry as long as there is another. */
    public static Entry reroll(@Nullable Player player, ItemStack offered, int layer, RandomSource random) {
        Tier tier = java.util.Objects.requireNonNullElse(ItemTiers.of(offered), Tier.COMMON);
        Tier[] tiers = Tier.values();
        double[] chances = tier == Tier.RARE ? LootTuning.REROLL_LEGENDARY_CHANCE : LootTuning.REROLL_UPGRADE_CHANCE;
        if (tier.ordinal() + 1 < tiers.length && random.nextDouble() < chances[Math.clamp(layer, 1, chances.length) - 1]) {
            tier = tiers[tier.ordinal() + 1];
        }
        String old = idOf(offered);
        Set<String> carried = carriedIds(player);
        Kind sort = pulled(player, random, false);
        // The only weapon of its tier goes one up instead.
        for (int t = tier.ordinal(); t < tiers.length; t++) {
            Tier at = tiers[t];
            Predicate<Entry> fits = e -> e.tier() == at && GAMBLED.contains(e.kind()) && !e.id().equals(old);
            Entry entry = sort == null ? null : draw(random, fits.and(e -> !carried.contains(e.id()) && e.kind() == sort));
            if (entry == null) entry = draw(random, fits.and(e -> !carried.contains(e.id())));
            if (entry == null) entry = draw(random, fits);
            if (entry != null) return entry;
        }
        return java.util.Objects.requireNonNull(draw(random, e -> GAMBLED.contains(e.kind()) && !e.id().equals(old)), "nothing to gamble for");
    }
}
