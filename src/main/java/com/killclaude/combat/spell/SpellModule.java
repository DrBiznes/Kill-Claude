package com.killclaude.combat.spell;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.spell.ScrollItem.Scroll;
import com.killclaude.combat.spell.staff.Staffs;
import com.killclaude.combat.spell.tome.Tomes;
import com.killclaude.combat.spell.wand.Wands;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/** Magic (COMBAT §2.4, docs/MAGIC.md): the registries, and the list every spell is on. */
public final class SpellModule {
    private SpellModule() {}

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, KillClaude.MODID);

    /** What spellbooks had before they were tomes. Nothing reads it; it stays so that a saved book still loads. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGES =
            COMPONENTS.registerComponentType("charges", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** On a magic weapon while its big spell comes back. Synced for the item bar. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SpellItem.Recharge>> RECHARGE =
            COMPONENTS.registerComponentType("recharge", b -> b.persistent(SpellItem.Recharge.CODEC).networkSynchronized(SpellItem.Recharge.STREAM_CODEC));

    private static final Map<Spell, DeferredItem<SpellItem>> SPELLS = new LinkedHashMap<>();
    private static @Nullable Map<String, BoltType> bolts;

    public static final DeferredItem<ScrollItem> SCROLL_OF_INTERRUPT = scroll("scroll_of_interrupt", Scroll.INTERRUPT);
    public static final DeferredItem<ScrollItem> SCROLL_OF_UNDO = scroll("scroll_of_undo", Scroll.UNDO);
    public static final DeferredItem<ScrollItem> SCROLL_OF_FIREWALL = scroll("scroll_of_firewall", Scroll.FIREWALL);
    public static final DeferredItem<ScrollItem> SCROLL_OF_METEOR_SHOWER = scroll("scroll_of_meteor_shower", Scroll.METEOR_SHOWER);

    public static final DeferredHolder<EntityType<?>, EntityType<SpellBoltEntity>> BOLT_ENTITY = ENTITIES.register("spell_bolt",
            () -> EntityType.Builder.<SpellBoltEntity>of(SpellBoltEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).clientTrackingRange(6).updateInterval(1).noSave()
                    .build("spell_bolt"));

    static {
        // It was the Prompt Wand: one in a saved run or chest turns into this.
        ITEMS.addAlias(KcIds.id("prompt_wand"), KcIds.id("hop_count"));
        // Retired: the scroll casts the same wall.
        ITEMS.addAlias(KcIds.id("book_of_firewall"), KcIds.id("scroll_of_firewall"));
    }

    /** One spell's item. Only the style lists call it: {@code wand/Wands}, {@code staff/Staffs}, {@code tome/Tomes}. */
    public static DeferredItem<SpellItem> register(Spell spell) {
        DeferredItem<SpellItem> item = ITEMS.register(spell.id, () -> {
            Item.Properties properties = new Item.Properties().stacksTo(1).rarity(spell.tier.rarity());
            if (spell instanceof WandSpell wand) return new WandItem(properties, wand);
            if (spell instanceof StaffSpell staff) return new StaffItem(properties, staff);
            return new TomeItem(properties, (TomeSpell) spell);
        });
        SPELLS.put(spell, item);
        return item;
    }

    /** Every spell, wands then staffs then tomes, the benched ones included. */
    public static List<Spell> spells() {
        return List.copyOf(SPELLS.keySet());
    }

    /** Those that drop. */
    public static List<Spell> pool() {
        return SPELLS.keySet().stream().filter(Spell::pooled).toList();
    }

    public static SpellItem item(Spell spell) {
        return SPELLS.get(spell).get();
    }

    /** The behaviour of a bolt, by its id. */
    public static @Nullable BoltType bolt(String id) {
        if (bolts == null) {
            Map<String, BoltType> all = new HashMap<>();
            for (Spell spell : SPELLS.keySet()) {
                for (BoltType type : spell.bolts()) {
                    if (all.put(type.id, type) != null) throw new IllegalStateException("Two bolts called " + type.id);
                }
            }
            bolts = all;
        }
        return bolts.get(id);
    }

    private static DeferredItem<ScrollItem> scroll(String id, Scroll scroll) {
        return ITEMS.register(id, () -> new ScrollItem(new Item.Properties().stacksTo(SpellTuning.SCROLL_STACK), scroll));
    }

    public static void init(IEventBus modBus) {
        Rewind.init();
        Wands.init();
        Staffs.init();
        Tomes.init();
        COMPONENTS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
    }

    /** Every big spell in the inventory ready now: the playground's and the test arena's refill. */
    public static int recharge(Player player) {
        int n = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof SpellItem && stack.remove(RECHARGE.get()) != null) n++;
        }
        return n;
    }

    static void onLeave(ServerPlayer player) {
        Magic.freeCaster(player);
    }

    /** The pool (docs/MAGIC.md §2): every magic weapon that drops, and the scrolls. For the playground. */
    public static List<ItemStack> allSpellItems() {
        List<ItemStack> out = new ArrayList<>();
        for (Spell spell : pool()) out.add(new ItemStack(item(spell)));
        for (DeferredItem<?> scroll : List.of(SCROLL_OF_INTERRUPT, SCROLL_OF_UNDO, SCROLL_OF_FIREWALL, SCROLL_OF_METEOR_SHOWER)) out.add(new ItemStack(scroll.get(), 4));
        return out;
    }
}
