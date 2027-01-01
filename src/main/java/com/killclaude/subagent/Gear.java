package com.killclaude.subagent;

import com.killclaude.meta.ProfilePart;
import com.killclaude.ranch.Receipt;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/**
 * What a player has to sew with and what was sewn of it, a part of their profile. All of it is for the eye (docs/RANCH.md §5).
 *
 * @param scraps the cloth, by world, and so the crests. It was called scrap once, and still is in the data
 * @param made   the pieces made, by id, and beside a piece of an outfit how well it is sewn, as {@code flower_crown_fine}; what a build doesn't
 *               know it keeps
 * @param paid   what the last run paid of both
 * @param finds  what the wild nodes gave for sewing, by world (docs/RANCH.md §2b)
 * @param dyes   the colours of each pet, by {@link Herd.One#key}: five bits for each {@link Clothes.Slot}, for whatever it wears there
 */
public record Gear(Map<String, Integer> scraps, Map<String, Integer> crests, List<String> made, Receipt paid, Map<String, Integer> dyes, Map<String, Integer> finds) {
    private static final int MOST = 999, KEYS = 32, MOST_MADE = 64, MOST_DYED = 128, DYE_BITS = 5;

    public static final Gear NONE = new Gear(Map.of(), Map.of(), List.of(), Receipt.NONE, Map.of(), Map.of());

