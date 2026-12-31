package com.killclaude.combat.spell;

import com.killclaude.KillClaude;
import com.killclaude.items.Tier;
import com.killclaude.combat.spell.SpellItems.Wand;
import com.killclaude.combat.spell.SpellItems.WandItem;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Spell items (COMBAT §2.4, docs/MAGIC.md): the registries. */
public final class SpellModule {
    private SpellModule() {}

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, KillClaude.MODID);

    /** On a wand while its big spell comes back. Synced for the item bar. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SpellItems.Recharge>> RECHARGE =
            COMPONENTS.registerComponentType("recharge", b -> b.persistent(SpellItems.Recharge.CODEC).networkSynchronized(SpellItems.Recharge.STREAM_CODEC));

    public static final DeferredItem<WandItem> SPARK_WAND = wand("spark_wand", Wand.SPARK, Tier.COMMON);
    public static final DeferredItem<WandItem> EMBER_WAND = wand("ember_wand", Wand.EMBER, Tier.UNCOMMON);
    public static final DeferredItem<WandItem> FROST_WAND = wand("frost_wand", Wand.FROST, Tier.UNCOMMON);
    public static final DeferredItem<WandItem> HEAVY_LOAD = wand("heavy_load", Wand.HEAVY_LOAD, Tier.UNCOMMON);
    public static final DeferredItem<WandItem> DARK_MODE = wand("dark_mode", Wand.DARK_MODE, Tier.RARE);
    public static final DeferredItem<WandItem> PROMPT_WAND = wand("prompt_wand", Wand.PROMPT, Tier.COMMON);
    public static final DeferredItem<WandItem> STACK_OVERFLOW = wand("stack_overflow", Wand.STACK_OVERFLOW, Tier.LEGENDARY);
    public static final DeferredItem<WandItem> FLOATING_POINT = wand("floating_point", Wand.FLOATING_POINT, Tier.RARE);
    public static final DeferredItem<WandItem> OVERCLOCK = wand("overclock", Wand.OVERCLOCK, Tier.RARE);
    public static final DeferredItem<WandItem> CUTTING_EDGE = wand("cutting_edge", Wand.CUTTING_EDGE, Tier.LEGENDARY);
    public static final DeferredItem<WandItem> CALLBACK = wand("callback", Wand.CALLBACK, Tier.COMMON);
    public static final DeferredItem<WandItem> BUBBLE_SORT = wand("bubble_sort", Wand.BUBBLE_SORT, Tier.UNCOMMON);
    public static final DeferredItem<WandItem> EXTENDED_THINKING = wand("extended_thinking", Wand.EXTENDED_THINKING, Tier.UNCOMMON);
    public static final DeferredItem<WandItem> SPIN_LOCK = wand("spin_lock", Wand.SPIN_LOCK, Tier.RARE);
    public static final DeferredItem<WandItem> ECHO_WAND = wand("echo_wand", Wand.ECHO, Tier.UNCOMMON);
    public static final DeferredItem<WandItem> STATIC_WAND = wand("static_wand", Wand.STATIC, Tier.RARE);

    public static final DeferredHolder<EntityType<?>, EntityType<SpellBoltEntity>> BOLT_ENTITY = ENTITIES.register("spell_bolt",
            () -> EntityType.Builder.<SpellBoltEntity>of(SpellBoltEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).clientTrackingRange(6).updateInterval(1).noSave()
                    .build("spell_bolt"));

    private static DeferredItem<WandItem> wand(String id, Wand wand, Tier tier) {
        return ITEMS.register(id, () -> new WandItem(new Item.Properties().stacksTo(1).rarity(tier.rarity()), wand));
    }

    public static void init(IEventBus modBus) {
        COMPONENTS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
    }

    static void onLeave(ServerPlayer player) {
        SpellItems.freeCaster(player);
    }

    /** The pool (docs/MAGIC.md §2): the wands. For the playground. */
    public static List<ItemStack> allSpellItems() {
        List<ItemStack> out = new ArrayList<>();
        for (DeferredItem<?> wand : List.of(SPARK_WAND, PROMPT_WAND, CALLBACK, EMBER_WAND, FROST_WAND, HEAVY_LOAD, BUBBLE_SORT, EXTENDED_THINKING, DARK_MODE, FLOATING_POINT, OVERCLOCK, SPIN_LOCK, STACK_OVERFLOW, CUTTING_EDGE)) out.add(new ItemStack(wand.get()));
        return out;
    }
}
