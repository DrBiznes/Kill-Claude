package com.killclaude.world.hub;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.hub.HubLayout;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Things in the hub that are only for looking at: the light in the open gate and the weapons on the racks. Minecraft's own
 * display entities, as types of ours that are never saved with the world, so none can be left over.
 */
public final class HubShows {
    private HubShows() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Display.BlockDisplay>> LIGHT = ENTITIES.register("gate_light",
            () -> EntityType.Builder.<Display.BlockDisplay>of(Display.BlockDisplay::new, MobCategory.MISC).sized(0, 0).fireImmune().noSave().clientTrackingRange(16).updateInterval(20).build("killclaude:gate_light"));

    public static final DeferredHolder<EntityType<?>, EntityType<Display.ItemDisplay>> RACKED = ENTITIES.register("racked_item",
            () -> EntityType.Builder.<Display.ItemDisplay>of(Display.ItemDisplay::new, MobCategory.MISC).sized(0, 0).fireImmune().noSave().clientTrackingRange(6).updateInterval(20).build("killclaude:racked_item"));

    static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
    }

    private static final int ACROSS = 3, UP = 4;
    /** Ticks from one row of the light to the next: it fills from the ground. */
    private static final int ROW_TICKS = 8;

    /**
     * The gate's light, as a portal everybody knows but in panes several blocks wide. Real portal blocks would carry people off.
     *
     * @param open for how many ticks the gate has been open, or -1
     */
    static void light(ServerLevel level, HubLayout layout, int open) {
        Vec3 middle = layout.world(layout.gateMiddle());
        if (!level.isPositionEntityTicking(BlockPos.containing(middle))) return;
        List<? extends Entity> panes = level.getEntities(EntityTypeTest.forClass(Display.BlockDisplay.class), AABB.ofSize(middle, layout.wide() + 4, layout.tall() + 4, 6), e -> e.getType() == LIGHT.get());
        if (open < 0) {
            panes.forEach(Entity::discard);
            return;
        }
        double w = layout.wide() / ACROSS, h = layout.tall() / UP;
        int rows = Math.min(UP, open / ROW_TICKS + 1);
        for (int i = panes.size(); i < rows * ACROSS; i++) {
            Display.BlockDisplay pane = LIGHT.get().create(level);
            if (pane == null) return;
            CompoundTag tag = look((float) w, (float) h, 1);
            tag.put("block_state", NbtUtils.writeBlockState(Blocks.NETHER_PORTAL.defaultBlockState()));
            tag.putFloat("view_range", 4);
            pane.load(tag);
            pane.moveTo(middle.x - layout.wide() / 2 + i % ACROSS * w, middle.y - layout.tall() / 2 + i / ACROSS * h, middle.z - 0.5);
            level.addFreshEntity(pane);
            if (i % ACROSS == 0) level.playSound(null, middle.x, pane.getY(), middle.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 3, 0.6f + 0.2f * (i / ACROSS));
        }
    }

    /** An item flat against a wall that faces east; {@code at} is its middle. */
    static void hang(ServerLevel level, Vec3 at, ItemStack stack) {
        Display.ItemDisplay shown = RACKED.get().create(level);
        if (shown == null) return;
        CompoundTag tag = look(0.8f, 0.8f, 0.8f);
        tag.put("item", stack.save(level.registryAccess()));
        tag.putString("item_display", "fixed");
        shown.load(tag);
        shown.moveTo(at.x, at.y, at.z, 90, 0);
        level.addFreshEntity(shown);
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
