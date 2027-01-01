package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyProjectileEntity;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.KcEnemyEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The King's bullet hell on the towers (docs/BOSSES.md §30). Flat lines of sand fly out at the height of one step or another, one
 * beat after the other, so that it is dodged upward, downward and sideways. Every line is drawn in dust where it will leave from
 * a moment before it does.
 *
 * <ul>
 * <li><b>Climbing:</b> blue lines at shin height run up the steps and down again. Each only reaches who stands on its step: be
 * higher, lower, or in the air.
 * <li><b>On top:</b> blue at the shins (jump), orange at the head (sneak), and from round 2 an orange wall with one gap (step into it).
 * </ul>
 */
final class SandStorm {
    enum Kind {
        /** Shin high: jump it. */
        LOW,
        /** Head high: sneak under it. */
        HIGH,
        /** Both, with a gap: stand in the gap. */
        WALL
    }

    /**
     * A tower with somebody on it.
     *
     * @param toward the way from the middle of the floor to the middle of its steps
     * @param top    the way to its top step
     */
    record Tower(int place, float toward, float top, boolean onTop) {}

    /** @param floor what its step's height is above the floor. @param gap the way its gap is in, for a wall */
    private record Line(Kind kind, double floor, float yaw, float gap, int fires) {}

    /** How far from the middle the lines leave: past its hill. */
    static final double FROM = 8;
    static final int WARNING = 14;
    /** Above the step it is meant for. */
    static final double SHIN = 0.55, HEAD = 1.95;
    private static final float ARC = 38, APART = 4.3f, GAP = 6, GAP_ASIDE = 7;
    private static final float DAMAGE = 3;
    private static final double SPEED = 9;
    private static final int LIFE = 27;
    /** Ticks from one line to the next, by round. */
    private static final int[] CLIMB_BEAT = {18, 16, 14}, TOP_BEAT = {22, 19, 17};
    private static final Kind[][] ON_TOP = {
            {Kind.LOW, Kind.HIGH},
            {Kind.LOW, Kind.HIGH, Kind.LOW, Kind.WALL},
            {Kind.LOW, Kind.WALL, Kind.HIGH, Kind.LOW, Kind.HIGH, Kind.WALL}};
    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(0.18f, 0.61f, 1f), 1.4f);
    private static final DustParticleOptions ORANGE = new DustParticleOptions(new Vector3f(1f, 0.54f, 0.12f), 1.4f);

    private final BossEntity boss;
    private final ResourceLocation id = KcIds.id("castle_king_storm");
    private final List<Line> coming = new ArrayList<>();
    private int ticks, next, climbBeat, topBeat, side = 1;
    private boolean runs;

    SandStorm(BossEntity boss) {
        this.boss = boss;
    }

    void begin() {
        coming.clear();
        ticks = next = climbBeat = topBeat = 0;
        runs = true;
    }

    /** One tick of it. @param middle of the floor, at foot height. @param steps how many a tower has, each {@code high} high */
    void tick(ServerLevel level, Vec3 middle, int round, int steps, int high, List<Tower> towers) {
        if (ticks >= next && !towers.isEmpty()) {
            boolean top = towers.stream().anyMatch(Tower::onTop);
            next = ticks + (top ? TOP_BEAT : CLIMB_BEAT)[round - 1];
            side = -side;
            for (Tower tower : towers) line(level, middle, round, steps, high, tower);
            // One beat for all of them, so that a party hears one rhythm.
            if (top) topBeat++;
            else climbBeat++;
        }
        EnemyProjectiles.dense(Barrage.CAP, () -> {
            for (Line line : coming) if (line.fires == ticks) fire(level, middle, line);
        });
        coming.removeIf(line -> line.fires <= ticks);
        if (ticks % 3 == 0) for (Line line : coming) warn(level, middle, line);
        ticks++;
    }

    private void line(ServerLevel level, Vec3 middle, int round, int steps, int high, Tower tower) {
        int fires = ticks + WARNING;
        Kind kind;
        if (tower.onTop) {
            Kind[] order = ON_TOP[round - 1];
            kind = order[topBeat % order.length];
            float gap = tower.top + side * GAP_ASIDE;
            coming.add(new Line(kind, steps * high, tower.top, gap, fires));
            // The step below gets its share, so that hopping down is no way out.
            if (kind == Kind.LOW) coming.add(new Line(Kind.LOW, (steps - 1) * high, tower.toward, 0, fires));
        } else {
            kind = Kind.LOW;
            // Up the steps and down again.
            int at = climbBeat % (2 * steps);
            int tier = at <= steps ? at : 2 * steps - at;
            coming.add(new Line(kind, tier * high, tower.toward, 0, fires));
            // With dry sand every fourth beat has a second one, two steps off.
            if (round >= BossEntity.ROUNDS && climbBeat % 4 == 3) coming.add(new Line(kind, ((tier + 2) % (steps + 1)) * high, tower.toward, 0, fires));
        }
        // Each asks for something else, and sounds like it.
        float pitch = kind == Kind.LOW ? 1.6f : kind == Kind.HIGH ? 0.7f : 1.1f;
        Vec3 from = middle.add(KcEnemyEntity.dirOfYaw(tower.toward).scale(FROM));
        level.playSound(null, from.x, from.y + 3, from.z, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.HOSTILE, 2.5f, pitch);
    }

    /** The ways a line's shots go. A wall has none in its gap. */
    private static List<Float> ways(Line line) {
        List<Float> out = new ArrayList<>();
        for (float off = -ARC; off <= ARC; off += APART) {
            float yaw = line.yaw + off;
            if (line.kind == Kind.WALL && Math.abs(net.minecraft.util.Mth.degreesDifference(yaw, line.gap)) < GAP) continue;
            out.add(yaw);
        }
        return out;
    }

    private static double[] heights(Kind kind) {
        return switch (kind) {
            case LOW -> new double[] {SHIN};
            case HIGH -> new double[] {HEAD};
            case WALL -> new double[] {SHIN, 1.5};
        };
    }

    private void warn(ServerLevel level, Vec3 middle, Line line) {
        DustParticleOptions dust = line.kind == Kind.LOW ? BLUE : ORANGE;
        for (float yaw : ways(line)) {
            Vec3 at = middle.add(KcEnemyEntity.dirOfYaw(yaw).scale(FROM));
            for (double height : heights(line.kind)) level.sendParticles(dust, at.x, middle.y + line.floor + height, at.z, 1, 0, 0, 0, 0);
        }
    }

    private void fire(ServerLevel level, Vec3 middle, Line line) {
        ProjectileColor colour = line.kind == Kind.LOW ? ProjectileColor.BLUE : ProjectileColor.ORANGE;
        for (float yaw : ways(line)) {
            Vec3 way = KcEnemyEntity.dirOfYaw(yaw);
            for (double height : heights(line.kind)) {
                EnemyProjectileEntity shot = EnemyProjectiles.spawn(level, boss, middle.add(way.scale(FROM)).add(0, line.floor + height, 0), way, SPEED, colour, DAMAGE, id, LIFE);
                // A hit costs health, never the climb.
                if (shot != null) shot.withoutPush();
            }
        }
        Vec3 from = middle.add(KcEnemyEntity.dirOfYaw(line.yaw).scale(FROM));
        level.playSound(null, from.x, from.y + line.floor, from.z, SoundEvents.SAND_BREAK, SoundSource.HOSTILE, 2f, 1.4f);
    }

    /** It is over: what has not left stays, and what is in the air goes. */
    void stop(ServerLevel level) {
        if (!runs) return;
        runs = false;
        coming.clear();
        for (var shot : level.getEntitiesOfClass(EnemyProjectileEntity.class, boss.getBoundingBox().inflate(48))) {
            if (shot.owner() == boss && id.equals(shot.sourceId())) shot.discard();
        }
    }
}
