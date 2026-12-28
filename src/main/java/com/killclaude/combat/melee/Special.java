package com.killclaude.combat.melee;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** What RMB does. One object for everybody: what belongs to one use is in its {@link Use}. */
interface Special {
    /** One use of it, from the press until it ends. */
    final class Use {
        /** 0 at the press. */
        int age;
        /** Along the floor, where the player looked when it began. */
        Vec3 way = Vec3.ZERO;
        /** Ids of whom it has hit, for one that hits everybody once. */
        final Set<Integer> hit = new HashSet<>();
        /** Where the player was a tick ago. */
        Vec3 before = Vec3.ZERO;
    }

    /** In ticks, from its end. */
    int recharge();

    /** Every tick from the press on. @return whether it goes on */
    boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held);

    /** It is over, or the weapon has left the hand: whatever it did to the player goes. */
    default void end(ServerPlayer player) {}
}
