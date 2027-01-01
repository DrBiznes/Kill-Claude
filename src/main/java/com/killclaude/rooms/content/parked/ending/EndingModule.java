package com.killclaude.rooms.content.parked.ending;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.parked.ending.arm.ArmEntity;
import com.killclaude.rooms.content.parked.ending.arm.FirmBlock;
import com.killclaude.rooms.content.parked.ending.boss.ActorEntity;
import com.killclaude.rooms.content.parked.ending.boss.HazardEntity;
import com.killclaude.rooms.content.parked.ending.boss.LastFight;
import com.killclaude.rooms.content.parked.ending.drive.DrivePayload;
import com.killclaude.rooms.content.parked.ending.drive.GuardianRideEntity;
import com.killclaude.net.KcNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Wiring for the end of the game. Neither entity is saved: whoever runs the scene puts them back. */
public final class EndingModule {
    private EndingModule() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);

    /** Its position goes out every tick: whoever watches it charge should see it go smoothly. */
    public static final DeferredHolder<EntityType<?>, EntityType<GuardianRideEntity>> RIDE = ENTITIES.register("guardian_ride",
            () -> EntityType.Builder.<GuardianRideEntity>of(GuardianRideEntity::new, MobCategory.MISC)
                    .sized(2.8f, 4.2f).passengerAttachments(2.6f).clientTrackingRange(12).updateInterval(1).noSave().fireImmune().build("guardian_ride"));
    public static final DeferredHolder<EntityType<?>, EntityType<ArmEntity>> ARM = ENTITIES.register("mech_arm", () -> stage(ArmEntity::new).build("mech_arm"));
    /** Everybody else on the stage of the last fight, whatever model they wear. */
    public static final DeferredHolder<EntityType<?>, EntityType<ActorEntity>> ACTOR = ENTITIES.register("ending_actor", () -> stage(ActorEntity::new).build("ending_actor"));
    public static final DeferredHolder<EntityType<?>, EntityType<HazardEntity>> HAZARD = ENTITIES.register("ending_hazard",
            () -> EntityType.Builder.<HazardEntity>of(HazardEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(10).updateInterval(20).noSave().noSummon().fireImmune().build("ending_hazard"));

    private static <T extends ActorEntity> EntityType.Builder<T> stage(EntityType.EntityFactory<T> made) {
        return EntityType.Builder.of(made, MobCategory.MISC).sized(1, 1).clientTrackingRange(12).updateInterval(1).noSave().noSummon().fireImmune();
    }

    public static final DeferredBlock<FirmBlock> FIRM = BLOCKS.registerBlock("firm", FirmBlock::new,
            BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().noTerrainParticles()
                    .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false).isValidSpawn((state, level, pos, type) -> false));

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        BLOCKS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(RIDE.get(), GuardianRideEntity.attributes().build());
            event.put(ARM.get(), ActorEntity.attributes().build());
            event.put(ACTOR.get(), ActorEntity.attributes().build());
        });
        KcNetwork.onDrive = GuardianRideEntity::onInput;
        // Nothing gets at whoever sits inside a machine.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (LivingIncomingDamageEvent event) -> {
            if (GuardianRideEntity.isDriving(event.getEntity())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ServerChatEvent event) -> LastFight.heard(event.getPlayer(), event.getRawText()));
    }
}
