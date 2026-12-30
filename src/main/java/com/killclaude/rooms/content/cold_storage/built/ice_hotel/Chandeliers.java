package com.killclaude.rooms.content.cold_storage.built.ice_hotel;

import com.killclaude.combat.belt.BeltSwitchEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The chandeliers of a level during a run, and the winches that let them go: a hit on the target of a winch does what three hits on
 * the chandelier do. A while after one came down the next is let down in its place. Server thread only.
 */
public final class Chandeliers {
    private static final double NEAR = 48;

    /** One place for a chandelier. Positions are the level's own. */
    static final class Hanger {
        private final ChandelierEntity.Look look;
        private final double ceiling, floor;
        private final int back;
        private final @Nullable Vec3 winch;
        private final BiConsumer<Vec3, ServerPlayer> onLanded;
        private Vec3 home;
        private boolean on;
        private long gone = Long.MIN_VALUE;
        private @Nullable ChandelierEntity body;
        private @Nullable BeltSwitchEntity target;

        private Hanger(ChandelierEntity.Look look, Vec3 home, double ceiling, double floor, int back, @Nullable Vec3 winch, BiConsumer<Vec3, ServerPlayer> onLanded) {
            this.look = look;
            this.home = home;
            this.ceiling = ceiling;
            this.floor = floor;
            this.back = back;
            this.winch = winch;
            this.onLanded = onLanded;
        }

        boolean isHanging() {
            return on && body != null && body.isHanging();
        }

        Vec3 home() {
            return home;
        }

        @Nullable ChandelierEntity body() {
            return isHanging() ? body : null;
        }
    }

    private final LiveSite live;
    private final Map<String, Hanger> all = new LinkedHashMap<>();

    Chandeliers(LiveSite live) {
        this.live = live;
        live.after(1, this::tick);
    }

    /**
     * @param home  the middle of its underside
     * @param back  ticks until the next one hangs there
     * @param winch where the target of its winch sits, or null if it has none
     */
    void add(String id, ChandelierEntity.Look look, Vec3 home, double ceiling, double floor, int back, @Nullable Vec3 winch, BiConsumer<Vec3, ServerPlayer> onLanded) {
        all.put(id, new Hanger(look, home, ceiling, floor, back, winch, onLanded));
    }

    Hanger get(String id) {
        return all.get(id);
    }

    /** Lets it down, or takes it and its winch away. */
    void show(String id, boolean on) {
        Hanger h = all.get(id);
        if (h.on == on) return;
        h.on = on;
        h.gone = Long.MIN_VALUE;
        if (on) return;
        if (h.body != null) h.body.discard();
        if (h.target != null) h.target.discard();
        h.body = null;
        h.target = null;
    }

    /** Sends it along its rail. One that is on the floor just now comes back in the new place. */
    void slide(String id, Vec3 home) {
        Hanger h = all.get(id);
        h.home = home;
        if (h.body != null && !h.body.isRemoved()) h.body.slideTo(live.site.world(home));
    }

    void drop(String id, @Nullable ServerPlayer by) {
        Hanger h = all.get(id);
        if (h.isHanging()) h.body.drop(by);
    }

    private void tick() {
        live.after(1, this::tick);
        List<ServerPlayer> here = live.playersHere();
        long now = live.level.getGameTime();
        for (Map.Entry<String, Hanger> entry : all.entrySet()) {
            Hanger h = entry.getValue();
            if (!h.on) continue;
            Vec3 at = live.site.world(h.home);
            if (here.stream().noneMatch(p -> p.position().closerThan(at, NEAR)) || !live.level.isPositionEntityTicking(BlockPos.containing(at))) continue;
            if ((h.body == null || h.body.isRemoved()) && now >= h.gone) {
                double y = live.site.origin.getY();
                h.body = ChandelierEntity.hang(live.level, h.look, at, y + h.ceiling, y + h.floor, (where, by) -> {
                    h.gone = live.level.getGameTime() + h.back;
                    h.onLanded.accept(where.subtract(Vec3.atLowerCornerOf(live.site.origin)), by);
                });
                h.body.addTag(Site.RUN_TAG);
            }
            if (h.winch != null && (h.target == null || h.target.isRemoved())) {
                h.target = BeltSwitchEntity.put(live.level, live.site.world(h.winch), by -> drop(entry.getKey(), by));
                h.target.addTag(Site.RUN_TAG);
            }
        }
    }
}
