package com.killclaude.enemy;

import net.neoforged.bus.api.IEventBus;

/** Enemy wiring: entity types, attributes, projectile entity. OWNER: enemies agent. */
public final class EnemyModule {
    private EnemyModule() {}

    public static void init(IEventBus modBus) {
        EnemyEntities.ENTITY_TYPES.register(modBus);
        modBus.addListener(EnemyEntities::registerAttributes);
        com.killclaude.enemy.mod.Modifiers.init();
        LinterEntity.init();
        CaptchaEntity.init();
        BucketEntity.init();
        StubEntity.init();
        DriftEntity.init();
        ColdStartEntity.init();
        DaemonEntity.init();
        OutlinerEntity.init();
        DeadlockEntity.init();
    }
}
