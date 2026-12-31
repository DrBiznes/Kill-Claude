package com.killclaude.utility.logicbomb;

import com.killclaude.KillClaude;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.utility.UtilityItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Logic Bomb (docs/UTILITIES.md): LMB throws a charge that sticks, RMB sets off all of yours at once. An empty slot can't be
 * right-clicked, so throwing the last one leaves a detonator in it until nothing is out.
 */
public final class LogicBombItem extends UtilityItem {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<LogicBombEntity>> CHARGE = ENTITIES.register("logic_bomb_charge",
            () -> EntityType.Builder.<LogicBombEntity>of(LogicBombEntity::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f).clientTrackingRange(6).updateInterval(1).noSave()
                    .build("logic_bomb_charge"));

    /** So many of one player's are out at most: one more and the oldest is gone. */
    public static final int MAX_OUT = 10;
    private static final float SPEED = 1.25f;
    private static final String DETONATOR = "kc_detonator";

    public LogicBombItem(Properties properties) {
        super(properties);
    }

    /** Its own registries and listeners; {@code UtilityModule} calls it once. */
    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
    }

    @Override
    public boolean thrown() {
        return true;
    }

    /** RMB sets them off. */
    @Override
    public boolean hasSecondary() {
        return true;
    }

    public static boolean isDetonator(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBoolean(DETONATOR);
    }

    /** A player's charges in their level, oldest first. */
    public static List<LogicBombEntity> charges(ServerPlayer player) {
        List<LogicBombEntity> out = new ArrayList<>(player.serverLevel().getEntities(CHARGE.get(), e -> e.isAlive() && e.getOwner() == player));
        out.sort(Comparator.comparingInt((LogicBombEntity e) -> e.age).reversed());
        return out;
    }

    @Override
    protected Use use(ServerPlayer player, ItemStack stack, boolean secondary) {
        if (secondary) {
            List<LogicBombEntity> out = charges(player);
            if (out.isEmpty()) return Use.FAILED;
            KitFx.sound(player, SoundEvents.LEVER_CLICK, 0.8f, 1.8f);
            out.forEach(LogicBombEntity::detonate);
            if (isDetonator(stack)) stack.setCount(0);
            return Use.FREE;
        }
        if (isDetonator(stack)) return Use.FAILED;
        List<LogicBombEntity> out = charges(player);
        if (out.size() >= MAX_OUT) out.get(0).discard();
        ThrownUtility.launch(player, new LogicBombEntity(CHARGE.get(), player.level()), SPEED);
        KitFx.sound(player, SoundEvents.SNOWBALL_THROW, 0.8f, 0.7f);
        if (stack.getCount() > 1 || player.getAbilities().instabuild) return Use.SPENT;
        // The last one: the slot keeps the button.
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(DETONATOR, true);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        player.getCooldowns().addCooldown(this, 5);
        noteUse(player);
        return Use.FREE;
    }

    /** A detonator with nothing left to set off goes. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (level instanceof ServerLevel && holder instanceof ServerPlayer player && isDetonator(stack) && charges(player).isEmpty()) stack.setCount(0);
    }

    @Override
    public Component getName(ItemStack stack) {
        return isDetonator(stack) ? Component.translatable(getDescriptionId() + ".detonator") : super.getName(stack);
    }
}
