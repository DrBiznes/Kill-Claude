package com.killclaude.ranch;

import com.killclaude.meta.ProfilePart;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/**
 * What the ranch gives one player for one run: the four {@link Boost}s in percent, and what else their meal does. Nothing in it is ever above
 * its cap or below zero, however it was made.
 *
 * @param meal ids of what a meal does to the player themselves. They mean something to {@code ranch/food} only
 */
public record Sheet(int recharge, int punch, int size, int linger, List<String> meal) {
    private static final int MEALS = 8;

    public static final Sheet NONE = new Sheet(0, 0, 0, 0, List.of());

    public Sheet {
        recharge = Math.clamp(recharge, 0, Boost.RECHARGE.most());
        punch = Math.clamp(punch, 0, Boost.PUNCH.most());
        size = Math.clamp(size, 0, Boost.SIZE.most());
        linger = Math.clamp(linger, 0, Boost.LINGER.most());
        meal = meal.stream().filter(ProfilePart::isId).distinct().limit(MEALS).toList();
    }

    public int percent(Boost boost) {
        return switch (boost) {
            case RECHARGE -> recharge;
            case PUNCH -> punch;
            case SIZE -> size;
            case LINGER -> linger;
        };
    }

    /** What to multiply with: 1.1 for 10 percent more of it. For {@link Boost#RECHARGE} it is what is left of the wait: 0.9. */
    public float times(Boost boost) {
        return boost == Boost.RECHARGE ? 1 - recharge / 100f : 1 + percent(boost) / 100f;
    }

    public Sheet plus(Boost boost, int percent) {
        return new Sheet(boost == Boost.RECHARGE ? recharge + percent : recharge, boost == Boost.PUNCH ? punch + percent : punch,
                boost == Boost.SIZE ? size + percent : size, boost == Boost.LINGER ? linger + percent : linger, meal);
    }

    /** With one more thing the meal does. */
    public Sheet with(String effect) {
        List<String> next = new ArrayList<>(meal);
        next.add(effect);
        return new Sheet(recharge, punch, size, linger, next);
    }

    public boolean has(String effect) {
        return meal.contains(effect);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        for (Boost boost : Boost.values()) tag.putInt(boost.id(), percent(boost));
        ListTag eaten = new ListTag();
        meal.forEach(effect -> eaten.add(StringTag.valueOf(effect)));
        tag.put("meal", eaten);
        return tag;
    }

    static Sheet load(CompoundTag tag) {
        return new Sheet(tag.getInt("recharge"), tag.getInt("punch"), tag.getInt("size"), tag.getInt("linger"),
                tag.getList("meal", Tag.TAG_STRING).stream().map(Tag::getAsString).toList());
    }
}
