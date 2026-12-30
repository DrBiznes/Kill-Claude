package com.killclaude.rooms.content.fine_print.built.paper_dragon;

import com.killclaude.rooms.content.fine_print.PaperBlocks;
import com.killclaude.rooms.level.LiveSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What a crease does: it shows white, stands up as a fold one block thick, and lies down again. Whoever is on it goes up with it. */
final class Folds {
    private Folds() {}

    /** The crease's line white, or dark red again. */
    static void warn(LiveSite live, Breath.Fold fold, boolean on) {
        BlockState state = PaperBlocks.crease(fold.line(), on);
        for (BlockPos cell : fold.cells()) live.set(cell, state);
        if (on) live.sound(middle(fold), SoundEvents.NOTE_BLOCK_HAT.value(), 1.4f, 0.7f);
    }

    /** One more layer of it, from 1. */
    static void raise(LiveSite live, Breath.Fold fold, int feet, int layer) {
        BlockState card = Breath.card();
        for (BlockPos cell : fold.cells()) {
            BlockPos at = new BlockPos(cell.getX(), feet + layer - 1, cell.getZ());
            if (!live.level.getBlockState(live.site.world(at)).isAir()) continue;
            live.set(at, card);
        }
        // Nobody is left inside it.
        double top = live.site.origin.getY() + feet + layer;
        for (BlockPos cell : fold.cells()) {
            BlockPos world = live.site.world(new BlockPos(cell.getX(), feet + layer - 1, cell.getZ()));
            for (LivingEntity one : live.level.getEntitiesOfClass(LivingEntity.class, new AABB(world).deflate(0.05, 0, 0.05), e -> e.isAlive() && !e.isSpectator() && !e.noPhysics)) {
                if (one.getY() >= top) continue;
                if (one instanceof ServerPlayer player) player.connection.teleport(one.getX(), top, one.getZ(), one.getYRot(), one.getXRot());
                else one.setPos(one.getX(), top, one.getZ());
                one.fallDistance = 0;
            }
        }
        if (layer == 1) live.sound(middle(fold), SoundEvents.BUNDLE_DROP_CONTENTS, 2f, 0.6f);
    }

    /** It is about to lie down. */
    static void sag(LiveSite live, Breath.Fold fold, int feet) {
        BlockPos m = middle(fold);
        Vec3 at = live.site.world(new Vec3(m.getX() + 0.5, feet + Breath.FOLD_HEIGHT, m.getZ() + 0.5));
        live.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Breath.card()), at.x, at.y, at.z, 10, 1.5, 0.1, 1.5, 0);
        live.sound(m, SoundEvents.BAMBOO_WOOD_HIT, 1.2f, 0.5f);
    }

    static void lower(LiveSite live, Breath.Fold fold, int feet, int layer) {
        for (BlockPos cell : fold.cells()) {
            BlockPos at = new BlockPos(cell.getX(), feet + layer - 1, cell.getZ());
            if (live.level.getBlockState(live.site.world(at)).is(PaperBlocks.CARD.get())) live.set(at, Blocks.AIR.defaultBlockState());
        }
    }

    static BlockPos middle(Breath.Fold fold) {
        return fold.cells().get(fold.cells().size() / 2);
    }
}
