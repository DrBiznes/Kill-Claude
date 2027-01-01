package com.killclaude.utility.stopbutton;

import com.killclaude.combat.weapon.KitFx;
import com.killclaude.rooms.level.Site;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/** What is seen of a Stop Button: a button in front of whoever pressed it, and a ring that runs out from their feet. */
public class StopButtonSlamEntity extends Entity {
    public static final int LASTS = 18;
    /** Ticks until the cap is all the way down. */
    public static final int DOWN = 2;
    private static final int RINGS = 8;
    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vector3f(0.95f, 0.98f, 0.96f), 1.2f);

    public StopButtonSlamEntity(EntityType<? extends StopButtonSlamEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    static void slam(ServerLevel level, ServerPlayer by) {
        StopButtonSlamEntity slam = new StopButtonSlamEntity(StopButtonItem.SLAM.get(), level);
        slam.moveTo(by.getX(), by.getY(), by.getZ(), by.getYRot(), 0);
        slam.addTag(Site.RUN_TAG);
        level.addFreshEntity(slam);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (this.tickCount <= RINGS) ring(server, this.tickCount * StopButtonItem.SHOVE_RANGE / (RINGS - 1));
        if (this.tickCount >= LASTS) discard();
    }

    private void ring(ServerLevel level, double radius) {
        int dots = (int) Math.ceil(radius * 9);
        for (int i = 0; i < dots; i++) {
            double turn = i * Math.PI * 2 / dots;
            level.sendParticles(i % 3 == 0 ? WHITE : KitFx.TEAL_BIG, getX() + Math.cos(turn) * radius, getY() + 0.25, getZ() + Math.sin(turn) * radius, 1, 0, 0, 0, 0);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
