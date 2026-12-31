package com.killclaude.combat.gun.own.breakingchange;

import static com.killclaude.combat.gun.own.breakingchange.BreakingChangeTuning.*;

import com.killclaude.KcIds;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunMods;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunLadder;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.own.ShotMath;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import io.redspace.irons_artifice.api.GunAboutToShootEvent;
import io.redspace.irons_artifice.data.ComponentType;
import io.redspace.irons_artifice.data.FireMode;
import io.redspace.irons_artifice.data.MuzzleFlashType;
import io.redspace.irons_artifice.data.PlayableSound;
import io.redspace.irons_artifice.data.RecoilProfile;
import io.redspace.irons_artifice.data.ReloadCueStack;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponentTemplate;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.data.Value;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.gun.ArmPoseKind;
import io.redspace.irons_artifice.gun.GunProfile;
import io.redspace.irons_artifice.gun.HitEntityAccumulator;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.item.GunItem;
import io.redspace.irons_artifice.modifier.OnHitEffect;
import io.redspace.irons_artifice.modifier.OnShotEffect;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Breaking Change. Every blast cracks it in half, cracks the ground where it lands, and throws the shooter the other way. With the last shell the front half flies off, and
 * comes back. It has been mended with gold: how far it gapes says how many shells are gone ({@code BreakingChangeClient}).
 */
