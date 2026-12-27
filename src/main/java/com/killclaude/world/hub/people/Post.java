package com.killclaude.world.hub.people;

import com.killclaude.KillClaude;
import com.killclaude.items.ItemKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What lies on the post office's counter: a stack of envelopes, and the letter you get from it. */
public final class Post {
    private Post() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    public static final DeferredBlock<Block> ENVELOPES = BLOCKS.registerBlock("envelopes", Envelopes::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(-1, 3_600_000).sound(SoundType.WOOL).noOcclusion().noLootTable());
    public static final DeferredItem<Letter> LETTER = ITEMS.registerItem("letter", Letter::new, new Item.Properties().stacksTo(1));

    /** Set by the client: a letter was used. */
    public static volatile Runnable onUse = () -> {};

    static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }

    private static final class Envelopes extends Block {
        private static final VoxelShape SHAPE = Block.box(3, 0, 2, 13, 4, 14);

        Envelopes(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }

    /** Knows nothing itself: the address is drawn, and copied, by the host's own game ({@code client/Letters}). */
    public static final class Letter extends Item implements ItemKind.Kinded {
        @Override
        public ItemKind kind() {
            return ItemKind.OTHER;
        }

        Letter(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide) onUse.run();
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }

        /** It can be used or taken back, not left lying about. */
        @Override
        public boolean onDroppedByPlayer(ItemStack stack, Player player) {
            return false;
        }
    }
}
