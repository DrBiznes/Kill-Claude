package com.killclaude.rooms.hook;

import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The handles of a {@link LiveSite}. One on a moving body goes where the body goes. They are there while a player is near and
 * their chunk ticks, and come back by themselves if it slept. Server thread only.
 */
public final class Handles {
    private static final double NEAR = 60;

    private static final class One {
        final Site.Handle spec;
        @Nullable HandleEntity entity;
        /** Until this tick it can't be pulled. */
        int busyUntil;

        One(Site.Handle spec) {
            this.spec = spec;
        }
    }

    private final LiveSite live;
    private final List<One> all = new ArrayList<>();
    private int ticks;

    public Handles(LiveSite live) {
        this.live = live;
        for (Site.Handle handle : live.site.handles) all.add(new One(handle));
    }

    public void tick(List<ServerPlayer> here) {
        ticks++;
        for (One one : all) {
            Vec3 at = where(one.spec);
            if (one.entity == null || one.entity.isRemoved()) {
                if (ticks % 10 != 0 || at == null || here.stream().noneMatch(p -> p.position().closerThan(at, NEAR)) || !live.level.isPositionEntityTicking(BlockPos.containing(at))) continue;
                one.entity = HandleEntity.put(live.level, at, one.spec.faces().toYRot(), player -> pulled(one, player));
                one.entity.addTag(Site.RUN_TAG);
            } else if (at != null) {
                one.entity.place(at, one.spec.faces().toYRot());
            }
            one.entity.setReady(ticks >= one.busyUntil);
        }
    }

    private void pulled(One one, ServerPlayer player) {
        one.busyUntil = ticks + one.spec.rest();
        one.spec.onPull().accept(live, player);
    }

    /** As if a player had pulled it, for the robot. */
    public @Nullable HandleEntity entity(String id) {
        return all.stream().filter(o -> o.spec.id().equals(id)).map(o -> o.entity).findFirst().orElse(null);
    }

    private @Nullable Vec3 where(Site.Handle handle) {
        Vec3 at = live.site.world(handle.at());
        if (handle.body() == null) return at;
        UUID body = live.bodyId(handle.body());
        if (body == null) return null;
        Vec3 now = SableBridge.position(live.level, body), home = KinematicMover.home(live.level, body);
        return now == null || home == null ? null : at.add(now.subtract(home));
    }

    public void end() {
        for (One one : all) if (one.entity != null) one.entity.discard();
    }
}
