package com.killclaude.combat.gun.own;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.sound.KcSounds;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * How far a gun is on the way to its payoff: a number on the stack, so it survives a reload and a change of weapon and both sides see it.
 * The gun says how many steps it takes ({@link OwnGun#charge}) and calls {@link #add} for each shot or hit that counts. The glow grows with it, and
 * the model lights its bones {@code charge_1}, {@code charge_2} ... one after the other ({@code client/GunGlowLayer}).
 */
public final class Charge {
    private Charge() {}

    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, KillClaude.MODID);
    private static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGE =
            COMPONENTS.registerComponentType("gun_charge", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    static void init(IEventBus modBus) {
        COMPONENTS.register(modBus);
    }

    /** Steps so far; both sides. */
    public static int get(ItemStack gun) {
        return gun.getOrDefault(CHARGE.get(), 0);
    }

    /** From 0 to 1, for whatever shows it; both sides. */
    public static float part(ItemStack stack) {
        OwnGun gun = OwnGuns.of(stack);
        return gun == null || gun.charge() == 0 ? 0 : Mth.clamp(get(stack) / (float) gun.charge(), 0, 1);
    }

    /** Server. */
    public static void set(ItemStack stack, int steps) {
        if (steps <= 0) stack.remove(CHARGE.get());
        else stack.set(CHARGE.get(), steps);
    }

    /**
     * Server: one step more on the gun in this shooter's hand. When it was the last it returns true and the count starts again: now is the time for
     * the payoff. The step before that one sounds, so that the ear knows what comes. Call it from {@code ON_SHOT} for one that comes with a shot, or from {@link OwnGun#onHit} for one that has to be earned.
     */
    public static boolean add(LivingEntity shooter, OwnGun gun) {
        ItemStack held = shooter.getMainHandItem();
        if (gun.charge() <= 0 || !gun.id().equals(GunBuilds.buildId(held))) return false;
        int steps = get(held) + 1;
        boolean full = steps >= gun.charge();
        set(held, full ? 0 : steps);
        if (steps == gun.charge() - 1 && shooter instanceof ServerPlayer player) player.playNotifySound(KcSounds.GUN_CHARGED.get(), SoundSource.PLAYERS, 0.6f, 1);
        return full;
    }

    /** Server: a miss, or whatever else takes it away. */
    public static void lose(LivingEntity shooter, OwnGun gun) {
        ItemStack held = shooter.getMainHandItem();
        if (!gun.id().equals(GunBuilds.buildId(held)) || get(held) == 0) return;
        set(held, 0);
        KitFx.sound(shooter, KcSounds.GUN_LOST.get(), 0.4f, 1);
    }
}
