package com.killclaude.ending;

import com.killclaude.KillClaude;
import com.killclaude.ending.arm.ArmEntity;
import com.killclaude.ending.arm.FirmBlock;
import com.killclaude.ending.drive.DrivePayload;
import com.killclaude.ending.drive.GuardianRideEntity;
import com.killclaude.net.KcNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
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
    public static final DeferredHolder<EntityType<?>, EntityType<ArmEntity>> ARM = ENTITIES.register("mech_arm",
            () -> EntityType.Builder.<ArmEntity>of(ArmEntity::new, MobCategory.MISC)
                    .sized(3, 3).clientTrackingRange(12).updateInterval(2).noSave().fireImmune().build("mech_arm"));

    public static final DeferredBlock<FirmBlock> FIRM = BLOCKS.registerBlock("firm", FirmBlock::new,
            BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().noTerrainParticles()
                    .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false).isValidSpawn((state, level, pos, type) -> false));

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        BLOCKS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(RIDE.get(), GuardianRideEntity.attributes().build());
            event.put(ARM.get(), ArmEntity.attributes().build());
        });
        KcNetwork.onDrive = GuardianRideEntity::onInput;
        // Nothing gets at whoever sits inside a machine.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (LivingIncomingDamageEvent event) -> {
            if (GuardianRideEntity.isDriving(event.getEntity())) event.setCanceled(true);
        });
    }
}
