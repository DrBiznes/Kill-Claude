package com.killclaude.combat.gun.own;

import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.OwnModifiers;
import com.killclaude.combat.gun.own.beamsearch.BeamSearch;
import com.killclaude.combat.gun.own.breakingchange.BreakingChange;
import com.killclaude.combat.gun.own.coldcache.ColdCache;
import com.killclaude.combat.gun.own.ducklauncher.DuckLauncher;
import com.killclaude.combat.gun.own.edgecase.EdgeCase;
import com.killclaude.combat.gun.own.flamewar.FlameWar;
import com.killclaude.combat.gun.own.fullstop.FullStop;
import com.killclaude.combat.gun.own.garbagecollector.GarbageCollector;
import com.killclaude.combat.gun.own.helloworld.HelloWorld;
import com.killclaude.combat.gun.own.kernelpanic.KernelPanic;
import com.killclaude.combat.gun.own.longcontext.LongContext;
import com.killclaude.combat.gun.own.notfound.NotFound;
import com.killclaude.combat.gun.own.packetstorm.PacketStorm;
import com.killclaude.combat.gun.own.popupblocker.PopupBlocker;
import com.killclaude.combat.gun.own.shipit.ShipIt;
import com.killclaude.combat.gun.own.spraypray.SprayPray;
import com.killclaude.combat.gun.own.tokenstream.TokenStream;
import com.killclaude.combat.gun.own.uplink.Uplink;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/** Every gun of our own, one line each. The item, the build, the modifier, the hooks and the director's sentence all follow from it; {@code client/OwnGunClients} is its twin for the looks. */
public final class OwnGuns {
    private OwnGuns() {}

    public static final List<OwnGun> ALL = List.of(
            // Common
            TokenStream.GUN,
            DuckLauncher.GUN,
            HelloWorld.GUN,
            // Uncommon
            PopupBlocker.GUN,
            ColdCache.GUN,
            SprayPray.GUN,
            // Rare
            KernelPanic.GUN,
            BeamSearch.GUN,
            FullStop.GUN,
            BreakingChange.GUN,
            GarbageCollector.GUN,
            FlameWar.GUN,
            PacketStorm.GUN,
            // Legendary
            EdgeCase.GUN,
            LongContext.GUN,
            NotFound.GUN,
            ShipIt.GUN,
            Uplink.GUN);

    private static final Map<String, OwnGun> BY_ID = new LinkedHashMap<>();
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    static {
        for (OwnGun gun : ALL) {
            BY_ID.put(gun.id(), gun);
            ITEMS.registerItem(gun.id(), properties -> new OwnGunItem(properties, gun));
            OwnModifiers.register(gun.modifier(), gun::shape, gun.numbers());
        }
    }

    public static void init(IEventBus modBus, IEventBus gameBus) {
        ITEMS.register(modBus);
        Charge.init(modBus);
        GunFx.init(modBus);
        for (OwnGun gun : ALL) gun.init(gameBus);
        gameBus.addListener(GunLadder::onCompose);
        Combat.api().registerTrigger(TriggerType.ON_HIT, ctx -> pass(ctx, false));
        Combat.api().registerTrigger(TriggerType.ON_KILL, ctx -> pass(ctx, true));
    }

    public static @Nullable OwnGun get(@Nullable String id) {
        return id == null ? null : BY_ID.get(id);
    }

    /** The gun this stack is, or null. A build that only borrows one of our models, as Stream of Consciousness does, is not that gun. */
    public static @Nullable OwnGun of(@Nullable ItemStack stack) {
        return stack == null ? null : get(GunBuilds.buildId(stack));
    }

    private static void pass(TriggerContext ctx, boolean kill) {
        if (ctx.damage() == null || !(ctx.owner() instanceof ServerPlayer shooter)) return;
        OwnGun gun = of(ctx.damage().weapon);
        LivingEntity target = ctx.damage().target;
        if (gun == null) return;
        if (kill) gun.onKill(shooter, target, ctx.damage());
        else gun.onHit(shooter, target, ctx.damage());
    }
}
