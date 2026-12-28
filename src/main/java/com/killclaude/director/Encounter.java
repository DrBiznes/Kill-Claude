package com.killclaude.director;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Something a room is locked for until it is over: waves ({@link Battle}) or a boss ({@link BossBattle}). Owns its enemies. */
public interface Encounter {
    /** @return true once it is won */
    boolean tick(Collection<ServerPlayer> fighters, double intensity);

    /** The wave or round being fought, from 1; 0 before the first. */
    int wave();

    int waveCount();

    /** How full the bar is, 0 to 1. */
    float remaining();

    int killed();

    /** Enemies of this wave still standing or on their way, of {@link #waveSize}. Both 0 where nobody counts them. */
    default int left() {
        return 0;
    }

    default int waveSize() {
        return 0;
    }

    Vec3 centre();

    List<UUID> enemies();

    /** Takes whatever is left out of the world. */
    void end();

    /** What the bar says all the way through, or null to count waves. */
    default @Nullable Component title() {
        return null;
    }

    /** What to tell somebody in it who asks for help: a translation key, or null. */
    default @Nullable String advice() {
        return null;
    }

    /** What a fight that won't end is waiting for, for the self-test's log. */
    default String describe() {
        return getClass().getSimpleName();
    }
}
