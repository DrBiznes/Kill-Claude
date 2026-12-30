package com.killclaude;

import com.killclaude.combat.CombatModule;
import com.killclaude.combat.gun.GunModule;
import com.killclaude.combat.weapon.KitModule;
import com.killclaude.dev.PlaygroundSelfTest;
import com.killclaude.enemy.EnemyModule;
import com.killclaude.net.KcNetwork;
import com.killclaude.physics.PhysicsModule;
import com.killclaude.world.ArenaModule;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/** Common entry point. Registries and event wiring for each module are hooked in from here. */
@Mod(KillClaude.MODID)
public final class KillClaude {
    public static final String MODID = "killclaude";
    public static final Logger LOGGER = LogUtils.getLogger();

    public KillClaude(IEventBus modBus, ModContainer container) {
        modBus.addListener(KcNetwork::register);
        com.killclaude.join.SameBuild.init(modBus);
        // Combat first: it installs the CombatApi the others call.
        CombatModule.init(modBus);
        KitModule.init(modBus);
        GunModule.init(modBus);
        com.killclaude.combat.keg.Kegs.init(modBus);
        com.killclaude.combat.belt.Belts.init(modBus);
        com.killclaude.rooms.sets.SetPlay.init();
        com.killclaude.combat.arsenal.ArsenalModule.init(modBus);
        com.killclaude.items.ItemModule.init(modBus);
        com.killclaude.items.fx.ItemFx.init(modBus);
        com.killclaude.combat.loot.WeaponLootModule.init(modBus);
        com.killclaude.items.trade.TradeInModule.init(modBus);
        EnemyModule.init(modBus);
        PhysicsModule.init(modBus);
        com.killclaude.physics.toys.ToysModule.init(modBus);
        com.killclaude.physics.slide.SlideModule.init(modBus);
        com.killclaude.physics.rope.RopeModule.init(modBus);
        com.killclaude.rooms.zip.ZipModule.init(modBus);
        com.killclaude.physics.yacht.YachtModule.init();
        com.killclaude.physics.turtle.TurtleModule.init();
        com.killclaude.physics.page.PageModule.init(modBus);
        ArenaModule.init(modBus);
        com.killclaude.run.kits.Loadouts.register(modBus);
        com.killclaude.meta.MetaModule.init(modBus);
        com.killclaude.meta.unlock.UnlockModule.init(modBus);
        com.killclaude.world.hub.Hub.init(modBus);
        com.killclaude.world.hub.keepsakes.Keepsakes.init(modBus);
        com.killclaude.world.hub.people.People.init(modBus);
        com.killclaude.world.hub.opening.Opening.init(modBus);
        com.killclaude.world.hub.host.HubClaude.init(modBus);
        com.killclaude.follower.WalkingClaude.init(modBus);
        com.killclaude.world.hub.bench.Bench.init(modBus);
        com.killclaude.world.hub.arena.Arena.init(net.neoforged.neoforge.common.NeoForge.EVENT_BUS);
        com.killclaude.sound.SoundModule.init(modBus);
        com.killclaude.credits.Credits.init(modBus);
        com.killclaude.world.shop.Shopkeepers.init(modBus);
        com.killclaude.world.locals.Locals.init(modBus);
        com.killclaude.subagent.SubagentModule.init(modBus);
        com.killclaude.lobby.Lobby.init();
        com.killclaude.camera.Films.init();
        com.killclaude.rooms.RoomsModule.init(modBus);
        com.killclaude.rooms.block.RoomBlocks.init(modBus);
        com.killclaude.rooms.chest.ChestModule.init(modBus);
        com.killclaude.rooms.shrine.ShrineModule.init(modBus);
        com.killclaude.rooms.building.BuildingBlocks.init(modBus);
        com.killclaude.rooms.content.fine_print.PaperBlocks.init(modBus);
        com.killclaude.rooms.hook.HookParts.init(modBus);
        com.killclaude.rooms.sun.SunParts.init(modBus);
        com.killclaude.rooms.text.TextModule.init(modBus);
        com.killclaude.rooms.lift.LiftModule.init(modBus);
        com.killclaude.rooms.sand.SandModule.init(modBus);
        com.killclaude.physics.deck.DeckModule.init(modBus);
        com.killclaude.world.tube.TubeModule.init(modBus);
        com.killclaude.world.plane.PlaneModule.init(modBus);
        com.killclaude.physics.torpedo.TorpedoModule.init(modBus);
        com.killclaude.rooms.content.branches.finders_keepers.GoldenThings.init(modBus);
        com.killclaude.world.miniature.WorldTables.init(modBus);
        com.killclaude.ending.EndingModule.init(modBus);
        com.killclaude.director.LootRolls.registerFallbacks();
        com.killclaude.run.Locator.init();
        com.killclaude.run.MapFeed.init();
        com.killclaude.run.HudFeed.init();
        com.killclaude.run.RunManager.init();
        com.killclaude.watch.Watchers.init();
        com.killclaude.rooms.content.sandbox.SandboxWalk.init();
        com.killclaude.rooms.content.sandbox.BucketShop.init();
        com.killclaude.rooms.level.Lids.init();
        com.killclaude.rooms.content.cold_storage.IceSliding.init();
        com.killclaude.rooms.content.cold_storage.ColdStorageModule.init(modBus);
        com.killclaude.rooms.content.branches.wreck.WreckModule.init(modBus);
        com.killclaude.rooms.content.branches.clock.ClockModule.init(modBus);
        com.killclaude.ai.Directors.init();
        com.killclaude.stats.StatsRecorder.init();
        com.killclaude.dev.RunSelfTest.init();
        com.killclaude.dev.StandIn.init();
        com.killclaude.dev.GameTestLog.register(net.neoforged.neoforge.common.NeoForge.EVENT_BUS);
        PlaygroundSelfTest.register(net.neoforged.neoforge.common.NeoForge.EVENT_BUS);
        com.killclaude.dev.RoomShots.register(net.neoforged.neoforge.common.NeoForge.EVENT_BUS);
        com.killclaude.rooms.content.cache.CacheModule.init(modBus);
        com.killclaude.rooms.content.frontier.FrontierModule.init(modBus);
        com.killclaude.rooms.content.branches.finders_keepers.TreasureHeist.init();
        LOGGER.info("Kill Claude loaded");
    }
}
