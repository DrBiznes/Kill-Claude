package com.killclaude.enemy.boss;

import com.killclaude.rooms.level.Site;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/**
 * A mail sack, as it hangs on a post and as it sits over the head of whoever carries it: a pale block with a gold outline that
 * shows through everything, so nobody has to look for it. A stand-in until the Blockbench thread's sack comes (ENEMIES §8).
 */
public final class MailSack {
    private MailSack() {}

    public static final int GOLD = 0xFFD27A;

    /** The picture of one, so many blocks wide, with the middle of its foot at the entity's place. */
    public static CompoundTag tag(float wide) {
        CompoundTag tag = new CompoundTag(), shape = new CompoundTag();
        tag.putString("id", "minecraft:block_display");
        tag.put("block_state", NbtUtils.writeBlockState(Blocks.WHITE_WOOL.defaultBlockState()));
        shape.put("translation", floats(-wide / 2, 0, -wide / 2));
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        shape.put("scale", floats(wide, wide * 1.3f, wide));
        tag.put("transformation", shape);
        tag.putBoolean("Glowing", true);
        tag.putInt("glow_color_override", GOLD);
        tag.putInt("teleport_duration", 4);
        return tag;
    }

    /** Puts one over a player's head, where it rides along. The caller discards it. */
    public static @Nullable Entity over(ServerPlayer player) {
        CompoundTag tag = tag(0.7f);
        tag.getCompound("transformation").put("translation", floats(-0.35f, 0.25f, -0.35f));
        Entity sack = EntityType.loadEntityRecursive(tag, player.level(), e -> e);
        if (sack == null) return null;
        sack.moveTo(player.getX(), player.getY() + 2, player.getZ());
        sack.addTag(Site.RUN_TAG);
        player.level().addFreshEntity(sack);
        sack.startRiding(player, true);
        return sack;
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float value : values) list.add(FloatTag.valueOf(value));
        return list;
    }
}
