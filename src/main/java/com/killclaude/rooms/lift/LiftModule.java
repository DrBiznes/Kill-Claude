package com.killclaude.rooms.lift;

import com.killclaude.KillClaude;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Chairlift wiring. Neither entity is saved: {@link Lifts} puts them back. */
public final class LiftModule {
    private LiftModule() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    /** Stands in the middle of its line and is seen from both ends, so its range is that of the whole view. */
    public static final DeferredHolder<EntityType<?>, EntityType<ChairliftEntity>> CHAIRLIFT = ENTITIES.register("chairlift",
            () -> EntityType.Builder.<ChairliftEntity>of(ChairliftEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(32).updateInterval(Integer.MAX_VALUE).noSave().noSummon().fireImmune().build("chairlift"));
    /** Both sides know where a seat is, so its position is never sent. */
    public static final DeferredHolder<EntityType<?>, EntityType<LiftSeatEntity>> SEAT = ENTITIES.register("lift_seat",
            () -> EntityType.Builder.<LiftSeatEntity>of(LiftSeatEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).passengerAttachments(0f).clientTrackingRange(16).updateInterval(Integer.MAX_VALUE).noSave().noSummon().fireImmune().build("lift_seat"));

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
