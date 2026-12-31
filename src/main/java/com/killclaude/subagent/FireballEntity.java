package com.killclaude.subagent;

import com.killclaude.KcIds;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The fireball its owner is inside of. They walk as they always do, only faster and without a jump, and the client draws this in their
 * place. Whatever ends it, taking it out of the world gives their legs back.
 */
public class FireballEntity extends PropEntity {
    private static final ResourceLocation MODIFIER = KcIds.id("subagent_dragon");

    /** Who is inside one. Server only. */
    static final Set<UUID> RIDING = new HashSet<>();

    private @Nullable ServerPlayer rider;
    private @Nullable SubagentEntity pet;

    public FireballEntity(EntityType<? extends FireballEntity> type, Level level) {
        super(type, level);
    }

    void carry(ServerPlayer owner, SubagentEntity from, double faster) {
        rider = owner;
        pet = from;
        RIDING.add(owner.getUUID());
        modify(owner, Attributes.MOVEMENT_SPEED, faster);
        modify(owner, Attributes.JUMP_STRENGTH, -1);
    }

    private static void modify(ServerPlayer player, Holder<Attribute> attribute, double by) {
        AttributeInstance value = player.getAttribute(attribute);
        if (value != null) value.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, by, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private void release() {
        if (rider == null) return;
        RIDING.remove(rider.getUUID());
        for (Holder<Attribute> attribute : List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH)) {
            AttributeInstance value = rider.getAttribute(attribute);
            if (value != null) value.removeModifier(MODIFIER);
        }
        rider.resetFallDistance();
        rider = null;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || isRemoved()) return;
        if (rider == null || rider.isRemoved() || rider.level() != level() || rider.isSpectator() || !rider.isAlive() || Subagents.body(rider) != pet) {
            discard();
            return;
        }
        setPos(rider.position());
        rider.resetFallDistance();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) release();
        super.remove(reason);
    }
}
