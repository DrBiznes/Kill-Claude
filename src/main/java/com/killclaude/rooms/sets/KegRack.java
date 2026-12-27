package com.killclaude.rooms.sets;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.keg.KegEntity;
import com.killclaude.combat.keg.KegTuning;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Keeps a layout's kegs standing during a run, and tears the paper walls they burst beside. It also sees to who falls into a pit. Server thread only. */
final class KegRack {
    private static final String KEY = "keg_rack";
    private static final int EVERY = 10;
    /** Ticks until a burst keg is replaced: in a fight, and where there is none and you may need it. */
    private static final int BACK_IN_A_FIGHT = 240, BACK = 60;
    /** Kegs are put out within this many blocks of a player, and not closer than {@link #ROOM_TO_STEP} to one. */
    private static final double NEAR = 56, ROOM_TO_STEP = 3;
    private static final double TEARS = KegTuning.RADIUS + 1;

    private final LiveSite live;
    private final Layout layout;
    private final List<Spot> spots = new ArrayList<>();
    /** Fights whose kegs are over. */
    private final Set<String> closed = new HashSet<>();
    private int ticks;

    private static final class Spot {
        final Piece.KegSpot spec;
        @Nullable KegEntity keg;
        /** When it burst, or -1 if nothing has yet. */
        int burst = -1;

        Spot(Piece.KegSpot spec) {
            this.spec = spec;
        }
    }

    private KegRack(LiveSite live, Layout layout) {
        this.live = live;
        this.layout = layout;
        layout.kegs.forEach(k -> spots.add(new Spot(k)));
    }

    static void start(LiveSite live, Layout layout) {
        KegRack rack = new KegRack(live, layout);
        live.memory().put(KEY, rack);
        live.after(1, rack::tick);
    }

    static KegRack of(LiveSite live) {
        return (KegRack) live.memory().get(KEY);
    }

    private void tick() {
        live.after(EVERY, this::tick);
        ticks += EVERY;
        var here = live.playersHere();
        if (here.isEmpty()) return;
        pits();
        for (Spot spot : spots) {
            // One whose chunk slept is gone without a burst: it is simply put back.
            if (spot.keg != null && !spot.keg.isRemoved()) continue;
            String fight = spot.spec.fight();
            if (spot.burst >= 0) {
                if (fight != null && !live.fighting(fight)) continue;
                if (ticks - spot.burst < (fight == null ? BACK : BACK_IN_A_FIGHT)) continue;
            }
            if (closed.contains(fight)) continue;
            Vec3 at = live.site.world(spot.spec.at());
            if (here.stream().noneMatch(p -> p.position().closerThan(at, NEAR)) || here.stream().anyMatch(p -> p.position().closerThan(at, ROOM_TO_STEP))) continue;
            if (!live.level.isPositionEntityTicking(BlockPos.containing(at))) continue;
            spot.burst = -1;
            spot.keg = put(at, () -> spot.burst = ticks);
        }
    }

    /** An enemy knocked into a pit is beaten: nobody could get at it down there. */
    private void pits() {
        for (AABB pit : live.site.pits) {
            for (KcEnemyEntity enemy : live.level.getEntitiesOfClass(KcEnemyEntity.class, live.site.world(pit), e -> e.isAlive() && !(e instanceof BossEntity))) {
                Combat.api().damage(DamageEvent.of(BeltRack.of(live).turner(), enemy, KcIds.id("pit"), DamageEvent.Kind.STATUS, 1000).noCrit().hitStop(0));
            }
        }
    }

    void close(String fight) {
        if (!closed.add(fight)) return;
        for (Spot spot : spots) {
            if (!fight.equals(spot.spec.fight()) || spot.keg == null || spot.keg.isRemoved()) continue;
            live.level.sendParticles(ParticleTypes.POOF, spot.keg.getX(), spot.keg.getY() + 0.4, spot.keg.getZ(), 12, 0.3, 0.3, 0.3, 0.03);
            spot.keg.discard();
        }
    }

    KegEntity extra(Vec3 world) {
        return put(world, () -> {});
    }

    private KegEntity put(Vec3 world, Runnable gone) {
        KegEntity keg = KegEntity.drop(live.level, world);
        keg.addTag(Site.RUN_TAG);
        keg.meantFor(layout.plugs.stream().map(p -> live.site.world(p.at()).subtract(0, 1, 0)).toList());
        keg.onBurst((at, by) -> {
            gone.run();
            for (Piece.Plug plug : layout.plugs) {
                if (live.site.world(plug.at()).distanceTo(at) <= TEARS && live.facts().mark("plug", plug.door())) live.openDoor(plug.door());
            }
        });
        return keg;
    }
}
