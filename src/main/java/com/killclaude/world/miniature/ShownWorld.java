package com.killclaude.world.miniature;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.killclaude.KillClaude;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The next world as the Keeper shows it between two layers (docs/CAMERA.md §4d): the pedestal {@code world_pedestal} with the
 * workshop's model of the world on it, {@link #SCALE} times as big. It stands where its pedestal does, and its yaw is the way the
 * front of the model faces.
 */
public class ShownWorld extends Entity {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ShownWorld>> TYPE = ENTITIES.register("shown_world",
            () -> EntityType.Builder.<ShownWorld>of(ShownWorld::new, MobCategory.MISC).sized(1.5f, 3f).clientTrackingRange(8).noSave().noSummon().build("shown_world"));

    /** How big the model is, against its size on the worktable. */
    public static final float SCALE = 1.5f;
    /** The top of the pedestal above its floor, in blocks: the worktable's height. The model stands there. */
    public static final double PEDESTAL_TOP = 12 / 16.0;
    /** How long the Keeper's {@code unpack} takes, and the model to grow. */
    public static final int UNPACK_TICKS = 40;
    /** For a model with no {@code intake} bone, in its own pixels. */
    private static final Vec3 NO_BONE = new Vec3(0, 12, 0);

    private static final EntityDataAccessor<String> WORLD = SynchedEntityData.defineId(ShownWorld.class, EntityDataSerializers.STRING);
    private static final Map<String, Vec3> PIVOTS = new ConcurrentHashMap<>();

    public ShownWorld(EntityType<? extends ShownWorld> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
    }

    /** The id of the world shown, as in {@link MiniWorld}. */
    public void world(String world) {
        this.entityData.set(WORLD, world);
    }

    public String world() {
        return this.entityData.get(WORLD);
    }

    /** Where the party streams into the model, in the world. */
    public Vec3 intake() {
        return pointOf(PIVOTS.computeIfAbsent(world(), ShownWorld::pivot));
    }

    /** Where a point of the model's file is in the world, once the model is all there. @param pixels as the file has it */
    public Vec3 pointOf(Vec3 pixels) {
        // GeckoLib mirrors x.
        Vector3f at = onPedestal(1).transformPosition(new Vector3f((float) -pixels.x, (float) pixels.y, (float) pixels.z).div(16));
        return position().add(at.x, at.y, at.z);
    }

    /** From this entity to its pedestal, as it is drawn. A model looks north. */
    public Matrix4f pedestal() {
        return new Matrix4f().rotateY((float) Math.toRadians(180 - getYRot()));
    }

    /** From this entity to the model, as it is drawn, in blocks. @param grown how much of it is there, 1 for all */
    public Matrix4f onPedestal(float grown) {
        return pedestal().translate(0, (float) PEDESTAL_TOP, 0).scale(SCALE * grown);
    }

    /** The model is wider than what it stands on. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1);
    }

    /** The {@code intake} bone's pivot in the model file. The server has the file too: it is in the jar. */
    private static Vec3 pivot(String world) {
        String file = "/assets/" + KillClaude.MODID + "/geo/block/world_" + world + ".geo.json";
        try (InputStream in = ShownWorld.class.getResourceAsStream(file)) {
            if (in == null) return NO_BONE;
            JsonObject geometry = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
                    .getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            for (JsonElement element : geometry.getAsJsonArray("bones")) {
                JsonObject bone = element.getAsJsonObject();
                if (!bone.get("name").getAsString().equals("intake") || !bone.has("pivot")) continue;
                var at = bone.getAsJsonArray("pivot");
                return new Vec3(at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble());
            }
        } catch (Exception e) {
            KillClaude.LOGGER.warn("[miniature] no intake read from {}", file, e);
        }
        return NO_BONE;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(WORLD, "");
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
