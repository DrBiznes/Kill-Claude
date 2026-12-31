package com.killclaude.playground.lab;

import com.killclaude.KcIds;
import com.killclaude.playground.PlaygroundEntities;
import com.killclaude.playground.Yards;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Targets on the weapon range: real enemies that stand still and never die, so hit boxes, homing and piercing are the
 * real ones. Each shows over its head what it took, and when you stop shooting the whole burst is reported in chat.
 */
public final class TargetRange {
    private TargetRange() {}

    public enum Setup {
        /** One at each marked distance. */
        ROW,
        /** Nine close together, for area damage and piercing. */
        CROWD,
        /** Three that cross the lanes at different speeds. */
        MOVING
    }

    private static final String TARGET = "kc_target";
    /** No hit for this long and the burst is over. */
    private static final int BURST_ENDS = 60;
    private static final double SWING = 10;

    private static int type;

    /** Damage since the first hit of a burst. */
    private static final class Meter {
        double total, biggest;
        int hits;
        long first, last;

        void add(double amount, long now) {
            if (hits++ == 0) first = now;
            last = now;
            total += amount;
            biggest = Math.max(biggest, amount);
        }

        /** Over the time from the first hit to the last, and at least a second. */
        double perSecond() {
            return total / Math.max(1, (last - first) / 20.0);
        }
    }

    private static final Map<UUID, Meter> METERS = new HashMap<>();
    private static final Set<UUID> HIT = new HashSet<>();
    private static Meter burst = new Meter();
    private static String weapon = "";

    public static void register(IEventBus gameBus) {
        gameBus.addListener(TargetRange::onDamage);
        gameBus.addListener(TargetRange::onServerTick);
        gameBus.addListener((ServerStoppedEvent event) -> {
            endBurst();
            type = 0;
        });
    }

    public static boolean isTarget(Entity entity) {
        return entity.getTags().contains(TARGET);
    }

    // ---- Buttons

    private static @Nullable EnemyTypes.Entry entry() {
        List<EnemyTypes.Entry> types = EnemyTypes.common();
        return types.isEmpty() ? null : types.get(type % types.size());
    }

    public static String typeName() {
        EnemyTypes.Entry entry = entry();
        return entry == null ? "" : entry.name();
    }

    /** The next kind of enemy as target. The ones that stand there change with it. */
    public static void nextType(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        type = (type + 1) % Math.max(1, EnemyTypes.common().size());
        List<Vec3> spots = new ArrayList<>();
        List<Integer> speeds = new ArrayList<>();
        for (Entity target : targets(level)) {
            spots.add(new Vec3(target.getX(), Playground.STAND_Y, speed(target) == 0 ? target.getZ() : Yards.LANE_Z));
            speeds.add(speed(target));
        }
        clear(level);
        for (int i = 0; i < spots.size(); i++) add(level, spots.get(i), speeds.get(i));
    }

    public static void set(ServerPlayer player, Setup setup) {
        ServerLevel level = player.serverLevel();
        clear(level);
        double x = Yards.LINE_X + 0.5, z = Yards.LANE_Z;
        switch (setup) {
            // Side by side a little, so that none hides the next.
            case ROW -> {
                int[] distances = Yards.distances();
                for (int i = 0; i < distances.length; i++) add(level, new Vec3(x + distances[i], Playground.STAND_Y, z + (i - (distances.length - 1) / 2.0) * 3), 0);
            }
            case CROWD -> {
                for (int i = 0; i < 9; i++) add(level, new Vec3(x + 10 + (i / 3) * 1.8, Playground.STAND_Y, z + (i % 3 - 1) * 1.8), 0);
            }
            case MOVING -> {
                for (int i = 0; i < 3; i++) add(level, new Vec3(x + 10 + i * 8, Playground.STAND_Y, z), i + 1);
            }
        }
    }

    public static int clear(ServerLevel level) {
        List<Entity> targets = targets(level);
        targets.forEach(Entity::discard);
        endBurst();
        return targets.size();
    }

    private static List<Entity> targets(ServerLevel level) {
        List<Entity> out = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) if (isTarget(entity)) out.add(entity);
        return out;
    }

    private static void add(ServerLevel level, Vec3 at, int speed) {
        Mob mob = put(level, at, 90);
        if (mob != null) mob.getPersistentData().putInt("KcSpeed", speed);
    }

    /** One target anywhere in the playground, also in the air: it stands still, can't die and counts what hits it. Null if it can't be made. */
    public static @Nullable Mob put(ServerLevel level, Vec3 at, float yaw) {
        EnemyTypes.Entry entry = entry();
        EntityType<?> found = BuiltInRegistries.ENTITY_TYPE.get(entry == null ? KcIds.TOKEN : entry.id());
        if (!(found.create(level) instanceof Mob mob)) return null;
        mob.moveTo(at.x, at.y, at.z, yaw, 0);
        mob.yHeadRot = mob.yBodyRot = yaw;
        mob.setNoAi(true);
        var health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(1024);
        mob.setHealth(mob.getMaxHealth());
        mob.addTag(TARGET);
        PlaygroundEntities.add(level, mob);
        return mob;
    }

    private static int speed(Entity target) {
        return target.getPersistentData().getInt("KcSpeed");
    }

    // ---- Measuring

    private static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level) || !isTarget(target)) return;
        double amount = event.getNewDamage();
        // Whole again before anyone asks whether that killed it.
        target.setHealth(target.getMaxHealth());
        long now = level.getGameTime();
        if (burst.hits == 0) METERS.clear();
        burst.add(amount, now);
        HIT.add(target.getUUID());
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            weapon = player.getMainHandItem().isEmpty() ? "" : player.getMainHandItem().getHoverName().getString();
        }
        Meter meter = METERS.computeIfAbsent(target.getUUID(), id -> new Meter());
        meter.add(amount, now);
        target.setCustomName(Component.literal(meter.hits == 1 ? String.format(Locale.ROOT, "%.1f", meter.total)
                : String.format(Locale.ROOT, "%.1f a second, %.1f in all", meter.perSecond(), meter.total)));
        target.setCustomNameVisible(true);
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().getLevel(KcIds.PLAYGROUND);
        if (level == null || level.players().isEmpty()) return;
        long now = level.getGameTime();
        for (Entity target : level.getAllEntities()) {
            int speed = isTarget(target) ? speed(target) : 0;
            if (speed > 0) target.setPos(target.getX(), target.getY(), Yards.LANE_Z + Math.sin(now * 0.02 * speed) * SWING);
        }
        if (burst.hits == 0 || now - burst.last < BURST_ENDS) return;
        String text = String.format(Locale.ROOT, "%s: %.1f damage a second. %.1f in %.1f s, %d hits, biggest %.1f, %d %s.", weapon.isEmpty() ? "Targets" : weapon,
                burst.perSecond(), burst.total, (burst.last - burst.first) / 20.0, burst.hits, burst.biggest, HIT.size(), HIT.size() == 1 ? "target" : "targets");
        for (ServerPlayer player : level.players()) player.sendSystemMessage(Component.literal(text));
        endBurst();
    }

    /** The numbers over the targets stay until the next burst. */
    private static void endBurst() {
        burst = new Meter();
        HIT.clear();
        weapon = "";
    }
}
