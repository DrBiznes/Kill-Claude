package com.killclaude.rooms.level.show;

import com.killclaude.mixin.DisplayAccess;
import com.killclaude.rooms.level.LiveSite;
import com.mojang.math.Transformation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Something to look at that moves smoothly: a vanilla display entity the server poses now and then, and clients fill in between. */
public final class Prop {
    private final LiveSite site;
    private final @Nullable Entity entity;
    private final Vec3 home;

    private Prop(LiveSite site, CompoundTag tag, String name, Vec3 home, Vector3f scale) {
        this.site = site;
        this.home = home;
        CompoundTag light = new CompoundTag();
        light.putInt("sky", 15);
        light.putInt("block", 15);
        tag.put("brightness", light);
        tag.putFloat("view_range", 3f);
        this.entity = site.spawnDisplay(tag, name, home);
        pose(home, new Quaternionf(), scale, 0);
    }

    /** An item with its middle at {@code at}. A block's item is as big as the block at scale 1. */
    public static Prop item(LiveSite site, String name, ItemStack stack, Vec3 at, float scale) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:item_display");
        tag.put("item", stack.save(site.level.registryAccess()));
        return new Prop(site, tag, name, at, new Vector3f(scale));
    }

    /** A block with its lowest corner at {@code at}. */
    public static Prop block(LiveSite site, String name, BlockState state, Vec3 at, Vector3f scale) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:block_display");
        tag.put("block_state", NbtUtils.writeBlockState(state));
        return new Prop(site, tag, name, at, scale);
    }

    /** Goes there over so many ticks. {@code at} is in the site's coordinates and should stay within a few chunks of home. */
    public void pose(Vec3 at, Quaternionf turn, Vector3f scale, int ticks) {
        if (!(entity instanceof Display display)) return;
        DisplayAccess access = (DisplayAccess) display;
        access.killclaude$setTransformation(new Transformation(at.subtract(home).toVector3f(), turn, scale, null));
        access.killclaude$setInterpolationDuration(ticks);
        access.killclaude$setInterpolationDelay(0);
    }

    public boolean gone() {
        return entity == null || entity.isRemoved();
    }

    public void discard() {
        if (entity != null) entity.discard();
    }
}
