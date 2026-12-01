package com.killclaude.rooms.def;

import com.killclaude.rooms.kit.LayerType;
import java.util.List;
import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/** A room's identity and the fields the layout reads (ROOMS §1). */
public final class RoomMeta {
    public enum Type {
        /** Kit catalogues and test rooms. Never offered in a run. */
        DEV, COMBAT, PUZZLE, PARKOUR, TREASURE;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public final String id;
    public List<LayerType> layers = List.of(LayerType.ONBOARDING);
    public Type type = Type.DEV;
    public @Nullable String wing;
    public int slot;
    public @Nullable String alt;
    public float depth = 0f;
    public String unique = "";
    public List<String> requires = List.of("double_jump");
    public List<String> teaches = List.of();
    public int minPlayers = 1, maxPlayers = 4;
    public int difficulty = 1;
    public List<String> hints = List.of();

    private RoomMeta(String id) {
        this.id = id;
    }

    /** @param id lower case with slashes, such as {@code wing/hookshot/02_gap_a} or {@code dev/specimen} */
    public static RoomMeta of(String id) {
        if (!id.matches("[a-z0-9_]+(/[a-z0-9_]+)*")) throw new IllegalArgumentException("Bad room id '" + id + "'");
        return new RoomMeta(id);
    }

    public RoomMeta type(Type type) {
        this.type = type;
        return this;
    }

    /**
     * The room's place in a wing (ROOMS §2b).
     *
     * @param slot 1 for the wing's first room
     * @param alt  names an alternate room for the same slot, usually "a"
     */
    public RoomMeta wing(String wing, int slot, String alt) {
        this.wing = wing;
        this.slot = slot;
        this.alt = alt;
        return this;
    }

    /** The layer types this room may be skinned for. It is baked once for each. */
    public RoomMeta layers(LayerType... layers) {
        this.layers = List.of(layers);
        return this;
    }

    /** 0.0 at the hall, 1.0 at the capstone. Kits respond to it. */
    public RoomMeta depth(float depth) {
        this.depth = depth;
        return this;
    }

    /** The one thing this room has that exists nowhere else. The bake fails a room without it. */
    public RoomMeta unique(String unique) {
        this.unique = unique;
        return this;
    }

    /**
     * Tools and moves the party must own: {@code double_jump}, {@code hookshot}, {@code slam}... The
     * default is {@code double_jump}, which everyone has (ROOMS §4a). The reachability check widens
     * its moves by what is listed here.
     */
    public RoomMeta requires(String... requires) {
        this.requires = List.of(requires);
        return this;
    }

    public RoomMeta teaches(String... teaches) {
        this.teaches = List.of(teaches);
        return this;
    }

    public RoomMeta players(int min, int max) {
        this.minPlayers = min;
        this.maxPlayers = max;
        return this;
    }

    public RoomMeta difficulty(int difficulty) {
        this.difficulty = difficulty;
        return this;
    }

    /** The two hint tiers' translation keys: a nudge, then a clearer pointer (ROOMS §4 rule 4). */
    public RoomMeta hints(String nudge, String pointer) {
        this.hints = List.of(nudge, pointer);
        return this;
    }
}
