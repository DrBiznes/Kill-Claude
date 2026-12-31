package com.killclaude.combat.gun.own.edgecase;

import static com.killclaude.combat.gun.own.ShotMath.*;
import static com.killclaude.combat.gun.own.edgecase.EdgeCaseTuning.*;

import com.killclaude.KcIds;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.gun.GunMods;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.physics.SableBridge;
import io.redspace.irons_artifice.api.BulletImpactEvent;
import io.redspace.irons_artifice.data.ComponentType;
import io.redspace.irons_artifice.data.FireMode;
import io.redspace.irons_artifice.data.HandOccupancy;
import io.redspace.irons_artifice.data.MuzzleFlashType;
import io.redspace.irons_artifice.data.PlayableSound;
import io.redspace.irons_artifice.data.RecoilProfile;
import io.redspace.irons_artifice.data.ReloadCueStack;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponentTemplate;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.gun.ArmPoseKind;
import io.redspace.irons_artifice.gun.GunProfile;
import io.redspace.irons_artifice.gun.GunState;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Edge Case. Every wall turns the bullet toward an enemy and makes it stronger. */
public final class EdgeCase extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("edge_case", "shoot");
    private static final ComponentType<Boolean> BANK_SHOT = new ComponentType<>(KcIds.id("bank_shot"), () -> false);

    public static final EdgeCase GUN = new EdgeCase();

    private EdgeCase() {
        super("edge_case", Tier.LEGENDARY, 0x7CFF5A, BuildTag.AREA, BuildTag.RAPID);
    }

    @Override
    public String fact() {
        return "pistol whose bullets bounce off walls toward enemies";
    }

    @Override
    public boolean moves() {
        return true;
    }

    @Override
    public double power() {
        return 2.2;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(MAGAZINE, SLOTS, RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.PISTOL,
                        sounds(ShotComponentTemplate.builder(DAMAGE, SPREAD, BLOWBACK, FIRE_DELAY, RecoilProfile.of(25, .33f, 1.7f, 0)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 0.9f)
                                .muzzleFlash(MuzzleFlashType.LARGE)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        cue(0.0, IronsArtificeSounds.BLACKPOWDER_REVOLVER_RELOAD_START, 1.25f, 1),
                        cue(1.33, IronsArtificeSounds.BLACKPOWDER_REVOLVER_RELOAD_MID, 1.25f, 1),
                        cue(1.71, IronsArtificeSounds.BLACKPOWDER_REVOLVER_RELOAD_END, 1.25f, 1)))
                .equipSound(PlayableSound.of(IronsArtificeSounds.BLACKPOWDER_REVOLVER_EQUIP, 0.75f, 0.9f, 1.1f))
                .occupancy(GunState.RELOAD, HandOccupancy.BOTH)
                .build();
    }

    @Override
    protected String modifier() {
        return "bank";
    }

    @Override
    protected Object[] numbers() {
        return new Object[] {percent(BANK_PER_BOUNCE)};
    }

    @Override
    protected List<ResourceLocation> extras() {
        return List.of(GunMods.TRICK_BULLET, GunMods.TRICK_BULLET, GunMods.VOLTAIC, GunMods.HAIR_TRIGGER);
    }

    @Override
    protected void shape(ShotComponentMap c) {
        c.set(BANK_SHOT, true);
        add(c, ShotComponents.PIERCING, 1);
        multiply(c, ShotComponents.RELOAD_SPEED_MULTIPLIER, BANK_RELOAD);
    }

    @Override
    protected void init(IEventBus gameBus) {
        gameBus.addListener(EdgeCase::onImpact);
    }

    private static void onImpact(BulletImpactEvent event) {
        Bullet bullet = event.getBullet();
        if (bullet.level().isClientSide || !(bullet.getOwner() instanceof LivingEntity shooter)) return;
        ShotProfile profile = bullet.getProfile();
        if (!(event.getRayTraceResult() instanceof BlockHitResult) || !profile.peek(BANK_SHOT)) return;
        int bounce = steps(profile) + 1;
        if (bounce > (int) profile.value(ShotComponents.RICOCHET)) return;
        grow(profile, bounce, 1 + Math.min(BANK_MAX, BANK_PER_BOUNCE * bounce));
        bullet.clearPierced();
        Vec3 at = SableBridge.toWorld(bullet.level(), event.getRayTraceResult().getLocation());
        KitFx.sound((ServerLevel) bullet.level(), at, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 0.8f + 0.2f * bounce);
        KitFx.particles((ServerLevel) bullet.level(), KitFx.TEAL_BIG, at, 6, 0.1, 0.05);
        // The bounce itself happens after this event, so aim it once it has turned.
        DelayedHits.later(1, () -> bank(shooter, bullet));
    }

    /** Turns a bullet that has just bounced toward the nearest enemy it can see. */
    private static void bank(LivingEntity shooter, Bullet bullet) {
        if (bullet.isRemoved()) return;
        Vec3 from = bullet.position();
        LivingEntity best = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity enemy : enemiesNear(shooter, from, BANK_RANGE)) {
            Vec3 middle = enemy.getBoundingBox().getCenter();
            double d = middle.distanceToSqr(from);
            if (d >= nearest || bullet.level().clip(new ClipContext(from, middle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, bullet)).getType() != HitResult.Type.MISS) continue;
            best = enemy;
            nearest = d;
        }
        if (best == null) return;
        bullet.setDeltaMovement(best.getBoundingBox().getCenter().subtract(from).normalize().scale(bullet.getDeltaMovement().length()));
        bullet.hasImpulse = true;
    }
}
