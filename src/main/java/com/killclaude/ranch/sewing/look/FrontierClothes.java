package com.killclaude.ranch.sewing.look;

import static com.killclaude.ranch.sewing.look.ClothesPart.box;

import com.killclaude.subagent.ClothesTier;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The Deputy, of The Frontier: felt, leather and a star. */
final class FrontierClothes implements OutfitLook {
    @Override
    public List<ClothesPart> hat(ClothesTier tier) {
        return List.of(box(Blocks.BROWN_WOOL, 0, 0.4, 0, 13, 0.8, 9.6), box(Blocks.BROWN_WOOL, -6, 1.3, 0, 1.6, 1.2, 8), box(Blocks.BROWN_WOOL, 6, 1.3, 0, 1.6, 1.2, 8),
                box(Blocks.BROWN_WOOL, 0, 2.8, 0, 7, 4, 6), box(Blocks.BLACK_WOOL, 0, 1.6, 0, 7.4, 1.2, 6.4).dye(), box(Blocks.GOLD_BLOCK, 0, 2.2, -3.4, 2, 2, 0.6).glow(),
                box(Blocks.BROWN_WOOL, -2, 5.4, 0, 2.6, 1.4, 6), box(Blocks.BROWN_WOOL, 2, 5.4, 0, 2.6, 1.4, 6));
    }

    @Override
    public Weave scarf(ClothesTier tier) {
        return new Weave(i -> i % 4 == 1 ? Stitch.of(Blocks.WHITE_WOOL) : Stitch.cloth(Blocks.RED_WOOL), List.of());
    }

    @Override
    public List<ClothesPart> back(ClothesTier tier) {
        return List.of(box(Blocks.BROWN_WOOL, 0, 3.4, 1.4, 7, 5.6, 2.4).dye(), box(Blocks.HAY_BLOCK, 0, 7.6, 1.8, 11, 3, 3), box(Blocks.BLACK_WOOL, -3, 7.6, 1.8, 0.8, 3.3, 3.3),
                box(Blocks.BLACK_WOOL, 3, 7.6, 1.8, 0.8, 3.3, 3.3), box(Blocks.IRON_BLOCK, 2.6, 3, 3, 2, 2.4, 1), box(Blocks.GOLD_BLOCK, -2, 4.4, 2.8, 1.2, 1.2, 0.5));
    }
}
