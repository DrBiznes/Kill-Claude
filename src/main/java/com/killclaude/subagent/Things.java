package com.killclaude.subagent;

import com.killclaude.meta.ProfilePart;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.jetbrains.annotations.Nullable;

/**
 * What the Subagents have brought home from their errands, and who stands there with something new. Things of a build this one
 * doesn't know stay in here.
 *
 * @param news brought, and not yet handed over
 */
public record Things(List<String> clothes, List<String> finds, List<String> cards, List<News> news) {
    /** So many are away at once, and so many wait with something. */
    public static final int MOST = 3;
    private static final int MAX = 64;

    /** @param key {@link Herd.One#key} of who has it */
    public record News(String key, String errand, String what) {
        static final Codec<News> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("key").forGetter(News::key),
                Codec.STRING.fieldOf("errand").forGetter(News::errand), Codec.STRING.fieldOf("what").forGetter(News::what)).apply(i, News::new));

        /** Null for one of another build. */
        public @Nullable Errand from() {
            return Errand.byId(errand);
        }
    }

    public static final Things NONE = new Things(List.of(), List.of(), List.of(), List.of());

    static final Codec<Things> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().optionalFieldOf("clothes", List.of()).forGetter(Things::clothes),
            Codec.STRING.listOf().optionalFieldOf("finds", List.of()).forGetter(Things::finds),
            Codec.STRING.listOf().optionalFieldOf("cards", List.of()).forGetter(Things::cards),
            News.CODEC.listOf().optionalFieldOf("news", List.of()).forGetter(Things::news)).apply(i, Things::new));

    public Things {
        clothes = fine(clothes);
        finds = fine(finds);
        cards = fine(cards);
        news = news.stream().filter(one -> one.key().length() <= 64 && ProfilePart.isId(one.errand()) && ProfilePart.isId(one.what())).limit(MOST).toList();
    }

    private static List<String> fine(List<String> ids) {
        return List.copyOf(new LinkedHashSet<>(ids.stream().filter(ProfilePart::isId).limit(MAX).toList()));
    }

    /** With whoever holds a parcel under the key it has now, found by the one it came with ({@link Herd}). */
    Things renamed(Map<String, Herd.One> now) {
        if (news.stream().allMatch(one -> !now.containsKey(one.key()) || now.get(one.key()).key().equals(one.key()))) return this;
        return new Things(clothes, finds, cards, news.stream().map(one -> now.containsKey(one.key()) ? new News(now.get(one.key()).key(), one.errand(), one.what()) : one).toList());
    }

    /** Everything there is. */
    static Things all() {
        return new Things(Errand.SHOPPING.brings(), Errand.DIGGING.brings(), Errand.TRAVELLING.brings(), List.of());
    }

    public boolean has(Clothes piece) {
        return clothes.contains(piece.id());
    }

    public boolean has(Find find) {
        return finds.contains(find.id());
    }

    public boolean has(Postcard card) {
        return cards.contains(card.id());
    }

    /** What that one has brought, or null. */
    public @Nullable News from(String key) {
        for (News one : news) if (one.key().equals(key)) return one;
        return null;
    }

    private List<String> of(Errand errand) {
        return switch (errand) {
            case SHOPPING -> clothes;
            case DIGGING -> finds;
            case TRAVELLING -> cards;
        };
    }

    /** What that errand could still bring. */
    private List<String> left(Errand errand) {
        return errand.brings().stream().filter(what -> !of(errand).contains(what) && news.stream().noneMatch(one -> one.what().equals(what) && one.errand().equals(errand.id()))).toList();
    }

    /** Whether that errand still has something nobody has brought. */
    public boolean open(Errand errand) {
        return !left(errand).isEmpty();
    }

    /** How many things that errand has brought, with what waits to be handed over. */
    public int brought(Errand errand) {
        return errand.brings().size() - left(errand).size();
    }

    /**
     * That one goes, and brings something nobody has brought before. Unchanged if there is nothing left, or enough of them wait already.
     *
     * @param where the errand it was sent on, or null for any that still has something
     */
    Things sent(String key, @Nullable Errand where, Random random) {
        List<Errand> open = List.of(Errand.values()).stream().filter(this::open).toList();
        if (open.isEmpty() || news.size() >= MOST) return this;
        Errand errand = where != null && open.contains(where) ? where : open.get(random.nextInt(open.size()));
        List<String> left = left(errand);
        List<News> next = new ArrayList<>(news);
        next.add(new News(key, errand.id(), left.get(random.nextInt(left.size()))));
        return new Things(clothes, finds, cards, next);
    }

    /** What that one brought is where it belongs. */
    public Things taken(String key) {
        News one = from(key);
        if (one == null) return this;
        List<News> rest = news.stream().filter(other -> other != one).toList();
        Errand errand = one.from();
        return new Things(errand == Errand.SHOPPING ? plus(clothes, one.what()) : clothes, errand == Errand.DIGGING ? plus(finds, one.what()) : finds,
                errand == Errand.TRAVELLING ? plus(cards, one.what()) : cards, rest);
    }

    private static List<String> plus(List<String> to, String what) {
        List<String> next = new ArrayList<>(to);
        next.add(what);
        return next;
    }
}
