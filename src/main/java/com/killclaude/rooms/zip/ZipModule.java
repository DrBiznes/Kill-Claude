package com.killclaude.rooms.zip;

import com.killclaude.KillClaude;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Wiring of the ziplines. */
public final class ZipModule {
    private ZipModule() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ZipTrolleyEntity>> TROLLEY = ENTITIES.register("zip_trolley",
            () -> EntityType.Builder.<ZipTrolleyEntity>of(ZipTrolleyEntity::new, MobCategory.MISC)
                    .sized(0.9f, 1.1f).clientTrackingRange(12).updateInterval(20).noSave().noSummon().fireImmune().build("zip_trolley"));

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
