package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.HallMonitorEntity;
import com.killclaude.enemy.boss.StargazerEntity;
import com.killclaude.enemy.boss.DockhandEntity;
import com.killclaude.enemy.boss.GardenerEntity;
import com.killclaude.enemy.boss.HighStrikerEntity;
import com.killclaude.enemy.boss.KeeperEntity;
import com.killclaude.enemy.boss.StationmasterEntity;
import com.killclaude.enemy.boss.TutorialEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Entity type registry for the enemy module. Other modules look these up by {@link KcIds} id. */
public final class EnemyEntities {
    private EnemyEntities() {}

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    // MISC, not MONSTER: never naturally spawned, never counted in mob caps, never removed on peaceful.
    public static final DeferredHolder<EntityType<?>, EntityType<TokenEntity>> TOKEN = ENTITY_TYPES.register(KcIds.TOKEN.getPath(),
            () -> EntityType.Builder.of(TokenEntity::new, MobCategory.MISC)
                    .sized(0.6f, 0.6f).eyeHeight(0.4f).fireImmune().clientTrackingRange(10)
                    .build(KcIds.TOKEN.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<CursorEntity>> CURSOR = ENTITY_TYPES.register(KcIds.CURSOR.getPath(),
            () -> EntityType.Builder.of(CursorEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.6f).eyeHeight(0.8f).fireImmune().clientTrackingRange(10)
                    .build(KcIds.CURSOR.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<SpinnerEntity>> SPINNER = ENTITY_TYPES.register(KcIds.SPINNER.getPath(),
            () -> EntityType.Builder.of(SpinnerEntity::new, MobCategory.MISC)
                    .sized(1.0f, 1.4f).eyeHeight(1.0f).fireImmune().clientTrackingRange(10)
                    .build(KcIds.SPINNER.toString()));

    // Sent every tick: it is dragged about fast, and players hang on it.
    public static final DeferredHolder<EntityType<?>, EntityType<StargazerEntity>> STARGAZER = ENTITY_TYPES.register(KcIds.STARGAZER.getPath(),
            () -> EntityType.Builder.of(StargazerEntity::new, MobCategory.MISC)
                    .sized(2.6f, 2.6f).eyeHeight(1.3f).fireImmune().clientTrackingRange(10).updateInterval(1)
                    .build(KcIds.STARGAZER.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HallMonitorEntity>> HALL_MONITOR = ENTITY_TYPES.register(KcIds.HALL_MONITOR.getPath(),
            () -> EntityType.Builder.of(HallMonitorEntity::new, MobCategory.MISC)
                    .sized(2.2f, 3.6f).eyeHeight(2.8f).fireImmune().clientTrackingRange(10).updateInterval(1)
                    .build(KcIds.HALL_MONITOR.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<StationmasterEntity>> STATIONMASTER = ENTITY_TYPES.register(KcIds.STATIONMASTER.getPath(),
            () -> EntityType.Builder.of(StationmasterEntity::new, MobCategory.MISC)
                    .sized(2.6f, 3.0f).eyeHeight(1.8f).fireImmune().clientTrackingRange(10).updateInterval(1)
                    .build(KcIds.STATIONMASTER.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<DockhandEntity>> DOCKHAND = ENTITY_TYPES.register(KcIds.DOCKHAND.getPath(),
            () -> EntityType.Builder.of(DockhandEntity::new, MobCategory.MISC)
                    .sized(3.0f, 3.2f).eyeHeight(2.4f).fireImmune().clientTrackingRange(10).updateInterval(1)
                    .build(KcIds.DOCKHAND.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HighStrikerEntity>> HIGH_STRIKER = ENTITY_TYPES.register(KcIds.HIGH_STRIKER.getPath(),
            () -> EntityType.Builder.of(HighStrikerEntity::new, MobCategory.MISC)
                    .sized(3.0f, 4.0f).eyeHeight(1.8f).fireImmune().clientTrackingRange(10).updateInterval(1)
                    .build(KcIds.HIGH_STRIKER.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<GardenerEntity>> GARDENER = ENTITY_TYPES.register(KcIds.GARDENER.getPath(),
            () -> EntityType.Builder.of(GardenerEntity::new, MobCategory.MISC)
                    .sized(2.6f, 5.6f).eyeHeight(1.4f).fireImmune().clientTrackingRange(10).updateInterval(1)
                    .build(KcIds.GARDENER.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<TutorialEntity>> TUTORIAL = ENTITY_TYPES.register(KcIds.TUTORIAL.getPath(),
            () -> EntityType.Builder.of(TutorialEntity::new, MobCategory.MISC)
                    .sized(3.4f, 5.0f).eyeHeight(4.2f).fireImmune().clientTrackingRange(10).updateInterval(1)
                    .build(KcIds.TUTORIAL.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<KeeperEntity>> KEEPER = ENTITY_TYPES.register(KcIds.KEEPER.getPath(),
            () -> EntityType.Builder.of(KeeperEntity::new, MobCategory.MISC)
                    .sized(0.6f, 0.9f).eyeHeight(0.6f).fireImmune().clientTrackingRange(10)
                    .build(KcIds.KEEPER.toString()));

    // updateInterval is longer than any projectile lives: velocity is constant, so the client simulates
    // the flight itself from the spawn packet and is never snapped by position corrections.
    public static final DeferredHolder<EntityType<?>, EntityType<EnemyProjectileEntity>> ENEMY_PROJECTILE = ENTITY_TYPES.register(KcIds.ENEMY_PROJECTILE.getPath(),
            () -> EntityType.Builder.<EnemyProjectileEntity>of(EnemyProjectileEntity::new, MobCategory.MISC)
                    .sized(EnemyProjectileEntity.SIZE, EnemyProjectileEntity.SIZE).fireImmune().noSave().noSummon()
                    .clientTrackingRange(8).updateInterval(200).setShouldReceiveVelocityUpdates(true)
                    .build(KcIds.ENEMY_PROJECTILE.toString()));

    static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(TOKEN.get(), Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, TokenEntity.MAX_HP)
                .add(Attributes.MOVEMENT_SPEED, TokenEntity.MOVE_SPEED)
                .add(Attributes.FOLLOW_RANGE, 48)
                .build());
        event.put(CURSOR.get(), Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, CursorEntity.MAX_HP)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.FOLLOW_RANGE, 48)
                .build());
        event.put(STARGAZER.get(), Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, StargazerEntity.HP_PER_ROUND * BossEntity.ROUNDS)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 64)
                .build());
        event.put(HALL_MONITOR.get(), Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, HallMonitorEntity.HP_PER_ROUND * BossEntity.ROUNDS)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 64)
                .build());
        event.put(STATIONMASTER.get(), Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, StationmasterEntity.HP_PER_ROUND * BossEntity.ROUNDS)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 64)
                .build());
        event.put(DOCKHAND.get(), Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, DockhandEntity.HP_PER_ROUND * BossEntity.ROUNDS)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 64)
                .build());
        event.put(HIGH_STRIKER.get(), Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, HighStrikerEntity.HP_PER_ROUND * BossEntity.ROUNDS)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 64)
                .build());
        event.put(GARDENER.get(), Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, GardenerEntity.HP_PER_ROUND * BossEntity.ROUNDS)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 64)
                .build());
        event.put(TUTORIAL.get(), Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, TutorialEntity.HP_PER_ROUND * BossEntity.ROUNDS)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 64)
                .build());
        event.put(KEEPER.get(), Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 64)
                .build());
        event.put(SPINNER.get(), Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, SpinnerEntity.MAX_HP)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 48)
                .build());
    }
}
