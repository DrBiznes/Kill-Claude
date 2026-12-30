package com.killclaude.combat.gun.shot;

import com.killclaude.KillClaude;
import com.killclaude.combat.thrown.JavelinShot;
import com.killclaude.combat.thrown.PickShot;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The projectiles of our own guns and of the weapons one throws. A new one is a class, a line here, a line in {@link Kind} and a drawing in {@code client/ShotClient}. */
public final class ShotModule {
    private ShotModule() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<DuckShot>> DUCK = shot("duck_shot", DuckShot::new);
    public static final DeferredHolder<EntityType<?>, EntityType<WindowShot>> WINDOW = shot("window_shot", WindowShot::new);
    public static final DeferredHolder<EntityType<?>, EntityType<LostShot>> LOST = shot("lost_shot", LostShot::new);

    public static final DeferredHolder<EntityType<?>, EntityType<ShellShot>> SHELL = shot("shell_shot", ShellShot::new);
    public static final DeferredHolder<EntityType<?>, EntityType<RocketShot>> ROCKET = shot("rocket_shot", RocketShot::new);
    public static final DeferredHolder<EntityType<?>, EntityType<HotfixShot>> HOTFIX = shot("hotfix_shot", HotfixShot::new);
    public static final DeferredHolder<EntityType<?>, EntityType<BeamShot>> BEAM = shot("beam_shot", BeamShot::new);
    public static final DeferredHolder<EntityType<?>, EntityType<PillarShot>> PILLAR = shot("pillar_shot", PillarShot::new);

    public static final DeferredHolder<EntityType<?>, EntityType<PickShot>> PICK = shot("pick_shot", PickShot::new);
    public static final DeferredHolder<EntityType<?>, EntityType<JavelinShot>> JAVELIN = shot("javelin_shot", JavelinShot::new);

    /** What a gun shoots in place of a bullet, or a hand throws. */
    public enum Kind {
        DUCK(() -> ShotModule.DUCK.get()), WINDOW(() -> ShotModule.WINDOW.get()), LOST(() -> ShotModule.LOST.get()),
        SHELL(() -> ShotModule.SHELL.get()), ROCKET(() -> ShotModule.ROCKET.get()), HOTFIX(() -> ShotModule.HOTFIX.get()),
        BEAM(() -> ShotModule.BEAM.get()), PILLAR(() -> ShotModule.PILLAR.get()),
        PICK(() -> ShotModule.PICK.get()), JAVELIN(() -> ShotModule.JAVELIN.get());

        private final Supplier<EntityType<? extends OwnShot>> type;

        Kind(Supplier<EntityType<? extends OwnShot>> type) {
            this.type = type;
        }

        public @org.jetbrains.annotations.Nullable OwnShot shoot(ServerPlayer owner, ItemStack gun, double damage, Vec3 from, Vec3 way) {
            return shoot(owner, gun, damage, from, way, 1);
        }

        /** @param faster how many times its own speed */
        public @org.jetbrains.annotations.Nullable OwnShot shoot(ServerPlayer owner, ItemStack gun, double damage, Vec3 from, Vec3 way, double faster) {
            OwnShot shot = type.get().create(owner.level());
            if (shot != null) shot.shoot(owner, gun.copy(), damage, from, way, faster);
            return shot;
        }
    }

    private static <T extends OwnShot> DeferredHolder<EntityType<?>, EntityType<T>> shot(String id, EntityType.EntityFactory<T> factory) {
        return ENTITIES.register(id, () -> EntityType.Builder.of(factory, MobCategory.MISC).sized(0.4f, 0.4f).clientTrackingRange(6).updateInterval(1).noSave().build(id));
    }

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
