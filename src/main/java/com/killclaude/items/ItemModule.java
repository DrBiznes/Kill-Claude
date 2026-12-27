package com.killclaude.items;

import com.killclaude.KillClaude;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.items.tool.HookEntity;
import com.killclaude.items.tool.HookshotItem;
import com.killclaude.items.tool.ToolServer;
import com.killclaude.items.worn.Worn;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Items that are not weapons or spells (docs/m2b/items.md): registries and wiring. Init after the combat core. */
public final class ItemModule {
    private ItemModule() {}

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, KillClaude.MODID);

    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, KillClaude.MODID);

    /** Synced, for the count on its icon and its card. */
    static final DeferredHolder<DataComponentType<?>, DataComponentType<Hotfix.State>> HOTFIX_STATE = COMPONENTS.registerComponentType("hotfix",
            b -> b.persistent(Hotfix.State.CODEC).networkSynchronized(Hotfix.State.STREAM_CODEC));

    public static final DeferredItem<HookshotItem> HOOKSHOT = ITEMS.register("hookshot",
            () -> new HookshotItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<HotfixItem> HOTFIX = ITEMS.register("hotfix", () -> new HotfixItem(new Item.Properties()));
    /** A charge for the Hotfix, and its next version. Both are used up as they arrive ({@link Hotfix#takeIn}). */
    public static final DeferredItem<DescribedItem> PATCH = ITEMS.register("patch",
            () -> new DescribedItem(new Item.Properties().stacksTo(ItemTuning.SUPPLY_STACK)));
    public static final DeferredItem<DescribedItem> UPDATE = ITEMS.register("update",
            () -> new DescribedItem(new Item.Properties().stacksTo(ItemTuning.SUPPLY_STACK)));
    public static final DeferredItem<HeartContainerItem> HEART_CONTAINER = ITEMS.register("heart_container",
            () -> new HeartContainerItem(new Item.Properties().stacksTo(8)));
    public static final DeferredItem<DescribedItem> HEART_PIECE = ITEMS.register("heart_piece",
            () -> new DescribedItem(new Item.Properties().stacksTo(ItemTuning.PIECES_PER_CONTAINER)));
    public static final DeferredItem<DescribedItem> TOKEN_COIN = ITEMS.register("token_coin", () -> new DescribedItem(new Item.Properties()));

    private static final Map<Passive, DeferredItem<PassiveItem>> PASSIVES = new EnumMap<>(Passive.class);

    static {
        for (Passive passive : Passive.values()) PASSIVES.put(passive, ITEMS.register(passive.id, () -> new PassiveItem(passive)));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<HookEntity>> HOOK_ENTITY = ENTITIES.register("hook",
            () -> EntityType.Builder.<HookEntity>of(HookEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).clientTrackingRange(8).updateInterval(1).noSave().noSummon().build("hook"));

    /** Heart containers used this run. */
    static final Supplier<AttachmentType<Integer>> HEARTS = ATTACHMENTS.register("run_hearts",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());
    static final Supplier<AttachmentType<Integer>> TOKENS = ATTACHMENTS.register("run_tokens",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());

    public static Item item(Passive passive) {
        return PASSIVES.get(passive).get();
    }

    /** One of each passive ({@code accessories} false) or each accessory. */
    public static List<ItemStack> passives(boolean accessories) {
        List<ItemStack> out = new ArrayList<>();
        for (Passive passive : Passive.values()) if (passive.accessory == accessories) out.add(new ItemStack(item(passive)));
        return out;
    }

    public static void init(IEventBus modBus) {
        COMPONENTS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        Worn.register(ATTACHMENTS);
        Ensemble.register(ATTACHMENTS);
        ATTACHMENTS.register(modBus);
        modBus.addListener(ItemModule::registerPayloads);
        modBus.addListener(ItemModule::addToCreativeTab);
        modBus.addListener(ItemTiers::vanilla);
        ItemLoot.register();
        PassiveTriggers.register();
        Hotfix.register(NeoForge.EVENT_BUS);
        com.killclaude.combat.loot.RerollShrine.setWallet(Tokens::spend);
        ToolServer.register(NeoForge.EVENT_BUS);

        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) ItemServer.tick(player);
        });
        // Hearts and Tokens are saved with the player; the rest is rebuilt from the inventory on login.
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) ItemServer.forget(player);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            ItemServer.clear();
            PassiveTriggers.clear();
            ToolServer.clear();
        });
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TokensPayload.TYPE, TokensPayload.STREAM_CODEC,
                (payload, context) -> TokensPayload.onReceive.accept(payload.amount()));
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.COMBAT) return;
        // The arsenal module already lists the ActionItems.
        ITEMS.getEntries().stream().map(DeferredHolder::get).filter(item -> !(item instanceof ActionItem)).forEach(event::accept);
    }
}
