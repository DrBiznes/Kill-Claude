package com.killclaude.combat.thrown;

import com.killclaude.KillClaude;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Chakram and grenades (docs/m1b/arsenal.md §4): items and entity types. */
public final class ThrownModule {
    private ThrownModule() {}

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredItem<ChakramItem> CHAKRAM = ITEMS.register("chakram",
            () -> new ChakramItem(ChakramStats.BASE, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<GrenadeItem> HARD_RESET = ITEMS.register("hard_reset",
            () -> new GrenadeItem(new Item.Properties().stacksTo(ThrownTuning.GRENADE_STACK)));
    public static final DeferredItem<GrenadeItem> RATE_LIMITER = ITEMS.register("rate_limiter",
            () -> new GrenadeItem(new Item.Properties().stacksTo(ThrownTuning.GRENADE_STACK).rarity(Rarity.UNCOMMON)));

    public static final DeferredHolder<EntityType<?>, EntityType<ChakramEntity>> CHAKRAM_ENTITY = ENTITIES.register("chakram",
            () -> EntityType.Builder.<ChakramEntity>of(ChakramEntity::new, MobCategory.MISC)
                    .sized(ThrownTuning.CHAKRAM_SIZE, 0.2f).clientTrackingRange(6).updateInterval(1).noSave()
                    .build("chakram"));
    public static final DeferredHolder<EntityType<?>, EntityType<GrenadeEntity>> GRENADE_ENTITY = ENTITIES.register("grenade",
            () -> EntityType.Builder.<GrenadeEntity>of(GrenadeEntity::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f).clientTrackingRange(6).updateInterval(2).noSave()
                    .build("grenade"));

    public static void init(IEventBus modBus) {
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
    }

    public static void clearLive() {
        ChakramEntity.clearAll();
    }

    /** For kits and the playground. */
    public static List<ItemStack> grenades() {
        return List.of(new ItemStack(HARD_RESET.get(), ThrownTuning.GRENADE_STACK), new ItemStack(RATE_LIMITER.get(), 4));
    }
}
