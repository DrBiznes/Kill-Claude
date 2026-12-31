package com.killclaude.utility.safemode;

import com.killclaude.KillClaude;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.utility.UtilityItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Safe Mode (docs/UTILITIES.md): a dome on the floor where you stand. Enemy shots from outside die on it; shots of players, and of
 * whatever stands inside, go out. It stays put, and friends can stand in it.
 */
public final class SafeModeItem extends UtilityItem {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    /** Sized as the dome, so that it is drawn for as long as any of it is in view. Never saved. */
    public static final DeferredHolder<EntityType<?>, EntityType<SafeModeDomeEntity>> DOME = ENTITIES.register("safe_mode_dome",
            () -> EntityType.Builder.<SafeModeDomeEntity>of(SafeModeDomeEntity::new, MobCategory.MISC)
                    .sized((float) SafeModeDomeEntity.RADIUS * 2, (float) SafeModeDomeEntity.RADIUS).clientTrackingRange(8).updateInterval(20)
                    .noSave().noSummon().fireImmune().build("safe_mode_dome"));

    public SafeModeItem(Properties properties) {
        super(properties);
    }

    /** Its own registries and listeners; {@code UtilityModule} calls it once. */
    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        // Before a shot moves, so that it never gets to hit anybody inside; and after, for what flies an arc of its own.
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Pre event) -> {
            if (SafeModeDomeEntity.stopsBefore(event.getEntity())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post event) -> SafeModeDomeEntity.stopsAfter(event.getEntity()));
    }

    @Override
    protected Use use(ServerPlayer player, ItemStack stack, boolean secondary) {
        ServerLevel level = player.serverLevel();
        // On the floor, also for somebody who is in the air.
        Vec3 feet = player.position();
        HitResult down = level.clip(new ClipContext(feet.add(0, 0.1, 0), feet.subtract(0, 6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 at = down.getType() == HitResult.Type.MISS ? feet : new Vec3(feet.x, down.getLocation().y, feet.z);
        // A second one on top of a fresh one would be thrown away.
        if (SafeModeDomeEntity.covered(level, at)) return Use.FAILED;
        if (!SafeModeDomeEntity.raise(level, at)) return Use.FAILED;
        KitFx.sound(level, at, SoundEvents.BEACON_ACTIVATE, 1.5f, 1.5f);
        KitFx.sound(level, at, SoundEvents.CONDUIT_ACTIVATE, 1.2f, 1.3f);
        return Use.SPENT;
    }
}
