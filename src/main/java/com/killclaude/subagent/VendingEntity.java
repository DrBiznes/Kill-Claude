package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Sheet;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Quaternionf;

/**
 * The vending machine of the Delivery: a real loose body of two unseen blocks, which this follows and draws over. It can be grabbed and
 * thrown, holds down no plate, and is gone after 12 seconds. Until it is down, its body hurts nobody: the landing is one hit of its own.
 */
public class VendingEntity extends PropEntity {
    private static final ResourceLocation SOURCE = KcIds.id("subagent_delivery");
    private static final String NAME = "kc_vending";
    private static final int STAYS = 240, FIRST_CAN = 10, CAN_EVERY = 8, CANS = 3;
    private static final double LANDS = 50, RADIUS = 1.6;

    private @Nullable UUID body;
    private int landed, cans;
    private Sheet has = Sheet.NONE;

    public VendingEntity(EntityType<? extends VendingEntity> type, Level level) {
        super(type, level);
    }

    /** @param from the lower of the two blocks, both free */
    static @Nullable VendingEntity drop(ServerPlayer owner, BlockPos from, long look, Sheet has) {
        ServerLevel level = owner.serverLevel();
        if (!level.getBlockState(from).isAir() || !level.getBlockState(from.above()).isAir()) return null;
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        // Barriers: solid to everything and drawn by nobody.
        level.setBlock(from, Blocks.BARRIER.defaultBlockState(), flags);
        level.setBlock(from.above(), Blocks.BARRIER.defaultBlockState(), flags);
        UUID id = PhysicsRegistry.track(level, "subagent/vending", SableBridge.assemble(level, from, from.above(), from, NAME));
        if (id == null) {
            level.setBlock(from, Blocks.AIR.defaultBlockState(), flags);
            level.setBlock(from.above(), Blocks.AIR.defaultBlockState(), flags);
            return null;
        }
        SableBridge.setMass(level, id, 2.5);
        SableBridge.pressNothing(id, true);
        SableBridge.harmless(id, true);
        SableBridge.addVelocity(level, id, new Vec3(0, -8, 0));
        VendingEntity machine = PropEntity.spawn(SubagentProps.VENDING.get(), owner, Vec3.atBottomCenterOf(from).add(0, 1, 0), Math.round(STAYS * has.times(Boost.LINGER)), look);
        machine.has = has;
        machine.body = id;
        KitFx.sound(level, machine.position(), SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.6f, 0.6f);
        return machine;
    }

    /** Its body, for tests. */
    public @Nullable UUID body() {
        return body;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        SableBridge.Body info = SableBridge.info(level, body);
        if (info == null) {
            discard();
            return;
        }
        setPos(info.position());
        Quaterniond turned = SableBridge.turned(level, body);
        if (turned != null) turned(new Quaternionf(turned));
        if (landed == 0) {
            if (tickCount > 3 && info.velocity().y > -1.0 || tickCount > 40) land(level, info);
        } else if (cans < CANS && tickCount >= landed + FIRST_CAN + cans * CAN_EVERY) {
            can(level, info);
        }
    }

    private void land(ServerLevel level, SableBridge.Body info) {
        landed = tickCount;
        SableBridge.harmless(body, false);
        Vec3 foot = new Vec3(info.position().x, info.box().minY, info.position().z);
        ServerPlayer owner = serverOwner();
        if (owner != null) {
            for (LivingEntity enemy : Targets.near(owner, foot, RADIUS * has.times(Boost.SIZE))) {
                Vec3 push = enemy.position().subtract(foot).multiply(1, 0, 1).normalize().scale(0.5).add(0, 0.2, 0);
                Targets.hit(this, owner, enemy, SOURCE, DamageEvent.Kind.AREA, LANDS * has.times(Boost.PUNCH), 1, push);
            }
        }
        level.sendParticles(ParticleTypes.CLOUD, foot.x, foot.y + 0.1, foot.z, 24, 0.8 * has.times(Boost.SIZE), 0.05, 0.8 * has.times(Boost.SIZE), 0.08);
        KitFx.sound(level, foot, SoundEvents.ANVIL_LAND, 0.8f, 0.6f);
    }

    private void can(ServerLevel level, SableBridge.Body info) {
        cans++;
        ServerPlayer owner = serverOwner();
        if (owner == null) return;
        Vec3 to = owner.position().subtract(info.position()).multiply(1, 0, 1).normalize();
        Vec3 from = info.position().add(to.scale(0.8));
        CanEntity can = PropEntity.spawn(SubagentProps.CAN.get(), owner, from, CanEntity.STAYS, look());
        can.setDeltaMovement(to.scale(0.14).add((cans - 2) * 0.05, 0.25, (cans - 2) * -0.05));
        KitFx.sound(level, from, SoundEvents.DISPENSER_DISPENSE, 0.8f, 1.2f);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel level && body != null) {
            SableBridge.pressNothing(body, false);
            SableBridge.harmless(body, false);
            SableBridge.remove(level, List.of(body));
            body = null;
        }
        super.remove(reason);
    }
}
