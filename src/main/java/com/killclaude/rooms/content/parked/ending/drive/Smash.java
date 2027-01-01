package com.killclaude.rooms.content.parked.ending.drive;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What a machine's fists do to a wall and to whoever stands behind it. */
public final class Smash {
    private Smash() {}

    /** All a machine can break. */
    public static final TagKey<Block> GROK_BUILT = TagKey.create(Registries.BLOCK, KcIds.id("grok_built"));
    /** How much of the next block round a hole goes too: a hole with straight edges looks cut, not punched. */
    private static final float RAGGED = 0.4f;
    /** So many of the broken blocks fly about. */
    private static final int SHOWN = 14;

    /** Breaks what was built to be broken. In a run the level remembers it. @return how many blocks */
    public static int blocks(ServerLevel level, ServerPlayer driver, AABB box) {
        List<BlockPos> found = new ArrayList<>();
        BlockPos low = BlockPos.containing(box.minX, box.minY, box.minZ), high = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
        for (BlockPos at : BlockPos.betweenClosed(low, high)) if (level.getBlockState(at).is(GROK_BUILT)) found.add(at.immutable());
        if (found.isEmpty()) return 0;
        for (BlockPos at : BlockPos.betweenClosed(low.offset(-1, 0, -1), high.offset(1, 1, 1))) {
            boolean inside = at.getX() >= low.getX() && at.getX() <= high.getX() && at.getZ() >= low.getZ() && at.getZ() <= high.getZ() && at.getY() <= high.getY();
            if (!inside && level.random.nextFloat() < RAGGED && level.getBlockState(at).is(GROK_BUILT)) found.add(at.immutable());
        }
        Run run = RunManager.current();
        LiveSite site = run == null ? null : run.siteOf(driver);
        int every = Math.max(1, found.size() / SHOWN);
        for (int i = 0; i < found.size(); i++) {
            BlockPos at = found.get(i);
            BlockState state = level.getBlockState(at);
            if (i % every == 0) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 10, 0.4, 0.4, 0.4, 0.2);
            }
            if (site != null && site.level == level) site.set(at.subtract(site.site.world(BlockPos.ZERO)), Blocks.AIR.defaultBlockState());
            else level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        BlockPos middle = found.get(found.size() / 2);
        float pitch = 0.6f + level.random.nextFloat() * 0.25f;
        level.playSound(null, middle, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 2, pitch);
        level.playSound(null, middle, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.PLAYERS, 0.6f, pitch);
        return found.size();
    }

    /** Hits everybody in a box and throws them away from a point. @return who was hit */
    public static List<LivingEntity> enemies(ServerLevel level, ServerPlayer driver, AABB box, Vec3 from, ResourceLocation what, double amount, double throwing) {
        List<LivingEntity> hit = level.getEntitiesOfClass(LivingEntity.class, box, e -> KitTargeting.isValidTarget(driver, e));
        for (LivingEntity enemy : hit) {
            Vec3 way = enemy.position().subtract(from).multiply(1, 0, 1).normalize();
            Combat.api().damage(DamageEvent.of(driver, enemy, what, DamageEvent.Kind.AREA, amount).knockback(way.scale(throwing).add(0, throwing * 0.45, 0)));
        }
        return hit;
    }
}
