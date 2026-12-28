package com.killclaude.world.hub;

import com.killclaude.KillClaude;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Items that are only for looking at: the weapons on the hub's racks and the one a weapon shrine has in hand. Minecraft's own
 * display entities, as types of ours that are never saved with the world, so none can be left over.
 */
public final class HubShows {
    private HubShows() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Display.ItemDisplay>> RACKED = ENTITIES.register("racked_item",
            () -> EntityType.Builder.<Display.ItemDisplay>of(Display.ItemDisplay::new, MobCategory.MISC).sized(0, 0).fireImmune().noSave().clientTrackingRange(6).updateInterval(20).build("killclaude:racked_item"));

    static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
    }

    /** An item flat against a wall that faces east; {@code at} is its middle. */
    static void hang(ServerLevel level, Vec3 at, ItemStack stack) {
        show(level, at, 90, 0, 0.8f, stack);
    }

    /** An item in the air, turned like an entity looking that way. A later {@link #glide} moves it smoothly. */
    public static Display.ItemDisplay show(ServerLevel level, Vec3 at, float yaw, float pitch, float size, ItemStack stack) {
        Display.ItemDisplay shown = new Display.ItemDisplay(RACKED.get(), level);
        CompoundTag tag = look(size, size, size);
        tag.put("item", stack.save(level.registryAccess()));
        tag.putString("item_display", "fixed");
        tag.putInt("teleport_duration", 7);
        shown.load(tag);
        shown.moveTo(at.x, at.y, at.z, yaw, pitch);
        level.addFreshEntity(shown);
        return shown;
    }

    public static void glide(Display.ItemDisplay shown, Vec3 to) {
        shown.setPos(to);
        shown.hasImpulse = true;
    }

    private static CompoundTag look(float x, float y, float z) {
        CompoundTag tag = new CompoundTag(), shape = new CompoundTag(), bright = new CompoundTag();
        shape.put("translation", floats(0, 0, 0));
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        shape.put("scale", floats(x, y, z));
        tag.put("transformation", shape);
        bright.putInt("block", 15);
        bright.putInt("sky", 15);
        tag.put("brightness", bright);
        return tag;
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float v : values) list.add(FloatTag.valueOf(v));
        return list;
    }
}
