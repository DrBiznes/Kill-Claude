package com.killclaude.subagent;

import com.killclaude.combat.weapon.KitFx;
import com.killclaude.physics.SableBridge;
import com.killclaude.ranch.Sheet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The Delivery (docs/SUBAGENTS.md §2): waves in a vending machine ({@link VendingEntity}) that falls on what the crosshair is on. */
final class DeliveryDrop implements Ability {
    private static final int WAIT = 1000, WIND_UP = 10, HIGHEST = 8;
    private static final double AIM = 24;

    private int ticks;
    private @Nullable BlockPos from;
    private Sheet has = Sheet.NONE;

    @Override
    public int waitTicks() {
        return WAIT;
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner, Sheet has) {
        from = dropFrom(owner);
        if (from == null) return false;
        this.has = has;
        ticks = WIND_UP;
        pet.play("delivery");
        KitFx.sound(pet, SoundEvents.NOTE_BLOCK_BELL.value(), 1.0f, 1.2f);
        return true;
    }

    /** As high above what is aimed at as the room lets it, or null if there is no floor or no room at all. */
    private static @Nullable BlockPos dropFrom(ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        Vec3 eye = owner.getEyePosition(), look = owner.getLookAngle();
        BlockHitResult aimed = level.clip(new ClipContext(eye, eye.add(look.scale(AIM)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        Vec3 at = SableBridge.toWorld(level, aimed.getLocation());
        // A hair this side of a wall.
        if (aimed.getType() != HitResult.Type.MISS && aimed.getDirection() != Direction.UP) at = at.add(Vec3.atLowerCornerOf(aimed.getDirection().getNormal()).scale(0.4));
        BlockHitResult floor = level.clip(new ClipContext(at.add(0, 0.2, 0), at.add(0, -20, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        if (floor.getType() == HitResult.Type.MISS) return null;
        BlockPos ground = BlockPos.containing(floor.getLocation().add(0, 0.05, 0));
        BlockPos best = null;
        for (int up = 0; up <= HIGHEST; up++) {
            BlockPos here = ground.above(up);
            if (!level.getBlockState(here).isAir() || !level.getBlockState(here.above()).isAir()) break;
            best = here;
        }
        return best;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        if (--ticks > 0) return true;
        if (from != null) VendingEntity.drop(owner, from, Shape.lookOf(pet), has);
        from = null;
        return false;
    }
}
