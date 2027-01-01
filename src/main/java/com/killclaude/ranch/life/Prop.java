package com.killclaude.ranch.life;

import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Something that belongs to what the pets are doing: a block, an item or a model of ours of any size, turned any way, seen by everybody and in nobody's way. Make it
 * with {@link Activity#prop}: it is gone when the activity is. Its position is its middle, but a {@link #model} stands on it and turns about its foot.
 */
public final class Prop extends Entity {
    private static final EntityDataAccessor<BlockState> BLOCK = SynchedEntityData.defineId(Prop.class, EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(Prop.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Vector3f> SIZE = SynchedEntityData.defineId(Prop.class, EntityDataSerializers.VECTOR3);
    /** Pitch, yaw and roll in degrees. */
    private static final EntityDataAccessor<Vector3f> TURN = SynchedEntityData.defineId(Prop.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<String> MODEL = SynchedEntityData.defineId(Prop.class, EntityDataSerializers.STRING);
    /** Which one of its loads is seen, or nothing. */
    private static final EntityDataAccessor<String> LOAD = SynchedEntityData.defineId(Prop.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> LOOP = SynchedEntityData.defineId(Prop.class, EntityDataSerializers.STRING);
    /** What it does once, and before it a number that is another each time. */
    private static final EntityDataAccessor<String> PLAY = SynchedEntityData.defineId(Prop.class, EntityDataSerializers.STRING);
    /** From here to where its line ends, nought for no line. */
    private static final EntityDataAccessor<Vector3f> LINE = SynchedEntityData.defineId(Prop.class, EntityDataSerializers.VECTOR3);
    /** The pet that has it, or -1, and how far before it and over its feet it is and how it is turned to it. */
    private static final EntityDataAccessor<Integer> HOLDER = SynchedEntityData.defineId(Prop.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> HOLD = SynchedEntityData.defineId(Prop.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> TOUCH = SynchedEntityData.defineId(Prop.class, EntityDataSerializers.BOOLEAN);

    /** On the client: how it was turned and how big it was at the last tick, and is at this one. */
    private Vector3f turned = new Vector3f(), turns = new Vector3f(), was = new Vector3f(1), is = new Vector3f(1);
    private boolean ticked;
    private @Nullable Consumer<ServerPlayer> touch;

    public Prop(EntityType<? extends Prop> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
        setNoGravity(true);
    }

    static Prop make(Meadow meadow, Vec3 middle) {
        Prop prop = new Prop(LifeModule.PROP.get(), meadow.level);
        prop.moveTo(middle.x, middle.y, middle.z, 0, 0);
        return prop;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BLOCK, Blocks.AIR.defaultBlockState());
        builder.define(ITEM, ItemStack.EMPTY);
        builder.define(SIZE, new Vector3f(1));
        builder.define(TURN, new Vector3f());
        builder.define(MODEL, "");
        builder.define(LOAD, "");
        builder.define(LOOP, "idle");
        builder.define(PLAY, "");
        builder.define(LINE, new Vector3f());
        builder.define(TOUCH, false);
        builder.define(HOLDER, -1);
        builder.define(HOLD, new Vector3f());
    }

    /** As a block, one block big until {@link #size}. */
    public Prop block(BlockState state) {
        entityData.set(ITEM, ItemStack.EMPTY);
        entityData.set(BLOCK, state);
        return this;
    }

    public Prop block(Block block) {
        return block(block.defaultBlockState());
    }

    /** As an item, as it hangs in a frame: half a block big until {@link #size}. */
    public Prop item(ItemStack stack) {
        entityData.set(BLOCK, Blocks.AIR.defaultBlockState());
        entityData.set(ITEM, stack);
        return this;
    }

    /** As one of our models, {@code ranch_drum} (docs/ENEMIES.md §8, "The ranch's models"). It stands on its position. */
    public Prop model(String name) {
        entityData.set(MODEL, name);
        return this;
    }

    /** As what a Subagent turns into or brings, painted like that one: {@code saw}, {@code shield}, {@code vending}, {@code can}, {@code flower}. */
    public Prop shape(String shape, HomePet like) {
        return model("subagent_" + shape + "/" + like.skin().id());
    }

    /** Which of its bones {@code load_1} and so on is seen: the crate's apples, its carrots, or nothing in it. */
    public Prop load(int which) {
        entityData.set(LOAD, "load_" + which);
        return this;
    }

    /** What the model does over and over. */
    public Prop loop(String animation) {
        entityData.set(LOOP, animation);
        return this;
    }

    /** The model does this once. */
    public Prop play(String animation) {
        entityData.set(PLAY, tickCount + ":" + animation);
        return this;
    }

    /** From the model's bone {@code tip} a thin line hangs to there. Null for none. Say it each tick for one that moves. */
    public Prop line(@Nullable Vec3 to) {
        entityData.set(LINE, to == null ? new Vector3f() : to.subtract(position()).toVector3f());
        return this;
    }

    /** Before that pet, which looks the same way as the model does then. In blocks from the middle of its feet. Say it each tick. */
    public Prop held(HomePet pet, double before, double up, double yaw, double pitch, double roll) {
        to(pet.position().add(Vec3.directionFromRotation(0, pet.getYRot()).scale(before)).add(0, up, 0)).turn(pet.getYRot() + yaw, pitch, roll);
        entityData.set(HOLD, new Vector3f((float) before, (float) up, (float) yaw));
        entityData.set(HOLDER, pet.getId());
        return this;
    }

    /** On the client: who holds it, or null. A pet is drawn a little behind where the server has it, and what it holds has to be there too. */
    public @Nullable HomePet holder() {
        int id = entityData.get(HOLDER);
        return id >= 0 && level().getEntity(id) instanceof HomePet pet ? pet : null;
    }

    /** Before it, over its feet, and turned to it in degrees. */
    public Vector3f hold() {
        return entityData.get(HOLD);
    }

    /** How often as long, high and wide it is along its own x, y and z. */
    public Prop size(double x, double y, double z) {
        entityData.set(SIZE, new Vector3f((float) x, (float) y, (float) z));
        return this;
    }

    public Prop size(double all) {
        return size(all, all, all);
    }

    /** In degrees, about its middle. Yaw as an entity's: 0 is south, 90 west. Say it each tick for one that turns; more than a full turn is fine. */
    public Prop turn(double yaw, double pitch, double roll) {
        entityData.set(TURN, new Vector3f((float) pitch, (float) yaw, (float) roll));
        return this;
    }

    /** Its middle is there now. Say it each tick for one that moves. */
    public Prop to(Vec3 middle) {
        setPos(middle);
        entityData.set(HOLDER, -1);
        return this;
    }

    /** Anybody can click on it from now on, whatever they hold. This happens then, on the server. */
    public Prop onTouch(Consumer<ServerPlayer> what) {
        touch = what;
        entityData.set(TOUCH, true);
        return this;
    }

    public BlockState block() {
        return entityData.get(BLOCK);
    }

    public ItemStack item() {
        return entityData.get(ITEM);
    }

    /** Its name, or nothing. */
    public String model() {
        return entityData.get(MODEL);
    }

    public String load() {
        return entityData.get(LOAD);
    }

    public String loop() {
        return entityData.get(LOOP);
    }

    public String play() {
        return entityData.get(PLAY);
    }

    /** From where it is, or null without a line. */
    public @Nullable Vector3f line() {
        Vector3f line = entityData.get(LINE);
        return line.lengthSquared() == 0 ? null : line;
    }

    public Vector3f turned(float partial) {
        return new Vector3f(turned).lerp(turns, partial);
    }

    public Vector3f sized(float partial) {
        return new Vector3f(was).lerp(is, partial);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        turned = ticked ? turns : entityData.get(TURN);
        turns = entityData.get(TURN);
        was = ticked ? is : entityData.get(SIZE);
        is = entityData.get(SIZE);
        ticked = true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!entityData.get(TOUCH)) return InteractionResult.PASS;
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer server && touch != null && !server.isSpectator()) touch.accept(server);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isPickable() {
        return entityData.get(TOUCH) && !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
