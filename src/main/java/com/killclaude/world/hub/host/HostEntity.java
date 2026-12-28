package com.killclaude.world.hub.host;

import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.TalkingClaude;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Claude himself, the one who directs your runs. Where he goes and what he does is decided by {@link HubClaude}; this is only his body. */
public class HostEntity extends TalkingClaude {
    private static final EntityDataAccessor<Integer> CHORE = SynchedEntityData.defineId(HostEntity.class, EntityDataSerializers.INT);
    /** Where his line hangs in the water. */
    private static final EntityDataAccessor<Optional<BlockPos>> LINE = SynchedEntityData.defineId(HostEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);

    /** The clay of his star, so that nobody takes one of the others for him. */
    private static final int CLAY = 0xD97757;

    public HostEntity(EntityType<? extends HostEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CHORE, Chore.WALKING.ordinal());
        builder.define(LINE, Optional.empty());
    }

    void appear(Vec3 at, float yaw) {
        cast(Hub.HOST, Hub.HOST, at, yaw, 0, false);
        setCustomName(Component.translatable("killclaude.hub.name.host").withColor(CLAY));
        setCustomNameVisible(true);
    }

    @Override
    protected boolean keepsPost() {
        return false;
    }

    void begin(Chore chore) {
        entityData.set(CHORE, chore.ordinal());
        entityData.set(LINE, Optional.empty());
        sit(chore.sits());
        setPose(chore == Chore.MENDING ? Pose.CROUCHING : Pose.STANDING);
        setItemInHand(InteractionHand.MAIN_HAND, chore.holds());
    }

    void cast(BlockPos water) {
        entityData.set(LINE, Optional.of(water));
    }

    public Optional<BlockPos> line() {
        return entityData.get(LINE);
    }

    public Chore chore() {
        return Chore.values()[entityData.get(CHORE)];
    }

    /** What he is doing now, by the id his lines have in their keys. */
    public String doing() {
        return chore().id();
    }

    /** For about two seconds. */
    public void lookAt(ServerPlayer player) {
        face(player.getEyePosition(), 40);
    }

    /** Whether nobody has said anything through him for this many ticks. */
    boolean quietFor(int ticks) {
        return !talking() && tickCount - quietAt > ticks;
    }

    @Override
    public Stance stance() {
        return chore().stance();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        // At the gate he starts runs, as ever.
        if (level().isClientSide || !(player instanceof ServerPlayer server) || HubClaude.atGate(this)) return super.mobInteract(player, hand);
        if (hand == InteractionHand.MAIN_HAND) HubClaude.clicked(server, this);
        return InteractionResult.CONSUME;
    }
}
