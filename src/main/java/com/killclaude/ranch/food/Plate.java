package com.killclaude.ranch.food;

import com.killclaude.meta.ProfilePart;
import com.killclaude.ranch.RanchTuning;
import com.killclaude.ranch.Sheet;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

/**
 * One dish that was cooked and not eaten yet.
 *
 * @param dish  {@link Dish#id}
 * @param picks the {@link Perk}s its cook chose, by id: empty for all but the Ranch Feast
 */
public record Plate(String dish, List<String> picks) {
    public static final Codec<Plate> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("dish").forGetter(Plate::dish),
            Codec.STRING.listOf().optionalFieldOf("picks", List.of()).forGetter(Plate::picks)).apply(i, Plate::new));

    public Plate {
        picks = picks.stream().filter(ProfilePart::isId).distinct().limit(RanchTuning.FEAST_PICKS).toList();
    }

    /** @return null if that can't be cooked: other picks than the dish asks for */
    public static @Nullable Plate of(Dish dish, List<Perk> picks) {
        List<String> ids = picks.stream().distinct().map(Perk::id).toList();
        return ids.size() == picks.size() && ids.size() == dish.picks() && picks.stream().allMatch(Perk::feastable) ? new Plate(dish.id(), ids) : null;
    }

    /** Null for one of another build. */
    public @Nullable Dish isA() {
        return Dish.byId(dish);
    }

    /** What it does to whoever eats it. Nothing for a treat. */
    public List<Perk> perks() {
        Dish is = isA();
        if (is == null) return List.of();
        return is.perk() != null ? List.of(is.perk()) : picks.stream().map(Perk::byId).filter(Objects::nonNull).toList();
    }

    /** That sheet with what this dish gives. */
    public Sheet onto(Sheet sheet) {
        Dish is = isA();
        if (is != null && is.boost() != null) sheet = sheet.plus(is.boost(), RanchTuning.TREAT);
        for (Perk perk : perks()) sheet = sheet.with(perk.id());
        return sheet;
    }

    public Component title() {
        Dish is = isA();
        return is == null ? Component.literal("?") : is.title();
    }

    /** What it gives in one row, with a feast's own two. */
    public Component gives() {
        Dish is = isA();
        if (is == null) return Component.empty();
        return is.picks() == 0 || perks().isEmpty() ? is.gives() : listed(Perk::title);
    }

    /** The same for a narrow place: a feast's two in a word each. */
    public Component brief() {
        Dish is = isA();
        return is == null || is.picks() == 0 || perks().isEmpty() ? gives() : listed(Perk::word);
    }

    private Component listed(Function<Perk, Component> as) {
        MutableComponent all = Component.empty();
        for (Perk perk : perks()) all.append(all.getSiblings().isEmpty() ? Component.empty() : Component.literal(" + ")).append(as.apply(perk));
        return all;
    }
}
