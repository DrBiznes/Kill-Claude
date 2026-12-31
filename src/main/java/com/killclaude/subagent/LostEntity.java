package com.killclaude.subagent;

import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.rooms.level.Site;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A Subagent nobody has yet, in a corner of a run or on its way home. {@link Lost} tells it what to do. */
public final class LostEntity extends SubagentEntity {
    private static final EntityDataAccessor<Component> SAYS = SynchedEntityData.defineId(LostEntity.class, EntityDataSerializers.COMPONENT);

    /** Helped, it walks with the party. */
    private static final EntityDataAccessor<Boolean> HELPED = SynchedEntityData.defineId(LostEntity.class, EntityDataSerializers.BOOLEAN);

    /** No enemy is near: only then a helped one can be clicked, to borrow it, so that in a fight it is in nobody's way. */
    private static final EntityDataAccessor<Boolean> CALM = SynchedEntityData.defineId(LostEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double QUIET = 14;

    private int quietAt;
    /** Client side: when the line began. */
    private int saysSince;

    public LostEntity(EntityType<? extends LostEntity> type, Level level) {
        super(type, level);
        addTag(Site.RUN_TAG);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SAYS, Component.empty());
        builder.define(HELPED, false);
        builder.define(CALM, true);
    }

    void helped() {
        if (!entityData.get(HELPED)) entityData.set(HELPED, true);
    }

    void say(Component line) {
        entityData.set(SAYS, line, true);
        quietAt = tickCount + 60 + line.getString().length();
        chirp(1.5f);
    }

    boolean talking() {
        return tickCount < quietAt;
    }

    void hearts() {
        play("wave");
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.HEART, getX(), getY() + 1, getZ(), 5, 0.3, 0.2, 0.3, 0);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount == quietAt) entityData.set(SAYS, Component.empty());
        if (tickCount % 10 == 0) entityData.set(CALM, level().getEntitiesOfClass(KcEnemyEntity.class, getBoundingBox().inflate(QUIET), KcEnemyEntity::isAlive).isEmpty());
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer server) Lost.asked(this, server);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isPickable() {
        return !helpedAlready() || entityData.get(CALM);
    }

    boolean helpedAlready() {
        return entityData.get(HELPED);
    }

    @Override
    public boolean wrapped() {
        return true;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SAYS.equals(key)) saysSince = tickCount;
    }

    /** Empty while it is quiet. */
    public Component says() {
        return entityData.get(SAYS);
    }

    public int saysFor() {
        return tickCount - saysSince;
    }
}
