package com.killclaude.rooms.content.fine_print.built.paper_dragon;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.director.Economy;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.content.fine_print.PaperBlocks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The dragon breathes, and everything inside it goes by that (docs/layers/fine_print/PAPER_DRAGON.md §2). One clock for the whole animal.
 *
 * <p><b>In</b>, {@value #IN} ticks: the floor lies flat, and loose things roll towards the head. <b>Held</b>, {@value #HELD}: the creases
 * that are about to stand up turn white. <b>Out</b>, {@value #OUT}: they stand up as folds, three high, and a gust runs from the head
 * down each stretch. It hits once whoever it reaches that isn't behind a fold, players and enemies alike, and for as long as it blows it
 * pushes them and whatever is loose towards the tail. Server thread only.
 */
public final class Breath {
    public static final int IN = 100, HELD = 30, OUT = 70, CYCLE = IN + HELD + OUT;
    /** Ticks into breathing out before the gust leaves the head, so that the folds stand when it comes. */
    static final int GUST_AFTER = 8;
    /** Blocks a tick. */
    static final double GUST_SPEED = 1.6;
    static final float PLAYER_DAMAGE = 3;
    /** Before the run's difficulty. As much as a good hit. */
    static final double FOE_DAMAGE = 8;
    /** How far behind a fold its shelter reaches. */
    static final double SHELTER = 7;
    static final int FOLD_HEIGHT = 3;
    /** Blocks a second a loose thing gets in the gust, and on the way back. */
    static final double FLUNG = 13, DRAWN = 2.5;
    static final ResourceLocation GUST = KcIds.id("dragon_gust");

    /**
     * A crease and the fold it becomes.
     *
     * @param cells the floor blocks of the crease
     * @param line  the axis the crease runs along
     * @param when  0 every breath, 1 only the odd ones, 2 only the even ones
     */
    record Fold(String id, List<BlockPos> cells, Direction.Axis line, int when) {
        boolean rises(int breath) {
            return when == 0 || Math.floorMod(breath, 2) == when - 1;
        }
    }

    /**
     * A stretch of the body the gust runs down.
     *
     * @param room   its inside, in the level's own blocks
     * @param toTail the way the gust blows
     * @param loose  the names of the loose bodies that live here
     */
    record Lane(String id, AABB room, Direction toTail, List<Fold> folds, List<String> loose) {
        /** How far along the gust's way a point is, from the head end. */
        double along(Vec3 local) {
            return switch (toTail) {
                case EAST -> local.x - room.minX;
                case WEST -> room.maxX - local.x;
                case SOUTH -> local.z - room.minZ;
                default -> room.maxZ - local.z;
            };
        }

        double length() {
            return toTail.getAxis() == Direction.Axis.X ? room.getXsize() : room.getZsize();
        }
    }

    private final LiveSite live;
    private final List<Lane> lanes;
    private final int feet;
    private final long start;
    /** Who the gust of this breath has already hit. */
    private final Set<UUID> hit = new HashSet<>();
    private final Set<String> up = new HashSet<>();

    private Breath(LiveSite live, List<Lane> lanes, int feet) {
        this.live = live;
        this.lanes = lanes;
        this.feet = feet;
        this.start = live.level.getGameTime();
        live.after(1, this::tick);
    }

    /** Starts the breathing for a run. */
    static void author(Site site, List<Lane> lanes, int feet) {
        site.onSetup.add(live -> live.memory().put("breath", new Breath(live, lanes, feet)));
    }

    public static Breath of(LiveSite live) {
        return (Breath) live.memory().get("breath");
    }

    /** Ticks into the breath that is being taken. */
    public int phase() {
        return (int) Math.floorMod(live.level.getGameTime() - start, CYCLE);
    }

    /** How many breaths it has taken, from 0. */
    public int count() {
        return (int) ((live.level.getGameTime() - start) / CYCLE);
    }

    boolean blowing() {
        return phase() >= IN + HELD + GUST_AFTER && phase() < CYCLE - 6;
    }

    private void tick() {
        live.after(1, this::tick);
        int t = phase(), breath = count();
        List<ServerPlayer> here = live.playersHere();
        if (t == 0) hit.clear();
        for (Lane lane : lanes) {
            AABB near = live.site.world(lane.room).inflate(24, 12, 24);
            boolean watched = here.stream().anyMatch(p -> near.contains(p.position()));
            // A fold never stays up because everybody walked away.
            if (!watched && lane.folds.stream().noneMatch(f -> up.contains(f.id()))) continue;
            folds(lane, t, breath, watched);
            if (!watched) continue;
            sounds(lane, t);
            if (t < IN) draw(lane, t);
            else if (t >= IN + HELD + GUST_AFTER) gust(lane, t - IN - HELD - GUST_AFTER);
        }
    }

    // ---- Folds -------------------------------------------------------------------------------------------

    private void folds(Lane lane, int t, int breath, boolean watched) {
        for (Fold fold : lane.folds) {
            boolean rises = fold.rises(breath) && watched;
            if (t == IN && rises) Folds.warn(live, fold, true);
            if (t >= IN + HELD && t < IN + HELD + FOLD_HEIGHT * 2 && (t - IN - HELD) % 2 == 0 && rises) {
                Folds.raise(live, fold, feet, (t - IN - HELD) / 2 + 1);
                up.add(fold.id());
            }
            if (t == CYCLE - 20 && up.contains(fold.id())) Folds.sag(live, fold, feet);
            int down = t - (CYCLE - FOLD_HEIGHT * 2);
            if (up.contains(fold.id()) && (down >= 0 && down % 2 == 0 || !watched)) {
                int layer = !watched ? 1 : FOLD_HEIGHT - down / 2;
                for (int l = FOLD_HEIGHT; l >= layer; l--) Folds.lower(live, fold, feet, l);
                if (layer == 1) {
                    up.remove(fold.id());
                    Folds.warn(live, fold, false);
                }
            }
        }
    }

    // ---- Air ---------------------------------------------------------------------------------------------

    private void sounds(Lane lane, int t) {
        BlockPos middle = BlockPos.containing(lane.room.getCenter());
        if (t == 2) live.sound(middle, SoundEvents.BREEZE_INHALE, 1.6f, 0.55f);
        if (t == IN) live.sound(middle, SoundEvents.BAMBOO_WOOD_DOOR_OPEN, 2f, 0.5f);
        if (t == IN + 10) live.sound(middle, SoundEvents.BAMBOO_WOOD_TRAPDOOR_CLOSE, 2f, 0.6f);
        if (t == IN + HELD + GUST_AFTER) {
            live.sound(middle, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 2.2f, 0.5f);
            live.sound(middle, SoundEvents.FIRECHARGE_USE, 1.2f, 0.6f);
        }
    }

    /** Breathing in: dust drifts to the head and loose things roll after it. */
    private void draw(Lane lane, int t) {
        ServerLevel level = live.level;
        Vec3 toHead = Vec3.atLowerCornerOf(lane.toTail.getOpposite().getNormal());
        if (t % 3 == 0) {
            Vec3 at = live.site.world(random(lane.room));
            level.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y, at.z, 0, toHead.x, 0.02, toHead.z, 0.9);
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 0, toHead.x, 0, toHead.z, 0.12);
        }
        for (String name : lane.loose) {
            UUID id = live.bodyId(name);
            Vec3 speed = id == null ? null : SableBridge.velocity(level, id);
            if (speed == null) continue;
            if (speed.dot(toHead) < DRAWN) SableBridge.addVelocity(level, id, toHead.scale(0.25));
        }
    }

    /** Breathing out, {@code t} ticks after the gust left the head. */
    private void gust(Lane lane, int t) {
        ServerLevel level = live.level;
        Vec3 wind = Vec3.atLowerCornerOf(lane.toTail.getNormal());
        double front = t * GUST_SPEED;
        boolean blows = t < OUT - GUST_AFTER - 6;
        AABB room = live.site.world(lane.room);
        if (!blows) return;

        // The front itself, and streaks behind it.
        if (front <= lane.length() + 2) for (int i = 0; i < 14; i++) particle(lane, front, wind, true);
        else if (t % 2 == 0) for (int i = 0; i < 4; i++) particle(lane, level.random.nextDouble() * lane.length(), wind, false);

        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, room, e -> e.isAlive() && !e.isSpectator() && !(e instanceof BossEntity))) {
            boolean player = one instanceof ServerPlayer;
            if (!player && !(one instanceof KcEnemyEntity)) continue;
            Vec3 local = one.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
            if (lane.along(local) > front || sheltered(level, one.position().add(0, 0.6, 0), wind.scale(-1), SHELTER)) continue;
            if (hit.add(one.getUUID())) {
                if (player) {
                    Combat.api().damage(DamageEvent.of(null, one, GUST, DamageEvent.Kind.AREA, PLAYER_DAMAGE).noCrit().knockback(wind.scale(1.1).add(0, 0.35, 0)));
                } else {
                    double scale = live.run == null ? 1 : Economy.health(live.run.difficulty());
                    Combat.api().damage(DamageEvent.of(null, one, GUST, DamageEvent.Kind.AREA, FOE_DAMAGE * scale).noCrit().proc(0, DamageEvent.MAX_PROC_DEPTH)
                            .knockback(wind.scale(1.6).add(0, 0.45, 0)));
                }
                level.sendParticles(ParticleTypes.FLAME, one.getX(), one.getY(0.5), one.getZ(), 8, 0.3, 0.4, 0.3, 0.05);
            } else if (t % 4 == 0) {
                // It keeps blowing: nobody walks up it.
                one.push(wind.x * 0.3, 0.02, wind.z * 0.3);
                one.hurtMarked = true;
            }
        }
        for (String name : lane.loose) {
            UUID id = live.bodyId(name);
            Vec3 at = id == null ? null : SableBridge.position(level, id), speed = id == null ? null : SableBridge.velocity(level, id);
            if (at == null || speed == null) continue;
            Vec3 local = at.subtract(Vec3.atLowerCornerOf(live.site.origin));
            if (lane.along(local) > front || sheltered(level, at, wind.scale(-1), SHELTER)) continue;
            if (speed.dot(wind) < FLUNG) SableBridge.addVelocity(level, id, wind.scale(1.6).add(0, 0.12, 0));
        }
    }

    private void particle(Lane lane, double along, Vec3 wind, boolean front) {
        AABB r = lane.room;
        double across = live.level.random.nextDouble(), up = live.level.random.nextDouble() * Math.min(5, r.getYsize());
        Vec3 local = switch (lane.toTail) {
            case EAST -> new Vec3(r.minX + along, r.minY + up, r.minZ + across * r.getZsize());
            case WEST -> new Vec3(r.maxX - along, r.minY + up, r.minZ + across * r.getZsize());
            case SOUTH -> new Vec3(r.minX + across * r.getXsize(), r.minY + up, r.minZ + along);
            default -> new Vec3(r.minX + across * r.getXsize(), r.minY + up, r.maxZ - along);
        };
        Vec3 at = live.site.world(local);
        if (!live.level.getBlockState(BlockPos.containing(at)).isAir()) return;
        live.level.sendParticles(front ? ParticleTypes.CLOUD : ParticleTypes.WHITE_SMOKE, at.x, at.y, at.z, 0, wind.x, 0, wind.z, front ? 0.9 : 1.4);
        if (front && live.level.random.nextInt(3) == 0) live.level.sendParticles(ParticleTypes.SMALL_FLAME, at.x, at.y, at.z, 0, wind.x, 0, wind.z, 0.5);
    }

    private Vec3 random(AABB r) {
        var rand = live.level.random;
        return new Vec3(r.minX + rand.nextDouble() * r.getXsize(), r.minY + 0.5 + rand.nextDouble() * 3.5, r.minZ + rand.nextDouble() * r.getZsize());
    }

    /**
     * Whether something stands in the lee of a wall: a block within {@code reach} of this point, the way the wind comes from, at this
     * height or the one above. World coordinates.
     */
    static boolean sheltered(ServerLevel level, Vec3 at, Vec3 upwind, double reach) {
        for (double far = 0.5; far <= reach; far += 0.5) {
            BlockPos pos = BlockPos.containing(at.add(upwind.scale(far)));
            if (solid(level, pos) && solid(level, pos.above())) return true;
        }
        return false;
    }

    private static boolean solid(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.getCollisionShape(level, pos).isEmpty();
    }

    /** A list that can be added to while the level is written. */
    static List<Fold> folds() {
        return new ArrayList<>();
    }

    static BlockState card() {
        return PaperBlocks.CARD.get().defaultBlockState();
    }

    /** For tests and the robot: the folds that stand right now. */
    public Set<String> standing() {
        return Set.copyOf(up);
    }

    /** As {@link SoundSource#BLOCKS}, at a place of the level. */
    static void sound(LiveSite live, Vec3 local, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        Vec3 at = live.site.world(local);
        live.level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch);
    }
}
