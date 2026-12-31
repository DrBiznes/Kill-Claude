package com.killclaude.ranch.sewing.look;

import static com.killclaude.ranch.sewing.look.ClothesPart.box;

import com.killclaude.subagent.ClothesTier;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The Scribe, of The Fine Print: black felt, gold and paper. */
final class InkClothes implements OutfitLook {
    @Override
    public List<ClothesPart> hat(ClothesTier tier) {
        return List.of(box(Blocks.BLACK_WOOL, 0, 0.8, 0, 8.4, 1.6, 6.8).dye(), box(Blocks.BLACK_WOOL, 0, 2, 0, 11.4, 0.8, 9.4).dye(), box(Blocks.GOLD_BLOCK, 0, 2.6, 0, 1.6, 0.6, 1.6),
                box(Blocks.GOLD_BLOCK, 4.4, 2.5, 2.6, 0.6, 0.4, 0.6), box(Blocks.GOLD_BLOCK, 5.9, 0.6, 2.6, 0.6, 3.6, 0.6), box(Blocks.WHITE_WOOL, -3.4, 3.8, 1, 0.6, 3.2, 1.2),
                box(Blocks.WHITE_WOOL, -4, 6, 1.6, 0.6, 3, 2.2), box(Blocks.WHITE_WOOL, -4.6, 8, 2.4, 0.5, 2.4, 1.6), box(Blocks.BLACK_CONCRETE, -3.4, 2.6, 0.6, 0.8, 0.8, 0.8));
    }

    @Override
    public Weave scarf(ClothesTier tier) {
        return new Weave(i -> i % 3 == 0 ? Stitch.of(Blocks.GOLD_BLOCK) : Stitch.cloth(Blocks.PURPLE_WOOL), List.of());
    }

    @Override
    public List<ClothesPart> back(ClothesTier tier) {
        return List.of(box(Blocks.WHITE_TERRACOTTA, 0, 7.4, 2, 10.6, 3, 3), box(Blocks.DARK_OAK_PLANKS, -6, 7.4, 2, 1.4, 1.4, 1.4), box(Blocks.DARK_OAK_PLANKS, 6, 7.4, 2, 1.4, 1.4, 1.4),
                box(Blocks.PURPLE_WOOL, 0, 7.4, 2, 1.4, 3.3, 3.3).dye(), box(Blocks.BOOKSHELF, 0, 3.2, 1.6, 7, 4.6, 2.6), box(Blocks.GOLD_BLOCK, 0, 3.2, 3.1, 1.4, 1.4, 0.5));
    }
}
