package com.killclaude.rooms.content.onboarding.built.clock;

import com.killclaude.KillClaude;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Called once from {@link KillClaude}. */
public final class ClockModule {
    private ClockModule() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    /** Not saved: {@link Dial} lays it again. */
    public static final DeferredHolder<EntityType<?>, EntityType<ClockHandEntity>> HAND = ENTITIES.register("clock_hand",
            () -> EntityType.Builder.<ClockHandEntity>of(ClockHandEntity::new, MobCategory.MISC).sized(0.5f, 0.5f).fireImmune().noSave().noSummon().clientTrackingRange(6).updateInterval(1)
                    .build("clock_hand"));

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
