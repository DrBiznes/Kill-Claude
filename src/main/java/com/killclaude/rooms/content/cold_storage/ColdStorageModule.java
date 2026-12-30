package com.killclaude.rooms.content.cold_storage;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.cold_storage.built.ice_hotel.ChandelierEntity;
import com.killclaude.rooms.content.cold_storage.built.ice_hotel.Chandeliers;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Single entry point for Cold Storage wiring, called once from {@link com.killclaude.KillClaude}. */
public final class ColdStorageModule {
    private ColdStorageModule() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    /** Not saved: {@link Chandeliers} hangs it up again. */
    public static final DeferredHolder<EntityType<?>, EntityType<ChandelierEntity>> CHANDELIER = ENTITIES.register("chandelier",
            () -> EntityType.Builder.<ChandelierEntity>of(ChandelierEntity::new, MobCategory.MISC)
                    .sized(4.6f, 2.2f).clientTrackingRange(8).updateInterval(1).noSave().fireImmune().build("chandelier"));

    public static void init(IEventBus modBus) {
        ColdStorageWalk.init();
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(CHANDELIER.get(), LivingEntity.createLivingAttributes().build()));
    }
}
