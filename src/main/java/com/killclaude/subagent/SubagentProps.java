package com.killclaude.subagent;

import com.killclaude.KillClaude;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The things the Subagents turn into or bring along: each a model of its own, drawn by {@code client/PropRenderer}. */
public final class SubagentProps {
    private SubagentProps() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<PropEntity>> SHIELD = prop("subagent_shield", PropEntity::new, 0.9f, 0.9f),
            BLACK_HOLE = prop("subagent_black_hole", PropEntity::new, 1.2f, 1.2f), FLOWER = prop("subagent_flower", PropEntity::new, 1.0f, 2.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<FireballEntity>> FIREBALL = prop("subagent_fireball", FireballEntity::new, 1.2f, 1.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<VendingEntity>> VENDING = prop("subagent_vending", VendingEntity::new, 1.0f, 2.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<CanEntity>> CAN = prop("subagent_can", CanEntity::new, 0.4f, 0.5f);

    private static <T extends PropEntity> DeferredHolder<EntityType<?>, EntityType<T>> prop(String name, EntityType.EntityFactory<T> make, float width, float height) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(make, MobCategory.MISC).sized(width, height).clientTrackingRange(6).updateInterval(1)
                .fireImmune().noSave().noSummon().build(name));
    }

    static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
