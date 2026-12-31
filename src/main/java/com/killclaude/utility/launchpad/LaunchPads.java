package com.killclaude.utility.launchpad;

import com.killclaude.KcIds;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.physics.SableBridge;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The Launch Pads that are out (docs/UTILITIES.md). A pad flies to its spot, lies there for a while and flings players and light
 * enemies up. In a run it is only there while a fight is going on near it, so it gets nobody over a puzzle. Memory only.
 * Server thread only.
 */
public final class LaunchPads {
    private LaunchPads() {}

    /** How far it can be thrown, and how far down it looks for a floor. */
    public static final double THROW = 10, DROP = 10;
    /** Ticks in the air, and ticks it lies there. */
    public static final int FLIGHT = 8, LIFE = 240;
    /** Upward speeds in blocks a tick: about 6 blocks for a player, 4 for an enemy. */
    public static final double PLAYER_LIFT = 1.0, ENEMY_LIFT = 0.85;
    /** Half its width, which is also how close feet must be. */
    public static final double HALF = 1.0;
    /** A fight's middle or one of its enemies must be this close to the pad. */
    public static final double FIGHT_RANGE = 32;
    private static final int PER_PLAYER = 2, AGAIN = 20, SAFE = 300;

    private static final class Pad {
        UUID owner;
        ResourceKey<Level> dimension;
        @Nullable Run run;
        Vec3 from, at;
        Display.BlockDisplay prop;
        int age;
        final Map<UUID, Integer> flung = new HashMap<>();
    }

    private static final List<Pad> PADS = new ArrayList<>();
    /** Players in the air from a pad, to the ticks left in which their fall costs nothing. */
    private static final Map<UUID, Integer> SOFT = new HashMap<>();
    /** Where a player near a pad was a tick ago: the only way to know how fast they are going. */
    private static final Map<UUID, Vec3> WAS = new HashMap<>();

