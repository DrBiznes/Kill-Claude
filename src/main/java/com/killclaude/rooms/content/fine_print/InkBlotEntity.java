package com.killclaude.rooms.content.fine_print;

import com.killclaude.KillClaude;
import com.killclaude.rooms.level.Site;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/**
 * A blot of ink in the air, for the Parry quest (docs/SUBAGENTS.md §4). It is a living entity so that every weapon and a bare hand
 * find it by themselves, but it has no health: a hit only says who struck it, and sets off no item. Whoever flings it moves it.
 */
public class InkBlotEntity extends LivingEntity {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<InkBlotEntity>> TYPE = ENTITIES.register("ink_blot",
            () -> EntityType.Builder.<InkBlotEntity>of(InkBlotEntity::new, MobCategory.MISC)
                    .sized(0.8f, 0.8f).clientTrackingRange(8).updateInterval(1).noSave().fireImmune().build("ink_blot"));

    static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(TYPE.get(), LivingEntity.createLivingAttributes().build()));
    }

    private @Nullable ServerPlayer struck;

    public InkBlotEntity(EntityType<? extends InkBlotEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** A new one with its middle at {@code middle}, already in the world. */
    public static InkBlotEntity fling(Level level, Vec3 middle) {
        InkBlotEntity blot = new InkBlotEntity(TYPE.get(), level);
        blot.addTag(Site.RUN_TAG);
        blot.moveMiddle(middle);
        level.addFreshEntity(blot);
        return blot;
    }

    public void moveMiddle(Vec3 middle) {
        setPos(middle.x, middle.y - getBbHeight() / 2, middle.z);
    }

    /** Who hit it first, or null. */
    public @Nullable ServerPlayer struck() {
        return struck;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && struck == null && source.getEntity() instanceof ServerPlayer player) struck = player;
        return false;
    }

    @Override
    public void travel(Vec3 input) {}

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public void push(Entity other) {}

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return List.of();
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {}

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }
}
