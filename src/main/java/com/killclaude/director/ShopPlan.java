package com.killclaude.director;

import com.killclaude.items.BuildTag;
import com.killclaude.items.ItemTiers;
import com.killclaude.rooms.level.Site;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.Collections;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * What is settled about a layer's shop before anyone sees it (docs/SHOPKEEPERS.md §4): what the shelves are about, whose
 * thing is put aside, and what the shopkeeper may say on top of his own lines. Prices, tiers and their odds are not in here.
 *
 * @param aside    which of the site's goods is put aside, by id, or null. Anyone may still buy it
 * @param asideFor who for; null leaves it to the seed, which picks somebody of the party
 * @param lines    up to three, already checked by whoever wrote them
 */
public record ShopPlan(Theme theme, @Nullable String aside, @Nullable UUID asideFor, List<String> lines) {
    public static final int MAX_LINES = 3;

    /** Which items fit. It only chooses among things of the tier that was rolled anyway. */
    public enum Theme {
        /** A bit of everything: whatever the seed picked. */
        ANYTHING(),
        /** For whoever shoots: guns, wands, and what helps them. */
        RANGED(BuildTag.GUN, BuildTag.MAGIC),
        /** For staying alive, close up. */
        STURDY(BuildTag.TANKY, BuildTag.HEALING, BuildTag.MELEE);

        private final Set<BuildTag> tags;

        Theme(BuildTag... tags) {
            this.tags = Set.of(tags);
        }

        public boolean fits(ItemStack stack) {
            return tags.isEmpty() || !Collections.disjoint(tags, BuildTag.of(stack));
        }
    }

    /** How often a shelf may be rolled again to find something that fits. After that the seed's own pick stays. */
    private static final int TRIES = 60;

    public ShopPlan {
        lines = List.copyOf(lines.subList(0, Math.min(MAX_LINES, lines.size())));
    }

    /**
     * The hook for the AI director: asked once per site and run, while the layer loads, with the site and the run's seed. It must
     * answer at once with what it already has. Null, which is also what it says without a key, leaves the shop to the seed.
     */
    public static volatile BiFunction<Site, Long, @Nullable ShopPlan> director = (site, seed) -> null;

    public static ShopPlan of(Site site, long seed) {
        ShopPlan plan = director.apply(site, seed);
        return plan != null ? plan : bySeed(site, seed);
    }

    /** The same for the same seed. */
    public static ShopPlan bySeed(Site site, long seed) {
        long mixed = HashCommon.mix(seed ^ site.id.hashCode() ^ 0x5409L);
        Theme theme = Theme.values()[(int) Math.floorMod(mixed, (long) Theme.values().length)];
        List<Site.Goods> goods = site.goods.stream().filter(g -> Site.Trade.of(g) == Site.Trade.SHOP).toList();
        String aside = goods.isEmpty() ? null : goods.get((int) Math.floorMod(mixed >> 20, (long) goods.size())).id();
        return new ShopPlan(theme, aside, null, List.of());
    }

    /**
     * What stands on one shelf. The seed's own pick is always drawn first and says which tier it is, so a theme changes neither
     * the price nor how often something good comes up.
     *
     * @param taken what stands on the shelves before it: nothing is on two of them
     */
    public ItemStack stock(LootRolls.Kind kind, int grade, long seed, Collection<ItemStack> taken) {
        ItemStack own = LootRolls.one(null, kind, grade, seed);
        if (own.isEmpty() || theme.fits(own) && free(own, taken)) return own;
        ItemStack spare = free(own, taken) ? own : null;
        for (int i = 1; i <= TRIES; i++) {
            ItemStack other = LootRolls.one(null, kind, grade, HashCommon.mix(seed + i));
            if (other.isEmpty() || ItemTiers.of(other) != ItemTiers.of(own) || !free(other, taken)) continue;
            if (theme.fits(other)) return other;
            if (spare == null) spare = other;
        }
        return spare != null ? spare : own;
    }

    private static boolean free(ItemStack stack, Collection<ItemStack> taken) {
        return taken.stream().noneMatch(other -> ItemStack.isSameItemSameComponents(other, stack));
    }
}
