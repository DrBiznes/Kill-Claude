package com.killclaude.combat.summon;

import com.killclaude.KillClaude;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.Tier;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/**
 * The summoner line (COMBAT §2.3b): items, the companion wolf, each player's live companions (capped)
 * and whip tags. All state is transient and server-thread only.
 */
public final class SummonModule {
    private SummonModule() {}

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredItem<WolfWhistleItem> WOLF_WHISTLE = ITEMS.register("wolf_whistle",
            () -> new WolfWhistleItem(new Item.Properties().stacksTo(1).rarity(Tier.UNCOMMON.rarity())));
    public static final DeferredItem<WhipItem> TAGGING_WHIP = ITEMS.register("tagging_whip",
            () -> new WhipItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<EntityType<?>, EntityType<CompanionWolf>> COMPANION_WOLF = ENTITIES.register("companion_wolf",
            () -> EntityType.Builder.<CompanionWolf>of(CompanionWolf::new, MobCategory.MISC)
                    .sized(0.6f, 0.85f).eyeHeight(0.68f).clientTrackingRange(10).noSave().noSummon()
                    .build("companion_wolf"));

    /** Live companions per player, oldest first. */
    private static final Map<UUID, Deque<CompanionWolf>> LIVE = new HashMap<>();

    private record Tag(LivingEntity target, long until) {}

    private static final Map<UUID, Tag> TAGS = new HashMap<>();

    public static void init(IEventBus modBus) {
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> e.put(COMPANION_WOLF.get(), Wolf.createAttributes().build()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> tick(e.getServer().overworld().getGameTime()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            LIVE.clear();
            TAGS.clear();
        });
    }

    /** Adds a companion; at the cap the oldest is dismissed first. */
    static CompanionWolf summonWolf(ServerPlayer owner) {
        Deque<CompanionWolf> live = live(owner);
        while (live.size() >= SummonTuning.CAP) dismiss(live.peekFirst(), true);
        CompanionWolf wolf = CompanionWolf.summon(owner);
        live(owner).addLast(wolf);
        ServerLevel level = owner.serverLevel();
        KitFx.particles(level, KitFx.TEAL_BIG, wolf.position().add(0, 0.5, 0), 16, 0.35, 0.05);
        KitFx.sound(level, wolf.position(), SoundEvents.WOLF_HOWL, 0.6f, 1.3f);
        return wolf;
    }

    /** Removes a companion (with a teal puff when {@code fx}). Safe to call on a removed one. */
    static void dismiss(@Nullable CompanionWolf wolf, boolean fx) {
        if (wolf == null) return;
        if (wolf.ownerId() != null) {
            Deque<CompanionWolf> live = LIVE.get(wolf.ownerId());
            if (live != null) live.remove(wolf);
        }
        if (fx && !wolf.isRemoved() && wolf.level() instanceof ServerLevel level) {
            KitFx.particles(level, KitFx.TEAL, wolf.position().add(0, 0.5, 0), 10, 0.3, 0.04);
        }
        wolf.discard();
    }

    /** The player's live companions, oldest first (dead or removed ones pruned). */
    public static Deque<CompanionWolf> live(ServerPlayer owner) {
        Deque<CompanionWolf> live = LIVE.computeIfAbsent(owner.getUUID(), id -> new ArrayDeque<>());
        live.removeIf(w -> w.isRemoved() || !w.isAlive());
        return live;
    }

    // --- whip tags ----------------------------------------------------------------------------------

    static void tag(ServerPlayer owner, LivingEntity target) {
        TAGS.put(owner.getUUID(), new Tag(target, owner.serverLevel().getGameTime() + SummonTuning.TAG_TICKS));
    }

    /** The enemy this player's whip has tagged, if it's still tagged and alive. */
    public static @Nullable LivingEntity tagged(ServerPlayer owner) {
        Tag tag = TAGS.get(owner.getUUID());
        if (tag == null) return null;
        if (owner.serverLevel().getGameTime() > tag.until()) {
            TAGS.remove(owner.getUUID());
            return null;
        }
        LivingEntity e = tag.target();
        return e.isAlive() && !e.isRemoved() && e.level() == owner.level() ? e : null;
    }

    public static boolean isTagged(ServerPlayer owner, LivingEntity target) {
        return tagged(owner) == target;
    }

    /** A teal mote over every tagged enemy, so you can see what your companions are after. */
    private static void tick(long gameTime) {
        if (TAGS.isEmpty()) return;
        TAGS.values().removeIf(t -> gameTime > t.until() || !t.target().isAlive() || t.target().isRemoved());
        if (gameTime % 5 != 0) return;
        for (Tag t : TAGS.values()) {
            LivingEntity e = t.target();
            if (e.level() instanceof ServerLevel level) {
                level.sendParticles(KitFx.TEAL_BIG, e.getX(), e.getY() + e.getBbHeight() + 0.4, e.getZ(), 2, 0.1, 0.05, 0.1, 0);
            }
        }
    }

    /** For the playground's loot console. */
    public static List<ItemStack> summonerItems() {
        return List.of(new ItemStack(WOLF_WHISTLE.get()), new ItemStack(TAGGING_WHIP.get()));
    }
}
