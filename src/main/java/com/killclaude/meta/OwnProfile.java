package com.killclaude.meta;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.Nullable;

/** A player's profile on their own computer: what is in the file, and what they see, which differs in the playground. Client thread only. */
public final class OwnProfile {
    private final ProfileFile file;
    private ProfileFile.Content kept;
    private final Map<String, CompoundTag> view = new HashMap<>();
    /** Read parts, because screens ask every frame. */
    private final Map<ProfilePart<?>, Object> read = new HashMap<>();

    public OwnProfile(ProfileFile file) {
        this.file = file;
        reload();
    }

    /** What the file says, and nothing else. */
    public void reload() {
        kept = file.read();
        view.clear();
        kept.parts().forEach((id, part) -> view.put(id, part.part()));
        read.clear();
    }

    /** All of it to a host, on joining. */
    public void offer(Consumer<CustomPacketPayload> host) {
        reload();
        kept.parts().forEach((id, part) -> {
            byte[] data = ProfileData.bytes(part.part());
            if (ProfileData.isId(id) && data.length <= ProfileData.MAX_BYTES) host.accept(new ProfileOfferPayload(id, data, part.session(), part.seq()));
        });
        host.accept(ProfileSeenPayload.ALL);
    }

    /** @return what to answer, or null for something no host should send */
    public @Nullable ProfileSeenPayload receive(ProfilePartPayload payload) {
        if (!ProfileData.isId(payload.id()) || view.size() >= ProfileData.MAX_PARTS && !view.containsKey(payload.id())) return null;
        if (payload.data().length == 0) {
            // The file only ever grows.
            if (payload.keep()) return null;
            view.remove(payload.id());
        } else {
            CompoundTag part = ProfileData.part(payload.data());
            if (part == null) return null;
            view.put(payload.id(), part);
            if (payload.keep()) {
                kept = kept.with(payload.id(), new ProfileFile.Kept(part, payload.session(), payload.seq()));
                file.write(kept);
            }
        }
        read.clear();
        return new ProfileSeenPayload(payload.id(), payload.session(), payload.seq());
    }

    @SuppressWarnings("unchecked")
    public <T> T get(ProfilePart<T> part) {
        return (T) read.computeIfAbsent(part, p -> {
            T value = part.read(view.get(part.id()));
            return value == null ? part.empty() : value;
        });
    }

    public void flush() {
        file.flush();
    }
}
