package com.killclaude.enemy.client;

import com.killclaude.KcIds;
import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyEntities;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Enemy renderers (GeckoLib), projectile and telegraph rendering. OWNER: enemies agent. */
public final class EnemyClient {
    private EnemyClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(EnemyClient::registerRenderers);
        NeoForge.EVENT_BUS.addListener(TelegraphRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener(CableRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener(CrownRenderer::onRenderStage);
    }

    /** Everything on the list is drawn from its entry. Only what needs more than its model has a renderer of its own here. */
    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        for (Enemy<?> enemy : EnemyEntities.all()) register(event, enemy);
        event.registerEntityRenderer(EnemyEntities.TOKEN.get(), TokenRenderer::new);
        event.registerEntityRenderer(EnemyEntities.DOCKHAND.get(), ctx -> new DockhandRenderer(ctx, KcIds.DOCKHAND, EnemyEntities.DOCKHAND.shadow()));
        event.registerEntityRenderer(EnemyEntities.TUTORIAL.get(), ctx -> new TutorialRenderer(ctx, KcIds.TUTORIAL, EnemyEntities.TUTORIAL.shadow()));
        event.registerEntityRenderer(EnemyEntities.STARGAZER.get(), ctx -> new StargazerRenderer(ctx, KcIds.STARGAZER, EnemyEntities.STARGAZER.shadow()));
        event.registerEntityRenderer(EnemyEntities.MAGPIE.get(), ctx -> new MagpieRenderer(ctx, EnemyEntities.MAGPIE.model(), EnemyEntities.MAGPIE.shadow()));
        event.registerEntityRenderer(EnemyEntities.EGG_TIMER.get(), ctx -> new EggTimerRenderer(ctx, EnemyEntities.EGG_TIMER.model(), EnemyEntities.EGG_TIMER.shadow()));
        event.registerEntityRenderer(EnemyEntities.CASTLE_KING.get(), ctx -> new CastleKingRenderer(ctx, EnemyEntities.CASTLE_KING.model(), EnemyEntities.CASTLE_KING.shadow()));
        event.registerEntityRenderer(EnemyEntities.THERMOSTAT.get(), ctx -> new ThermostatRenderer(ctx, EnemyEntities.THERMOSTAT.model(), EnemyEntities.THERMOSTAT.shadow()));
        event.registerEntityRenderer(EnemyEntities.STAMP_MILL.get(), ctx -> new StampMillRenderer(ctx, EnemyEntities.STAMP_MILL.model(), EnemyEntities.STAMP_MILL.shadow()));
        event.registerEntityRenderer(EnemyEntities.COLLECTOR.get(), ctx -> new CollectorRenderer(ctx, EnemyEntities.COLLECTOR.model(), EnemyEntities.COLLECTOR.shadow()));
        event.registerEntityRenderer(EnemyEntities.PAPER_DRAGON.get(), ctx -> new PaperDragonRenderer(ctx, EnemyEntities.PAPER_DRAGON.model(), EnemyEntities.PAPER_DRAGON.shadow()));
        event.registerEntityRenderer(EnemyEntities.TALL_TALE.get(), ctx -> new TallTaleRenderer(ctx, EnemyEntities.TALL_TALE.model(), EnemyEntities.TALL_TALE.shadow()));
        event.registerEntityRenderer(EnemyEntities.COLLECTOR_ARM.get(), CollectorArmRenderer::new);
        event.registerEntityRenderer(EnemyEntities.GHOSTWRITER.get(), ctx -> new GhostwriterRenderer(ctx, EnemyEntities.GHOSTWRITER.model(), EnemyEntities.GHOSTWRITER.shadow()));
        event.registerEntityRenderer(EnemyEntities.SKIPPER.get(), ctx -> new SkipperRenderer(ctx, EnemyEntities.SKIPPER.model(), EnemyEntities.SKIPPER.shadow()));
        event.registerEntityRenderer(EnemyEntities.SKIPPER_ANCHOR.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(EnemyEntities.BRAIN_FREEZE.get(), ctx -> new BrainFreezeRenderer(ctx, EnemyEntities.BRAIN_FREEZE.model(), EnemyEntities.BRAIN_FREEZE.shadow()));
        event.registerEntityRenderer(EnemyEntities.JACK.get(), ctx -> new JackRenderer(ctx, EnemyEntities.JACK.model(), EnemyEntities.JACK.shadow()));
        event.registerEntityRenderer(EnemyEntities.KEEPER.get(), ctx -> new KeeperRenderer(ctx, KcIds.KEEPER));
        event.registerEntityRenderer(EnemyEntities.SPROUT.get(), SproutRenderer::new);
        event.registerEntityRenderer(EnemyEntities.TUTORIAL_KEY.get(), KeyCapRenderer::new);
        event.registerEntityRenderer(EnemyEntities.TUTORIAL_MARK.get(), MarkRenderer::new);
        event.registerEntityRenderer(EnemyEntities.TUTORIAL_FRIEND.get(), FriendRenderer::new);
        event.registerEntityRenderer(EnemyEntities.ENEMY_PROJECTILE.get(), EnemyProjectileRenderer::new);
        event.registerEntityRenderer(EnemyEntities.SUITCASE.get(), SuitcaseRenderer::new);
        event.registerEntityRenderer(EnemyEntities.PARCEL.get(), ParcelRenderer::new);
        event.registerEntityRenderer(EnemyEntities.CRAWLER.get(), ctx -> new CrawlerRenderer(ctx, EnemyEntities.CRAWLER.model(), EnemyEntities.CRAWLER.shadow()));
        event.registerEntityRenderer(EnemyEntities.RACE_CONDITION.get(), ctx -> new RaceConditionRenderer(ctx, EnemyEntities.RACE_CONDITION.model(), EnemyEntities.RACE_CONDITION.shadow()));
        event.registerEntityRenderer(EnemyEntities.CAPTCHA.get(), ctx -> new CaptchaRenderer(ctx, EnemyEntities.CAPTCHA.model(), EnemyEntities.CAPTCHA.shadow()));
        event.registerEntityRenderer(EnemyEntities.KITE.get(), ctx -> new KiteRenderer(ctx, EnemyEntities.KITE.model(), EnemyEntities.KITE.shadow()));
        event.registerEntityRenderer(EnemyEntities.BUCKET.get(), ctx -> new BucketRenderer(ctx, EnemyEntities.BUCKET.model(), EnemyEntities.BUCKET.shadow()));
        event.registerEntityRenderer(EnemyEntities.COLD_START.get(), ctx -> new ColdStartRenderer(ctx, EnemyEntities.COLD_START.model(), EnemyEntities.COLD_START.shadow()));
        event.registerEntityRenderer(EnemyEntities.BARRIER.get(), BarrierRenderer::new);
        event.registerEntityRenderer(EnemyEntities.PATCH.get(), GhostRenderer::new);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void register(EntityRenderersEvent.RegisterRenderers event, Enemy enemy) {
        event.registerEntityRenderer(enemy.get(), ctx -> enemy.isBoss() ? new BossRenderer(ctx, enemy.model(), enemy.shadow()) : new KcEnemyRenderer(ctx, enemy.model(), enemy.shadow()));
    }
}
