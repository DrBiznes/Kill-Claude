package com.killclaude.combat.spell;

import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.spell.SpellItems.Book;
import com.killclaude.combat.spell.SpellItems.Scroll;
import com.killclaude.combat.spell.SpellItems.ScrollItem;
import com.killclaude.combat.spell.SpellItems.SpellbookItem;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Spell items (COMBAT §2.4, docs/MAGIC.md): registries and the room-clear refill. */
public final class SpellModule {
    private SpellModule() {}

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, KillClaude.MODID);

    /** Spellbook charges left. Synced for the item bar. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGES =
            COMPONENTS.registerComponentType("charges", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** On a wand while its big spell comes back. Synced for the item bar. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SpellItems.Recharge>> RECHARGE =
            COMPONENTS.registerComponentType("recharge", b -> b.persistent(SpellItems.Recharge.CODEC).networkSynchronized(SpellItems.Recharge.STREAM_CODEC));

    public static final DeferredItem<WandItem> SPARK_WAND = wand("spark_wand", Wand.SPARK, Rarity.COMMON);
    public static final DeferredItem<WandItem> EMBER_WAND = wand("ember_wand", Wand.EMBER, Rarity.UNCOMMON);
    public static final DeferredItem<WandItem> FROST_WAND = wand("frost_wand", Wand.FROST, Rarity.UNCOMMON);
    public static final DeferredItem<WandItem> ECHO_WAND = wand("echo_wand", Wand.ECHO, Rarity.UNCOMMON);
    public static final DeferredItem<WandItem> STATIC_WAND = wand("static_wand", Wand.STATIC, Rarity.RARE);

    public static final DeferredItem<SpellbookItem> BOOK_OF_COLD_STORAGE =
            book("book_of_cold_storage", Book.COLD_STORAGE, SpellTuning.COLD_STORAGE_CHARGES, Rarity.RARE);
    public static final DeferredItem<SpellbookItem> BOOK_OF_FORK_BOMB =
            book("book_of_fork_bomb", Book.FORK_BOMB, SpellTuning.FORK_BOMB_CHARGES, Rarity.UNCOMMON);
    public static final DeferredItem<SpellbookItem> BOOK_OF_FIREWALL =
            book("book_of_firewall", Book.FIREWALL, SpellTuning.FIREWALL_CHARGES, Rarity.UNCOMMON);

    public static final DeferredItem<SpellbookItem> BOOK_OF_GARBAGE_COLLECTION =
            book("book_of_garbage_collection", Book.GARBAGE_COLLECTION, SpellTuning.HOLE_CHARGES, Rarity.RARE);
    public static final DeferredItem<SpellbookItem> BOOK_OF_FULL_ATTENTION =
            book("book_of_full_attention", Book.FULL_ATTENTION, SpellTuning.BEAM_CHARGES, Rarity.EPIC);

    public static final DeferredItem<ScrollItem> SCROLL_OF_INTERRUPT = scroll("scroll_of_interrupt", Scroll.INTERRUPT, Rarity.UNCOMMON);
    public static final DeferredItem<ScrollItem> SCROLL_OF_PULSE = scroll("scroll_of_pulse", Scroll.PULSE, Rarity.COMMON);
    public static final DeferredItem<ScrollItem> SCROLL_OF_BLINK = scroll("scroll_of_blink", Scroll.BLINK, Rarity.UNCOMMON);
    public static final DeferredItem<ScrollItem> SCROLL_OF_SNAPSHOT = scroll("scroll_of_snapshot", Scroll.SNAPSHOT, Rarity.RARE);

    public static final DeferredHolder<EntityType<?>, EntityType<SpellBoltEntity>> BOLT_ENTITY = ENTITIES.register("spell_bolt",
            () -> EntityType.Builder.<SpellBoltEntity>of(SpellBoltEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).clientTrackingRange(6).updateInterval(1).noSave()
                    .build("spell_bolt"));

    private static DeferredItem<WandItem> wand(String id, Wand wand, Rarity rarity) {
        return ITEMS.register(id, () -> new WandItem(new Item.Properties().stacksTo(1).rarity(rarity), wand));
    }

    private static DeferredItem<SpellbookItem> book(String id, Book book, int charges, Rarity rarity) {
        return ITEMS.register(id, () -> new SpellbookItem(new Item.Properties().stacksTo(1).rarity(rarity), book, charges));
    }

    private static DeferredItem<ScrollItem> scroll(String id, Scroll scroll, Rarity rarity) {
        return ITEMS.register(id, () -> new ScrollItem(new Item.Properties().stacksTo(SpellTuning.SCROLL_STACK).rarity(rarity), scroll));
    }

    public static void init(IEventBus modBus) {
        COMPONENTS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
    }

    /** Call once the combat API is installed (after CombatModule.init). */
    public static void registerTriggers() {
        Combat.api().registerTrigger(TriggerType.ON_ROOM_CLEAR, ctx -> {
            if (ctx.owner() instanceof Player p) refillBooks(p);
        });
    }

    /** Every spellbook in the inventory back to full. Room clear, and the playground's refill button. */
    public static int refillBooks(Player player) {
        int n = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof SpellbookItem book && SpellbookItem.charges(stack) < book.maxCharges()) {
                stack.set(CHARGES.get(), book.maxCharges());
                n++;
            }
        }
        return n;
    }

    static void onLeave(ServerPlayer player) {
        SpellItems.freeCaster(player);
    }

    /** The pool (docs/MAGIC.md §2): three wands, two books and a few of each scroll. For the playground. */
    public static List<ItemStack> allSpellItems() {
        List<ItemStack> out = new ArrayList<>();
        for (DeferredItem<?> wand : List.of(SPARK_WAND, EMBER_WAND, FROST_WAND)) out.add(new ItemStack(wand.get()));
        for (DeferredItem<?> book : List.of(BOOK_OF_GARBAGE_COLLECTION, BOOK_OF_FULL_ATTENTION)) out.add(new ItemStack(book.get()));
        out.add(new ItemStack(SCROLL_OF_INTERRUPT.get(), 4));
        out.add(new ItemStack(SCROLL_OF_PULSE.get(), 4));
        out.add(new ItemStack(SCROLL_OF_BLINK.get(), 8));
        return out;
    }
}
