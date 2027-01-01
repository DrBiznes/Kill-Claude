package com.killclaude.combat.melee;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What RMB does. One object for everybody: what belongs to one use is in its {@link Use}. */
public interface Special {
    /** One use of it, from the press until it ends. */
    final class Use {
        /** 0 at the press. */
        public int age;
        /** Along the floor, where the player looked when it began. */
        public Vec3 way = Vec3.ZERO;
        /** Ids of whom it has hit, for one that hits everybody once. */
        public final Set<Integer> hit = new HashSet<>();
        /** Where the player was a tick ago. */
        public Vec3 before = Vec3.ZERO;
        /** Whom it holds on to. */
        public @Nullable LivingEntity caught;
        /** Whether LMB is down as well. */
        public boolean primary;
        /** Whether it did what it is for. */
        public boolean done;
    }

    /** In ticks, from its end. */
    int recharge();

    /** The same after this use of it: one that came to nothing is back sooner. */
    default int recharge(Use use) {
        return recharge();
    }

    /** Every tick from the press on. @return whether it goes on */
    boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held);

    /** LMB is pressed while it goes on. @return whether that was for this, and not for the chain */
    default boolean pressed(ServerPlayer player, Use use) {
        return false;
    }

    /** What part of a hit's damage the blade itself does. The rest has to come from this, in {@link #landed}. */
    default double bladeShare() {
        return 1;
    }

    /** A hit of the chain has landed on these. For a special that leaves something behind in the blade. */
    default void landed(ServerPlayer player, MeleeItem weapon, Hit hit, java.util.List<LivingEntity> targets) {}

    /** It is over, or the weapon has left the hand: whatever it did to the player goes. */
    default void end(ServerPlayer player) {}

    /** The player has left: whatever it remembers of them goes. */
    default void forget(ServerPlayer player) {}

    /** The server has stopped. */
    default void clear() {}
}
