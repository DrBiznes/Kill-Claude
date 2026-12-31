package com.killclaude.combat.gun.own.garbagecollector;

import static com.killclaude.combat.gun.own.ShotMath.*;
import static com.killclaude.combat.gun.own.garbagecollector.GarbageCollectorTuning.*;

import com.killclaude.combat.CombatZones;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunLadder;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.shot.ShotKind;
import com.killclaude.combat.gun.shot.ShotModule;
import com.killclaude.combat.spell.SpellTuning;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import io.redspace.irons_artifice.data.FireMode;
import io.redspace.irons_artifice.data.MuzzleFlashSettings;
import io.redspace.irons_artifice.data.MuzzleFlashType;
import io.redspace.irons_artifice.data.PlayableSound;
import io.redspace.irons_artifice.data.RecoilProfile;
import io.redspace.irons_artifice.data.ReloadCueStack;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponentTemplate;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.gun.ArmPoseKind;
import io.redspace.irons_artifice.gun.GunProfile;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.item.ReloadState;
import io.redspace.irons_artifice.modifier.OnShotEffect;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Garbage Collector, a dustbin with a hose. It spits out a cube of pressed rubbish that pulls everybody near into it and crunches ({@link CubeShot}); every third is a bale.
 * No round goes in: while it reloads it breathes in, and draws whoever stands before it together.
 */
