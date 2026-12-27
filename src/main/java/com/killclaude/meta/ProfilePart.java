package com.killclaude.meta;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

/**
 * One feature's share of a player's profile. A constant is all it takes; there is no list to add it to:
 *
 * <pre>public static final ProfilePart&lt;Worlds&gt; PART = new ProfilePart&lt;&gt;("worlds", 1, Worlds.CODEC, Worlds.NONE);</pre>
 *
 * Read and change it through {@link Profiles} on the server and {@code meta.client.MyProfile} on the player's own screen.
 *
 * @param id      lower case letters, digits and _; never changes once a build with it is out
 * @param version goes up when the shape changes
 * @param codec   of an immutable value with an {@code equals}. The data comes from somebody else's computer, so the value's
 *                own constructor puts numbers back into their range and drops what makes no sense
 * @param empty   for a player who has nothing yet
 * @param upgrade makes this version's data of an older one's
 */
public record ProfilePart<T>(String id, int version, Codec<T> codec, T empty, Upgrade upgrade) {
    private static final String VERSION = "V", DATA = "D";

    @FunctionalInterface
    public interface Upgrade {
        Tag from(int version, Tag old);
    }

    public ProfilePart {
        if (!ProfileData.isId(id) || version < 1) throw new IllegalArgumentException("bad profile part " + id);
    }

    public ProfilePart(String id, int version, Codec<T> codec, T empty) {
        this(id, version, codec, empty, (from, old) -> old);
    }

    /** Whether this can be an id, of a part or of anything in one. For a part's constructor, which drops what can't. */
    public static boolean isId(String id) {
        return ProfileData.isId(id);
    }

    CompoundTag write(T value) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(VERSION, version);
        tag.put(DATA, codec.encodeStart(NbtOps.INSTANCE, value).getOrThrow());
        return tag;
    }

    /** @return null for data that this build can't read: damaged, or from a newer one */
    public @Nullable T read(@Nullable CompoundTag tag) {
        if (tag == null) return empty;
        int from = tag.getInt(VERSION);
        Tag data = tag.get(DATA);
        if (from < 1 || from > version || data == null) return null;
        try {
            return codec.parse(NbtOps.INSTANCE, from == version ? data : upgrade.from(from, data)).result().orElse(null);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
