package com.killclaude.combat.gun.own;

import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunBuilds.GunBuild;
import com.killclaude.items.Tier;
import com.killclaude.physics.SableBridge;
import com.killclaude.sound.KcSounds;
import io.redspace.irons_artifice.api.ComposeShotEvent;
import io.redspace.irons_artifice.client.particle.ColorTransitionParticleOption;
import io.redspace.irons_artifice.data.MuzzleFlashSettings;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.gun.HitEntityAccumulator;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.modifier.OnHitEffect;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.FastColor;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What a gun's tier does to the look of its shots (docs/m1b/gun_rework.md §3). Common: nothing, it shoots like the gun it is. Uncommon: a tracer in the
 * gun's colour. Rare: its flash and an impact of its own too. A Legendary is a gun of ours that brings all of it itself, and starts from the same.
 * It changes looks only, never a number. The glow of the model is {@code client/GunGlowLayer}'s.
 */
public final class GunLadder {
    private GunLadder() {}

    static void onCompose(ComposeShotEvent event) {
        ShotProfile shot = event.getShotProfile();
        String id = GunBuilds.buildId(shot.itemStack());
        OwnGun own = OwnGuns.get(id);
        if (own != null) {
            own.dress(shot);
            return;
        }
        GunBuild build = id == null ? null : GunBuilds.get(id);
        if (build != null) dress(shot, build.tier(), build.colour());
    }

    /** The step of the ladder for this tier. */
    public static void dress(ShotProfile shot, Tier tier, int colour) {
        if (tier == Tier.COMMON) return;
        tracer(shot, colour);
        if (tier == Tier.UNCOMMON) return;
        flash(shot, colour);
        shot.components().getOrCreate(ShotComponents.ON_HIT).add(new Impact(colour, tier == Tier.LEGENDARY ? 1.5f : 1.1f));
    }

    /** A bullet trail that starts in this colour and goes dark. It takes the place of the yellow one. */
    public static void tracer(ShotProfile shot, int colour) {
        shot.components().getOrCreate(ShotComponents.PARTICLE_TRAIL).add(ColorTransitionParticleOption.bulletTrail(colour, dark(colour)));
    }

    /** Tints whatever flash the gun has. */
    public static void flash(ShotProfile shot, int colour) {
        MuzzleFlashSettings flash = shot.components().getOrCreate(ShotComponents.MUZZLE_FLASH);
        if (flash.tints().isEmpty()) flash.addTint(colour);
    }

    public static int dark(int colour) {
        return FastColor.ARGB32.color(0, (int) (FastColor.ARGB32.red(colour) * 0.28f), (int) (FastColor.ARGB32.green(colour) * 0.28f), (int) (FastColor.ARGB32.blue(colour) * 0.28f));
    }

    /** Where the bullet lands: a burst in the gun's colour and one quiet note over Iron's Arms' own sound. */
    private record Impact(int colour, float size) implements OnHitEffect {
        @Override
        public void onHit(ServerLevel level, Bullet bullet, HitResult hit, HitEntityAccumulator accumulator) {
            Vec3 at = SableBridge.toWorld(level, hit.getLocation()).subtract(bullet.getDeltaMovement().normalize().scale(0.15));
            GunFx.show(level, GunSprite.kit("impact", 6, size).tint(colour).glowing(), at);
            // Not every one: a shotgun's pellets land together.
            if (level.random.nextFloat() < 0.5f) GunFx.sound(level, at, KcSounds.GUN_IMPACT, 0.35f, 0.9f + level.random.nextFloat() * 0.3f);
        }
    }
}
