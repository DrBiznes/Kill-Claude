package com.killclaude.follower;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Volume;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Something wrong with a level that he stops at. Every work order is one by itself; a level names others with {@link Site#sights}.
 *
 * @param id what his lines about it are called
 * @param at in the level's coordinates
 */
public record Sight(String id, Vec3 at) {
    /** Everything in a level he may stop at. */
    public static List<Sight> in(Site site) {
        List<Sight> out = new ArrayList<>();
        site.sights.forEach((id, at) -> out.add(new Sight(id, at)));
        Volume volume = site.volume;
        for (var entry : volume.blockEntities().long2ObjectEntrySet()) {
            if (!entry.getValue().getBoolean("forged")) continue;
            String key = entry.getValue().getString("key");
            out.add(new Sight(key.substring(key.lastIndexOf('.') + 1), Vec3.atBottomCenterOf(BlockPos.of(entry.getLongKey()).below())));
        }
        return out;
    }
}
