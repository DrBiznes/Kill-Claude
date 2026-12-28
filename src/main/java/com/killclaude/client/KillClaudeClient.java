package com.killclaude.client;

import com.killclaude.KillClaude;
import com.killclaude.client.dev.PlaygroundAutoJoin;
import com.killclaude.client.dev.PlaygroundSelfTestClient;
import com.killclaude.client.hud.HudClient;
import com.killclaude.combat.gun.client.GunClient;
import com.killclaude.combat.weapon.client.KitClient;
import com.killclaude.enemy.client.EnemyClient;
import com.killclaude.net.KcNetwork;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only entry point. Never loaded on a dedicated server. */
@Mod(value = KillClaude.MODID, dist = Dist.CLIENT)
public final class KillClaudeClient {
    public KillClaudeClient(IEventBus modBus, ModContainer container) {
        KcNetwork.onCooldown = p -> ClientCombatState.setCooldown(p.slot(), p.totalTicks(), p.remainingTicks());
        KcNetwork.onMoves = p -> ClientCombatState.setMoves(p.mask(), p.airJumps(), p.tailCalls(), p.leapCooldown());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> ClientCombatState.tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> ClientCombatState.reset());

        KitClient.init(modBus);
        GunClient.init(modBus);
        com.killclaude.combat.arsenal.client.ArsenalClient.init(modBus);
        com.killclaude.items.client.ItemsClient.init(modBus);
        com.killclaude.items.trade.client.TradeInRenderer.init(modBus);
        com.killclaude.combat.loot.client.ShrineCards.init(modBus);
        EnemyClient.init(modBus);
        com.killclaude.combat.keg.client.KegClient.init(modBus);
        com.killclaude.combat.belt.client.BeltClient.init(modBus);
        com.killclaude.rooms.sand.client.SandClient.init(modBus);
        com.killclaude.physics.deck.client.DeckClient.init();
        HudClient.init(modBus);
        com.killclaude.camera.client.CameraClient.init(modBus, container);
        com.killclaude.motion.client.MotionClient.init(modBus);
        com.killclaude.client.map.Minimap.init(modBus);
        com.killclaude.rooms.hook.client.HookPartsClient.init(modBus);
        com.killclaude.rooms.content.cold_storage.client.ColdStorageClient.init(modBus);
        com.killclaude.rooms.content.branches.wreck.client.WreckClient.init(modBus);
        com.killclaude.rooms.content.branches.clock.client.ClockClient.init(modBus);
        com.killclaude.rooms.chest.client.ChestClient.init(modBus);
        com.killclaude.rooms.shrine.client.ShrineRenderer.init(modBus);
        com.killclaude.rooms.lift.client.LiftClient.init(modBus);
        com.killclaude.rooms.text.client.FloatingTextRenderer.init(modBus);
        com.killclaude.physics.toys.client.ToysClient.init(modBus);
        com.killclaude.physics.slide.client.SlideClient.init(modBus);
        com.killclaude.physics.rope.client.RopeClient.init(modBus);
        com.killclaude.world.tube.client.TubeClient.init(modBus);
        com.killclaude.physics.torpedo.client.TorpedoClient.init(modBus);
        com.killclaude.world.miniature.client.WorldTableRenderer.init(modBus);
        com.killclaude.ending.client.EndingClient.init(modBus);
        com.killclaude.client.sky.Skies.init(modBus);
        HomeCurrent.init(NeoForge.EVENT_BUS);
        FarLand.init(NeoForge.EVENT_BUS);
        com.killclaude.world.hub.client.HubClient.init(modBus);
        com.killclaude.world.hub.people.client.PeopleClient.init(modBus);
        com.killclaude.world.hub.host.client.HostClient.init(modBus);
        com.killclaude.follower.client.FollowerClient.init(modBus);
        com.killclaude.world.hub.bench.client.BenchClient.init(modBus);
        com.killclaude.world.hub.study.client.StudyClient.init();
        com.killclaude.world.hub.gate.client.GateClient.init(modBus);
        com.killclaude.world.hub.keepsakes.client.KeepsakesClient.init();
        com.killclaude.watch.client.WatchClient.init();
        com.killclaude.world.shop.client.ShopkeeperClient.init(modBus);
        com.killclaude.world.shop.client.ShelfLook.init(modBus);
        com.killclaude.world.locals.client.LocalClient.init(modBus);
        com.killclaude.subagent.client.SubagentClient.init(modBus);
        com.killclaude.client.fx.Spray.init();
        com.killclaude.lobby.client.LobbyClient.init();
        com.killclaude.client.menu.Menus.init(modBus);
        Cursors.init(modBus);
        com.killclaude.sound.client.SoundClient.init(modBus);
        com.killclaude.credits.client.CreditsClient.init();
        com.killclaude.world.hub.opening.client.OpeningClient.init();
        ClickClient.init();
        com.killclaude.meta.client.MyProfile.init();
        com.killclaude.meta.unlock.client.UnlockClient.init();
        PlaygroundAutoJoin.init();
        com.killclaude.playground.menu.client.MenuClient.init(modBus);
        PlaygroundSelfTestClient.init();
        com.killclaude.client.dev.MotionShots.init();
        com.killclaude.client.dev.BodyCost.init();
        com.killclaude.client.dev.RoomShotsClient.init();
        com.killclaude.client.dev.MenuSelfTest.init();
        com.killclaude.client.dev.LobbySelfTest.init();
        com.killclaude.client.dev.PartyRobot.init();
        com.killclaude.client.dev.ProfileSelfTest.init();
        com.killclaude.client.dev.PlaygroundPartyTest.init();
        com.killclaude.client.dev.HubSelfTest.init();
        com.killclaude.client.dev.WornShots.init();
        KillClaude.LOGGER.info("Kill Claude client loaded");
    }
}
