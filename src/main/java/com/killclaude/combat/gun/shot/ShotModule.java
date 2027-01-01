package com.killclaude.combat.gun.shot;

import com.killclaude.KillClaude;
import com.killclaude.combat.thrown.JavelinShot;
import com.killclaude.combat.thrown.PickShot;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the projectiles of our own guns and of the weapons one throws. A gun makes its kinds in its own folder ({@code combat/gun/own}), and draws them there. */
public final class ShotModule {
    private ShotModule() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);
    private static final List<ShotKind<?>> ALL = new ArrayList<>();

    public static final ShotKind<PickShot> PICK = kind("pick_shot", PickShot::new);
    public static final ShotKind<JavelinShot> JAVELIN = kind("javelin_shot", JavelinShot::new);

    /** Called once per kind, from a static field of whoever shoots it. @param id its entity id: the gun's id and what it is */
    public static <T extends OwnShot> ShotKind<T> kind(String id, EntityType.EntityFactory<T> factory) {
        DeferredHolder<EntityType<?>, EntityType<T>> type = ENTITIES.register(id, () -> EntityType.Builder.of(factory, MobCategory.MISC).sized(0.4f, 0.4f)
                .clientTrackingRange(6).updateInterval(1).noSave().build(id));
        ShotKind<T> kind = new ShotKind<>(type);
        ALL.add(kind);
        return kind;
    }

    public static List<ShotKind<?>> all() {
        return List.copyOf(ALL);
    }

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
