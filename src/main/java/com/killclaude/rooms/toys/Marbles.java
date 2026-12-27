package com.killclaude.rooms.toys;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Show;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Marbles pour from the ceiling on these stretches of floor. Anything loose over your head keeps them off: a crate you hold up is a roof. */
public final class Marbles extends Show {
    public static final ResourceLocation HIT = KcIds.id("marbles");
    private static final double DAMAGE = 2.5;
    /** Ticks before the first one finds you, and between two. */
    private static final int GRACE = 6, EVERY = 9;
    /** How far over a player's feet a roof may be, and how far off to the side. A little generous: nobody can see what is on top of them. */
    private static final double ROOF_LOW = 1.7, ROOF_HIGH = 5.2, ROOF_WIDE = 0.75;

    private final List<AABB> zones;
    private final Map<UUID, Integer> wet = new HashMap<>();

    private Marbles(LiveSite live, List<AABB> zones) {
        super(live);
        this.zones = zones.stream().map(live.site::world).toList();
    }

    /** From the floor to the ceiling they come out of. Level coordinates. */
    public static void build(Site site, List<AABB> zones) {
        site.onSetup.add(live -> live.play(new Marbles(live, zones)));
    }

    @Override
    protected boolean play() {
        List<ServerPlayer> here = site.playersHere();
        if (here.stream().noneMatch(p -> zones.getFirst().getCenter().distanceTo(p.position()) < 60)) return false;
        for (AABB zone : zones) pour(zone);
        List<SableBridge.Body> bodies = null;
        for (ServerPlayer player : here) {
            if (player.isSpectator() || player.isCreative()) continue;
            boolean under = zones.stream().anyMatch(z -> z.contains(player.position().add(0, 0.1, 0)));
            if (under && bodies == null) bodies = SableBridge.bodies(site.level);
            SableBridge.Body roof = under ? roof(player, bodies) : null;
            if (!under || roof != null) {
                wet.remove(player.getUUID());
                if (roof != null && t % 3 == 0) site.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.WHITE_CONCRETE.defaultBlockState()), roof.position().x, roof.position().y + 0.6, roof.position().z, 5, 0.3, 0, 0.3, 0.1);
                if (roof != null && t % 5 == 0) site.level.playSound(null, player.blockPosition(), SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.5f, 1.3f);
                continue;
            }
            int ticks = wet.merge(player.getUUID(), 1, Integer::sum);
            if (ticks < GRACE || (ticks - GRACE) % EVERY != 0) continue;
            Combat.api().damage(DamageEvent.of(null, player, HIT, DamageEvent.Kind.AREA, DAMAGE).noCrit().hitStop(0));
            site.level.playSound(null, player.blockPosition(), SoundEvents.CALCITE_HIT, SoundSource.BLOCKS, 1f, 0.8f);
        }
        return false;
    }

    /** What keeps them off somebody's head, or null. */
    public static SableBridge.Body roof(ServerPlayer player, List<SableBridge.Body> bodies) {
        Vec3 at = player.position();
        for (SableBridge.Body body : bodies) {
            AABB box = body.box();
            if (box.minY < at.y + ROOF_LOW || box.minY > at.y + ROOF_HIGH) continue;
            if (at.x > box.minX - ROOF_WIDE && at.x < box.maxX + ROOF_WIDE && at.z > box.minZ - ROOF_WIDE && at.z < box.maxZ + ROOF_WIDE) return body;
        }
        return null;
    }

    private void pour(AABB zone) {
        int many = (int) Math.ceil(zone.getXsize() * zone.getZsize() / 14);
        var marble = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.SNOWBALL));
        for (int i = 0; i < many; i++) {
            double x = zone.minX + site.level.random.nextDouble() * zone.getXsize(), z = zone.minZ + site.level.random.nextDouble() * zone.getZsize();
            // With a count of 0 the three numbers are a direction: straight down.
            site.level.sendParticles(marble, x, zone.maxY - 0.2, z, 0, 0, -1, 0, 0.5);
            if (i % 2 == 0) site.level.sendParticles(marble, x, zone.minY + zone.getYsize() / 2, z, 0, 0, -1, 0, 0.7);
            if (i == 0) site.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.WHITE_CONCRETE.defaultBlockState()), x, zone.minY + 0.1, z, 3, 0.1, 0, 0.1, 0.1);
        }
        if (t % 4 == 0) site.level.playSound(null, zone.getCenter().x, zone.minY, zone.getCenter().z, SoundEvents.CALCITE_STEP, SoundSource.BLOCKS, 0.7f, 1.4f);
    }
}
