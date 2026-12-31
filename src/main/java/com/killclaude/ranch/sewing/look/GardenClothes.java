package com.killclaude.ranch.sewing.look;

import static com.killclaude.ranch.sewing.look.ClothesPart.box;

import com.killclaude.subagent.ClothesTier;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The Gardener, of The Terraces: moss, leaves and blossoms. */
final class GardenClothes implements OutfitLook {
    @Override
    public List<ClothesPart> hat(ClothesTier tier) {
        return List.of(box(Blocks.AZALEA_LEAVES, 0, 0.6, -3.2, 9.4, 1.2, 1.2), box(Blocks.AZALEA_LEAVES, 0, 0.6, 3.2, 9.4, 1.2, 1.2), box(Blocks.AZALEA_LEAVES, -4.1, 0.6, 0, 1.2, 1.2, 5.4),
                box(Blocks.AZALEA_LEAVES, 4.1, 0.6, 0, 1.2, 1.2, 5.4), box(Blocks.PINK_WOOL, -3.2, 1.6, -3.3, 1.8, 1.6, 1.4).dye(), box(Blocks.YELLOW_WOOL, 0, 1.9, -3.4, 2.1, 2, 1.5),
                box(Blocks.WHITE_WOOL, 3.2, 1.6, -3.3, 1.8, 1.6, 1.4), box(Blocks.LIGHT_BLUE_WOOL, -3.8, 1.5, 2.6, 1.6, 1.4, 1.6),
                box(Blocks.PINK_WOOL, 3.8, 1.5, 2.4, 1.6, 1.4, 1.6).dye(), box(Blocks.OAK_LEAVES, 1.4, 3.2, -3.2, 2, 1.6, 0.6));
    }

    @Override
    public Weave scarf(ClothesTier tier) {
        return new Weave(i -> i % 4 == 2 ? Stitch.cloth(Blocks.PINK_WOOL) : Stitch.of(Blocks.MOSS_BLOCK), List.of());
    }

    @Override
    public List<ClothesPart> back(ClothesTier tier) {
        return List.of(box(Blocks.AZALEA_LEAVES, 0, 6.4, 0.5, 9.6, 2.4, 0.8), box(Blocks.OAK_LEAVES, 0, 4, 1.1, 10.6, 2.6, 0.8), box(Blocks.AZALEA_LEAVES, -2.8, 1.6, 1.8, 4.4, 2.4, 0.8),
                box(Blocks.AZALEA_LEAVES, 2.8, 1.6, 1.8, 4.4, 2.4, 0.8), box(Blocks.FLOWERING_AZALEA_LEAVES, 0, 1, 2.1, 2.4, 2, 0.8).dye(),
                box(Blocks.PINK_WOOL, 0, 7.4, 1, 2, 1.6, 0.8).dye());
    }
}
