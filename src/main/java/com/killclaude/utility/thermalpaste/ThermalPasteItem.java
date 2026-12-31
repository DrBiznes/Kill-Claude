package com.killclaude.utility.thermalpaste;

import com.killclaude.KillClaude;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.utility.UtilityItem;
import com.killclaude.utility.logicbomb.ThrownUtility;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Thermal Paste (docs/UTILITIES.md). */
public final class ThermalPasteItem extends UtilityItem {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<ThermalPasteEntity>> PASTE = ENTITIES.register("thermal_paste_puddle",
            () -> EntityType.Builder.<ThermalPasteEntity>of(ThermalPasteEntity::new, MobCategory.MISC)
                    .sized(0.3f, 0.2f).clientTrackingRange(6).updateInterval(2).noSave()
                    .build("thermal_paste_puddle"));

    private static final float SPEED = 1.0f;

    public ThermalPasteItem(Properties properties) {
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

    @Override
    protected Use use(ServerPlayer player, ItemStack stack, boolean secondary) {
        ThrownUtility.launch(player, new ThermalPasteEntity(PASTE.get(), player.level()), SPEED);
        KitFx.sound(player, SoundEvents.SNOWBALL_THROW, 0.8f, 0.8f);
        return Use.SPENT;
    }
}
