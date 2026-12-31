package com.killclaude.subagent;

import com.killclaude.combat.Combat;
import com.killclaude.combat.weapon.KitFx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;

/** A can out of the vending machine: it hops out, lies there, and gives two hearts to the first hurt player who touches it. */
public class CanEntity extends PropEntity {
    static final int STAYS = 600;
    private static final double HEALS = 4;

    public CanEntity(EntityType<? extends CanEntity> type, Level level) {
        super(type, level);
        this.noPhysics = false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        setDeltaMovement(getDeltaMovement().add(0, -0.04, 0));
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().multiply(onGround() ? 0.5 : 0.98, 0.98, onGround() ? 0.5 : 0.98));
        if (tickCount < 8) return;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive() || player.getHealth() >= player.getMaxHealth() || !player.getBoundingBox().inflate(0.5).intersects(getBoundingBox())) continue;
            Combat.api().heal(player, HEALS, "subagent_delivery");
            KitFx.particles(level, ParticleTypes.HEART, player.position().add(0, 1.6, 0), 4, 0.3, 0);
            KitFx.sound(level, position(), SoundEvents.GENERIC_DRINK, 0.9f, 1.2f);
            discard();
            return;
        }
    }
}
