package com.killclaude.combat.gun.own.client;

import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.beamsearch.client.BeamSearchClient;
import com.killclaude.combat.gun.own.breakingchange.client.BreakingChangeClient;
import com.killclaude.combat.gun.own.coldcache.client.ColdCacheClient;
import com.killclaude.combat.gun.own.ducklauncher.client.DuckLauncherClient;
import com.killclaude.combat.gun.own.edgecase.client.EdgeCaseClient;
import com.killclaude.combat.gun.own.flamewar.client.FlameWarClient;
import com.killclaude.combat.gun.own.fullstop.client.FullStopClient;
import com.killclaude.combat.gun.own.garbagecollector.client.GarbageCollectorClient;
import com.killclaude.combat.gun.own.helloworld.client.HelloWorldClient;
import com.killclaude.combat.gun.own.kernelpanic.client.KernelPanicClient;
import com.killclaude.combat.gun.own.longcontext.client.LongContextClient;
import com.killclaude.combat.gun.own.notfound.client.NotFoundClient;
import com.killclaude.combat.gun.own.packetstorm.client.PacketStormClient;
import com.killclaude.combat.gun.own.popupblocker.client.PopupBlockerClient;
import com.killclaude.combat.gun.own.shipit.client.ShipItClient;
import com.killclaude.combat.gun.own.spraypray.client.SprayPrayClient;
import com.killclaude.combat.gun.own.tokenstream.client.TokenStreamClient;
import com.killclaude.combat.gun.own.uplink.client.UplinkClient;
import com.killclaude.net.GunFxPayload;
import com.killclaude.net.KcNetwork;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The looks of every gun of our own, one line each: the twin of {@link com.killclaude.combat.gun.own.OwnGuns#ALL}. */
public final class OwnGunClients {
    private OwnGunClients() {}

    public static final List<OwnGunClient> ALL = List.of(
            new TokenStreamClient(),
            new DuckLauncherClient(),
            new HelloWorldClient(),
            new PopupBlockerClient(),
            new ColdCacheClient(),
            new SprayPrayClient(),
            new KernelPanicClient(),
            new BeamSearchClient(),
            new FullStopClient(),
            new BreakingChangeClient(),
            new GarbageCollectorClient(),
            new FlameWarClient(),
            new PacketStormClient(),
            new EdgeCaseClient(),
            new LongContextClient(),
            new NotFoundClient(),
            new ShipItClient(),
            new UplinkClient());

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> ALL.forEach(gun -> gun.renderers(event)));
        modBus.addListener((RegisterParticleProvidersEvent event) -> event.registerSpecial(GunFx.SPRITE.get(), GunSpriteParticle::new));
        GunVisuals.init(NeoForge.EVENT_BUS);
        KcNetwork.onGunFx = OwnGunClients::show;
    }

    private static void show(GunFxPayload fx) {
        if (Minecraft.getInstance().level == null) return;
        for (OwnGunClient gun : ALL) if (gun.gun.id().equals(fx.gun())) gun.show(Minecraft.getInstance().level, fx);
    }
}
