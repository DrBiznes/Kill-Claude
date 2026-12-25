package com.killclaude.rooms;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.Nullable;

/** Stamps a baked room into a level. No rotation yet: that arrives with wing chaining (ROOM_KIT §7b). */
public final class RoomStamper {
    private RoomStamper() {}

    /**
     * @param origin where the room's local (0, 0, 0) goes
     * @param box    everything the structure covers
     */
    public record Placed(BlockPos origin, BoundingBox box) {
        public BlockPos toWorld(BlockPos local) {
            return origin.offset(local);
        }
    }

    /** @return null if the structure is missing */
    public static @Nullable Placed stamp(ServerLevel level, RoomLibrary.Skin skin, BlockPos origin) {
        Optional<StructureTemplate> template = level.getStructureManager().get(skin.structure());
        if (template.isEmpty()) return null;
        BlockPos corner = origin.offset(skin.origin());
        // Shapes are fixed up after placing (stairs meet at corners, panes join), so knownShape stays off.
        template.get().placeInWorld(level, corner, corner, new StructurePlaceSettings(), level.getRandom(), Block.UPDATE_CLIENTS);
        return new Placed(origin, BoundingBox.fromCorners(corner, corner.offset(skin.size()).offset(-1, -1, -1)));
    }
}
