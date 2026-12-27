package com.killclaude.playground;

import com.killclaude.world.ArenaSpawner;
import com.killclaude.world.Playground;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Entities that belong to one build of the playground: titles, targets, models on show. Each carries the number of the
 * build it was made in. A rebuild can't reach the ones in chunks that are asleep, so those go when they load.
 */
public final class PlaygroundEntities {
    private PlaygroundEntities() {}

    private static final String BUILD = "kc_build_";

    static void register(IEventBus gameBus) {
        gameBus.addListener((EntityJoinLevelEvent event) -> {
            if (event.loadedFromDisk() && event.getLevel() instanceof ServerLevel level && Playground.isPlayground(level) && isFixture(event.getEntity())
                    && !event.getEntity().getTags().contains(tag(level))) event.setCanceled(true);
        });
    }

    public static boolean isFixture(Entity entity) {
        return entity.getTags().contains(ArenaSpawner.FIXTURE);
    }

    private static String tag(ServerLevel level) {
        return BUILD + PlaygroundBuilder.state(level).build;
    }

    /** Puts an entity in the playground that stays until the next rebuild. */
    public static boolean add(ServerLevel level, Entity entity) {
        entity.addTag(ArenaSpawner.FIXTURE);
        entity.addTag(tag(level));
        return level.addFreshEntity(entity);
    }

    static void clear(ServerLevel level) {
        java.util.List<Entity> doomed = new java.util.ArrayList<>();
        for (Entity entity : level.getAllEntities()) if (isFixture(entity)) doomed.add(entity);
        doomed.forEach(Entity::discard);
    }

    /** Big flat text in the air, read from the side it faces. */
    static void text(ServerLevel level, Vec3 at, Direction facing, String text, double scale) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:text_display");
        tag.putString("text", Component.Serializer.toJson(Component.literal(text).withStyle(s -> s.withBold(true)), level.registryAccess()));
        tag.putString("billboard", "fixed");
        tag.putString("alignment", "center");
        tag.putInt("line_width", 1000);
        tag.putInt("background", 0);
        tag.putFloat("view_range", 3);
        CompoundTag brightness = new CompoundTag();
        brightness.putInt("sky", 15);
        brightness.putInt("block", 15);
        tag.put("brightness", brightness);
        CompoundTag transformation = new CompoundTag();
        transformation.put("translation", floats(0, 0, 0));
        transformation.put("left_rotation", floats(0, 0, 0, 1));
        transformation.put("scale", floats((float) scale, (float) scale, (float) scale));
        transformation.put("right_rotation", floats(0, 0, 0, 1));
        tag.put("transformation", transformation);
        Entity entity = EntityType.loadEntityRecursive(tag, level, e -> e);
        if (entity == null) return;
        entity.moveTo(at.x, at.y, at.z, facing.toYRot(), 0);
        add(level, entity);
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float value : values) list.add(FloatTag.valueOf(value));
        return list;
    }
}
