package com.killclaude.rooms.level.show;

import com.killclaude.layout.Wings;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Things in a wing's colour. */
final class Dyed {
    private Dyed() {}

    static DyeColor dye(Wings.Wing wing) {
        String name = BuiltInRegistries.BLOCK.getKey(wing.wool()).getPath();
        DyeColor dye = DyeColor.byName(name.replace("_wool", ""), null);
        if (dye == null) throw new IllegalStateException(name + " is not a coloured wool");
        return dye;
    }

    /** One of vanilla's sixteen: {@code terracotta}, {@code carpet}, {@code stained_glass}... */
    static BlockState block(Wings.Wing wing, String kind) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(dye(wing).getName() + "_" + kind)).defaultBlockState();
    }

    /** What grows in that colour, low plants first and a tall one last. Where nature has nothing, leaves and carpet do. */
    static Block[] flowers(Wings.Wing wing) {
        return switch (dye(wing)) {
            case LIGHT_BLUE, BLUE -> new Block[] {Blocks.BLUE_ORCHID, Blocks.CORNFLOWER, Blocks.BLUE_ORCHID};
            case PINK, MAGENTA -> new Block[] {Blocks.PINK_TULIP, Blocks.PINK_PETALS, Blocks.PEONY};
            case YELLOW -> new Block[] {Blocks.DANDELION, Blocks.DANDELION, Blocks.SUNFLOWER};
            case ORANGE -> new Block[] {Blocks.ORANGE_TULIP, Blocks.TORCHFLOWER, Blocks.ORANGE_TULIP};
            case RED -> new Block[] {Blocks.POPPY, Blocks.RED_TULIP, Blocks.ROSE_BUSH};
            case PURPLE -> new Block[] {Blocks.ALLIUM, Blocks.ALLIUM, Blocks.LILAC};
            case CYAN -> new Block[] {Blocks.WARPED_ROOTS, Blocks.CORNFLOWER, Blocks.WARPED_ROOTS};
            case LIME, GREEN -> new Block[] {Blocks.FERN, Blocks.SHORT_GRASS, Blocks.LARGE_FERN};
            default -> new Block[] {Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY, Blocks.LILY_OF_THE_VALLEY};
        };
    }
}
