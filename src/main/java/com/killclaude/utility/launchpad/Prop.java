package com.killclaude.utility.launchpad;

import com.killclaude.rooms.level.Site;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * A block display that stands in for a model that isn't made yet, for Launch Pad and Push to Prod. It is never wanted back from
 * disk: one that a crash left behind is turned away when its chunk loads.
 */
public final class Prop {
    private Prop() {}

    public static final String TAG = "kc_utility_prop";

    static void register() {
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> {
            if (event.loadedFromDisk() && event.getEntity().getTags().contains(TAG)) event.setCanceled(true);
        });
    }

    /**
     * @param at     the middle of its underside
     * @param glow   the colour of its outline, or -1 for none
     */
    public static Display.BlockDisplay show(ServerLevel level, BlockState state, Vec3 at, float width, float height, float depth, int glow) {
        Display.BlockDisplay prop = EntityType.BLOCK_DISPLAY.create(level);
        prop.moveTo(at.x, at.y, at.z, 0, 0);
        CompoundTag tag = prop.saveWithoutId(new CompoundTag());
        tag.put("block_state", NbtUtils.writeBlockState(state));
        tag.putInt("teleport_duration", 1);
        CompoundTag shape = new CompoundTag();
        shape.put("translation", floats(-width / 2, 0, -depth / 2));
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("scale", floats(width, height, depth));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        tag.put("transformation", shape);
        if (glow >= 0) tag.putInt("glow_color_override", glow);
        prop.load(tag);
        prop.setGlowingTag(glow >= 0);
        prop.addTag(TAG);
        prop.addTag(Site.RUN_TAG);
        level.addFreshEntity(prop);
        return prop;
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float value : values) list.add(FloatTag.valueOf(value));
        return list;
    }
}
