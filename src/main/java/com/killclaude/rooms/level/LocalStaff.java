package com.killclaude.rooms.level;

import com.killclaude.enemy.KcEnemy;
import com.killclaude.run.Run;
import com.killclaude.layout.Layer;
import com.killclaude.world.locals.LocalEntity;
import com.killclaude.world.locals.Locals;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Keeps the locals of a {@link LiveSite} at their spots while the run lasts. Server thread only. */
public final class LocalStaff {
    /** An enemy this near sends them into hiding. */
    private static final double SCARED = 24;
    /** They come out this many looks after the last one is gone. */
    private static final int WAITS = 3;

    private final LiveSite live;
    private final Map<String, LocalEntity> here = new HashMap<>();
    private final Map<String, Integer> scared = new HashMap<>();

    LocalStaff(LiveSite live) {
        this.live = live;
    }

    /** Once a second. They are not saved with the world, so whoever went with their chunk comes back with it. */
    void tick() {
        Run.Outcome outcome = live.run.outcome();
        boolean free = outcome == Run.Outcome.NEXT || outcome == Run.Outcome.WON;
        for (Site.Local local : live.site.locals) {
            LocalEntity somebody = here.get(local.id());
            if (somebody == null || somebody.isRemoved()) somebody = settle(local);
            if (somebody == null) continue;
            boolean danger = live.fighting() && !live.level.getEntitiesOfClass(Mob.class, somebody.getBoundingBox().inflate(SCARED), e -> e instanceof KcEnemy && e.isAlive()).isEmpty();
            int left = danger ? WAITS : Math.max(0, scared.getOrDefault(local.id(), 0) - 1);
            scared.put(local.id(), left);
            somebody.hide(left > 0);
            if (free) somebody.rejoice();
        }
    }

    private @Nullable LocalEntity settle(Site.Local local) {
        Vec3 post = live.site.world(Vec3.atBottomCenterOf(local.pos()));
        if (!live.level.isPositionEntityTicking(BlockPos.containing(post))) return null;
        LocalEntity somebody = Locals.LOCAL.get().create(live.level);
        if (somebody == null) return null;
        somebody.settle(local.folk(), Layer.of(live.site.id) + "." + local.id(), local.paint(), local.act(), post, local.yaw(), local.to() == null ? null : live.site.world(Vec3.atBottomCenterOf(local.to())), local.keeper());
        somebody.addTag(Site.RUN_TAG);
        live.level.addFreshEntity(somebody);
        here.put(local.id(), somebody);
        return somebody;
    }

    /** Whoever minds the locals' shop, or null if they aren't there. */
    @Nullable LocalEntity keeper() {
        return all().stream().filter(LocalEntity::keeper).findFirst().orElse(null);
    }

    public List<LocalEntity> all() {
        return here.values().stream().filter(l -> !l.isRemoved()).toList();
    }

    void end() {
        here.values().forEach(LocalEntity::discard);
        here.clear();
    }
}
