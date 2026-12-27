package com.killclaude.subagent;

import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.Profiles;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * The Subagents a player owns, in their profile. None is ever lost, so this is also what the album shows. Kinds, skins and
 * paints of a build this one doesn't know stay in here and are left out of everything else.
 *
 * @param all    in the order they were found, never two of a kind in the same skin
 * @param with   the {@link One#key} of the one that comes along, or empty
 * @param paints the pots of paint this player has earned, by skin
 */
public record Herd(List<One> all, String with, List<String> paints) {
    /** 24 KiB is what a part may take, and one of these is under a hundred bytes. */
    private static final int MAX = 200, MAX_PAINTS = 32;

    /**
     * @param skin  what it was found in, which never changes
     * @param paint what it is painted with on top, or empty
     */
    public record One(String kind, String skin, String paint) {
        static final Codec<One> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("kind").forGetter(One::kind),
                Codec.STRING.fieldOf("skin").forGetter(One::skin),
                Codec.STRING.optionalFieldOf("paint", "").forGetter(One::paint)).apply(i, One::new));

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
            return new One(kind, skin, with);
        }
    }

    public static final Herd NONE = new Herd(List.of(), "", List.of());

    public static final ProfilePart<Herd> PART = new ProfilePart<>("subagents", 1, RecordCodecBuilder.create(i -> i.group(
            One.CODEC.listOf().optionalFieldOf("all", List.of()).forGetter(Herd::all),
            Codec.STRING.optionalFieldOf("with", "").forGetter(Herd::with),
            Codec.STRING.listOf().optionalFieldOf("paints", List.of()).forGetter(Herd::paints)).apply(i, Herd::new)), NONE);

    public Herd {
        Map<String, One> fine = new LinkedHashMap<>();
        for (One one : all) if (one.fine() && fine.size() < MAX) fine.putIfAbsent(one.key(), one);
        all = List.copyOf(fine.values());
        if (!fine.containsKey(with)) with = "";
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

    private Herd plus(One one) {
        List<One> next = new ArrayList<>(all);
        next.add(one);
        return new Herd(next, with, paints);
    }

    private Herd plusPaint(String paint) {
        List<String> next = new ArrayList<>(paints);
        next.add(paint);
        return new Herd(all, with, next);
    }

    private Herd painted(String key, String paint) {
        return new Herd(all.stream().map(one -> one.key().equals(key) ? one.painted(paint) : one).toList(), with, paints);
    }

    // ---- What happens to a player, on the server ------------------------------------------------

    /** A new one moves in. */
    public static void give(UUID player, SubagentKind kind, SubagentSkin skin) {
        Profiles.change(player, PART, herd -> herd.plus(new One(kind, skin)));
    }

    /** Which one comes along from now on; an empty key is none. */
    public static void take(ServerPlayer player, String key) {
        Profiles.change(player, PART, herd -> new Herd(herd.all, key, herd.paints));
    }

    public static void givePaint(UUID player, SubagentSkin paint) {
        Profiles.change(player, PART, herd -> herd.hasPaint(paint) ? herd : herd.plusPaint(paint.id()));
    }

    /** @param paint null washes it off */
    static void paint(ServerPlayer player, String key, @Nullable SubagentSkin paint) {
        Profiles.change(player, PART, herd -> herd.painted(key, paint == null ? "" : paint.id()));
    }
}
