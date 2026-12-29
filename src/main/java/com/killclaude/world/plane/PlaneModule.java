package com.killclaude.world.plane;

import com.killclaude.KillClaude;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Paper plane wiring. */
public final class PlaneModule {
    private PlaneModule() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    /** Smaller than it looks: the wings go through things, the fold with the rider in it doesn't. Never saved: {@link Planes} puts a new one out. */
    public static final DeferredHolder<EntityType<?>, EntityType<PaperPlaneEntity>> PLANE = ENTITIES.register("paper_plane",
            () -> EntityType.Builder.<PaperPlaneEntity>of(PaperPlaneEntity::new, MobCategory.MISC)
                    .sized(1.3f, 0.6f).passengerAttachments(PaperPlaneEntity.SEAT).clientTrackingRange(12).updateInterval(1).noSave().noSummon().fireImmune().build("paper_plane"));

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        Planes.init(NeoForge.EVENT_BUS);
    }
}
