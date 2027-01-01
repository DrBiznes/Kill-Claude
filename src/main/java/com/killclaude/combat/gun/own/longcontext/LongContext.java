package com.killclaude.combat.gun.own.longcontext;

import static com.killclaude.combat.gun.own.ShotMath.*;
import static com.killclaude.combat.gun.own.longcontext.LongContextTuning.*;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.gun.GunMods;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.shot.ShotKind;
import com.killclaude.combat.gun.shot.ShotModule;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import io.redspace.irons_artifice.data.FireMode;
import io.redspace.irons_artifice.data.PlayableSound;
import io.redspace.irons_artifice.data.RecoilProfile;
import io.redspace.irons_artifice.data.ReloadCueStack;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponentTemplate;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.gun.ArmPoseKind;
import io.redspace.irons_artifice.gun.GunProfile;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Long Context: a lance with a pen for a point, fed by a scroll. What it throws goes through everybody, grows a link with each and hits the next one harder. Every
 * fourth time a giant scroll rolls down the lane behind it, over all who stand there, and its writing burns. Whoever dies of it is rolled up, sealed and filed.
 */
public final class LongContext extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("long_context", "shoot"), PAPER = sound("long_context", "paper"), READ = sound("long_context", "read"),
            UNROLL = sound("long_context", "unroll"), CRUSH = sound("long_context", "crush"), SEALED = sound("long_context", "sealed");
    public static final ShotKind<LanceShot> LANCE = ShotModule.kind("long_context_lance", LanceShot::new);

    public static final LongContext GUN = new LongContext();

    /** What {@code LongContextClient} draws. */
    public static final int HALO = 0, STRIP = 1, STUCK = 2, PAGE = 3, END = 4, FILED = 5;

    private LongContext() {
        super("long_context", Tier.LEGENDARY, 0xF2D9A0, BuildTag.HEAVY, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "slow lance through a whole line of enemies, stronger with each; now and then a giant scroll rolls down the lane behind it";
    }

    @Override
    public boolean moves() {
        return true;
    }

    @Override
    public double power() {
        return POWER;
    }

    @Override
    public int charge() {
        return SCROLL_EVERY;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(MAGAZINE, SLOTS, RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.RIFLE,
                        sounds(ShotComponentTemplate.builder(DAMAGE, SPREAD, BLOWBACK, FIRE_DELAY, RecoilProfile.of(30, .45f, 1.9f, 111)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_MUZZLELOADER, 1.15f)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        cue(0.35, PAPER, 1.25f, 1.2f),
                        cue(0.9, IronsArtificeSounds.LEATHER_ACCENT, 1.25f, 0.9f),
                        cue(1.8, SEALED, 1, 1.3f),
                        cue(2.4, IronsArtificeSounds.COCK_HAMMER, 1.25f, 0.9f)))
                .equipSound(PlayableSound.of(IronsArtificeSounds.MUSKET_EQUIP, 0.75f, 0.9f, 1.1f))
                .build();
    }

    @Override
    protected Object[] numbers() {
        return new Object[] {percent(LINE_PER_ENEMY), SCROLL_EVERY};
    }

    @Override
    protected List<ResourceLocation> extras() {
        return List.of(GunMods.SCOPE);
    }

    @Override
    protected void shape(ShotComponentMap c) {
        shoots(c, LANCE);
        multiply(c, ShotComponents.DAMAGE, LINE_DAMAGE);
        multiply(c, ShotComponents.RELOAD_SPEED_MULTIPLIER, LINE_RELOAD);
        c.getOrCreate(ShotComponents.ON_SHOT).add((level, shooter, profile) -> KitFx.sound(shooter, PAPER.get(), 1.2f, 1));
    }

    @Override
    protected void dress(ShotProfile shot) {
        shot.components().set(ShotComponents.MUZZLE_FLASH, GunFx.flash(GunSprite.of(this, "flash", 6, 1.5f).growing(1.3f), GunSprite.of(this, "scraps", 11, 1.3f).growing(1.5f)));
    }

    @Override
    protected void onKill(ServerPlayer shooter, LivingEntity target, DamageEvent hit) {
        Vec3 middle = target.getBoundingBox().getCenter();
        GunFx.tell(shooter, this, FILED, middle, new Vec3(target.getBbWidth(), 0, 0), target.getBbHeight(), null);
        ServerLevel level = shooter.serverLevel();
        GunFx.sound(level, middle, PAPER, 1, 1.4f);
        DelayedHits.later(FILE_TICKS, () -> {
            GunFx.sound(level, middle, SEALED, 1.2f, 0.9f);
            GunFx.show(level, GunSprite.of(this, "flash", 7, 1.6f), middle);
        });
    }

    // --- The giant scroll -----------------------------------------------------------------------------

    /** It rolls along the shot, and where that meets the floor along the floor, until a wall. */
    static void unroll(ServerPlayer owner, ItemStack gun, double shot, Vec3 from, Vec3 way) {
        ServerLevel level = owner.serverLevel();
        Set<Integer> hit = new HashSet<>();
        Vec3 first = from.add(way.scale(1.4));
        // The way it goes, how high over the floor it is measured, and the page under it.
        Vec3[] at = {first, way, under(level, owner, first)};
        GunFx.sound(owner, SEALED, 1, 0.6f);
        DelayedHits.repeat(1, SCROLL_WAIT + SCROLL_STEPS, i -> {
            if (owner.isRemoved() || owner.level() != level) return false;
            if (i < SCROLL_WAIT) return true;
            if (i == SCROLL_WAIT) {
                GunFx.sound(level, first, UNROLL, 1.6f, 1);
                GunFx.sound(level, first, CRUSH, 1, 0.8f);
                GunFx.shake(owner, GUN.tier(), 1);
            }
            Vec3 next = at[0].add(at[1].scale(SCROLL_STEP));
            BlockHitResult wall = level.clip(new ClipContext(at[0], next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
            boolean end = i == SCROLL_WAIT + SCROLL_STEPS - 1;
            if (wall.getType() != HitResult.Type.MISS) {
                Vec3 met = SableBridge.toWorld(level, wall.getLocation());
                Vec3 flat = at[1].multiply(1, 0, 1), up = new Vec3(0, 1.05, 0);
                if (wall.getDirection().getAxis().isVertical() && flat.lengthSqr() > 0.04) {
                    at[1] = flat.normalize();
                    next = met.add(0, wall.getDirection().getStepY() * 0.6, 0).add(at[1].scale(0.3));
                } else if (level.clip(new ClipContext(at[0], at[0].add(up), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getType() == HitResult.Type.MISS
                        && level.clip(new ClipContext(at[0].add(up), next.add(up), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getType() == HitResult.Type.MISS) {
                    // A step.
                    next = next.add(up);
                } else {
                    next = met;
                    end = true;
                }
            }
            Vec3 page = under(level, owner, next);
            GunFx.tell(owner, GUN, PAGE, at[2], page, i - SCROLL_WAIT, null);
            over(level, owner, gun, shot, at[2], page, hit);
            at[0] = next;
            at[2] = page;
            if (end) {
                GunFx.tell(owner, GUN, END, page, page, 0, null);
                GunFx.sound(level, page, CRUSH, 1.2f, 1.1f);
                GunFx.show(level, GunSprite.of(GUN, "scraps", 12, 3).growing(1.6f), page.add(0, 0.8, 0));
            }
            return !end;
        });
    }

    /** On the floor if there is one near, or as far under the line of the shot. */
    private static Vec3 under(ServerLevel level, ServerPlayer owner, Vec3 at) {
        BlockHitResult floor = level.clip(new ClipContext(at, at.add(0, -1.7, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        return floor.getType() == HitResult.Type.MISS ? at.add(0, -1.2, 0) : SableBridge.toWorld(level, floor.getLocation()).add(0, 0.07, 0);
    }

    private static void over(ServerLevel level, ServerPlayer owner, ItemStack gun, double shot, Vec3 from, Vec3 to, Set<Integer> hit) {
        Vec3 way = to.subtract(from), flat = way.multiply(1, 0, 1);
        if (flat.lengthSqr() < 1e-4) return;
        Vec3 ahead = flat.normalize();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(SCROLL_HALF, 0, SCROLL_HALF).expandTowards(0, SCROLL_HIGH, 0), e -> e.isAlive() && KitTargeting.isValidTarget(owner, e))) {
            // The box is that of the whole piece: here only what the roll itself meets.
            Vec3 there = e.position().subtract(from);
            double aside = Math.abs(there.x * ahead.z - there.z * ahead.x) - e.getBbWidth() / 2;
            if (aside > SCROLL_HALF || !hit.add(e.getId())) continue;
            Combat.api().damage(DamageEvent.of(owner, e, GUN.itemId(), DamageEvent.Kind.AREA, shot * SCROLL_PART)
                    .weapon(gun).noCrit().hitStop(2).knockback(ahead.scale(SCROLL_PUSH).add(0, 0.25, 0)).proc(GunTuning.SECONDARY_PROC_COEFFICIENT, 0));
            GunFx.show(level, GunSprite.of(GUN, "scraps", 10, 2), e.getBoundingBox().getCenter());
            GunFx.sound(level, e.position(), CRUSH, 0.8f, 1.5f);
        }
        Push.blast(level, to, SCROLL_HALF, LooseHits.FULL_STOP, owner);
        // Letters shaken loose.
        for (int i = 0; i < 2; i++) {
            var random = level.random;
            GunFx.fly(level, GunSprite.of(GUN, "glyph_" + random.nextInt(6), 18 + random.nextInt(10), 0.22f), to.add(random.nextDouble() * 2 - 1, 0.3, random.nextDouble() * 2 - 1),
                    new Vec3(random.nextDouble() * 0.1 - 0.05, 0.16 + random.nextDouble() * 0.14, random.nextDouble() * 0.1 - 0.05));
        }
    }
}
