package com.killclaude.ranch.sewing.look;

import static com.killclaude.ranch.sewing.look.ClothesPart.box;

import com.killclaude.subagent.ClothesTier;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Snowbound, of Cold Storage: fur, wool and ice. */
final class FrostClothes implements OutfitLook {
    @Override
    public List<ClothesPart> hat(ClothesTier tier) {
        return List.of(box(Blocks.BLUE_WOOL, 0, 0.9, 0.6, 11, 1.8, 8).dye(), box(Blocks.BLUE_WOOL, 0, 2.8, 1, 8.6, 2, 6).dye(), box(Blocks.WHITE_WOOL, 0, 0.8, -3.9, 11.4, 2, 1.4),
                box(Blocks.WHITE_WOOL, -5.6, -2, -3.6, 1.6, 4.6, 1.6), box(Blocks.WHITE_WOOL, 5.6, -2, -3.6, 1.6, 4.6, 1.6), box(Blocks.BLUE_WOOL, -5.6, -2.4, 0.6, 1.2, 5, 7).dye(),
                box(Blocks.BLUE_WOOL, 5.6, -2.4, 0.6, 1.2, 5, 7).dye(), box(Blocks.BLUE_WOOL, 0, -2.4, 4.6, 11, 5.4, 1).dye(), box(Blocks.WHITE_WOOL, 0, 4.8, 1.6, 3, 2.4, 3));
    }

    @Override
    public Weave scarf(ClothesTier tier) {
        return new Weave(i -> i % 2 == 0 ? Stitch.cloth(Blocks.LIGHT_BLUE_WOOL) : Stitch.of(Blocks.WHITE_WOOL), List.of());
    }

    @Override
    public List<ClothesPart> back(ClothesTier tier) {
        return List.of(box(Blocks.PACKED_ICE, -3.4, 6, 1, 4, 3, 0.8), box(Blocks.PACKED_ICE, 3.4, 6, 1, 4, 3, 0.8), box(Blocks.BLUE_ICE, -7, 7.8, 1.3, 3.4, 4.6, 0.7).dye(),
                box(Blocks.BLUE_ICE, 7, 7.8, 1.3, 3.4, 4.6, 0.7).dye(), box(Blocks.PACKED_ICE, -9.6, 9.8, 1.5, 2, 4, 0.6), box(Blocks.PACKED_ICE, 9.6, 9.8, 1.5, 2, 4, 0.6),
                box(Blocks.SNOW_BLOCK, -5.4, 4.2, 1.2, 2.4, 1.6, 0.8), box(Blocks.SNOW_BLOCK, 5.4, 4.2, 1.2, 2.4, 1.6, 0.8), box(Blocks.SEA_LANTERN, 0, 5.8, 1, 1.6, 1.6, 1).glow());
    }
}