    public static final ProfilePart<Gear> PART = new ProfilePart<>("subagent_gear", 1, RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("scraps", Map.of()).forGetter(Gear::scraps),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("crests", Map.of()).forGetter(Gear::crests),
            Codec.STRING.listOf().optionalFieldOf("made", List.of()).forGetter(Gear::made),
            Receipt.CODEC.optionalFieldOf("paid", Receipt.NONE).forGetter(Gear::paid),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("dyes", Map.of()).forGetter(Gear::dyes),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("finds", Map.of()).forGetter(Gear::finds)).apply(i, Gear::new)), NONE);

    public Gear {
        scraps = fine(scraps);
        crests = fine(crests);
        finds = fine(finds);
        made = List.copyOf(new LinkedHashSet<>(made.stream().filter(ProfilePart::isId).limit(MOST_MADE).toList()));
        Map<String, Integer> colours = new HashMap<>();
        dyes.forEach((pet, all) -> {
            int known = 0;
            for (Clothes.Slot slot : Clothes.Slot.values()) known |= ClothesCut.number(dye(all, slot)) << slot.ordinal() * DYE_BITS;
            if (known != 0 && isPet(pet) && colours.size() < MOST_DYED) colours.put(pet, known);
        });
        dyes = Map.copyOf(colours);
    }

    private static Map<String, Integer> fine(Map<String, Integer> counts) {
        Map<String, Integer> out = new HashMap<>();
        counts.forEach((world, n) -> {
            if (ProfilePart.isId(world) && n > 0 && out.size() < KEYS) out.put(world, Math.min(n, MOST));
        });
        return Map.copyOf(out);
    }

    /** Whether this could be the key of one of somebody's: two ids with a dot between. */
    private static boolean isPet(String key) {
        int dot = key.indexOf('.');
        return dot > 0 && ProfilePart.isId(key.substring(0, dot)) && ProfilePart.isId(key.substring(dot + 1));
    }

    public int scraps(GearSet set) {
        return scraps.getOrDefault(set.world(), 0);
    }

    public int crests(GearSet set) {
        return crests.getOrDefault(set.world(), 0);
    }

    public int finds(GearSet set) {
        return finds.getOrDefault(set.world(), 0);
    }

    /** What a wild node gave. Unchanged if this run has had that node already. */
    public Gear found(UUID run, String what, GearSet set, int n) {
        if (paid.has(run, what)) return this;
        Gear more = plusFinds(set, n);
        return new Gear(scraps, crests, made, paid.with(run, what), dyes, more.finds);
    }

    /** For the playground and tests, and to pay with. */
    public Gear plusFinds(GearSet set, int n) {
        return new Gear(scraps, crests, made, paid, dyes, plus(finds, set.world(), n));
    }

    // ---- Pieces ------------------------------------------------------------------------------------------

    public boolean has(Clothes piece) {
        return made.contains(piece.id());
    }

    private static String marker(Clothes piece, ClothesTier tier) {
        return piece.id() + "_" + tier.id();
    }

    /**
     * How well this piece is sewn, or null while it isn't. One of 0.2.4 or before says nothing about it: it is Plain, but for a hat, which
     * had cost a crest. A crest is what makes a piece Fine now, so it is that.
     */
    public @Nullable ClothesTier tier(Clothes piece) {
        if (!has(piece)) return null;
        for (ClothesTier tier : new ClothesTier[] {ClothesTier.GRAND, ClothesTier.FINE, ClothesTier.PLAIN}) if (made.contains(marker(piece, tier))) return tier;
        return piece.set() != null && piece.hat() ? ClothesTier.FINE : ClothesTier.PLAIN;
    }

    /** What sewing on this piece would make of it, or null if there is nothing more to make. A plain hat or scarf is made once. */
    public @Nullable ClothesTier next(Clothes piece) {
        ClothesTier now = tier(piece);
        return now == null ? ClothesTier.PLAIN : piece.set() == null ? null : now.next();
    }

    /** @param cloth the world whose cloth is used. For a piece of an outfit it is always its own */
    public boolean canSew(Clothes piece, GearSet cloth) {
        ClothesTier next = next(piece);
        return next != null && scraps(cloth) >= GearSet.cloth(piece, next) && finds(cloth) >= GearSet.finds(piece, next) && crests(cloth) >= GearSet.crests(piece, next);
    }

    private static Map<String, Integer> plus(Map<String, Integer> to, String world, int n) {
        Map<String, Integer> out = new HashMap<>(to);
        out.merge(world, n, Integer::sum);
        return out;
    }

    public Gear carved(GearSet set, int scrap, int crest) {
        return new Gear(plus(scraps, set.world(), scrap), plus(crests, set.world(), crest), made, paid, dyes, finds);
    }

    /** Unchanged if this run has paid for that already. */
    public Gear paid(UUID run, String what, GearSet set, int scrap, int crest) {
        if (paid.has(run, what)) return this;
        Gear more = carved(set, scrap, crest);
        return new Gear(more.scraps, more.crests, made, paid.with(run, what), dyes, finds);
    }

    /**
     * Made or raised to this tier, and paid for. Unchanged if that isn't the next one or can't be paid, so the same asked for twice is paid once.
     *
     * @param cloth the world whose cloth a plain hat or scarf is sewn from; null and nonsense do no harm for a piece of an outfit
     */
    public Gear sew(Clothes piece, ClothesTier to, @Nullable GearSet cloth) {
        GearSet from = piece.set() == null ? cloth : piece.set();
        if (from == null || to != next(piece) || !canSew(piece, from)) return this;
        Gear less = carved(from, -GearSet.cloth(piece, to), -GearSet.crests(piece, to)).plusFinds(from, -GearSet.finds(piece, to));
        return new Gear(less.scraps, less.crests, marked(piece, to), paid, dyes, less.finds);
    }

    private List<String> marked(Clothes piece, ClothesTier tier) {
        List<String> next = new ArrayList<>(made);
        for (ClothesTier other : ClothesTier.values()) next.remove(marker(piece, other));
        if (!next.contains(piece.id())) next.add(piece.id());
        if (piece.set() != null) next.add(marker(piece, tier));
        return next;
    }

    /** For the playground and tests: that well sewn, for nothing. */
    public Gear given(Clothes piece, ClothesTier tier) {
        return new Gear(scraps, crests, marked(piece, tier), paid, dyes, finds);
    }

    // ---- Dyes --------------------------------------------------------------------------------------------

    private static @Nullable DyeColor dye(int all, Clothes.Slot slot) {
        return ClothesCut.dye(all >> slot.ordinal() * DYE_BITS & (1 << DYE_BITS) - 1);
    }

    /** What this pet wears there is dyed with, or null. */
    public @Nullable DyeColor dye(String pet, Clothes.Slot slot) {
        return dye(dyes.getOrDefault(pet, 0), slot);
    }

    /** @param dye null washes it out */
    public Gear dyed(String pet, Clothes.Slot slot, @Nullable DyeColor dye) {
        Map<String, Integer> next = new HashMap<>(dyes);
        int at = slot.ordinal() * DYE_BITS;
        next.put(pet, dyes.getOrDefault(pet, 0) & ~((1 << DYE_BITS) - 1 << at) | ClothesCut.number(dye) << at);
        return new Gear(scraps, crests, made, paid, next, finds);
    }

    /** What this pet wears, as well sewn as its owner has it and in its own colours. */
    public Outfit cut(String pet, Outfit wears) {
        ClothesCut cut = ClothesCut.NONE;
        for (Clothes.Slot slot : Clothes.Slot.values()) {
            Clothes piece = wears.piece(slot);
            if (piece == null) continue;
            ClothesTier tier = tier(piece);
            cut = cut.with(slot, tier == null ? ClothesTier.PLAIN : tier).with(slot, dye(pet, slot));
        }
        return new Outfit(wears.hat(), wears.scarf(), wears.back(), wears.name(), cut);
    }

    /** What one of its owner's wears. */
    public Outfit outfit(Herd.One one) {
        return cut(one.key(), one.outfit());
    }
}