public final class BreakingChange extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("breaking_change", "shoot");
    static final DeferredHolder<SoundEvent, SoundEvent> CRACK = sound("breaking_change", "crack"), SNAP = sound("breaking_change", "snap"), FRACTURE = sound("breaking_change", "fracture");
    /** What its client class shows: the front half on its way, and the cracks in the floor. */
    public static final int SHOW_FRONT = 0, SHOW_CRACKS = 1;

    /** One pull of the trigger, shared by its pellets. */
    private static final class Blast {
        boolean landed;
        final Set<LivingEntity> hit = new HashSet<>();
    }

    private static final ComponentType<Blast> BLAST = new ComponentType<>(KcIds.id("breaking_blast"), Blast::new);
    private static final ComponentType<Boolean> KICKBACK_SHOT = new ComponentType<>(KcIds.id("kickback"), () -> false);

    public static final BreakingChange GUN = new BreakingChange();

    private BreakingChange() {
        super("breaking_change", Tier.RARE, 0xFFC23A, BuildTag.HEAVY, BuildTag.AIR, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "shotgun that cracks the ground around what it hits, with a kick that throws you back";
    }

    @Override
    public double power() {
        return 1.1;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(MAGAZINE, SLOTS, RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.RIFLE,
                        sounds(ShotComponentTemplate.builder(DAMAGE, SPREAD, BLOWBACK, FIRE_DELAY, RecoilProfile.of(30, .35f, 2, 999)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_MUZZLELOADER, 0.75f)
                                .projectileCount(PELLETS)
                                .muzzleFlash(MuzzleFlashType.TRIANGLE)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        cue(0.25, IronsArtificeSounds.BLUNDERBUSS_RELOAD_OPEN, 1.25f, 1),
                        cue(0.9, IronsArtificeSounds.BLUNDERBUSS_RELOAD_LOAD, 1.25f, 1),
                        cue(1.27, IronsArtificeSounds.BLUNDERBUSS_RELOAD_CLOSE, 1.25f, 1)))
                .equipSound(PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_CLOSE, 0.75f, 0.9f, 1.1f))
                .build();
    }

    @Override
    protected String modifier() {
        return "kickback";
    }

    @Override
    protected List<ResourceLocation> extras() {
        return List.of(GunMods.LEAD_CORE);
    }

    @Override
    protected void shape(ShotComponentMap c) {
        c.set(KICKBACK_SHOT, true);
        // Iron's Arms' own blowback is sent from the server and would overwrite the speed a player has built up.
        c.set(ShotComponents.CHARACTER_BLOWBACK, Value.of(0));
        c.getOrCreate(ShotComponents.ON_SHOT).add(new Breaks());
        c.getOrCreate(ShotComponents.ON_HIT).add(new Fracture());
    }

    /** Splinters of itself in the flash, cracks in place of the impact every gun may have. */
    @Override
    protected void dress(ShotProfile shot) {
        GunLadder.tracer(shot, colour());
        GunLadder.flash(shot, colour());
        GunFx.throwing(shot.components().getOrCreate(ShotComponents.MUZZLE_FLASH), GunSprite.of(this, "shard", 9, 0.16f), 5, 0.2f);
    }

    private record Breaks() implements OnShotEffect {
        @Override
        public void onShot(ServerLevel level, LivingEntity shooter, ShotProfile profile) {
            profile.components().set(BLAST, new Blast());
            KitFx.sound(shooter, CRACK.get(), 0.8f, 1);
            boolean last = GunItem.getMagazine(profile.itemStack()).isEmpty();
            if (shooter instanceof ServerPlayer player) {
                GunFx.shake(player, GUN.tier(), 0.7f);
                if (last) GunFx.tell(player, GUN, SHOW_FRONT, GunFx.muzzle(player), player.getLookAngle(), 1, null);
                if (!player.onGround() && CombatZones.isCombatZone(player)) {
                    GunFx.show(level, GunSprite.kit("ring", 7, 0.8f).tint(GUN.colour()).growing(3).onFloor(), player.position());
                    GunFx.show(level, GunSprite.of(GUN, "shard", 12, 0.2f), player.position(), 8, 0.3, 0.2);
                }
            }
            DelayedHits.later(last ? FRONT_TICKS : SNAP_TICKS, () -> {
                if (shooter.isAlive() && GUN.id().equals(GunBuilds.buildId(shooter.getMainHandItem()))) KitFx.sound(shooter, SNAP.get(), last ? 1 : 0.7f, last ? 0.85f : 1.15f);
            });
        }
    }

    /** Where the first pellet lands the world cracks. Whoever is near and was not hit by any pellet is hurt by it. */
    private record Fracture() implements OnHitEffect {
        @Override
        public void onHit(ServerLevel level, Bullet bullet, HitResult hit, HitEntityAccumulator accumulator) {
            if (!bullet.getProfile().components().has(BLAST) || !(bullet.getOwner() instanceof ServerPlayer shooter)) return;
            Blast blast = bullet.getProfile().peek(BLAST);
            if (hit instanceof EntityHitResult met && met.getEntity() instanceof LivingEntity target) blast.hit.add(target);
            if (blast.landed) return;
            blast.landed = true;
            Vec3 at = SableBridge.toWorld(level, hit.getLocation()).subtract(bullet.getDeltaMovement().normalize().scale(0.25));
            GunFx.show(level, GunSprite.of(GUN, "burst", 7, 1.1f).growing(1.4f), at);
            GunFx.show(level, GunSprite.of(GUN, "shard", 13, 0.26f), at, 14, 0.25, 0.32);
            GunFx.sound(level, at, FRACTURE, 0.9f, 0.9f + level.random.nextFloat() * 0.2f);
            // The point itself if there is no floor: then nothing is there that could crack.
            Vec3 floor = BigFx.floor(level, at, FRACTURE_RADIUS, bullet);
            if (floor != at) GunFx.tell(shooter, GUN, SHOW_CRACKS, floor.add(0, 0.06, 0), Vec3.ZERO, (float) FRACTURE_RADIUS * 2, null);
            Push.blast(level, at, FRACTURE_RADIUS, LooseHits.BREAKER, shooter);
            // The other pellets land in this tick or the next.
            DelayedHits.later(1, () -> {
                if (shooter.level() != level) return;
                for (LivingEntity near : ShotMath.enemiesNear(shooter, at, FRACTURE_RADIUS)) if (!blast.hit.contains(near)) ShotMath.secondary(shooter, near, "breaking_change_fracture", DamageEvent.Kind.AREA, FRACTURE_DAMAGE);
            });
        }
    }

    @Override
    protected void init(IEventBus gameBus) {
        gameBus.addListener(BreakingChange::onAboutToShoot);
    }

    /** Both sides: the shooting client moves itself, so speed it already has is kept; the server only forgives the fall. */
    private static void onAboutToShoot(GunAboutToShootEvent event) {
        if (!(event.getEntity() instanceof Player player) || !event.getShotProfile().peek(KICKBACK_SHOT) || !CombatZones.isCombatZone(player)) return;
        if (!player.level().isClientSide) {
            if (!player.onGround()) player.fallDistance = 0;
            return;
        }
        if (player.isLocalPlayer()) player.setDeltaMovement(kick(player.getDeltaMovement(), player.getLookAngle(), player.onGround()));
    }

    /** The shooter's speed after a blast. On the ground only a shot at the floor throws you; anything else is a nudge. */
    public static Vec3 kick(Vec3 motion, Vec3 look, boolean onGround) {
        boolean thrown = !onGround || look.y < -0.6;
        double push = thrown ? KICK_AIR : KICK_GROUND;
        Vec3 flat = new Vec3(motion.x - look.x * push, 0, motion.z - look.z * push);
        double speed = flat.length(), before = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        double cap = Math.max(before, KICK_MAX_SPEED);
        if (speed > cap) flat = flat.scale(cap / speed);
        double y = motion.y;
        // A fall is stopped before it is reversed, so a blast at the floor always lifts by the same amount.
        if (thrown) y = look.y < 0 ? Math.max(y, 0) * 0.5 - look.y * push : y - look.y * push * 0.5;
        return new Vec3(flat.x, y, flat.z);
    }
}
