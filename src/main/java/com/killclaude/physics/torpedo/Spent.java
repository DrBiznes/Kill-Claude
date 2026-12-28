package com.killclaude.physics.torpedo;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A torpedo that has let go of its rider: a real body now, that skids on, tumbles over what is in its way and bursts. The burst
 * throws loose things about and hurts enemies, never players.
 */
public final class Spent {
    private Spent() {}

    /** From its nose to its tail: what it is built of as a body, and what is drawn in the air. */
    public static final BlockState[] BLOCKS = {Blocks.WAXED_CUT_COPPER.defaultBlockState(), Blocks.IRON_BLOCK.defaultBlockState(), Blocks.WAXED_COPPER_BLOCK.defaultBlockState(), Blocks.YELLOW_CONCRETE.defaultBlockState()};
    /** Level blocks behind the landing that it needs. */
    public static final int ROOM = 12;
    private static final int FUSE = 36, SOONEST = 5;
    private static final double MASS = 3, FASTEST = 13, KEPT = 0.35, NEAR = 2.6, REACH = 4.5, DAMAGE = 24, STRENGTH = 16;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private record Going(ServerLevel level, @Nullable ServerPlayer by, long since) {}

    private static final Map<UUID, Going> GOING = new HashMap<>();

    /** @param way in blocks a tick, as it came in */
    static void leave(ServerLevel level, String owner, Vec3 at, Vec3 way, @Nullable ServerPlayer by) {
        // Put together in the air above, where nothing is in the way of its blocks.
        BlockPos base = BlockPos.containing(at).above(9);
        for (int i = 0; i < BLOCKS.length; i++) {
            if (!level.getBlockState(base.south(i)).isAir()) {
                burst(level, at, by);
                return;
            }
        }
        for (int i = 0; i < BLOCKS.length; i++) level.setBlock(base.south(i), BLOCKS[i], FLAGS);
        UUID id = SableBridge.assemble(level, base, base.south(BLOCKS.length - 1), base, "kc_torpedo_" + owner);
        if (id == null) return;
        SableBridge.setMass(level, id, MASS);
        PhysicsRegistry.track(level, owner, id);
        Vec3 flat = new Vec3(way.x, 0, way.z);
        // Its own middle: half a grid of blocks from the first one.
        Vec3 own = SableBridge.toBody(level, id, new Vec3(base.getX() + 0.5, base.getY() + 0.5, base.getZ() + BLOCKS.length / 2.0));
        if (own != null) SableBridge.place(level, id, own, at, Math.atan2(flat.x, flat.z));
        SableBridge.addVelocity(level, id, flat.normalize().scale(Math.min(FASTEST, flat.length() * 20 * KEPT)).add(0, 2, 0));
        GOING.put(id, new Going(level, by, level.getGameTime()));
    }

    static void tick(ServerLevel level) {
        for (Iterator<Map.Entry<UUID, Going>> it = GOING.entrySet().iterator(); it.hasNext();) {
            var entry = it.next();
            Going going = entry.getValue();
            if (going.level != level) continue;
            Vec3 at = SableBridge.position(level, entry.getKey());
            if (at == null) {
                it.remove();
                continue;
            }
            long age = level.getGameTime() - going.since;
            if (age % 2 == 0) level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.4, at.z, 1, 0.2, 0.1, 0.2, 0.01);
            boolean met = age > SOONEST && !level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(NEAR), e -> KitTargeting.isValidTarget(going.by, e)).isEmpty();
            if (age < FUSE && !met) continue;
            it.remove();
            SableBridge.remove(level, java.util.List.of(entry.getKey()));
            burst(level, at, going.by);
        }
    }

    private static void burst(ServerLevel level, Vec3 at, @Nullable ServerPlayer by) {
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, 4, 0.8, 0.5, 0.8, 0);
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.5, at.z, 30, 0.8, 0.5, 0.8, 0.2);
        for (BlockState state : BLOCKS) level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y + 0.6, at.z, 14, 0.6, 0.4, 0.6, 0.3);
        level.playSound(null, BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.6f, 0.9f);
        Push.blast(level, at, REACH + 1.5, STRENGTH, by);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(REACH), e -> KitTargeting.isValidTarget(by, e))) {
            Vec3 away = e.position().subtract(at);
            double far = away.length();
            if (far > REACH) continue;
            Vec3 push = far > 1e-3 ? away.normalize().scale(0.7).add(0, 0.4, 0) : new Vec3(0, 0.6, 0);
            Combat.api().damage(DamageEvent.of(by, e, KcIds.id("torpedo"), DamageEvent.Kind.PHYSICS, DAMAGE * (1 - 0.5 * far / REACH)).noCrit().knockback(push));
        }
    }

    static void clear() {
        GOING.clear();
    }
}
