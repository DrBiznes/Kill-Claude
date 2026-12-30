package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.KcEnemyEntity;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The bullet hell of a boss past the first layer (docs/BOSSES.md §1b): every few seconds while it is up, a few seconds of shots in
 * a pattern, on top of whatever else it is doing. One second of warning, the same for all of them. It stops and its shots are gone
 * the moment the boss is down, so the opening is never spent dodging.
 * Each boss has three or four patterns ({@link #KITS}): round 1 knows the first, round 2 the first two, round 3 all of them, and
 * from round 2 on two can run at once.
 */
final class Barrage {
    /** What the shots do. Every one leaves a way through that is found by looking, never by luck. */
    enum Pattern {
        /** Arms that turn, and turn back halfway: walk round with them. */
        SPIRAL(84),
        /** Two spirals against each other: the gaps open and close, step through as they cross. */
        WEAVE(90),
        /** Rings by turns fast and slow, each in the gaps of the last, and every third along the floor in blue: jump that one. */
        RINGS(80),
        /** A wall all the way round with one gate, and the gate goes round: keep up with it. */
        GATES(96),
        /** Petals, three shots each, that turn a little with every volley. */
        FLOWER(80),
        /** Fans at everybody, by turns with a shot in the middle and without: step aside, then stand. */
        FANS(72);

        final int ticks;

        Pattern(int ticks) {
            this.ticks = ticks;
        }
    }

    /**
     * @param patterns in the order the rounds learn them
     * @param pace     how long it rests between two, against the usual: below 1 is busier
     */
    record Kit(List<Pattern> patterns, double pace) {
        static Kit of(Pattern... patterns) {
            return new Kit(List.of(patterns), 1);
        }

        Kit pace(double pace) {
            return new Kit(patterns, pace);
        }
    }

    /** The first layer's bosses teach, and have none. Nor has a boss that is only seen from the side. */
    private static final Set<String> NONE = Set.of("stargazer", "hall_monitor", "stationmaster", "dockhand", "high_striker", "gardener", "tutorial", "party_popper", "catherine_wheel",
            "grandfather", "prompter", "tall_tale");

    private static final Map<String, Kit> KITS = Map.ofEntries(
            // The Sandbox. The Skipper most of all (james, playtest of 2026-12-28): "seriously more intense bullet hell sections".
            Map.entry("skipper", Kit.of(Pattern.GATES, Pattern.SPIRAL, Pattern.WEAVE, Pattern.FANS).pace(0.6)),
            Map.entry("sweeper", Kit.of(Pattern.FANS, Pattern.RINGS, Pattern.SPIRAL)),
            Map.entry("stacker", Kit.of(Pattern.RINGS, Pattern.GATES, Pattern.FLOWER)),
            Map.entry("egg_timer", Kit.of(Pattern.SPIRAL, Pattern.WEAVE, Pattern.GATES)),
            Map.entry("sphinx", Kit.of(Pattern.GATES, Pattern.FLOWER, Pattern.WEAVE)),
            Map.entry("brain_freeze", Kit.of(Pattern.FLOWER, Pattern.RINGS, Pattern.SPIRAL)),
            Map.entry("jack", Kit.of(Pattern.FANS, Pattern.FLOWER, Pattern.WEAVE)),
            Map.entry("core_dumper", Kit.of(Pattern.SPIRAL, Pattern.FANS, Pattern.GATES)),
            Map.entry("bit_bucket", Kit.of(Pattern.RINGS, Pattern.SPIRAL, Pattern.FLOWER)),
            Map.entry("castle_king", Kit.of(Pattern.GATES, Pattern.FANS, Pattern.WEAVE, Pattern.RINGS).pace(0.8)),
            // Cold Storage.
            Map.entry("skater", Kit.of(Pattern.SPIRAL, Pattern.WEAVE, Pattern.FLOWER)),
            Map.entry("concierge", Kit.of(Pattern.FANS, Pattern.GATES, Pattern.RINGS)),
            Map.entry("goalkeeper", Kit.of(Pattern.FANS, Pattern.RINGS, Pattern.GATES)),
            Map.entry("boiler", Kit.of(Pattern.FLOWER, Pattern.SPIRAL, Pattern.GATES)),
            Map.entry("thermostat", Kit.of(Pattern.WEAVE, Pattern.GATES, Pattern.FLOWER, Pattern.SPIRAL).pace(0.8)),
            // The Cache.
            Map.entry("figurehead", Kit.of(Pattern.RINGS, Pattern.WEAVE, Pattern.GATES)),
            Map.entry("siphon", Kit.of(Pattern.SPIRAL, Pattern.FLOWER, Pattern.RINGS)),
            Map.entry("angler", Kit.of(Pattern.FLOWER, Pattern.FANS, Pattern.WEAVE)),
            Map.entry("magpie", Kit.of(Pattern.FANS, Pattern.SPIRAL, Pattern.GATES)),
            Map.entry("collector", Kit.of(Pattern.GATES, Pattern.WEAVE, Pattern.RINGS, Pattern.FLOWER).pace(0.8)));

    /** A boss that has no line above gets three by its name, so a new one is never without. */
    static @Nullable Kit kitOf(String id) {
        if (NONE.contains(id)) return null;
        Kit kit = KITS.get(id);
        if (kit != null) return kit;
        Pattern[] all = Pattern.values();
        int from = Math.floorMod(id.hashCode(), all.length);
        return Kit.of(all[from], all[(from + 2) % all.length], all[(from + 3) % all.length]);
    }

    /** More shots at once than anything else may have (COMBAT_AND_ITEMS §1 rule 4): this is the part that is meant to fill the floor. */
    static final double CAP = 2.25;
    static final int WARNING = 20;
    private static final float DAMAGE = 3;
    /** Seconds of rest between two, by round, and how long into a round the first one waits. */
    private static final int[] REST = {180, 140, 100};
    private static final int FIRST = 120;
    /** Shots fly at the height of a chest, and start this far from its middle. */
    private static final double HEIGHT = 1.0, OUT = 1.6;
    private static final DustParticleOptions WARN = new DustParticleOptions(new Vector3f(1f, 0.54f, 0.12f), 1.6f);

    /** Where a boss's shots start and which way is flat for them: a deck that tips has its own idea of both. */
    interface Frame {
        /** Its middle, at foot height. */
        Vec3 from();

        /** A flat direction, as the floor has it. */
        default Vec3 way(Vec3 flat) {
            return flat;
        }
    }

    private final BossEntity boss;
    private final Kit kit;
    private final ResourceLocation id;
    private final Frame frame;
    private int rest = FIRST, round, turns;
    /** The ones that run, and how far into each. -WARNING to 0 is the warning. */
    private @Nullable Pattern first, second;
    private int into;
    private float phase;
    private int way = 1;

    Barrage(BossEntity boss, Kit kit, Frame frame) {
        this.boss = boss;
        this.kit = kit;
        this.frame = frame;
        this.id = KcIds.id(boss.filmId() + "_barrage");
    }

    boolean runs() {
        return first != null;
    }

    /** For tests: the next one begins on the next tick. */
    void hurry() {
        rest = 0;
    }

    /**
     * @param up    it stands and fights: only then does the clock run and anything fly
     * @param depth which layer of the run this is, from 1: from the third on everything is a little faster and thicker
     */
    void tick(ServerLevel level, boolean up, int depth) {
        if (!up || boss.round() != round) {
            if (runs() || !up) clear(level);
            first = second = null;
            if (boss.round() != round) rest = FIRST;
            round = boss.round();
            return;
        }
        List<ServerPlayer> foes = boss.foes();
        if (foes.isEmpty()) return;
        if (first == null) {
            if (rest-- > 0) return;
            begin(foes.getFirst(), depth);
        }
        int heat = Math.min(4, round + (depth >= 3 ? 1 : 0));
        Vec3 from = frame.from();
        if (into < 0) warn(level, from);
        else {
            EnemyProjectiles.dense(CAP, () -> {
                volley(level, first, into, heat, from, foes, 0);
                if (second != null) volley(level, second, into, Math.max(1, heat - 1), from, foes, 37);
            });
        }
        into++;
        if (into < first.ticks) return;
        first = second = null;
        rest = (int) (REST[Math.min(round, REST.length) - 1] * kit.pace() * (depth >= 3 ? 0.8 : 1));
    }

    private void begin(ServerPlayer at, int depth) {
        int known = Math.min(kit.patterns().size(), round >= BossEntity.ROUNDS ? kit.patterns().size() : round);
        first = kit.patterns().get(turns % known);
        // From round 2 on every other one is two at once, and in the last round of a deep layer all of them are.
        boolean two = known > 1 && (round >= BossEntity.ROUNDS && depth >= 3 || round >= 2 && turns % 2 == 1);
        second = two ? kit.patterns().get((turns + 1) % known) : null;
        // Two that both ask you to stay put or both to run are unfair together: fans go with anything, the rest only with fans.
        if (second != null && first != Pattern.FANS && second != Pattern.FANS) second = Pattern.FANS;
        if (second == first) second = null;
        turns++;
        into = -WARNING;
        way = -way;
        Vec3 to = at.position().subtract(boss.position());
        phase = KcEnemyEntity.yawOf(to.x, to.z);
    }

    private void warn(ServerLevel level, Vec3 from) {
        if (into == -WARNING) {
            level.playSound(null, from.x, from.y, from.z, SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 2.5f, 1.6f);
            level.playSound(null, from.x, from.y, from.z, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.HOSTILE, 2.5f, 0.6f);
        }
        if (into % 5 == 0) level.playSound(null, from.x, from.y, from.z, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.HOSTILE, 2f, 1.9f + into * 0.045f);
        // A ring that closes on it, so the eye is on where they will come from.
        double out = OUT + 3.5 * -into / WARNING;
        for (int i = 0; i < 20; i++) {
            Vec3 at = from.add(frame.way(KcEnemyEntity.dirOfYaw(i * 18 + into * 7)).scale(out));
            level.sendParticles(WARN, at.x, at.y + HEIGHT, at.z, 1, 0, 0, 0, 0);
        }
        if (into == -1) level.sendParticles(ParticleTypes.FLASH, from.x, from.y + HEIGHT + 0.5, from.z, 1, 0, 0, 0, 0);
    }

    private void volley(ServerLevel level, Pattern pattern, int t, int heat, Vec3 from, List<ServerPlayer> foes, float turned) {
        float base = phase + turned;
        switch (pattern) {
            case SPIRAL -> {
                if (t % 2 != 0) return;
                int arms = heat >= 3 ? 3 : 2;
                // Back the other way from the middle on, which is when whoever only ran along with it is caught out.
                int half = pattern.ticks / 2;
                float angle = base + way * (t < half ? t : 2 * half - t) * (5.5f + heat * 0.5f);
                for (int i = 0; i < arms; i++) shoot(level, from, angle + i * 360f / arms, 7.5, ProjectileColor.ORANGE, 46, false);
            }
            case WEAVE -> {
                if (t % 3 != 0) return;
                float a = t * (4f + heat * 0.4f);
                for (int i = 0; i < 2; i++) {
                    shoot(level, from, base + a + i * 180, 7, ProjectileColor.ORANGE, 50, false);
                    shoot(level, from, base - a + 90 + i * 180, 7, ProjectileColor.ORANGE, 50, false);
                }
                if (heat >= 3 && t % 18 == 0) for (int i = 0; i < 3; i++) shoot(level, from, base + a * 0.5f + i * 120, 10, ProjectileColor.ORANGE, 36, false);
            }
            case RINGS -> {
                int every = 13 - heat;
                if (t % every != 0) return;
                int ring = t / every, count = 12 + 2 * heat;
                boolean wave = ring % 3 == 2;
                float step = 360f / count;
                for (int i = 0; i < (wave ? 20 : count); i++) {
                    if (wave) shoot(level, from, base + i * 18, 7, ProjectileColor.BLUE, 44, true);
                    else shoot(level, from, base + i * step + (ring % 2) * step / 2, ring % 2 == 0 ? 6.5 : 9, ProjectileColor.ORANGE, 44, false);
                }
            }
            case GATES -> {
                int every = 17 - 2 * heat;
                if (t % every != 0) return;
                int wall = t / every, count = 24;
                // The gate is four shots wide, three when it is hot, and goes on by a little more than its own width.
                float gate = base + way * wall * (30 + 3 * heat);
                int open = heat >= 3 ? 3 : 4;
                for (int i = open; i < count; i++) shoot(level, from, gate + (i - (open - 1) / 2f) * 360f / count, 6.5, ProjectileColor.ORANGE, 56, false);
            }
            case FLOWER -> {
                if (t % 10 != 0) return;
                int petals = heat >= 3 ? 6 : 5;
                float turn = base + way * (t / 10) * (11 + heat);
                for (int i = 0; i < petals; i++) {
                    float middle = turn + i * 360f / petals;
                    shoot(level, from, middle, 9, ProjectileColor.ORANGE, 44, false);
                    shoot(level, from, middle - 9, 7, ProjectileColor.ORANGE, 44, false);
                    shoot(level, from, middle + 9, 7, ProjectileColor.ORANGE, 44, false);
                }
            }
            case FANS -> {
                int every = 11 - heat;
                if (t % every != 0) return;
                boolean middle = t / every % 2 == 0;
                int each = Math.max(1, (2 + heat) / Math.min(3, foes.size()));
                for (ServerPlayer foe : foes) {
                    Vec3 to = foe.position().subtract(from);
                    float at = KcEnemyEntity.yawOf(to.x, to.z);
                    if (middle) shoot(level, from, at, 10, ProjectileColor.ORANGE, 40, false);
                    for (int i = 1; i <= each; i++) {
                        float off = (middle ? 0 : -7) + i * 14;
                        shoot(level, from, at + off, 10, ProjectileColor.ORANGE, 40, false);
                        shoot(level, from, at - off, 10, ProjectileColor.ORANGE, 40, false);
                    }
                }
            }
        }
    }

    private void shoot(ServerLevel level, Vec3 from, float yaw, double speed, ProjectileColor colour, int life, boolean wave) {
        Vec3 way = frame.way(KcEnemyEntity.dirOfYaw(yaw));
        EnemyProjectiles.spawn(level, boss, from.add(way.scale(OUT)).add(0, wave ? 0.3 : HEIGHT, 0), way, speed, colour, DAMAGE, id, life, wave);
    }

    /** Nothing of it is left in the air: whoever brought it down gets to hit it. */
    private void clear(ServerLevel level) {
        for (var shot : level.getEntitiesOfClass(com.killclaude.enemy.EnemyProjectileEntity.class, boss.getBoundingBox().inflate(40))) {
            if (shot.owner() == boss && id.equals(shot.sourceId())) shot.discard();
        }
    }
}
