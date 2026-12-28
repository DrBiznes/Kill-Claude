package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.KillClaude;
import com.killclaude.combat.LooseHits;
import com.killclaude.items.Tier;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Every melee weapon with a chain. */
public final class MeleeModule {
    private MeleeModule() {}

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    public static final DeferredItem<MeleeItem> POINTER = weapon("pointer", Tier.COMMON, Chain.of(LooseHits.THRUST, 1.35,
            thrust(), thrust(), thrust(),
            Hit.thrust(LONG_THRUST_REACH, THRUST_WIDTH, LONG_THRUST_DAMAGE, LONG_THRUST_TICKS, Move.LONG_THRUST).push(0.8, 0.15).step(0.25).hitStop(3)), new Skewer());

    public static final DeferredItem<MeleeItem> TAB_AND_SHIFT = weapon("tab_and_shift", Tier.UNCOMMON, Chain.of(LooseHits.CUT, 1.5,
            cut(Move.CUT_RIGHT, Hit.Way.FROM_RIGHT), cut(Move.CUT_LEFT, Hit.Way.FROM_LEFT), cut(Move.CUT_RIGHT, Hit.Way.FROM_RIGHT),
            Hit.sweep(CUT_REACH, CROSS_ARC, CROSS_DAMAGE, CROSS_TICKS, Move.CUT_BOTH).way(Hit.Way.BOTH).push(0.6, 0.15).step(CROSS_STEP).hitStop(3)), new Dance());

    public static final DeferredItem<MeleeItem> LEGACY_CODE = weapon("legacy_code", Tier.RARE, Chain.of(LooseHits.SLAB, 0.6,
            slab(Move.SLAB_RIGHT, Hit.Way.FROM_RIGHT), slab(Move.SLAB_LEFT, Hit.Way.FROM_LEFT),
            Hit.sweep(SMASH_REACH, SMASH_ARC, SMASH_DAMAGE, SMASH_TICKS, Move.SLAB_RAISE).way(Hit.Way.DOWN).lands(SMASH_LANDS).push(0.7, 0.35).step(0.2).hitStop(6)
                    .hold(SMASH_HOLD, SMASH_HELD_DAMAGE, Move.SLAB_DOWN)), new Plunge());

    public static final List<DeferredItem<MeleeItem>> ALL = List.of(POINTER, TAB_AND_SHIFT, LEGACY_CODE);

    private static Hit thrust() {
        return Hit.thrust(THRUST_REACH, THRUST_WIDTH, THRUST_DAMAGE, THRUST_TICKS, Move.THRUST).push(0.3, 0.05);
    }

    private static Hit cut(Move move, Hit.Way way) {
        return Hit.sweep(CUT_REACH, CUT_ARC, CUT_DAMAGE, CUT_TICKS, move).way(way).push(0.2, 0.05).step(CUT_STEP);
    }

    private static Hit slab(Move move, Hit.Way way) {
        return Hit.sweep(SLAB_REACH, SLAB_ARC, SLAB_DAMAGE, SLAB_TICKS, move).way(way).lands(SLAB_LANDS).push(1, 0.25).hitStop(5);
    }

    private static DeferredItem<MeleeItem> weapon(String id, Tier tier, Chain chain, Special special) {
        return ITEMS.register(id, () -> new MeleeItem(new Item.Properties().stacksTo(1).rarity(tier.rarity()), chain, special));
    }

    public static void init(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(MeleePayload.TYPE, MeleePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> MeleePayload.onClient.accept(payload))));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) MeleeItem.forget(player);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> MeleeItem.clear());
    }
}
