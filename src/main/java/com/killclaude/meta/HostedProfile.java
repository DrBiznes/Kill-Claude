package com.killclaude.meta;

import com.killclaude.KillClaude;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

/**
 * One player's profile while they play here. Every change has a number and is remembered until the player's own game says
 * that it has it. So one made while they are away, or lost with a connection, is made again when they are back, and none is
 * made twice.
 */
public final class HostedProfile {
    /** Of changes nobody confirms. */
    private static final int MAX_OPEN = 256;

    /** Where changes go. */
    @FunctionalInterface
    public interface Wire {
        void send(ProfilePartPayload payload);
    }

    private record Change<T>(int seq, ProfilePart<T> part, UnaryOperator<T> how) {}

    private final UUID session;
    private final Map<String, CompoundTag> parts = new HashMap<>();
    /** Parts this build can't read. The player's own copy of them stays as it is, and what is earned counts for now only. */
    private final Set<String> locked = new HashSet<>();
    private final Deque<Change<?>> open = new ArrayDeque<>();
    private int seq;
    private boolean copy;
    /** Null while they are away or their profile is still on its way. */
    private @Nullable Wire wire;

    public HostedProfile(UUID session) {
        this.session = session;
    }

    /** They joined: what they send now counts, not what was here. */
    public void joined() {
        wire = null;
        parts.clear();
        locked.clear();
    }

    /** They are gone. @return whether something is still owed to them */
    public boolean left() {
        wire = null;
        return !open.isEmpty();
    }

    public boolean ready() {
        return wire != null;
    }

    /**
     * One part from the player's computer. What it holds is checked by the part itself, when it is first read.
     *
     * @param session of the host who changed it last
     * @param seq     that change's number there
     */
    public void offered(String id, byte[] data, UUID session, int seq) {
        if (ready() || parts.size() >= ProfileData.MAX_PARTS || !ProfileData.isId(id)) return;
        CompoundTag tag = ProfileData.part(data);
        if (tag == null) return;
        parts.put(id, tag);
        seen(id, session, seq);
    }

    /**
     * That was all of it.
     *
     * @param copy nothing that happens here is kept: the playground
     */
    public void complete(boolean copy, Wire wire) {
        if (ready()) return;
        this.wire = wire;
        this.copy = copy;
        // Each part once, as new as the last change to it.
        Map<String, Integer> newest = new LinkedHashMap<>();
        Set<String> changed = new HashSet<>();
        for (Change<?> change : open) {
            newest.put(change.part().id(), change.seq());
            if (apply(change)) changed.add(change.part().id());
        }
        open.removeIf(change -> !changed.contains(change.part().id()));
        newest.forEach((id, seq) -> {
            if (changed.contains(id)) send(id, seq);
        });
    }

    /** The player's game has everything up to this change of a part. */
    public void seen(String id, UUID session, int seq) {
        if (session.equals(this.session)) open.removeIf(change -> change.part().id().equals(id) && change.seq() <= seq);
    }

    public <T> T get(ProfilePart<T> part) {
        T value = part.read(parts.get(part.id()));
        if (value != null) return value;
        if (locked.add(part.id())) KillClaude.LOGGER.warn("[profile] part {} can't be read here: damaged, or from a newer version", part.id());
        parts.remove(part.id());
        return part.empty();
    }

    public <T> void change(ProfilePart<T> part, UnaryOperator<T> how) {
        Change<T> change = new Change<>(++seq, part, how);
        if (ready() && !apply(change)) return;
        open.addLast(change);
        if (open.size() > MAX_OPEN) open.removeFirst();
        if (ready()) send(part.id(), seq);
    }

    /** @return whether anything is different now */
    private <T> boolean apply(Change<T> change) {
        ProfilePart<T> part = change.part();
        T now = get(part), next = change.how().apply(now);
        if (next.equals(now)) return false;
        CompoundTag tag = part.write(next);
        if (ProfileData.bytes(tag).length > ProfileData.MAX_BYTES) {
            KillClaude.LOGGER.error("[profile] part {} is full, a change is lost", part.id());
            return false;
        }
        parts.put(part.id(), tag);
        return true;
    }

    private void send(String id, int seq) {
        CompoundTag tag = parts.get(id);
        if (wire != null) wire.send(new ProfilePartPayload(id, tag == null ? new byte[0] : ProfileData.bytes(tag), session, seq, !copy && !locked.contains(id)));
    }

    /** Empties a copy. @return false if this is no copy, and nothing happened */
    public boolean clear() {
        if (!copy || !ready()) return false;
        open.clear();
        Set<String> gone = Set.copyOf(parts.keySet());
        parts.clear();
        gone.forEach(id -> send(id, seq));
        return true;
    }
}
