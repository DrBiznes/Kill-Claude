package com.killclaude.world.hub;

import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A Claude who talks in a bubble over their head, and can sit down. */
public abstract class TalkingClaude extends ClaudeEntity {
    private static final EntityDataAccessor<Component> SAYS = SynchedEntityData.defineId(TalkingClaude.class, EntityDataSerializers.COMPONENT);
    private static final EntityDataAccessor<Boolean> SITS = SynchedEntityData.defineId(TalkingClaude.class, EntityDataSerializers.BOOLEAN);

    /** When the line that is up now goes away. */
    protected int quietAt;
    private @Nullable Vec3 lookAt;
    private int lookUntil;
    /** Client side: when the line began. */
    private int saysSince;

    protected TalkingClaude(EntityType<? extends TalkingClaude> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SAYS, Component.empty());
        builder.define(SITS, false);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (lookAt != null) {
            if (tickCount < lookUntil) getLookControl().setLookAt(lookAt.x, lookAt.y, lookAt.z, 20, 40);
            else lookAt = null;
        }
        if (tickCount % 5 == 0 && tickCount >= quietAt && talking()) entityData.set(SAYS, Component.empty());
    }

    /** @param ticks how long the bubble stays */
    public void say(Component line, int ticks) {
        entityData.set(SAYS, line, true);
        quietAt = tickCount + ticks;
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f, skin().endsWith("_off") ? 0.6f : 1.2f);
    }

    /** For as long as it takes to read. */
    public void speak(Component line) {
        say(line, 60 + line.getString().length());
    }

    public void hush() {
        quietAt = tickCount;
        entityData.set(SAYS, Component.empty());
    }

    public void face(Vec3 at, int ticks) {
        lookAt = at;
        lookUntil = tickCount + ticks;
    }

    public boolean talking() {
        return !entityData.get(SAYS).getString().isEmpty();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SAYS.equals(key)) saysSince = tickCount;
    }

    /** Empty while they are quiet. */
    public Component says() {
        return entityData.get(SAYS);
    }

    public int saysFor() {
        return tickCount - saysSince;
    }

    protected void sit(boolean down) {
        entityData.set(SITS, down);
    }

    @Override
    public boolean sits() {
        return entityData.get(SITS);
    }
}
