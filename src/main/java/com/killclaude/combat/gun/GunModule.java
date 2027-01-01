package com.killclaude.combat.gun;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.own.OwnGuns;
import com.killclaude.combat.gun.shot.ShotModule;
import net.minecraft.core.component.DataComponentType;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Iron's Arms integration wiring (TECH §5a). OWNER: director until M1b splits it out. */
public final class GunModule {
    private GunModule() {}

    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, KillClaude.MODID);

    /** Marks a set's starting weapon ({@link GunKit#starter}). Synced so the tooltip can say so. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> STARTER =
            COMPONENTS.registerComponentType("starter", b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** A pre-built gun (COMBAT §2.2): the build id. Its modifier slots are locked everywhere ({@link GunLock}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> GUN_BUILD =
            COMPONENTS.registerComponentType("gun_build", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static void init(IEventBus modBus) {
        COMPONENTS.register(modBus);
        OwnGuns.init(modBus, NeoForge.EVENT_BUS);
        ShotModule.init(modBus);
        OwnModifiers.init(modBus, NeoForge.EVENT_BUS);
        ArtificeBridge.register(NeoForge.EVENT_BUS);
    }
}
