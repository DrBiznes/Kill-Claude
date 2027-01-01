package com.killclaude.ranch.life;

import com.killclaude.KillClaude;
import com.killclaude.subagent.RanchStation;
import com.killclaude.subagent.SubagentEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Wires the life on the ranch. */
public final class LifeModule {
    private LifeModule() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    /** What the physics knows of the {@link Ball}. */
    public static final DeferredBlock<BallBlock> BALL = BLOCKS.registerBlock("ranch_ball", BallBlock::new,
            BlockBehaviour.Properties.of().strength(1).sound(SoundType.WOOL).noOcclusion().noLootTable().dynamicShape());
    /** The crates they stack. They look like the push crate, which is as slippery as ice: a tower of those slides apart. */
    public static final DeferredBlock<net.minecraft.world.level.block.Block> CRATE = BLOCKS.registerSimpleBlock("ranch_crate", BlockBehaviour.Properties.of().strength(1).sound(SoundType.WOOD).noLootTable());

    public static final DeferredHolder<EntityType<?>, EntityType<HomePet>> PET = ENTITIES.register("ranch_pet",
            () -> EntityType.Builder.<HomePet>of(HomePet::new, MobCategory.MISC).sized(0.6f, 0.7f).eyeHeight(0.5f)
                    .clientTrackingRange(8).updateInterval(1).fireImmune().noSave().noSummon().build("ranch_pet"));

    public static final DeferredHolder<EntityType<?>, EntityType<Toy>> TOY = ENTITIES.register("ranch_toy",
            () -> EntityType.Builder.<Toy>of(Toy::new, MobCategory.MISC).sized(0.72f, 0.72f).clientTrackingRange(8).updateInterval(1).fireImmune().noSave().noSummon().build("ranch_toy"));

    public static final DeferredHolder<EntityType<?>, EntityType<Prop>> PROP = ENTITIES.register("ranch_prop",
            () -> EntityType.Builder.<Prop>of(Prop::new, MobCategory.MISC).sized(0.8f, 0.8f).clientTrackingRange(8).updateInterval(1).fireImmune().noSave().noSummon().build("ranch_prop"));

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        BLOCKS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(PET.get(), SubagentEntity.attributes().build()));
        Meadows.init(NeoForge.EVENT_BUS);
        Ideas.group("toys", "the toys", new Seesaw.Play(), new Barrel.Play(), new Ball.Chase());
        Yards.init();
        Waters.init();
        Chores.init();
        Talents.init();
        Tricks.init();
        Friends.init();
        Games.init();
        Rides.init();
        RanchStation.more(LifeStation::buttons);
    }
}
