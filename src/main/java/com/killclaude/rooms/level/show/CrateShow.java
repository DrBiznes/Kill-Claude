package com.killclaude.rooms.level.show;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A crate drops out of the air, bursts, and leaves what was in it for one player. */
public final class CrateShow extends Show {
    private static final int FALL = 16, LIE = 26;
    private static final float SIZE = 0.8f;
    private static final BlockState CRATE = Blocks.BARREL.defaultBlockState();

    private final Vec3 spot;
    private final int height;
    private final List<ItemStack> inside;
    private final UUID who;
    private final Prop crate;

    /** @param spot on the ground, in the site's coordinates */
    public CrateShow(LiveSite site, Vec3 spot, List<ItemStack> inside, UUID who) {
        super(site);
        this.spot = spot;
        this.inside = inside;
        this.who = who;
        // Under a ceiling it comes from just below that.
        this.height = Math.max(1, headroom(spot, 12) - 1);
        this.crate = keep(Prop.block(site, "kc_show_crate", CRATE, corner(height), new Vector3f(SIZE)));
    }

    private Vec3 corner(double up) {
        return spot.add(-SIZE / 2, up, -SIZE / 2);
    }

    @Override
    protected boolean play() {
        BlockPos at = BlockPos.containing(spot);
        // Quicker and quicker, a step ahead, because clients take a moment to follow.
        if (t < FALL && t % 2 == 0) {
            double k = Math.min(1, (t + 2) / (double) FALL);
            crate.pose(corner(height * (1 - k * k)), new Quaternionf(), new Vector3f(SIZE), 2);
        }
        if (t == 0) site.sound(at, SoundEvents.PHANTOM_FLAP, 0.8f, 0.7f);
        if (t == FALL) {
            site.sound(at, SoundEvents.WOOD_FALL, 1.2f, 0.6f);
            particles(ParticleTypes.CLOUD, spot.add(0, 0.1, 0), 10, 0.35, 0.02);
        }
        if (t < LIE) return false;
        site.sound(at, SoundEvents.BARREL_OPEN, 1, 1);
        site.sound(at, SoundEvents.WOOD_BREAK, 1, 0.9f);
        particles(new BlockParticleOption(ParticleTypes.BLOCK, CRATE), spot.add(0, 0.4, 0), 30, 0.3, 0.05);
        inside.forEach(this::leave);
        return true;
    }

    private void leave(ItemStack stack) {
        Vec3 at = site.site.world(spot).add(0, 0.5, 0);
        ItemEntity item = new ItemEntity(site.level, at.x, at.y, at.z, stack.copy(), 0, 0.2, 0);
        item.setTarget(who);
        item.setPickUpDelay(10);
        item.setUnlimitedLifetime();
        item.setGlowingTag(true);
        item.addTag(Site.RUN_TAG);
        site.level.addFreshEntity(item);
    }
}
