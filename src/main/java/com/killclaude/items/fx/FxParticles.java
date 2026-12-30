package com.killclaude.items.fx;

import com.killclaude.KillClaude;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The loose pieces of the effects, sprites by {@code art/items/fx_particles.py}. Only the client spawns them. */
public final class FxParticles {
    private FxParticles() {}

    static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, KillClaude.MODID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLAME = register("fx_flame");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> EMBER = register("fx_ember");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SMOKE = register("fx_smoke");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CLOUD = register("fx_cloud");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DUST = register("fx_dust");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FROST = register("fx_frost");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DROP = register("fx_drop");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPARK = register("fx_spark");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLASH = register("fx_flash");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PLUS = register("fx_plus");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GOLD = register("fx_gold");

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> register(String name) {
        return PARTICLES.register(name, () -> new SimpleParticleType(false));
    }
}
