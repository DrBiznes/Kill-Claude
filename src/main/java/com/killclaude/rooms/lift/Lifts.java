package com.killclaude.rooms.lift;

import com.killclaude.rooms.level.Site;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Keeps a level's chairlifts running while it is played: spawns them, and spawns them again when their chunk went to sleep and took them along. */
public final class Lifts {
    private final ServerLevel level;
    private final List<Lift> lifts;
    private final Map<String, ChairliftEntity> live = new HashMap<>();

    public Lifts(ServerLevel level, Site site) {
        this.level = level;
        this.lifts = site.lifts.stream().map(l -> l.moved(net.minecraft.world.phys.Vec3.atLowerCornerOf(site.origin))).toList();
    }

    public void tick() {
        for (Lift lift : lifts) {
            ChairliftEntity there = live.get(lift.id());
            if (there != null && !there.isRemoved()) continue;
            if (!level.isPositionEntityTicking(BlockPos.containing(lift.low().lerp(lift.high(), 0.5)))) continue;
            live.put(lift.id(), ChairliftEntity.spawn(level, lift, Site.RUN_TAG));
        }
    }

    public void end() {
        // A seat without its lift lets go by itself.
        live.values().forEach(ChairliftEntity::discard);
        live.clear();
    }
}
