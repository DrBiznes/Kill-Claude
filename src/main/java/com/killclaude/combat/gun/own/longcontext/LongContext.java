package com.killclaude.combat.gun.own.longcontext;

import static com.killclaude.combat.gun.own.ShotMath.*;
import static com.killclaude.combat.gun.own.longcontext.LongContextTuning.*;

import com.killclaude.KcIds;
import com.killclaude.combat.gun.GunMods;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import io.redspace.irons_artifice.api.BulletImpactEvent;
import io.redspace.irons_artifice.data.ComponentType;
import io.redspace.irons_artifice.data.FireMode;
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
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.modifier.PostHitEffect;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Long Context. One shot through everything, stronger with every enemy it has read. */
public final class LongContext extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("long_context", "shoot");
    private static final ComponentType<Boolean> LINE_SHOT = new ComponentType<>(KcIds.id("line_shot"), () -> false);

    public static final LongContext GUN = new LongContext();

    private LongContext() {
        super("long_context", Tier.LEGENDARY, 0xF2D9A0, BuildTag.HEAVY, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "long rifle with a scope";
    }

    @Override
    public boolean moves() {
        return true;
    }

    @Override
    public double power() {
        return 1.9;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(MAGAZINE, SLOTS, RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.RIFLE,
                        sounds(ShotComponentTemplate.builder(DAMAGE, SPREAD, BLOWBACK, FIRE_DELAY, RecoilProfile.of(30, .45f, 1.9f, 111)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_MUZZLELOADER, 1.15f)
                                .bulletSpeedMultiplier(1.5)
                                .muzzleFlash(MuzzleFlashType.LARGE)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        cue(0.0, IronsArtificeSounds.SIX_SHOOTER_HOLSTER, 1.25f, 0.8f),
                        cue(0.9, IronsArtificeSounds.FLINTLOCK_RELOAD_INSERT_BULLET, 1.25f, 0.9f),
                        cue(1.7, IronsArtificeSounds.FLINTLOCK_RELOAD_PACK_BULLET, 1.25f, 1),
                        cue(2.88, IronsArtificeSounds.COCK_HAMMER, 1.25f, 0.9f)))
                .equipSound(PlayableSound.of(IronsArtificeSounds.MUSKET_EQUIP, 0.75f, 0.9f, 1.1f))
                .build();
    }

    @Override
    protected Object[] numbers() {
        return new Object[] {percent(LINE_PER_ENEMY)};
    }

    @Override
    protected List<ResourceLocation> extras() {
        return List.of(GunMods.SCOPE);
    }

    @Override
    protected void shape(ShotComponentMap c) {
        c.set(LINE_SHOT, true);
        multiply(c, ShotComponents.DAMAGE, LINE_DAMAGE);
        multiply(c, ShotComponents.RELOAD_SPEED_MULTIPLIER, LINE_RELOAD);
        multiply(c, ShotComponents.GRAVITY, 0);
        add(c, ShotComponents.PIERCING, 30);
        c.getOrCreate(ShotComponents.ON_SHOT).add((level, shooter, profile) ->
                KitFx.sound(shooter, SoundEvents.TRIDENT_THUNDER.value(), 0.5f, 1.9f));
        c.getOrCreate(ShotComponents.POST_HIT_EFFECTS).add(new Reveal());
    }

    @Override
    protected void init(IEventBus gameBus) {
        gameBus.addListener(LongContext::onImpact);
    }

    private static void onImpact(BulletImpactEvent event) {
        Bullet bullet = event.getBullet();
        if (bullet.level().isClientSide || !(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity)) return;
        ShotProfile profile = bullet.getProfile();
        if (!(bullet.getOwner() instanceof LivingEntity) || !profile.peek(LINE_SHOT)) return;
        int read = steps(profile);
        grow(profile, read + 1, 1 + Math.min(LINE_MAX, LINE_PER_ENEMY * read));
    }

    private record Reveal() implements PostHitEffect {
        @Override
        public void postHit(ServerLevel level, Bullet bullet, HitResult hitResult, Entity entity) {
            if (!(entity instanceof LivingEntity target)) return;
            if (target.isAlive()) target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
            int read = steps(bullet.getProfile());
            KitFx.sound(level, hitResult.getLocation(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, Math.min(2f, 0.7f + 0.2f * read));
            KitFx.particles(level, KitFx.TEAL_BIG, hitResult.getLocation(), 10, 0.15, 0.1);
        }
    }
}
