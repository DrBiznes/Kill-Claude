package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;
import static com.killclaude.combat.melee.ZeroLatencyTuning.*;

import com.killclaude.KillClaude;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.melee.kit.Lingering;
import com.killclaude.combat.melee.kit.MeleeFxPayload;
import com.killclaude.combat.melee.kit.MeleeWeapons;
import org.jetbrains.annotations.Nullable;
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

    public static final DeferredItem<MeleeItem> TAB_AND_SHIFT = weapon("tab_shift", Tier.UNCOMMON, Chain.of(LooseHits.CUT, 1.5,
            cut(Move.CUT_RIGHT, Hit.Way.FROM_RIGHT), cut(Move.CUT_LEFT, Hit.Way.FROM_LEFT), cut(Move.CUT_RIGHT, Hit.Way.FROM_RIGHT),
            Hit.sweep(CUT_REACH, CROSS_ARC, CROSS_DAMAGE, CROSS_TICKS, Move.CUT_BOTH).way(Hit.Way.BOTH).push(0.6, 0.15).step(CROSS_STEP).hitStop(3)), new Dance());

    public static final DeferredItem<MeleeItem> LEGACY_CODE = weapon("legacy_code", Tier.RARE, Chain.of(LooseHits.SLAB, 0.6,
            slab(Move.SLAB_RIGHT, Hit.Way.FROM_RIGHT), slab(Move.SLAB_LEFT, Hit.Way.FROM_LEFT),
            Hit.sweep(SMASH_REACH, SMASH_ARC, SMASH_DAMAGE, SMASH_TICKS, Move.SLAB_RAISE).way(Hit.Way.DOWN).lands(SMASH_LANDS).push(0.7, 0.35).step(0.2).hitStop(6)
                    .hold(SMASH_HOLD, SMASH_HELD_DAMAGE, Move.SLAB_DOWN)), new Plunge());

    public static final DeferredItem<MeleeItem> GIT_PULL = weapon("git_pull", Tier.COMMON, Chain.of(LooseHits.POLE, 0.95,
            Hit.sweep(POLE_REACH, POLE_ARC, POLE_DAMAGE, POLE_TICKS, Move.POLE_RIGHT).way(Hit.Way.FROM_RIGHT).push(0.35, 0.1).hitStop(3),
            Hit.sweep(POLE_REACH, POLE_ARC, POLE_DAMAGE, POLE_TICKS, Move.POLE_LEFT).way(Hit.Way.FROM_LEFT).push(0.35, 0.1).hitStop(3),
            Hit.sweep(POLE_REACH, ROUND_ARC, ROUND_DAMAGE, ROUND_TICKS, Move.POLE_ROUND).push(0.7, 0.2).hitStop(3)), new Hook());

    public static final DeferredItem<MeleeItem> BAN_HAMMER = weapon("ban_hammer", Tier.RARE, Chain.of(LooseHits.HAMMER, 0.65,
            Hit.sweep(HAMMER_REACH, HAMMER_ARC, HAMMER_DAMAGE, HAMMER_TICKS, Move.SLAB_RIGHT).lands(HAMMER_LANDS).push(1.3, 0.3).hitStop(5),
            Hit.sweep(POUND_REACH, POUND_ARC, POUND_DAMAGE, POUND_TICKS, Move.SLAB_RAISE).way(Hit.Way.DOWN).lands(POUND_LANDS).push(0.5, 0.6).hitStop(6).landing(Move.SLAB_DOWN)), new Ban());

    public static final DeferredItem<MeleeItem> ZERO_LATENCY = weapon("zero_latency", Tier.LEGENDARY, Chain.of(LooseHits.CUT, 1.6,
            Hit.sweep(KATANA_REACH, KATANA_ARC, KATANA_DAMAGE, KATANA_TICKS, Move.DRAW_RIGHT).way(Hit.Way.FROM_RIGHT).push(0.2, 0.05).step(KATANA_STEP),
            Hit.sweep(KATANA_REACH, KATANA_ARC, KATANA_DAMAGE, KATANA_TICKS, Move.DRAW_LEFT).way(Hit.Way.FROM_LEFT).push(0.2, 0.05).step(KATANA_STEP),
            Hit.sweep(KATANA_REACH, KATANA_LAST_ARC, KATANA_LAST_DAMAGE, KATANA_LAST_TICKS, Move.DRAW_DOWN).way(Hit.Way.BOTH).push(0.5, 0.2).step(0.35).hitStop(3)), new Quickdraw());

    public static final DeferredItem<MeleeItem> SINGULARITY = weapon("singularity", Tier.LEGENDARY, Chain.of(LooseHits.SLAB, 0.5,
            Hit.sweep(HEAVY_REACH, HEAVY_ARC, HEAVY_DAMAGE, HEAVY_TICKS, Move.SLAB_RIGHT).way(Hit.Way.FROM_RIGHT).lands(HEAVY_LANDS).push(1, 0.25).hitStop(5),
            Hit.sweep(HEAVY_REACH, HEAVY_ARC, HEAVY_DAMAGE, HEAVY_TICKS, Move.SLAB_LEFT).way(Hit.Way.FROM_LEFT).lands(HEAVY_LANDS).push(1, 0.25).hitStop(5),
            Hit.sweep(CRUSH_REACH, CRUSH_ARC, CRUSH_DAMAGE, CRUSH_TICKS, Move.SLAB_RAISE).way(Hit.Way.DOWN).lands(CRUSH_LANDS).push(0.7, 0.4).step(0.2).hitStop(6).landing(Move.SLAB_DOWN)), new Collapse());

    public static final DeferredItem<MeleeItem> HARD_FORK = weapon("hard_fork", Tier.LEGENDARY, Chain.of(LooseHits.THRUST, 1.1,
            tine(), tine(),
            Hit.thrust(LONG_TINE_REACH, TINE_WIDTH, LONG_TINE_DAMAGE, LONG_TINE_TICKS, Move.LONG_THRUST).push(0.9, 0.2).step(0.25).hitStop(4)), new Fork());

    public static final DeferredItem<MeleeItem> BACKSLASH = weapon("backslash", Tier.COMMON, Chain.of(LooseHits.CUT, 1.45,
            Hit.sweep(SABRE_REACH, SABRE_ARC, SABRE_DAMAGE, SABRE_TICKS, Move.DRAW_RIGHT).way(Hit.Way.FROM_RIGHT).push(0.2, 0.05).step(0.2),
            Hit.sweep(SABRE_REACH, SABRE_ARC, SABRE_DAMAGE, SABRE_TICKS, Move.DRAW_LEFT).way(Hit.Way.FROM_LEFT).push(0.2, 0.05).step(0.2),
            Hit.sweep(SABRE_REACH, SABRE_ARC, SABRE_LAST_DAMAGE, SABRE_LAST_TICKS, Move.DRAW_DOWN).way(Hit.Way.BOTH).push(0.5, 0.15).step(0.3).hitStop(3)), new Backstep());

    public static final DeferredItem<MeleeItem> BRUTE_FORCE = weapon("brute_force", Tier.COMMON, Chain.of(LooseHits.HAMMER, 0.75,
            Hit.sweep(CLUB_REACH, CLUB_ARC, CLUB_DAMAGE, CLUB_TICKS, Move.SLAB_RIGHT).lands(CLUB_LANDS).push(0.9, 0.2).hitStop(4),
            Hit.sweep(CLUB_REACH, CLUB_DOWN_ARC, CLUB_DOWN_DAMAGE, CLUB_DOWN_TICKS, Move.SLAB_RAISE).way(Hit.Way.DOWN).lands(CLUB_DOWN_LANDS).push(0.5, 0.5).hitStop(5).landing(Move.SLAB_DOWN)), new Charge());

    public static final DeferredItem<MeleeItem> CRON_JOB = weapon("cron_job", Tier.RARE, Chain.of(LooseHits.POLE, 0.9,
            Hit.sweep(SCYTHE_REACH, SCYTHE_ARC, SCYTHE_DAMAGE, SCYTHE_TICKS, Move.POLE_RIGHT).way(Hit.Way.FROM_RIGHT).push(0.35, 0.1).hitStop(3),
            Hit.sweep(SCYTHE_REACH, SCYTHE_ARC, SCYTHE_DAMAGE, SCYTHE_TICKS, Move.POLE_LEFT).way(Hit.Way.FROM_LEFT).push(0.35, 0.1).hitStop(3),
            Hit.sweep(SCYTHE_REACH, ROUND_ARC, SCYTHE_ROUND_DAMAGE, SCYTHE_ROUND_TICKS, Move.POLE_ROUND).push(0.7, 0.2).hitStop(3)), new Schedule());

    public static final DeferredItem<MeleeItem> PING = weapon("ping", Tier.UNCOMMON, Chain.of(LooseHits.THRUST, 1.7,
            rapier(), rapier(), rapier(),
            Hit.thrust(RAPIER_LONG_REACH, RAPIER_WIDTH, RAPIER_LONG_DAMAGE, RAPIER_LONG_TICKS, Move.LONG_THRUST).push(0.6, 0.1).step(0.3).hitStop(3)), new Echo());

    public static final DeferredItem<MeleeItem> FORCE_QUIT = weapon("force_quit", Tier.UNCOMMON, Chain.of(LooseHits.HAMMER, 0.7,
            Hit.sweep(AXE_REACH, AXE_ARC, AXE_DAMAGE, AXE_TICKS, Move.SLAB_RIGHT).way(Hit.Way.FROM_RIGHT).lands(AXE_LANDS).push(0.9, 0.2).hitStop(5),
            Hit.sweep(AXE_REACH, AXE_ARC, AXE_DAMAGE, AXE_TICKS, Move.SLAB_LEFT).way(Hit.Way.FROM_LEFT).lands(AXE_LANDS).push(0.9, 0.2).hitStop(5),
            Hit.sweep(AXE_REACH, AXE_DOWN_ARC, AXE_DOWN_DAMAGE, AXE_DOWN_TICKS, Move.SLAB_RAISE).way(Hit.Way.DOWN).lands(AXE_DOWN_LANDS).push(0.5, 0.5).hitStop(6).landing(Move.SLAB_DOWN)), new Quit());

    public static final DeferredItem<MeleeItem> DAISY_CHAIN = weapon("daisy_chain", Tier.RARE, Chain.of(LooseHits.POLE, 1.25,
            Hit.sweep(LINK_REACH, LINK_ARC, LINK_DAMAGE, LINK_TICKS, Move.POLE_RIGHT).way(Hit.Way.FROM_RIGHT).push(0.3, 0.1).hitStop(3),
            Hit.sweep(LINK_REACH, LINK_ARC, LINK_DAMAGE, LINK_TICKS, Move.POLE_LEFT).way(Hit.Way.FROM_LEFT).push(0.3, 0.1).hitStop(3),
            Hit.sweep(LINK_REACH, LINK_LAST_ARC, LINK_LAST_DAMAGE, LINK_LAST_TICKS, Move.POLE_ROUND).way(Hit.Way.BOTH).push(0.6, 0.2).hitStop(4)), new Lash());

    /** Those above, then those with files of their own ({@code weapons}, {@link com.killclaude.combat.melee.kit.MeleeWeapon}). */
    public static final List<DeferredItem<MeleeItem>> ALL = java.util.stream.Stream.concat(
            java.util.stream.Stream.of(POINTER, TAB_AND_SHIFT, LEGACY_CODE, GIT_PULL, BAN_HAMMER, ZERO_LATENCY, SINGULARITY, HARD_FORK,
                    BACKSLASH, BRUTE_FORCE, CRON_JOB, PING, FORCE_QUIT, DAISY_CHAIN),
            MeleeWeapons.all().stream().map(w -> weapon(w.id(), w.tier(), w.chain(), w.special()))).toList();

    /** The one of this id, or null. */
    public static @Nullable DeferredItem<MeleeItem> byId(String id) {
        for (DeferredItem<MeleeItem> item : ALL) if (item.getId().getPath().equals(id)) return item;
        return null;
    }

    private static Hit rapier() {
        return Hit.thrust(RAPIER_REACH, RAPIER_WIDTH, RAPIER_DAMAGE, RAPIER_TICKS, Move.THRUST).push(0.2, 0.05);
    }

    private static Hit tine() {
        return Hit.thrust(TINE_REACH, TINE_WIDTH, TINE_DAMAGE, TINE_TICKS, Move.THRUST).push(0.35, 0.05).hitStop(3);
    }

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
        Lingering.init();
        com.killclaude.combat.melee.kit.Guard.init();
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").optional().playToClient(MeleeFxPayload.TYPE, MeleeFxPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> MeleeFxPayload.onClient.accept(payload))));
        Stasis.init(modBus);
        ZeroLatencyPayload.init(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(MeleePayload.TYPE, MeleePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> MeleePayload.onClient.accept(payload))));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) MeleeItem.forget(player);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> MeleeItem.clear());
    }
}
