package com.killclaude.ranch.sewing.look;

import static com.killclaude.ranch.sewing.look.ClothesPart.box;

import com.killclaude.subagent.ClothesTier;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The Sandcastle, of The Sandbox: a bucket, a towel and a shell. */
final class SandClothes implements OutfitLook {
    @Override
    public List<ClothesPart> hat(ClothesTier tier) {
        return List.of(box(Blocks.CYAN_CONCRETE, 0, 0.6, 0, 11, 1.2, 8.8).dye(), box(Blocks.CYAN_CONCRETE, 0, 3.4, 0, 9, 4.6, 7).dye(), box(Blocks.LIGHT_BLUE_CONCRETE, 0, 6, 0, 8, 0.8, 6),
                box(Blocks.RED_CONCRETE, -5.6, 4.2, 0, 0.8, 0.8, 1.4), box(Blocks.RED_CONCRETE, 5.6, 4.2, 0, 0.8, 0.8, 1.4), box(Blocks.RED_CONCRETE, 0, 8.2, 0, 11, 0.8, 0.8),
                box(Blocks.RED_CONCRETE, -5.4, 6.2, 0, 0.8, 4.4, 0.8), box(Blocks.RED_CONCRETE, 5.4, 6.2, 0, 0.8, 4.4, 0.8), box(Blocks.SANDSTONE, 2, 7, -1, 2.4, 1.6, 2.4));
    }

    @Override
    public Weave scarf(ClothesTier tier) {
        return new Weave(i -> i % 3 == 0 ? Stitch.of(Blocks.WHITE_WOOL) : i % 3 == 1 ? Stitch.cloth(Blocks.CYAN_WOOL) : Stitch.of(Blocks.YELLOW_WOOL), List.of());
    }

    @Override
    public List<ClothesPart> back(ClothesTier tier) {
        return List.of(box(Blocks.SANDSTONE, 0, 4.4, 1.6, 8, 7.4, 2.6), box(Blocks.PINK_TERRACOTTA, 0, 4.4, 3.1, 6, 6, 0.8).dye(), box(Blocks.WHITE_TERRACOTTA, -2, 4.4, 3.7, 0.8, 5.4, 0.5),
                box(Blocks.WHITE_TERRACOTTA, 0, 4.4, 3.7, 0.8, 6, 0.5), box(Blocks.WHITE_TERRACOTTA, 2, 4.4, 3.7, 0.8, 5.4, 0.5), box(Blocks.CYAN_WOOL, -3.4, 7, 0.5, 1, 3.4, 1).dye(),
                box(Blocks.CYAN_WOOL, 3.4, 7, 0.5, 1, 3.4, 1).dye(), box(Blocks.RED_WOOL, 4.4, 9.4, 1.6, 0.6, 4, 0.6), box(Blocks.RED_WOOL, 5.4, 10.8, 1.6, 2, 1.2, 0.5));
    }
}
