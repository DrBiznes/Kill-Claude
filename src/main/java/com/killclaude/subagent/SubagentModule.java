package com.killclaude.subagent;

import com.killclaude.KillClaude;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Wires the Subagents. */
public final class SubagentModule {
    private SubagentModule() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<SubagentEntity>> SUBAGENT = ENTITIES.register("subagent",
            () -> EntityType.Builder.<SubagentEntity>of(SubagentEntity::new, MobCategory.MISC).sized(0.6f, 0.7f).eyeHeight(0.5f)
                    .clientTrackingRange(8).fireImmune().noSave().noSummon().build("subagent"));

    public static final DeferredHolder<EntityType<?>, EntityType<LostEntity>> LOST = ENTITIES.register("lost_subagent",
            () -> EntityType.Builder.<LostEntity>of(LostEntity::new, MobCategory.MISC).sized(0.6f, 0.7f).eyeHeight(0.5f)
                    .clientTrackingRange(8).fireImmune().noSave().noSummon().build("lost_subagent"));

    public static final DeferredHolder<EntityType<?>, EntityType<RocketEntity>> ROCKET = ENTITIES.register("subagent_rocket",
            () -> EntityType.Builder.<RocketEntity>of(RocketEntity::new, MobCategory.MISC).sized(0.3f, 0.3f).clientTrackingRange(6).updateInterval(1)
                    .fireImmune().noSave().noSummon().build("subagent_rocket"));

    public static final DeferredHolder<EntityType<?>, EntityType<ForkEntity>> FORK = ENTITIES.register("subagent_fork",
            () -> EntityType.Builder.<ForkEntity>of(ForkEntity::new, MobCategory.MISC).sized(0.6f, 0.7f).eyeHeight(0.5f)
                    .clientTrackingRange(6).updateInterval(1).fireImmune().noSave().noSummon().build("subagent_fork"));

    public static final DeferredHolder<EntityType<?>, EntityType<StormCloudEntity>> CLOUD = ENTITIES.register("subagent_cloud",
            () -> EntityType.Builder.<StormCloudEntity>of(StormCloudEntity::new, MobCategory.MISC).sized(1.6f, 0.9f).clientTrackingRange(6)
                    .updateInterval(1).fireImmune().noSave().noSummon().build("subagent_cloud"));

    public static final DeferredHolder<EntityType<?>, EntityType<SawbladeEntity>> SAW = ENTITIES.register("subagent_saw",
            () -> EntityType.Builder.<SawbladeEntity>of(SawbladeEntity::new, MobCategory.MISC).sized(0.8f, 0.3f).clientTrackingRange(6)
                    .updateInterval(1).fireImmune().noSave().noSummon().build("subagent_saw"));

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(SUBAGENT.get(), SubagentEntity.attributes().build()));
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(LOST.get(), SubagentEntity.attributes().build()));
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(FORK.get(), SubagentEntity.attributes().build()));
        modBus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) -> RanchBook.register(event.registrar(com.killclaude.net.KcNetwork.VERSION)));
        SubagentProps.init(modBus);
        DragonRide.init(NeoForge.EVENT_BUS);
        ParryGuard.init(NeoForge.EVENT_BUS);
        SproutBloom.init();
        Fights.init();
        Subagents.init(NeoForge.EVENT_BUS);
        Ranch.init(NeoForge.EVENT_BUS);
        Lost.init(NeoForge.EVENT_BUS);
    }
}
