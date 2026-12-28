package com.killclaude.combat.thrown;

import com.killclaude.KillClaude;
import com.killclaude.items.Tier;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What one throws (docs/m1b/arsenal.md §4 and §4c): the grenades, and the weapons. */
public final class ThrownModule {
    private ThrownModule() {}

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredItem<GrenadeItem> HARD_RESET = ITEMS.register("hard_reset",
            () -> new GrenadeItem(new Item.Properties().stacksTo(ThrownTuning.GRENADE_STACK)));
    public static final DeferredItem<GrenadeItem> RATE_LIMITER = ITEMS.register("rate_limiter",
            () -> new GrenadeItem(new Item.Properties().stacksTo(ThrownTuning.GRENADE_STACK)));

    public static final DeferredItem<GrenadeItem> ZIP_BOMB = ITEMS.register("zip_bomb",
            () -> new GrenadeItem(new Item.Properties().stacksTo(ThrownTuning.GRENADE_STACK)));

    public static final DeferredItem<CherryPicksItem> CHERRY_PICKS = ITEMS.register("cherry_picks",
            () -> new CherryPicksItem(new Item.Properties().stacksTo(1).rarity(Tier.COMMON.rarity())));
    public static final DeferredItem<ThrowExceptionItem> THROW_EXCEPTION = ITEMS.register("throw_exception",
            () -> new ThrowExceptionItem(new Item.Properties().stacksTo(1).rarity(Tier.UNCOMMON.rarity())));

    public static final DeferredHolder<EntityType<?>, EntityType<GrenadeEntity>> GRENADE_ENTITY = ENTITIES.register("grenade",
            () -> EntityType.Builder.<GrenadeEntity>of(GrenadeEntity::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f).clientTrackingRange(6).updateInterval(2).noSave()
                    .build("grenade"));

    public static void init(IEventBus modBus) {
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> ThrowExceptionItem.forget(event.getEntity().getUUID()));
    }

    /** For kits and the playground. */
    public static List<ItemStack> grenades() {
        return List.of(new ItemStack(HARD_RESET.get(), ThrownTuning.GRENADE_STACK), new ItemStack(RATE_LIMITER.get(), 4), new ItemStack(ZIP_BOMB.get(), 4));
    }
}