    static void register() {
        Prop.register();
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        // Set, not cancel: whatever else listens for a landing still has to hear it.
        NeoForge.EVENT_BUS.addListener((LivingFallEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && SOFT.remove(player.getUUID()) != null) event.setDamageMultiplier(0);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> clear());
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> clear());
    }

    static void clear() {
        PADS.forEach(pad -> pad.prop.discard());
        PADS.clear();
        SOFT.clear();
        WAS.clear();
    }

    /** Whether a pad may be out at this spot: in a run while a fight is on there, and on the test floors always. */
    public static boolean allowed(ServerLevel level, Vec3 at) {
        if (level.dimension() == KcIds.PLAYGROUND || level.dimension() == KcIds.ARENA) return true;
        Run run = RunManager.current();
        return level.dimension() == KcIds.RUN && run != null && run.sites().stream().anyMatch(site -> site.fightNear(at, FIGHT_RANGE));
    }

    /** Where a throw along this look comes to lie, or null if there is no firm floor there. */
    static @Nullable Vec3 aim(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(THROW)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS && SableBridge.bodyAt(level, hit.getBlockPos()) != null) return null;
        if (hit.getType() != HitResult.Type.MISS && hit.getDirection() == Direction.UP) return hit.getLocation();
        // A wall, a ceiling or thin air: it drops from a step short of there.
        Vec3 from = hit.getType() == HitResult.Type.MISS ? eye.add(look.scale(THROW)) : hit.getLocation().subtract(look.scale(0.6));
        BlockHitResult floor = level.clip(new ClipContext(from, from.add(0, -DROP, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (floor.getType() == HitResult.Type.MISS || floor.getDirection() != Direction.UP || SableBridge.bodyAt(level, floor.getBlockPos()) != null) return null;
        return level.getBlockState(BlockPos.containing(floor.getLocation().add(0, 0.5, 0))).getCollisionShape(level, BlockPos.containing(floor.getLocation().add(0, 0.5, 0))).isEmpty()
                ? floor.getLocation() : null;
    }

    static void deploy(ServerPlayer player, Vec3 at) {
        List<Pad> own = PADS.stream().filter(pad -> pad.owner.equals(player.getUUID())).toList();
        if (own.size() >= PER_PLAYER) remove(own.getFirst());
        Pad pad = new Pad();
        pad.owner = player.getUUID();
        pad.dimension = player.serverLevel().dimension();
        pad.run = RunManager.current();
        pad.from = player.getEyePosition().add(0, -0.4, 0);
        pad.at = at;
        pad.prop = Prop.show(player.serverLevel(), Blocks.SLIME_BLOCK.defaultBlockState(), pad.from, 0.6f, 0.12f, 0.6f, 0x1FD4C0);
        PADS.add(pad);
        KitFx.sound(player, SoundEvents.SNOWBALL_THROW, 0.9f, 0.6f);
    }

    /** How many are out, for tests. */
    public static int count(ServerPlayer player) {
        return (int) PADS.stream().filter(pad -> pad.owner.equals(player.getUUID())).count();
    }

    /** Whether this player's next landing from a pad costs nothing. */
    public static boolean soft(ServerPlayer player) {
        return SOFT.containsKey(player.getUUID());
    }

    private static void remove(Pad pad) {
        pad.prop.discard();
        PADS.remove(pad);
    }

    private static void tick(MinecraftServer server) {
        SOFT.entrySet().removeIf(entry -> {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            entry.setValue(entry.getValue() - 1);
            // Landed where no fall is counted: water, a ladder, a rope.
            return player == null || entry.getValue() <= 0 || entry.getValue() < SAFE - 10 && (player.onGround() || player.isInWater());
        });
        if (PADS.isEmpty()) {
            WAS.clear();
            return;
        }
        for (Pad pad : List.copyOf(PADS)) {
            ServerLevel level = server.getLevel(pad.dimension);
            ServerPlayer owner = server.getPlayerList().getPlayer(pad.owner);
            pad.age++;
            if (level == null || owner == null || owner.level() != level || RunManager.current() != pad.run || pad.age > FLIGHT + LIFE) {
                remove(pad);
            } else if (pad.age < FLIGHT) {
                double t = pad.age / (double) FLIGHT;
                Vec3 p = pad.from.lerp(pad.at, t).add(0, Math.sin(t * Math.PI) * 1.2, 0);
                pad.prop.teleportTo(p.x, p.y, p.z);
            } else if (!allowed(level, pad.at)) {
                // The fight is over.
                level.sendParticles(ParticleTypes.POOF, pad.at.x, pad.at.y + 0.2, pad.at.z, 8, 0.5, 0.1, 0.5, 0.02);
                remove(pad);
            } else {
                if (pad.age == FLIGHT) land(level, pad);
                fling(level, pad);
            }
        }
    }

    private static void land(ServerLevel level, Pad pad) {
        pad.prop.discard();
        pad.prop = Prop.show(level, Blocks.SLIME_BLOCK.defaultBlockState(), pad.at, (float) (2 * HALF), 0.2f, (float) (2 * HALF), 0x1FD4C0);
        KitFx.sound(level, pad.at, SoundEvents.SLIME_BLOCK_PLACE, 1.2f, 0.8f);
    }

    private static void fling(ServerLevel level, Pad pad) {
        if (pad.age % 8 == 0) level.sendParticles(ParticleTypes.END_ROD, pad.at.x, pad.at.y + 0.4, pad.at.z, 2, 0.5, 0.1, 0.5, 0.03);
        pad.flung.values().removeIf(until -> until <= pad.age);
        AABB near = new AABB(pad.at, pad.at).inflate(HALF + 2, 2.5, HALF + 2);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, near, LivingEntity::isAlive)) {
            boolean player = e instanceof ServerPlayer;
            Vec3 was = player ? WAS.put(e.getUUID(), e.position()) : null;
            if (Math.abs(e.getX() - pad.at.x) > HALF || Math.abs(e.getZ() - pad.at.z) > HALF || e.getY() < pad.at.y - 0.3 || e.getY() > pad.at.y + 0.6) continue;
            if (pad.flung.containsKey(e.getUUID()) || e.isSpectator() || e.isPassenger()) continue;
            if (e instanceof ServerPlayer one) {
                Vec3 flat = was == null ? Vec3.ZERO : one.position().subtract(was).multiply(1, 0, 1);
                if (flat.length() > 0.5) flat = flat.normalize().scale(0.5);
                launch(one, new Vec3(flat.x, PLAYER_LIFT, flat.z));
            } else if (e instanceof KcEnemy enemy && enemy.isLaunchable() && !enemy.isSpent() && !(e instanceof BossEntity)) {
                e.setDeltaMovement(e.getDeltaMovement().x, ENEMY_LIFT, e.getDeltaMovement().z);
                e.fallDistance = 0;
                e.hasImpulse = true;
                e.hurtMarked = true;
            } else {
                continue;
            }
            pad.flung.put(e.getUUID(), pad.age + AGAIN);
            KitFx.sound(level, pad.at, SoundEvents.SLIME_JUMP, 1.2f, 1.2f);
            KitFx.sound(level, pad.at, SoundEvents.BREEZE_JUMP, 0.8f, 1.0f);
            level.sendParticles(ParticleTypes.CLOUD, pad.at.x, pad.at.y + 0.3, pad.at.z, 10, 0.4, 0.1, 0.4, 0.05);
        }
    }

    /** A player moves by their own client: it is told the speed, and the server's copy is put back as for a knockback. */
    private static void launch(ServerPlayer player, Vec3 speed) {
        Vec3 before = player.getDeltaMovement();
        player.setDeltaMovement(speed);
        if (player.connection != null) player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.setDeltaMovement(before);
        player.resetFallDistance();
        SOFT.put(player.getUUID(), SAFE);
    }
}
