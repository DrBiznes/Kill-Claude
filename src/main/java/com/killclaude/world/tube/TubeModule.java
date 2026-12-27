package com.killclaude.world.tube;

import com.killclaude.KillClaude;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Mail tube wiring. */
public final class TubeModule {
    private TubeModule() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    /** Both sides know where a rider is, so the position is never sent. */
    public static final DeferredHolder<EntityType<?>, EntityType<TubeRideEntity>> RIDE = ENTITIES.register("tube_ride",
            () -> EntityType.Builder.<TubeRideEntity>of(TubeRideEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).passengerAttachments(0f).clientTrackingRange(16).updateInterval(Integer.MAX_VALUE).noSave().noSummon().fireImmune().build("tube_ride"));

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        Tubes.init(NeoForge.EVENT_BUS);
    }
}
