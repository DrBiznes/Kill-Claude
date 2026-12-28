package com.killclaude.world.locals;

import com.killclaude.KillClaude;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the locals. {@code rooms/level/LocalStaff} puts them where a level wants them. */
public final class Locals {
    private Locals() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<LocalEntity>> LOCAL = ENTITIES.register("local",
            () -> EntityType.Builder.of(LocalEntity::new, MobCategory.MISC).sized(0.8f, 1.15f).eyeHeight(0.75f).fireImmune().noSave()
                    .clientTrackingRange(6).build("killclaude:local"));

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(LOCAL.get(),
                Mob.createMobAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1).build()));
    }
}
