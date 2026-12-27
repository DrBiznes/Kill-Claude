package com.killclaude.enemy.boss;

import com.killclaude.enemy.EnemyEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A layer's last boss (docs/BOSSES.md §1a). The Keeper is locked inside: once it is free it turns to where there is room, the
 * Keeper climbs out and walks off, and only then is the fight over.
 */
public abstract class FinalBossEntity extends BossEntity {
    private @Nullable KeeperEntity keeper;

    protected FinalBossEntity(EntityType<? extends FinalBossEntity> type, Level level) {
        super(type, level);
    }

    /** The middle of its floor, at foot height. */
    protected abstract Vec3 middle();

    /** Where the Keeper goes once they are out, or null to stay. */
    protected abstract @Nullable Vec3 keeperGoes();

    /** Ticks into being free when the Keeper is on the floor: the {@code freed} animation shows them climb out before. */
    protected int keeperOutAt() {
        return 100;
    }

    /** Ticks into being free when all is said and the run may be won. */
    protected int doneAt() {
        return 130;
    }

    /** How far before it the Keeper stands then. */
    protected double keeperSteps() {
        return 2.5;
    }

    @Override
    protected void tickFreed(int ticks) {
        if (ticks < 18) {
            Vec3 in = middle().subtract(position()).multiply(1, 0, 1);
            if (in.length() > 3) turnTo(yawOf(in.x, in.z), 12);
        }
        if (ticks != keeperOutAt() || this.keeper != null || !(level() instanceof ServerLevel server)) return;
        KeeperEntity out = EnemyEntities.KEEPER.get().create(server);
        if (out == null) return;
        Vec3 at = position().add(dirOfYaw(getYRot()).scale(keeperSteps()));
        out.moveTo(at.x, middle().y, at.z, getYRot(), 0);
        out.setYBodyRot(getYRot());
        out.setYHeadRot(getYRot());
        getTags().forEach(out::addTag);
        out.goTo(keeperGoes());
        server.addFreshEntity(out);
        this.keeper = out;
    }

    @Override
    public boolean isDone() {
        return isFreed() && this.stateTicks >= doneAt();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && reason.shouldDestroy() && this.keeper != null) this.keeper.discard();
        super.remove(reason);
    }
}
