package com.killclaude.world;

import com.killclaude.KcIds;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.enemy.PatchEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;

/** Spawns and removes our enemies in the arena. Enemy types are looked up by id (owned by the enemy module). */
public final class ArenaSpawner {
    private ArenaSpawner() {}

    public static final int WAVE_COUNT = 4;
    /** On an enemy that is part of the furniture: {@link #clear} leaves it. */
    public static final String FIXTURE = "kc_fixture";

    /** One group of a spawn request. */
    public record Group(ResourceLocation typeId, int count) {}

    /** @param missing id of the first unregistered entity type, or null if all were found */
    public record Result(int spawned, @Nullable ResourceLocation missing) {}

    private static final Random RANDOM = new Random();
    private static int lastWave = 0;

    /** Preset playtest waves, 1-based. Bigger enemies first so they get the main ring. */
    public static List<Group> wave(int n) {
        return switch (n) {
            case 1 -> List.of(new Group(KcIds.TOKEN, 6));
            case 2 -> List.of(new Group(KcIds.CURSOR, 2), new Group(KcIds.TOKEN, 4));
            case 3 -> List.of(new Group(KcIds.SPINNER, 1), new Group(KcIds.TOKEN, 4));
            default -> List.of(new Group(KcIds.SPINNER, 1), new Group(KcIds.CURSOR, 2), new Group(KcIds.TOKEN, 6));
        };
    }

    /** The wave after the last one spawned, wrapping 4 -> 1. */
    public static int nextWave() {
        return lastWave % WAVE_COUNT + 1;
    }

    public static void markWave(int n) {
        lastWave = n;
    }

    public static Result spawn(ServerLevel arena, List<Group> groups) {
        return spawn(arena, groups, entity -> {});
    }

    /** @param each called with every enemy once it is in the world */
    public static Result spawn(ServerLevel arena, List<Group> groups, Consumer<Entity> each) {
        int total = 0;
        for (Group group : groups) {
            if (BuiltInRegistries.ENTITY_TYPE.getOptional(group.typeId()).isEmpty()) return new Result(0, group.typeId());
            total += group.count();
        }

        List<Vec3> positions = pickPositions(arena, total);
        int spawned = 0;
        int index = 0;
        for (Group group : groups) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(group.typeId()).orElseThrow();
            for (int i = 0; i < group.count(); i++) {
                if (spawnOne(arena, type, positions.get(index++ % positions.size()), each)) spawned++;
            }
        }
        return new Result(spawned, null);
    }

    /** Spawns one enemy at an exact spot, for set pieces that put enemies somewhere other than the spawn rings. */
    public static boolean spawnAt(ServerLevel level, ResourceLocation typeId, Vec3 pos) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(typeId).map(type -> spawnOne(level, type, pos, entity -> {})).orElse(false);
    }

    private static boolean spawnOne(ServerLevel arena, EntityType<?> type, Vec3 pos, Consumer<Entity> each) {
        Entity entity = type.create(arena);
        if (entity == null) return false;
        // Face the centre.
        float yaw = (float) (Mth.atan2(ArenaLayout.CENTER_Z - pos.z, ArenaLayout.CENTER_X - pos.x) * Mth.RAD_TO_DEG) - 90.0f;
        entity.moveTo(pos.x, pos.y, pos.z, yaw, 0.0f);
        if (entity instanceof Mob mob) {
            EventHooks.finalizeMobSpawn(mob, arena, arena.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null);
            mob.yHeadRot = yaw;
            mob.yBodyRot = yaw;
        }
        if (!arena.tryAddFreshEntityWithPassengers(entity)) return false;
        each.accept(entity);
        return true;
    }

    /**
     * Spawn slots at least {@link ArenaLayout#MIN_SPAWN_DISTANCE} from every player: the marked ring
     * first, then the outer and inner overflow rings. Never empty.
     */
    private static List<Vec3> pickPositions(ServerLevel arena, int count) {
        List<ServerPlayer> players = arena.players().stream().filter(p -> !p.isSpectator()).toList();
        List<Vec3> result = new ArrayList<>();
        addRing(result, players, ArenaLayout.SPAWN_RING_RADIUS, 0.0);
        if (result.size() < count) addRing(result, players, ArenaLayout.OUTER_RING_RADIUS, 0.0);
        if (result.size() < count) addRing(result, players, ArenaLayout.INNER_RING_RADIUS, 0.5);
        if (result.isEmpty()) {
            // Players cover every slot: use the one farthest from anybody.
            Vec3 best = null;
            double bestDist = -1;
            for (int i = 0; i < ArenaLayout.SPAWN_RING_SLOTS; i++) {
                Vec3 slot = ArenaLayout.ringSlot(ArenaLayout.SPAWN_RING_RADIUS, i, 0.0);
                double dist = nearestPlayerDistSqr(players, slot);
                if (dist > bestDist) {
                    bestDist = dist;
                    best = slot;
                }
            }
            result.add(best);
        }
        return result;
    }

    private static void addRing(List<Vec3> out, List<ServerPlayer> players, double radius, double angleOffsetSlots) {
        List<Vec3> ring = new ArrayList<>();
        double minSqr = ArenaLayout.MIN_SPAWN_DISTANCE * ArenaLayout.MIN_SPAWN_DISTANCE;
        for (int i = 0; i < ArenaLayout.SPAWN_RING_SLOTS; i++) {
            Vec3 slot = ArenaLayout.ringSlot(radius, i, angleOffsetSlots);
            if (nearestPlayerDistSqr(players, slot) >= minSqr) ring.add(slot);
        }
        Collections.shuffle(ring, RANDOM);
        out.addAll(ring);
    }

    private static double nearestPlayerDistSqr(List<ServerPlayer> players, Vec3 pos) {
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : players) {
            double dx = player.getX() - pos.x;
            double dz = player.getZ() - pos.z;
            best = Math.min(best, dx * dx + dz * dz);
        }
        return best;
    }

    /** Discards every Kill Claude enemy and enemy projectile in the arena, but not the playground's targets and models on show. */
    public static int clear(ServerLevel arena) {
        List<Entity> doomed = new ArrayList<>();
        for (Entity entity : arena.getAllEntities()) {
            if ((entity instanceof KcEnemy || entity instanceof KcEnemyProjectile || entity instanceof PatchEntity) && !entity.getTags().contains(FIXTURE)) doomed.add(entity);
        }
        doomed.forEach(Entity::discard);
        return doomed.size();
    }
}
