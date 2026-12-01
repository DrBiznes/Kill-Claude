package com.killclaude.rooms.def;

import com.killclaude.rooms.kit.LayerType;
import java.util.List;

/** A room's identity and the fields the layout reads (ROOMS §1). Grows with the validator (ROOM_KIT §12 step 5). */
public final class RoomMeta {
    public final String id;
    public List<LayerType> layers = List.of(LayerType.ONBOARDING);
    public String type = "dev";
    public float depth = 0f;
    public String unique = "";

    private RoomMeta(String id) {
        this.id = id;
    }

    /** @param id lower case with slashes, such as {@code wing/hookshot/02_gap_a} or {@code dev/specimen} */
    public static RoomMeta of(String id) {
        if (!id.matches("[a-z0-9_]+(/[a-z0-9_]+)*")) throw new IllegalArgumentException("Bad room id '" + id + "'");
        return new RoomMeta(id);
    }

    public RoomMeta type(String type) {
        this.type = type;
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
}
