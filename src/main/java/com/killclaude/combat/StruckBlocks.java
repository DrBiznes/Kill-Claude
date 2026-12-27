package com.killclaude.combat;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Blocks of a level that do something when a weapon hits them: a mirror that turns, a switch across the room. Swings, bullets, bolts and
 * discs count, as they do for loose things ({@link LooseHits}, which reports them here). Whoever puts one in takes it out again. Server thread only.
 */
public final class StruckBlocks {
    private StruckBlocks() {}

    private static final Map<GlobalPos, Consumer<ServerPlayer>> ALL = new HashMap<>();

    public static void put(ServerLevel level, BlockPos pos, Consumer<ServerPlayer> action) {
        ALL.put(GlobalPos.of(level.dimension(), pos.immutable()), action);
    }

    public static void remove(ServerLevel level, BlockPos pos) {
        ALL.remove(GlobalPos.of(level.dimension(), pos));
    }

    static void shot(ServerLevel level, BlockPos pos, ServerPlayer by) {
        if (ALL.isEmpty()) return;
        Consumer<ServerPlayer> action = ALL.get(GlobalPos.of(level.dimension(), pos));
        if (action != null) action.accept(by);
    }

    /** The nearest one in front of somebody: a wide swing between two mirrors turns one of them. */
    static void swing(ServerPlayer by, double reach, double halfDegrees) {
        if (ALL.isEmpty()) return;
        Vec3 eye = by.getEyePosition(), look = by.getLookAngle();
        GlobalPos best = null;
        double nearest = reach + 0.5;
        for (GlobalPos at : ALL.keySet()) {
            if (at.dimension() != by.level().dimension()) continue;
            Vec3 to = Vec3.atCenterOf(at.pos()).subtract(eye);
            double away = to.length();
            if (away >= nearest || away > 1 && to.normalize().dot(look) < Math.cos(Math.toRadians(halfDegrees))) continue;
            nearest = away;
            best = at;
        }
        if (best != null) ALL.get(best).accept(by);
    }
}
