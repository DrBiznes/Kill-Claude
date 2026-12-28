package com.killclaude.rooms.content.branches.wreck;

import com.killclaude.KillClaude;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Called once from {@link KillClaude}. */
public final class WreckModule {
    private WreckModule() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    /** Not saved: {@link Cannons} puts it back. */
    public static final DeferredHolder<EntityType<?>, EntityType<DeckCannonEntity>> DECK_CANNON = ENTITIES.register("deck_cannon",
            () -> EntityType.Builder.<DeckCannonEntity>of(DeckCannonEntity::new, MobCategory.MISC).sized(1.6f, 1.2f).fireImmune().noSave().noSummon().clientTrackingRange(8).updateInterval(1)
                    .build("deck_cannon"));

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
