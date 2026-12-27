package com.killclaude.subagent;

import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.Profiles;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeSet;
import java.util.UUID;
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
 * @param plain   how many finds in a row were no super rare kind
 */
public record Herd(List<One> all, String with, List<String> paints, int without, int plain) {
    /** After this many layers without a lost one the next has one for certain. A new player starts here. */
    static final int CERTAIN = 3;
    /** One find in ten is super rare, and the next one for certain after this many that were not. */
    private static final int RARE_ONE_IN = 10, RARE_AFTER = 12;
    /** 24 KiB is what a part may take, and one of these is under a hundred bytes. */
    private static final int MAX = 200, MAX_PAINTS = 32;

    /**
     * @param skin  what it was found in, which never changes
     * @param paint what it is painted with on top, or empty
     * @param wrapped still sits on its bundle at the ranch, and nobody has seen yet what it is
     */
    public record One(String kind, String skin, String paint, boolean wrapped) {
        static final Codec<One> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("kind").forGetter(One::kind),
                Codec.STRING.fieldOf("skin").forGetter(One::skin),
                Codec.STRING.optionalFieldOf("paint", "").forGetter(One::paint),
                Codec.BOOL.optionalFieldOf("wrapped", false).forGetter(One::wrapped)).apply(i, One::new));

        public One(String kind, String skin, String paint) {
            this(kind, skin, paint, false);
        }

        public One(SubagentKind kind, SubagentSkin skin) {
            this(kind.id(), skin.id(), "");
        }

        public String key() {
            return kind + "." + skin;
        }

        private boolean fine() {
            return ProfilePart.isId(kind) && ProfilePart.isId(skin) && (paint.isEmpty() || ProfilePart.isId(paint));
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

        private One painted(String with) {
            return new One(kind, skin, with, wrapped);
        }
    }

    public static final Herd NONE = new Herd(List.of(), "", List.of(), CERTAIN, 0);

    public static final ProfilePart<Herd> PART = new ProfilePart<>("subagents", 1, RecordCodecBuilder.create(i -> i.group(
            One.CODEC.listOf().optionalFieldOf("all", List.of()).forGetter(Herd::all),
            Codec.STRING.optionalFieldOf("with", "").forGetter(Herd::with),
            Codec.STRING.listOf().optionalFieldOf("paints", List.of()).forGetter(Herd::paints),
            Codec.INT.optionalFieldOf("without", CERTAIN).forGetter(Herd::without),
            Codec.INT.optionalFieldOf("plain", 0).forGetter(Herd::plain)).apply(i, Herd::new)), NONE);

    public Herd {
        Map<String, One> fine = new LinkedHashMap<>();
        for (One one : all) if (one.fine() && fine.size() < MAX) fine.putIfAbsent(one.key(), one);
        all = List.copyOf(fine.values());
        if (!fine.containsKey(with) || fine.get(with).wrapped()) with = "";
        without = Math.clamp(without, 0, CERTAIN);
        plain = Math.clamp(plain, 0, RARE_AFTER);
        TreeSet<String> pots = new TreeSet<>();
        for (String paint : paints) if (ProfilePart.isId(paint) && pots.size() < MAX_PAINTS) pots.add(paint);
        paints = List.copyOf(pots);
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
        return new Herd(next, with, paints, without, plain);
    }

    private Herd luck(int without, int plain) {
        return new Herd(all, with, paints, without, plain);
    }

    /**
     * With one more, still in its bundle. Kinds this player doesn't have come first, and never one they have in the same skin.
     * Whoever has everything gets nothing.
     *
     * @param layer some skins are at home in one only
     */
    public Herd found(long seed, String layer) {
        Random random = new Random(HashCommon.mix(seed));
        boolean rare = plain >= RARE_AFTER || random.nextInt(RARE_ONE_IN) == 0;
        for (boolean group : new boolean[] {rare, !rare}) {
            List<SubagentKind> kinds = Stream.of(SubagentKind.values()).filter(kind -> kind.rare() == group && !left(kind, layer).isEmpty()).toList();
            if (kinds.isEmpty()) continue;
            List<SubagentKind> missing = kinds.stream().filter(kind -> all.stream().noneMatch(one -> one.kind().equals(kind.id()))).toList();
            if (!missing.isEmpty()) kinds = missing;
            SubagentKind kind = kinds.get(random.nextInt(kinds.size()));
            List<SubagentSkin> skins = left(kind, layer);
            int at = random.nextInt(skins.stream().mapToInt(SubagentSkin::often).sum()), n = 0;
            while (at >= skins.get(n).often()) at -= skins.get(n++).often();
            return plus(new One(kind.id(), skins.get(n).id(), "", true)).luck(0, group ? 0 : plain + 1);
        }
        return luck(0, plain);
    }

    private List<SubagentSkin> left(SubagentKind kind, String layer) {
        return Stream.of(SubagentSkin.values()).filter(skin -> skin.in(layer) && !has(kind, skin)).toList();
    }

    private Herd plusPaint(String paint) {
        List<String> next = new ArrayList<>(paints);
        next.add(paint);
        return new Herd(all, with, next, without, plain);
    }

    private Herd painted(String key, String paint) {
        return new Herd(all.stream().map(one -> one.key().equals(key) ? one.painted(paint) : one).toList(), with, paints, without, plain);
    }

    // ---- What happens to a player, on the server ------------------------------------------------

    /** A new one moves in. */
    public static void give(UUID player, SubagentKind kind, SubagentSkin skin) {
        Profiles.change(player, PART, herd -> herd.plus(new One(kind, skin)));
    }

    /** Which one comes along from now on; an empty key is none. */
    public static void take(ServerPlayer player, String key) {
        Profiles.change(player, PART, herd -> new Herd(herd.all, key, herd.paints, herd.without, herd.plain));
    }

    /** The layer was won with a lost one helped: each player gets one of their own. */
    static void find(UUID player, long seed, String layer) {
        Profiles.change(player, PART, herd -> herd.found(seed, layer));
    }

    /** For the playground: the next find is super rare. */
    static void rareNext(UUID player) {
        Profiles.change(player, PART, herd -> herd.luck(herd.without, RARE_AFTER));
    }

    /** This layer had no lost one. */
    static void none(UUID player) {
        Profiles.change(player, PART, herd -> herd.luck(herd.without + 1, herd.plain));
    }

    /** There was one, helped, and the run was lost before it could come along: the next layer has another. */
    static void owe(UUID player) {
        Profiles.change(player, PART, herd -> herd.luck(CERTAIN, herd.plain));
    }

    static void unwrap(ServerPlayer player, String key) {
        Profiles.change(player, PART, herd -> new Herd(herd.all.stream().map(one -> one.key().equals(key) ? new One(one.kind, one.skin, one.paint) : one).toList(),
                herd.with, herd.paints, herd.without, herd.plain));
    }

    public static void givePaint(UUID player, SubagentSkin paint) {
        Profiles.change(player, PART, herd -> herd.hasPaint(paint) ? herd : herd.plusPaint(paint.id()));
    }

    /** @param paint null washes it off */
    static void paint(ServerPlayer player, String key, @Nullable SubagentSkin paint) {
        Profiles.change(player, PART, herd -> herd.painted(key, paint == null ? "" : paint.id()));
    }
}
