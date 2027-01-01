package com.killclaude.combat.gun.shot;

import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What a gun shoots in place of a bullet, or a hand throws. Made with {@link ShotModule#kind}. */
public final class ShotKind<T extends OwnShot> implements Supplier<EntityType<T>> {
    private final Supplier<EntityType<T>> type;

    ShotKind(Supplier<EntityType<T>> type) {
        this.type = type;
    }

    /** The entity type, for its renderer. */
    @Override
    public EntityType<T> get() {
        return type.get();
    }

    public @Nullable T shoot(ServerPlayer owner, ItemStack gun, double damage, Vec3 from, Vec3 way) {
        return shoot(owner, gun, damage, from, way, 1);
    }

    /** @param faster how many times its own speed */
    public @Nullable T shoot(ServerPlayer owner, ItemStack gun, double damage, Vec3 from, Vec3 way, double faster) {
        T shot = type.get().create(owner.level());
        if (shot != null) shot.shoot(owner, gun.copy(), damage, from, way, faster);
        return shot;
    }
}