public final class GarbageCollector extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("garbage_collector", "shoot");

    static final DeferredHolder<SoundEvent, SoundEvent> INHALE = sound("garbage_collector", "inhale"), PRESS = sound("garbage_collector", "press"), CRUNCH = sound("garbage_collector", "crunch"), FULL = sound("garbage_collector", "full");
    public static final ShotKind<CubeShot> CUBE = ShotModule.kind("garbage_collector_cube", CubeShot::new), BALE = ShotModule.kind("garbage_collector_bale", CubeShot::new);
    private static final String[] RUBBISH = {"paper", "card", "can", "peel"};

    public static final GarbageCollector GUN = new GarbageCollector();

    private GarbageCollector() {
        super("garbage_collector", Tier.RARE, 0xB44DFF, BuildTag.HEAVY, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "vacuum bin with one heavy shot, a cube that pulls enemies in and crunches; every few shots a bigger one, and reloading sucks enemies together";
    }

    @Override
    public double power() {
        return 4.73;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(MAGAZINE, SLOTS, RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.RIFLE,
                        sounds(ShotComponentTemplate.builder(DAMAGE, SPREAD, BLOWBACK, FIRE_DELAY, RecoilProfile.of(30, .45f, 1.9f, 111)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_MUZZLELOADER, 1.15f)
                                .bulletSpeedMultiplier(1.5)
                                .muzzleFlash(MuzzleFlashType.SMALL_CROSS)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        cue(0.0, IronsArtificeSounds.SIX_SHOOTER_HOLSTER, 1.25f, 0.8f),
                        cue(2.2, PRESS, 1, 1),
                        cue(2.5, IronsArtificeSounds.ARQUEBUS_CLOSE_BREECH, 1.25f, 0.7f)))
                .equipSound(PlayableSound.of(IronsArtificeSounds.MUSKET_EQUIP, 0.75f, 0.9f, 1.1f))
                .build();
    }

    @Override
    protected Object[] numbers() {
        return new Object[] {BALE_EVERY, percent(BALE_DAMAGE)};
    }

    @Override
    public int charge() {
        return BALE_EVERY;
    }

    @Override
    protected void shape(ShotComponentMap c) {
        shoots(c, CUBE);
        c.getOrCreate(ShotComponents.ON_SHOT).add(new Spit());
    }

    /** A burst of dust and rubbish. What it shoots brings the rest. */
    @Override
    protected void dress(ShotProfile shot) {
        GunLadder.flash(shot, colour());
        MuzzleFlashSettings flash = shot.components().getOrCreate(ShotComponents.MUZZLE_FLASH);
        for (String thing : RUBBISH) GunFx.throwing(flash, GunSprite.of(this, thing, 14, 0.2f), 2, 0.22f);
    }

    @Override
    protected void init(IEventBus gameBus) {
        gameBus.addListener(GarbageCollector::onTick);
    }

    private record Spit() implements OnShotEffect {
        @Override
        public void onShot(ServerLevel level, LivingEntity shooter, ShotProfile profile) {
            boolean bale = Charge.add(shooter, GUN);
            if (bale) {
                profile.components().set(ArtificeBridge.OWN_SHOT, BALE);
                scaleDamage(profile, BALE_DAMAGE);
                KitFx.sound(shooter, FULL.get(), 0.9f, 0.6f);
            }
            if (shooter instanceof ServerPlayer player) GunFx.shake(player, GUN.tier(), bale ? 1 : 0.5f);
        }
    }

    // --- Breathing in ---------------------------------------------------------------------------------

    private static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack held = player.getMainHandItem();
        ReloadState reload = ReloadState.get(held);
        if (reload == null || !GUN.id().equals(GunBuilds.buildId(held)) || !CombatZones.isCombatZone(player)) return;
        float part = reload.percent(0);
        if (part > 0.06f && part < BREATHES_UNTIL) inhale(player, part);
    }

    /** Whoever stands before it slides together, to a spot some steps ahead: never into the face of the one who holds it. */
    private static void inhale(ServerPlayer player, float part) {
        ServerLevel level = player.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(player), spot = player.position().add(ahead.scale(BREATH_SPOT));
        for (LivingEntity e : KitTargeting.cone(player, BREATH_REACH, BREATH_ARC)) drag(e, spot, BREATH_PULL);
        LooseHits.pull(level, player.getEyePosition().add(player.getLookAngle().scale(2)), BREATH_REACH * 0.7, LooseHits.BLACK_HOLE * 0.5, player);
        if (player.tickCount % 6 == 0) KitFx.sound(player, INHALE.get(), 0.35f, 0.7f + 0.7f * part);
        // From all round the aim, never from the middle of it.
        Vec3 mouth = GunFx.muzzle(player), look = player.getLookAngle(), side = look.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(look);
        RandomSource random = level.random;
        double angle = random.nextDouble() * Math.PI * 2, wide = 1.1 + random.nextDouble() * 1.3;
        Vec3 from = mouth.add(look.scale(2.5 + random.nextDouble() * 2.5)).add(side.scale(Math.cos(angle) * wide)).add(up.scale(Math.sin(angle) * wide));
        suck(level, random.nextBoolean() ? GunSprite.of(GUN, "wind", 7, 0.7f).tint(0xD9C2F2).growing(0.25f) : rubbish(random, 7, 0.26f).growing(0.4f), from, mouth, 7);
    }

    /** Pulls somebody light a bit towards a place, faster the farther they are. */
    static void drag(LivingEntity e, Vec3 to, double most) {
        if (e.getMaxHealth() >= SpellTuning.HEAVY_HP) return;
        Vec3 in = to.subtract(e.position()).multiply(1, 0, 1);
        double far = in.length();
        if (far < 0.5) return;
        Vec3 pull = in.scale(Math.min(most, far * 0.25) / far);
        e.setDeltaMovement(pull.x, e.getDeltaMovement().y, pull.z);
        e.hurtMarked = true;
    }

    /** One picture that is there in so many ticks. They slow down by a tenth each tick. */
    static void suck(ServerLevel level, GunSprite picture, Vec3 from, Vec3 to, int ticks) {
        GunFx.fly(level, picture, from, to.subtract(from).scale(0.1 / (1 - Math.pow(0.9, ticks))));
    }

    static GunSprite rubbish(RandomSource random, int life, float size) {
        return GunSprite.of(GUN, RUBBISH[random.nextInt(RUBBISH.length)], life, size);
    }
}
