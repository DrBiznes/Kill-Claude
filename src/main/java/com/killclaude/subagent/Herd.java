package com.killclaude.subagent;

import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.Profiles;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * The Subagents a player owns, in their profile. None is ever lost, so this is also what the album shows. Kinds, skins and
 * paints of a build this one doesn't know stay in here and are left out of everything else.
 *
 * @param all    in the order they were found, never two of a kind in the same skin
 * @param with   the {@link One#key} of the one that comes along, or empty
 * @param paints the pots of paint this player has earned, by skin
 * @param without how many layers in a row had no lost one, or {@link #CERTAIN} if the next one must have one
 * @param things  what they brought from their errands
 */
public record Herd(List<One> all, String with, List<String> paints, int without, Things things) {
    /** After this many layers without a lost one the next has one for certain. A new player starts here. */
    static final int CERTAIN = 3;
    /** 24 KiB is what a part may take, and one of these in its best clothes is about two hundred and twenty bytes. There are 90 to find. */
    private static final int MAX = 105, MAX_PAINTS = 32;

    /**
     * @param skin  what it was found in, which never changes
     * @param paint what it is painted with on top, or empty
     * @param wrapped still sits on its bundle at the ranch, and nobody has seen yet what it is
     * @param hat   what it wears, or empty, and so the scarf
     * @param name  what is on its tag, or empty
     * @param plan  the {@link Errand} its owner sends it on, or empty for wherever it likes
     * @param runs  how many runs it was along for to their end, and so how many of them were won
     * @param errands how many things it has brought home
     * @param back  what it wears on its back, or empty
     * @param calls how often its ability was used in runs
     */
    public record One(String kind, String skin, String paint, boolean wrapped, String hat, String scarf, String name, String plan, int runs, int wins, int errands, String back, int calls) {
        private static final int MOST = 9999;

        static final Codec<One> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("kind").forGetter(One::kind),
                Codec.STRING.fieldOf("skin").forGetter(One::skin),
                Codec.STRING.optionalFieldOf("paint", "").forGetter(One::paint),
                Codec.BOOL.optionalFieldOf("wrapped", false).forGetter(One::wrapped),
                Codec.STRING.optionalFieldOf("hat", "").forGetter(One::hat),
                Codec.STRING.optionalFieldOf("scarf", "").forGetter(One::scarf),
                Codec.STRING.optionalFieldOf("name", "").forGetter(One::name),
                Codec.STRING.optionalFieldOf("plan", "").forGetter(One::plan),
                Codec.INT.optionalFieldOf("runs", 0).forGetter(One::runs),
                Codec.INT.optionalFieldOf("wins", 0).forGetter(One::wins),
                Codec.INT.optionalFieldOf("errands", 0).forGetter(One::errands),
                Codec.STRING.optionalFieldOf("back", "").forGetter(One::back),
                Codec.INT.optionalFieldOf("calls", 0).forGetter(One::calls)).apply(i, One::new));

        public One {
            name = Outfit.clean(name);
            runs = Math.clamp(runs, 0, MOST);
            wins = Math.clamp(wins, 0, runs);
            errands = Math.clamp(errands, 0, MOST);
            calls = Math.clamp(calls, 0, MOST);
        }

        public One(String kind, String skin, String paint, boolean wrapped, String hat, String scarf, String name) {
            this(kind, skin, paint, wrapped, hat, scarf, name, "", 0, 0, 0, "", 0);
        }

        public One(String kind, String skin, String paint) {
            this(kind, skin, paint, false, "", "", "");
        }

        public One(SubagentKind kind, SubagentSkin skin) {
            this(kind.id(), skin.id(), "");
        }

        public String key() {
            return kind + "." + skin;
        }

        private boolean fine() {
            return ProfilePart.isId(kind) && ProfilePart.isId(skin) && Stream.of(paint, hat, scarf, back, plan).allMatch(id -> id.isEmpty() || ProfilePart.isId(id));
        }

        /** Null for a kind this build doesn't have. */
        public @Nullable SubagentKind isA() {
            return SubagentKind.byId(kind);
        }

        /** Null for a skin this build doesn't have. */
        public @Nullable SubagentSkin found() {
            return SubagentSkin.byId(skin);
        }

        /** What you see: the paint, or the skin under it. */
        public SubagentSkin look() {
            SubagentSkin over = SubagentSkin.byId(paint), own = found();
            return over != null ? over : own != null ? own : SubagentSkin.CLAY;
        }

        /** What of it this build knows. */
        public Outfit outfit() {
            return new Outfit(Clothes.byId(hat), Clothes.byId(scarf), Clothes.byId(back), name);
        }

        private One as(SubagentKind other) {
            return new One(other.id(), skin, paint, wrapped, hat, scarf, name, plan, runs, wins, errands, back, calls);
        }

        private One painted(String with) {
            return new One(kind, skin, with, wrapped, hat, scarf, name, plan, runs, wins, errands, back, calls);
        }

        private One opened() {
            return new One(kind, skin, paint, false, hat, scarf, name, plan, runs, wins, errands, back, calls);
        }

        /** With this piece on, or off again if it has it on. */
        private One dressed(Clothes piece) {
            String now = switch (piece.slot()) {
                case HAT -> hat;
                case SCARF -> scarf;
                case BACK -> back;
            }, next = now.equals(piece.id()) ? "" : piece.id();
            return new One(kind, skin, paint, wrapped, piece.slot() == Clothes.Slot.HAT ? next : hat, piece.slot() == Clothes.Slot.SCARF ? next : scarf,
                    name, plan, runs, wins, errands, piece.slot() == Clothes.Slot.BACK ? next : back, calls);
        }

        private One named(String tag) {
            return new One(kind, skin, paint, wrapped, hat, scarf, tag, plan, runs, wins, errands, back, calls);
        }

        /** Sent there from now on, or wherever it likes again if that is where it goes already. */
        private One planned(Errand errand) {
            return new One(kind, skin, paint, wrapped, hat, scarf, name, plan.equals(errand.id()) ? "" : errand.id(), runs, wins, errands, back, calls);
        }

        private One ran(boolean won) {
            return new One(kind, skin, paint, wrapped, hat, scarf, name, plan, runs + 1, wins + (won ? 1 : 0), errands, back, calls);
        }

        private One brought() {
            return new One(kind, skin, paint, wrapped, hat, scarf, name, plan, runs, wins, errands + 1, back, calls);
        }

        private One called() {
            return new One(kind, skin, paint, wrapped, hat, scarf, name, plan, runs, wins, errands, back, calls + 1);
        }

        /**
         * The best trick it knows, or null: it waves once it has been along for a whole run, and spins once one of those was won
         * (docs/SUBAGENTS.md §5a). Tricks are for show.
         */
        public @Nullable String trick() {
            return wins > 0 ? "spin" : runs > 0 ? "wave" : null;
        }

        /** Where its owner sends it, or null for wherever it likes. */
        public @Nullable Errand sent() {
            return Errand.byId(plan);
        }
    }

    public static final Herd NONE = new Herd(List.of(), "", List.of(), CERTAIN, Things.NONE);

    public static final ProfilePart<Herd> PART = new ProfilePart<>("subagents", 1, RecordCodecBuilder.create(i -> i.group(
            One.CODEC.listOf().optionalFieldOf("all", List.of()).forGetter(Herd::all),
            Codec.STRING.optionalFieldOf("with", "").forGetter(Herd::with),
            Codec.STRING.listOf().optionalFieldOf("paints", List.of()).forGetter(Herd::paints),
            Codec.INT.optionalFieldOf("without", CERTAIN).forGetter(Herd::without),
            Things.CODEC.optionalFieldOf("things", Things.NONE).forGetter(Herd::things)).apply(i, Herd::new)), NONE);

    /** The kinds of 1.0 and of the first 2.0 that are another kind now (docs/SUBAGENTS.md §2). Rocket and Search are what they were. */
    private static final Map<String, SubagentKind> BEFORE = Map.of("scout", SubagentKind.FORK, "torch", SubagentKind.DRAGON, "wizard", SubagentKind.STORM,
            "medic", SubagentKind.SPROUT, "fetch", SubagentKind.BLACK_HOLE, "carry", SubagentKind.BLACK_HOLE, "distract", SubagentKind.BLACK_HOLE);

    /**
     * What each of these is now, by the key it came with, in the same order. Two that would be the same kind in the same skin don't go: the
     * second is another kind in that skin, one its owner has in no skin if there is one.
     */
    private static Map<String, One> upgraded(List<One> all) {
        Map<String, One> old = new LinkedHashMap<>();
        for (One one : all) if (one.fine()) old.putIfAbsent(one.key(), one);
        Map<String, One> now = new HashMap<>();
        Set<String> taken = new HashSet<>();
        // Whoever is what it was keeps its place, then come those that are renamed.
        for (boolean renamed : new boolean[] {false, true}) {
            old.forEach((key, one) -> {
                SubagentKind kind = BEFORE.get(one.kind());
                if ((kind != null) != renamed) return;
                One next = kind == null ? one : one.as(kind);
                if (taken.add(next.key())) now.put(key, next);
            });
        }
        old.forEach((key, one) -> {
            if (now.containsKey(key) || !BEFORE.containsKey(one.kind())) return;
            Stream.of(SubagentKind.values()).filter(kind -> !taken.contains(one.as(kind).key()))
                    .min(Comparator.comparing(kind -> now.values().stream().anyMatch(other -> other.kind().equals(kind.id()))))
                    .ifPresent(kind -> {
                        taken.add(one.as(kind).key());
                        now.put(key, one.as(kind));
                    });
        });
        Map<String, One> out = new LinkedHashMap<>();
        for (String key : old.keySet()) if (now.containsKey(key) && out.size() < MAX) out.put(key, now.get(key));
        return out;
    }

    public Herd {
        Map<String, One> fine = upgraded(all);
        all = List.copyOf(fine.values());
        // Which one comes along may be said by the key it had before, or by the one it has.
        String said = with;
        One along = fine.containsKey(said) ? fine.get(said) : fine.values().stream().filter(one -> one.key().equals(said)).findFirst().orElse(null);
        with = along == null || along.wrapped() ? "" : along.key();
        // A parcel stays with whoever brought it, under what it is now.
        things = things.renamed(fine);
        without = Math.clamp(without, 0, CERTAIN);
        TreeSet<String> pots = new TreeSet<>();
        for (String paint : paints) if (ProfilePart.isId(paint) && pots.size() < MAX_PAINTS) pots.add(paint);
        paints = List.copyOf(pots);
    }

    private Herd with(List<One> next) {
        return new Herd(next, with, paints, without, things);
    }

    private Herd with(Things next) {
        return new Herd(all, with, paints, without, next);
    }

    private Herd each(String key, UnaryOperator<One> change) {
        return with(all.stream().map(one -> one.key().equals(key) ? change.apply(one) : one).toList());
    }

    public @Nullable One get(String key) {
        for (One one : all) if (one.key().equals(key)) return one;
        return null;
    }

    public boolean has(SubagentKind kind, SubagentSkin skin) {
        return get(new One(kind, skin).key()) != null;
    }

    public boolean hasPaint(SubagentSkin skin) {
        return paints.contains(skin.id());
    }

    /** Known to its owner: found, and unpacked. */
    public boolean knows(SubagentKind kind, SubagentSkin skin) {
        One one = get(new One(kind, skin).key());
        return one != null && !one.wrapped();
    }

    private Herd plus(One one) {
        List<One> next = new ArrayList<>(all);
        next.add(one);
        return with(next);
    }

    private Herd luck(int without) {
        return new Herd(all, with, paints, without, things);
    }

    /** Whether this player owns every kind, in any skin. */
    public boolean everyKind() {
        return Stream.of(SubagentKind.values()).allMatch(kind -> all.stream().anyMatch(one -> one.kind().equals(kind.id())));
    }

    /**
     * With one more, still in its bundle: the kind that was found, in a skin this player doesn't have it in. Whoever has every skin of that
     * kind gets another kind, the missing ones first. Whoever has everything gets nothing.
     *
     * @param layer some skins are at home in one only
     * @param wanted the kind the lost one wore, or null for any
     */
    public Herd found(long seed, String layer, @Nullable SubagentKind wanted) {
        return found(seed, layer, wanted, false);
    }

    /** @param flourish the skin is rolled twice, and the rarer of the two is it */
    public Herd found(long seed, String layer, @Nullable SubagentKind wanted, boolean flourish) {
        Random random = new Random(HashCommon.mix(seed));
        List<SubagentKind> kinds = Stream.of(SubagentKind.values()).filter(kind -> !left(kind, layer).isEmpty()).toList();
        if (kinds.isEmpty()) return luck(0);
        SubagentKind kind = wanted != null && kinds.contains(wanted) ? wanted : pick(random, kinds);
        List<SubagentSkin> skins = left(kind, layer);
        SubagentSkin skin = roll(random, skins);
        if (flourish) {
            SubagentSkin again = roll(random, skins);
            if (again.often() < skin.often()) skin = again;
        }
        return plus(new One(kind.id(), skin.id(), "", true, "", "", "")).luck(0);
    }

    private static SubagentSkin roll(Random random, List<SubagentSkin> skins) {
        int at = random.nextInt(skins.stream().mapToInt(SubagentSkin::often).sum()), n = 0;
        while (at >= skins.get(n).often()) at -= skins.get(n++).often();
        return skins.get(n);
    }

    private SubagentKind pick(Random random, List<SubagentKind> kinds) {
        List<SubagentKind> missing = kinds.stream().filter(kind -> all.stream().noneMatch(one -> one.kind().equals(kind.id()))).toList();
        List<SubagentKind> from = missing.isEmpty() ? kinds : missing;
        return from.get(random.nextInt(from.size()));
    }

    private List<SubagentSkin> left(SubagentKind kind, String layer) {
        return Stream.of(SubagentSkin.values()).filter(skin -> skin.in(layer) && !has(kind, skin)).toList();
    }

    private Herd plusPaint(String paint) {
        List<String> next = new ArrayList<>(paints);
        next.add(paint);
        return new Herd(all, with, next, without, things);
    }

    /** Whoever could be away on an errand: at home, unpacked, and without anything to hand over. */
    private List<One> free() {
        return all.stream().filter(one -> one.isA() != null && !one.wrapped() && !one.key().equals(with) && things.from(one.key()) == null).toList();
    }

    /** So many of those at home have been somewhere, and each has something nobody has brought before. */
    public Herd back(long seed, int count) {
        Random random = new Random(HashCommon.mix(seed ^ 0x3EE7L));
        Herd now = this;
        for (int i = 0; i < count; i++) {
            List<One> free = now.free();
            if (free.isEmpty()) break;
            // Whoever was sent somewhere that still has something goes before those who please themselves.
            Things has = now.things;
            List<One> sent = free.stream().filter(one -> one.sent() != null && has.open(one.sent())).toList();
            One goes = (sent.isEmpty() ? free : sent).get(random.nextInt((sent.isEmpty() ? free : sent).size()));
            now = now.with(now.things.sent(goes.key(), sent.isEmpty() ? null : goes.sent(), random));
        }
        return now;
    }

    // ---- What happens to a player, on the server ------------------------------------------------

    /** A new one moves in. */
    public static void give(UUID player, SubagentKind kind, SubagentSkin skin) {
        Profiles.change(player, PART, herd -> herd.plus(new One(kind, skin)));
    }

    /** Which one comes along from now on; an empty key is none. */
    public static void take(ServerPlayer player, String key) {
        Profiles.change(player, PART, herd -> new Herd(herd.all, key, herd.paints, herd.without, herd.things));
    }

    /** The layer was won with a lost one helped: each player gets one of their own, of the kind that was helped. */
    static void find(UUID player, long seed, String layer, @Nullable SubagentKind kind) {
        find(player, seed, layer, kind, false);
    }

    static void find(UUID player, long seed, String layer, @Nullable SubagentKind kind, boolean flourish) {
        Profiles.change(player, PART, herd -> herd.found(seed, layer, kind, flourish));
    }

    /** This layer had no lost one. */
    static void none(UUID player) {
        Profiles.change(player, PART, herd -> herd.luck(herd.without + 1));
    }

    /** There was one, helped, and the run was lost before it could come along: the next layer has another. */
    static void owe(UUID player) {
        Profiles.change(player, PART, herd -> herd.luck(CERTAIN));
    }

    /** The one that comes along was called once more. */
    static void called(UUID player, SubagentKind kind) {
        Profiles.change(player, PART, herd -> herd.each(herd.with, one -> one.isA() == kind ? one.called() : one));
    }

    static void unwrap(ServerPlayer player, String key) {
        Profiles.change(player, PART, herd -> herd.each(key, One::opened));
    }

    public static void givePaint(UUID player, SubagentSkin paint) {
        Profiles.change(player, PART, herd -> herd.hasPaint(paint) ? herd : herd.plusPaint(paint.id()));
    }

    /** @param paint null washes it off */
    static void paint(ServerPlayer player, String key, @Nullable SubagentSkin paint) {
        Profiles.change(player, PART, herd -> herd.each(key, one -> one.painted(paint == null ? "" : paint.id())));
    }

    /** Puts it on, or takes it off if it has it on. */
    static void dress(ServerPlayer player, String key, Clothes piece) {
        Profiles.change(player, PART, herd -> herd.each(key, one -> one.dressed(piece)));
    }

    static void name(ServerPlayer player, String key, String name) {
        Profiles.change(player, PART, herd -> herd.each(key, one -> one.named(name)));
    }

    /** The run is over, and so many were away while it went on. */
    static void errands(UUID player, long seed, int count) {
        Profiles.change(player, PART, herd -> herd.back(seed, count));
    }

    static void handOver(ServerPlayer player, String key) {
        Profiles.change(player, PART, herd -> herd.with(herd.things.taken(key)).each(key, One::brought));
    }

    /** Where this one goes while its owner plays; the same again lets it choose. */
    static void plan(ServerPlayer player, String key, Errand errand) {
        Profiles.change(player, PART, herd -> herd.each(key, one -> one.planned(errand)));
    }

    /** All of them go there from now on. @return true if that is where all went already, and now they choose again */
    static boolean planAll(ServerPlayer player, Errand errand) {
        boolean off = Profiles.get(player, PART).all.stream().filter(one -> !one.wrapped()).allMatch(one -> one.plan().equals(errand.id()));
        Profiles.change(player, PART, herd -> herd.with(herd.all.stream().map(one -> one.wrapped() || one.plan().equals(errand.id()) != off ? one : one.planned(errand)).toList()));
        return off;
    }

    /** A run is over, and the one that was along was there for it. */
    static void ran(UUID player, boolean won) {
        Profiles.change(player, PART, herd -> herd.each(herd.with, one -> one.ran(won)));
    }

    /** For the playground: three are back, one from each errand. */
    static void errandsOfEachKind(UUID player, long seed) {
        Profiles.change(player, PART, herd -> {
            Herd now = herd;
            for (int i = 0; i < 200; i++) {
                now = herd.back(seed + i, Things.MOST);
                if (now.things.news().stream().map(Things.News::errand).distinct().count() == Errand.values().length) break;
            }
            return now;
        });
    }

    /** For the playground: everybody in something else. */
    static void dressAll(UUID player) {
        Clothes[] hats = Clothes.all(true), scarves = Clothes.all(false);
        Profiles.change(player, PART, herd -> {
            List<One> next = new ArrayList<>();
            for (One one : herd.all) next.add(one.dressed(hats[next.size() % hats.length]).dressed(scarves[(next.size() * 5 + next.size() / scarves.length) % scarves.length]));
            return herd.with(next);
        });
    }

    /** For the playground: all have been along for a run, and every other one has won it, so that both tricks are there to see. */
    static void seasoned(UUID player) {
        Profiles.change(player, PART, herd -> {
            List<One> next = new ArrayList<>();
            for (One one : herd.all) next.add(one.ran(next.size() % 2 == 0));
            return herd.with(next);
        });
    }

    /** For the playground: every piece, find and postcard. */
    static void everything(UUID player) {
        Profiles.change(player, PART, herd -> herd.with(Things.all()));
    }
}
