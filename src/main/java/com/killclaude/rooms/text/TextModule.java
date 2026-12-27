package com.killclaude.rooms.text;

import com.killclaude.KillClaude;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The block floating text hangs on. It is a block and not an entity so that a level can author it like a sign: it is stamped,
 * put back and cleaned up with everything else, and there can never be two of it. You can't see, touch or bump into it.
 */
public final class TextModule {
    private TextModule() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredBlock<TextBlock> BLOCK = BLOCKS.registerBlock("floating_text", TextBlock::new,
            BlockBehaviour.Properties.of().noCollission().noOcclusion().replaceable().noLootTable().strength(-1, 3600000).pushReaction(PushReaction.DESTROY));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FloatingTextEntity>> ENTITY = ENTITIES.register("floating_text",
            () -> BlockEntityType.Builder.of(FloatingTextEntity::new, BLOCK.get()).build(null));

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
    }

    public static final class TextBlock extends BaseEntityBlock {
        private static final MapCodec<TextBlock> CODEC = simpleCodec(TextBlock::new);

        TextBlock(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<TextBlock> codec() {
            return CODEC;
        }

        @Override
        public FloatingTextEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new FloatingTextEntity(pos, state);
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.INVISIBLE;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
        }

        @Override
        protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
            return 1;
        }
    }
}
