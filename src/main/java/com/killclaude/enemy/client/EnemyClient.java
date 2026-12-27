package com.killclaude.enemy.client;

import com.killclaude.KcIds;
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
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EnemyEntities.TOKEN.get(), ctx -> new KcEnemyRenderer<>(ctx, KcIds.TOKEN, 0.3f));
        event.registerEntityRenderer(EnemyEntities.CURSOR.get(), ctx -> new KcEnemyRenderer<>(ctx, KcIds.CURSOR, 0.3f));
        event.registerEntityRenderer(EnemyEntities.SPINNER.get(), ctx -> new KcEnemyRenderer<>(ctx, KcIds.SPINNER, 0.6f));
        event.registerEntityRenderer(EnemyEntities.STARGAZER.get(), ctx -> new BossRenderer<>(ctx, KcIds.STARGAZER, 1.2f));
        event.registerEntityRenderer(EnemyEntities.HALL_MONITOR.get(), ctx -> new BossRenderer<>(ctx, KcIds.HALL_MONITOR, 1.1f));
        event.registerEntityRenderer(EnemyEntities.STATIONMASTER.get(), ctx -> new BossRenderer<>(ctx, KcIds.STATIONMASTER, 1.2f));
        event.registerEntityRenderer(EnemyEntities.DOCKHAND.get(), ctx -> new DockhandRenderer(ctx, KcIds.DOCKHAND, 1.4f));
        event.registerEntityRenderer(EnemyEntities.HIGH_STRIKER.get(), ctx -> new BossRenderer<>(ctx, KcIds.HIGH_STRIKER, 1.4f));
        event.registerEntityRenderer(EnemyEntities.GARDENER.get(), ctx -> new BossRenderer<>(ctx, KcIds.GARDENER, 1.3f));
        event.registerEntityRenderer(EnemyEntities.TUTORIAL.get(), ctx -> new TutorialRenderer(ctx, KcIds.TUTORIAL, 1.6f));
        event.registerEntityRenderer(EnemyEntities.KEEPER.get(), ctx -> new KeeperRenderer(ctx, KcIds.KEEPER));
        event.registerEntityRenderer(EnemyEntities.ENEMY_PROJECTILE.get(), EnemyProjectileRenderer::new);
    }
}
