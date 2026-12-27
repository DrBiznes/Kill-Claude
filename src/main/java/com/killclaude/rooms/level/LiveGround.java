package com.killclaude.rooms.level;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.belt.BeltBlock;
import com.killclaude.physics.SableBridge;
import com.killclaude.run.Run;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Where players stand in a {@link LiveSite}: their last safe ground, falling, ledges with no way out, and launch pads. Server thread only.
 */
final class LiveGround {
    private static final double PIT_DAMAGE = 3;

    private final LiveSite live;
    private final Site site;
    private final Run run;
    private final ServerLevel level;
    private final Map<UUID, Vec3> safeGround = new HashMap<>();
    private final Map<UUID, Integer> trapped = new HashMap<>();
    private final Map<UUID, Integer> launchCooldown = new HashMap<>();
    private @Nullable AABB catches;

    LiveGround(LiveSite live) {
        this.live = live;
        this.site = live.site;
        this.run = live.run;
        this.level = live.level;
    }

    void tick(ServerPlayer player) {
        keepOnGround(player);
        launch(player);
    }

    /** The last solid ground this player stood on here, or null. */
    @Nullable Vec3 last(ServerPlayer player) {
        return safeGround.get(player.getUUID());
    }

    void set(ServerPlayer player, Vec3 spot) {
        safeGround.put(player.getUUID(), spot);
    }

    /** Remembers the last solid authored ground, and brings back whoever falls into a pit or out of the level. */
    private void keepOnGround(ServerPlayer player) {
        BlockPos feet = player.blockPosition();
        if (player.onGround() && !player.isPassenger() && SableBridge.bodyUnder(player) == null) {
            BlockPos below = player.getOnPos();
            BlockPos local = below.subtract(site.origin);
            boolean solid = true;
            for (int dx = -1; dx <= 1 && solid; dx++) {
                for (int dz = -1; dz <= 1 && solid; dz++) {
                    BlockPos p = local.offset(dx, 0, dz);
                    // Only ground that is there in the authored level and right now.
                    // A belt would only carry them off again.
                    BlockState under = level.getBlockState(site.world(p));
                    solid = !site.volume.isOpen(p.getX(), p.getY(), p.getZ()) && !under.isAir() && !(under.getBlock() instanceof BeltBlock);
                }
            }
            boolean trap = site.traps.contains(feet.subtract(site.origin).asLong());
            if (solid && !trap) safeGround.put(player.getUUID(), player.position());
            // Two seconds on a ledge with no way out, and you are back where you came from. No harm done.
            if (trap && trapped.merge(player.getUUID(), 1, Integer::sum) > 40 && safeGround.containsKey(player.getUUID())) {
                trapped.remove(player.getUUID());
                run.teleport(player, safeGround.get(player.getUUID()), player.getYRot());
                return;
            }
            if (!trap) trapped.remove(player.getUUID());
        }
        Vec3 at = player.position().subtract(site.origin.getX(), site.origin.getY(), site.origin.getZ());
        boolean fell = at.y < site.volume.bounds()[1] - 6;
        for (AABB pit : site.pits) fell |= pit.contains(at.x, at.y + 0.1, at.z);
        Vec3 back = safeGround.get(player.getUUID());
        // Someone who fell off a high place; not someone who is still on the way up.
        fell |= catches != null && back != null && back.y > catches.maxY && catches.contains(player.position());
        if (!fell) return;
        if (back == null) back = run.entryOf(live);
        player.stopRiding();
        run.teleport(player, back, player.getYRot());
        Combat.api().damage(DamageEvent.of(null, player, KcIds.id("pit"), DamageEvent.Kind.STATUS, PIT_DAMAGE).noCrit().hitStop(0));
        level.playSound(null, BlockPos.containing(back), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6f, 0.8f);
    }

    /** While a fight in a high place lasts: brings back whoever falls into this box from above it. Null takes it away. World coordinates. */
    void net(@Nullable AABB net) {
        catches = net;
    }

    private void launch(ServerPlayer player) {
        int ready = launchCooldown.getOrDefault(player.getUUID(), 0);
        if (live.ticks() < ready) return;
        for (Site.Launch launch : site.launches) {
            if (!site.world(launch.pad()).contains(player.position().add(0, 0.1, 0))) continue;
            player.setDeltaMovement(launch.velocity());
            player.hurtMarked = true;
            player.resetFallDistance();
            launchCooldown.put(player.getUUID(), live.ticks() + 15);
            level.playSound(null, player.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1f, 0.8f);
            level.sendParticles(ParticleTypes.GUST, player.getX(), player.getY() + 0.3, player.getZ(), 1, 0, 0, 0, 0);
        }
    }
}
