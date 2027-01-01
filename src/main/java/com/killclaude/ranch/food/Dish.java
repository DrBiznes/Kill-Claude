package com.killclaude.ranch.food;

import com.killclaude.ranch.Boost;
import com.killclaude.ranch.RanchTuning;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** Everything the kitchen can make, in the order of its screen (docs/RANCH.md §3). A meal has a {@link Perk} for you, a treat a {@link Boost} for your pet. */
public enum Dish {
    LOAF(1, Items.BREAD, Perk.HEART, null, Ingredient.WHEAT, Ingredient.WHEAT),
    TURNOVER(1, Items.PUMPKIN_PIE, Perk.HUNGER, null, Ingredient.WHEAT, Ingredient.APPLE),
    STEW(2, Items.RABBIT_STEW, Perk.HOTFIX, null, Ingredient.FISH, Ingredient.CARROT),
    CAKE(2, Items.CAKE, Perk.TOKENS, null, Ingredient.CARROT, Ingredient.WHEAT),
    /** Any two of the four {@link Perk}s, picked by whoever cooks it. */
    FEAST(3, Items.SUSPICIOUS_STEW, null, null, Ingredient.WHEAT, Ingredient.CARROT, Ingredient.APPLE, Ingredient.FISH),
    // The signature dishes, one for each world's wild food.
    HONEY_CAKE(2, Items.HONEYCOMB, Perk.SWIFT, null, Ingredient.HONEYCOMB, Ingredient.HONEYCOMB, Ingredient.WHEAT),
    COCONUT_ICE(2, Items.SNOWBALL, Perk.TOUGH, null, Ingredient.COCONUT, Ingredient.COCONUT, Ingredient.APPLE),
    PEAR_JAM(2, Items.SWEET_BERRIES, Perk.KEEN, null, Ingredient.PRICKLY_PEAR, Ingredient.PRICKLY_PEAR, Ingredient.WHEAT),
    HOT_COCOA(2, Items.POTION, Perk.BRISK, null, Ingredient.COCOA, Ingredient.COCOA, Ingredient.WHEAT),
    MULBERRY_TART(2, Items.PUMPKIN_PIE, Perk.LUCKY, null, Ingredient.MULBERRY, Ingredient.MULBERRY, Ingredient.APPLE),
    APPLE_SLICES(1, Items.GOLDEN_APPLE, null, Boost.RECHARGE, Ingredient.APPLE),
    FISH_BITES(1, Items.COOKED_COD, null, Boost.PUNCH, Ingredient.FISH),
    CARROT_STICKS(2, Items.GOLDEN_CARROT, null, Boost.SIZE, Ingredient.CARROT),
    HONEY_OATS(2, Items.HONEY_BOTTLE, null, Boost.LINGER, Ingredient.WHEAT);

    private final int kitchen;
    private final Item icon;
    private final @Nullable Perk perk;
    private final @Nullable Boost boost;
    private final Map<Ingredient, Integer> needs;

    Dish(int kitchen, Item icon, @Nullable Perk perk, @Nullable Boost boost, Ingredient... needs) {
        this.kitchen = kitchen;
        this.icon = icon;
        this.perk = perk;
        this.boost = boost;
        Map<Ingredient, Integer> all = new EnumMap<>(Ingredient.class);
        for (Ingredient one : needs) all.merge(one, 1, Integer::sum);
        this.needs = Collections.unmodifiableMap(all);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** For a pet. Otherwise it is a meal, for a player. */
    public boolean treat() {
        return boost != null;
    }

    /** The kitchen's level it needs. */
    public int kitchen() {
        return kitchen;
    }

    /** What stands for it until it has a model. Nobody ever holds one. */
    public Item icon() {
        return icon;
    }

    public Map<Ingredient, Integer> needs() {
        return needs;
    }

    /** How many {@link Perk}s its cook picks. */
    public int picks() {
        return this == FEAST ? RanchTuning.FEAST_PICKS : 0;
    }

    /** What a meal with one fixed perk gives, or null. */
    public @Nullable Perk perk() {
        return perk;
    }

    /** What a treat makes better, or null. */
    public @Nullable Boost boost() {
        return boost;
    }

    public Component title() {
        return Component.translatable("killclaude.ranch.dish." + id());
    }

    /** What it gives, in one row: "One more heart", "Any two of the others", "15% shorter wait". */
    public Component gives() {
        return perk != null ? perk.title() : boost != null ? boost.says(RanchTuning.TREAT) : Component.translatable("killclaude.ranch.dish." + id() + ".gives");
    }

    public static List<Dish> meals() {
        return Stream.of(values()).filter(one -> !one.treat()).toList();
    }

    /** Made with a world's wild food: they have their own page in the kitchen. */
    public boolean wild() {
        return needs.keySet().stream().anyMatch(Ingredient::wild);
    }

    public static List<Dish> treats() {
        return Stream.of(values()).filter(Dish::treat).toList();
    }

    /** Null for one of another build. */
    public static @Nullable Dish byId(String id) {
        return Stream.of(values()).filter(one -> one.id().equals(id)).findFirst().orElse(null);
    }
}
