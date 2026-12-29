package com.killclaude.combat.gun;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import io.redspace.irons_artifice.api.BulletImpactEvent;
import io.redspace.irons_artifice.api.GunAboutToShootEvent;
import io.redspace.irons_artifice.data.ComponentType;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.data.Value;
import io.redspace.irons_artifice.data.ValueModifier;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.gun.HitEntityAccumulator;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.item.GunItem;
import io.redspace.irons_artifice.modifier.ModifierItem;
import io.redspace.irons_artifice.modifier.OnHitEffect;
import io.redspace.irons_artifice.modifier.OnShotEffect;
import io.redspace.irons_artifice.modifier.PostHitEffect;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * What each gun of the playtest pool does that no other gun does (docs/m1b/arsenal.md §2). One
 * modifier per gun, on top of plain Iron's Arms ones, each with its own sound and particles so the
 * trick can be learned without reading. Numbers: {@link OwnTuning}. Part of the Iron's Arms wrapper.
 */
public final class Signatures {
    private Signatures() {}

    // --- Shot components ------------------------------------------------------------------------------

    /** Presence flags. */
    private static final ComponentType<Boolean> KICKBACK_SHOT = new ComponentType<>(KcIds.id("kickback"), () -> false);
    private static final ComponentType<Boolean> LAST_SHOT = new ComponentType<>(KcIds.id("last_shot"), () -> false);
    /** Full Stop: which of its shooter's rounds this is. */
    private static final ComponentType<Value> COUNTED = new ComponentType<>(KcIds.id("counted_shot"), () -> Value.of(0));
    private static final ComponentType<Boolean> BANK_SHOT = new ComponentType<>(KcIds.id("bank_shot"), () -> false);
    private static final ComponentType<Boolean> LINE_SHOT = new ComponentType<>(KcIds.id("line_shot"), () -> false);
    /** Bounces or enemies behind this bullet so far, and its damage before any of them. */
    private static final ComponentType<Value> STEPS = new ComponentType<>(KcIds.id("signature_steps"), () -> Value.of(0));
    private static final ComponentType<Value> STEP_BASE = new ComponentType<>(KcIds.id("signature_base"), () -> Value.of(0));

    // --- Modifiers ------------------------------------------------------------------------------------

    /** Token Stream: hits in a row climb in damage and pitch. */
    public static final DeferredItem<ModifierItem> STREAMING = OwnModifiers.modifier("streaming", new OwnModifiers.OwnModifier("streaming", c -> {
        c.getOrCreate(ShotComponents.ON_SHOT).add(new StreamDamage());
        c.getOrCreate(ShotComponents.POST_HIT_EFFECTS).add(new StreamHit());
    }, percent(OwnTuning.STREAM_PER_HIT * OwnTuning.STREAM_MAX_HITS), OwnTuning.STREAM_MAX_HITS));

    /** Hot Path: hits burn, and what dies burning flares and lights its neighbours. */
    public static final DeferredItem<ModifierItem> WILDFIRE = OwnModifiers.modifier("wildfire", new OwnModifiers.OwnModifier("wildfire",
            c -> c.getOrCreate(ShotComponents.POST_HIT_EFFECTS).add(new Ignite())));

    /** Breaking Change: a blast throws the shooter the other way. */
    public static final DeferredItem<ModifierItem> KICKBACK = OwnModifiers.modifier("kickback", new OwnModifiers.OwnModifier("kickback", c -> {
        c.set(KICKBACK_SHOT, true);
        // Iron's Arms' own blowback is sent from the server and would overwrite the speed a player has built up.
        c.set(ShotComponents.CHARACTER_BLOWBACK, Value.of(0));
    }));

    /** Full Stop: four hits in a row. The fourth hits triple with a shockwave, and a kill with it reloads the gun. A miss starts the count again. */
    public static final DeferredItem<ModifierItem> PUNCTUATION = OwnModifiers.modifier("punctuation", new OwnModifiers.OwnModifier("punctuation", c -> {
        multiply(c, ShotComponents.DAMAGE, OwnTuning.PUNCTUATION_DAMAGE);
        multiply(c, ShotComponents.FIRE_RATE, OwnTuning.PUNCTUATION_FIRE_RATE);
        c.getOrCreate(ShotComponents.ON_SHOT).add(new CountDown());
        c.getOrCreate(ShotComponents.ON_HIT).add(new Shockwave());
        c.getOrCreate(ShotComponents.POST_HIT_EFFECTS).add(new Landed());
        c.getOrCreate(ShotComponents.POST_HIT_EFFECTS).add(new ReloadOnLastKill());
    }, OwnTuning.PUNCTUATION_ROW, percent(OwnTuning.PUNCTUATION_LAST)));

    /** Edge Case: every wall turns the bullet toward an enemy and makes it stronger. */
    public static final DeferredItem<ModifierItem> BANK = OwnModifiers.modifier("bank", new OwnModifiers.OwnModifier("bank", c -> {
        c.set(BANK_SHOT, true);
        add(c, ShotComponents.PIERCING, 1);
        multiply(c, ShotComponents.RELOAD_SPEED_MULTIPLIER, OwnTuning.BANK_RELOAD);
    }, percent(OwnTuning.BANK_PER_BOUNCE)));

    /** Long Context: one rail shot through everything, stronger with every enemy it has read. */
    public static final DeferredItem<ModifierItem> LONG_CONTEXT = OwnModifiers.modifier("long_context", new OwnModifiers.OwnModifier("long_context", c -> {
        c.set(LINE_SHOT, true);
        multiply(c, ShotComponents.DAMAGE, OwnTuning.LINE_DAMAGE);
        multiply(c, ShotComponents.RELOAD_SPEED_MULTIPLIER, OwnTuning.LINE_RELOAD);
        multiply(c, ShotComponents.GRAVITY, 0);
        add(c, ShotComponents.PIERCING, 30);
        c.getOrCreate(ShotComponents.PARTICLE_TRAIL).add(KitFx.TEAL_BIG);
        c.getOrCreate(ShotComponents.ON_SHOT).add((level, shooter, profile) ->
                KitFx.sound(shooter, SoundEvents.TRIDENT_THUNDER.value(), 0.5f, 1.9f));
        c.getOrCreate(ShotComponents.POST_HIT_EFFECTS).add(new Reveal());
    }, percent(OwnTuning.LINE_PER_ENEMY)));

    static void init(IEventBus gameBus) {
        gameBus.addListener(Signatures::onImpact);
        gameBus.addListener(Signatures::onAboutToShoot);
        gameBus.addListener(Signatures::onBulletGone);
        gameBus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            STREAMS.remove(event.getEntity().getUUID());
            ROWS.remove(event.getEntity().getUUID());
        });
        gameBus.addListener((ServerStoppedEvent event) -> {
            STREAMS.clear();
            ROWS.clear();
            BURNING.clear();
        });
    }

    private static int percent(double fraction) {
        return (int) Math.round(fraction * 100);
    }

    private static void multiply(ShotComponentMap c, ComponentType<Value> type, double factor) {
        c.modifyValue(type, new ValueModifier(factor - 1, ValueModifier.Operation.MULTIPLY_TOTAL));
    }

    private static void add(ShotComponentMap c, ComponentType<Value> type, double amount) {
        c.modifyValue(type, new ValueModifier(amount, ValueModifier.Operation.ADD));
    }

    private static void scaleDamage(ShotProfile profile, double factor) {
        profile.modifyValue(ShotComponents.DAMAGE, new ValueModifier(factor - 1, ValueModifier.Operation.MULTIPLY_TOTAL));
    }

    private static void secondary(LivingEntity attacker, LivingEntity target, String id, DamageEvent.Kind kind, double amount) {
        Combat.api().damage(DamageEvent.of(attacker, target, KcIds.id(id), kind, amount)
                .weapon(GunKit.heldGun(attacker)).noCrit().hitStop(0).proc(GunTuning.SECONDARY_PROC_COEFFICIENT, 0));
    }

    private static List<LivingEntity> enemiesNear(Entity attacker, Vec3 at, double radius) {
        return attacker.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, radius * 2, radius * 2),
                e -> e.isAlive() && KitTargeting.isValidTarget(attacker, e) && e.getBoundingBox().getCenter().distanceToSqr(at) <= radius * radius);
    }

    // --- Token Stream: streaming ----------------------------------------------------------------------

    private record Stream(int hits, long at) {}

    private static final Map<UUID, Stream> STREAMS = new HashMap<>();

    /** Hits in a row this shooter has going, 0 once it has gone quiet. */
    public static int streak(LivingEntity shooter) {
        Stream stream = STREAMS.get(shooter.getUUID());
        return stream == null || shooter.level().getGameTime() - stream.at() > OwnTuning.STREAM_GAP_TICKS ? 0 : stream.hits();
    }

    private record StreamDamage() implements OnShotEffect {
        @Override
        public void onShot(ServerLevel level, LivingEntity shooter, ShotProfile profile) {
            scaleDamage(profile, 1 + OwnTuning.STREAM_PER_HIT * streak(shooter));
        }
    }

    private record StreamHit() implements PostHitEffect {
        @Override
        public void postHit(ServerLevel level, Bullet bullet, HitResult hitResult, Entity entity) {
            if (!(bullet.getOwner() instanceof LivingEntity shooter) || !(entity instanceof LivingEntity)) return;
            int before = streak(shooter), hits = Math.min(OwnTuning.STREAM_MAX_HITS, before + 1);
            STREAMS.put(shooter.getUUID(), new Stream(hits, level.getGameTime()));
            float full = hits / (float) OwnTuning.STREAM_MAX_HITS;
            if (shooter instanceof ServerPlayer player) {
                player.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.35f, 0.8f + 1.1f * full);
                if (hits == OwnTuning.STREAM_MAX_HITS && before < hits) player.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 1.6f);
            }
            KitFx.particles(level, hits == OwnTuning.STREAM_MAX_HITS ? KitFx.TEAL_BIG : KitFx.TEAL_SMALL, hitResult.getLocation(), 1 + (int) (4 * full), 0.12, 0.02);
        }
    }

    // --- Hot Path: wildfire ---------------------------------------------------------------------------

    private static final class Burn {
        long until;
        boolean flared;
    }

    /** Keyed by the entity itself, so nothing outlives its target by more than one burn tick. */
    private static final Map<LivingEntity, Burn> BURNING = new HashMap<>();

    public static boolean isBurning(LivingEntity target) {
        return BURNING.containsKey(target);
    }

    private static void ignite(LivingEntity attacker, LivingEntity target) {
        long until = target.level().getGameTime() + OwnTuning.BURN_TICKS;
        Burn running = BURNING.get(target);
        if (running != null) {
            running.until = until;
            return;
        }
        Burn burn = new Burn();
        burn.until = until;
        BURNING.put(target, burn);
        DelayedHits.repeat(OwnTuning.BURN_EVERY, 1000, i -> {
            boolean gone = target.isRemoved() && !target.isDeadOrDying();
            if (gone || burn.flared || !attacker.isAlive() || attacker.level() != target.level() || target.level().getGameTime() > burn.until) {
                BURNING.remove(target, burn);
                return false;
            }
            if (target.isAlive()) {
                Vec3 middle = target.getBoundingBox().getCenter();
                KitFx.particles((ServerLevel) target.level(), ParticleTypes.SOUL_FIRE_FLAME, middle, 5, target.getBbWidth() * 0.4, 0.02);
                secondary(attacker, target, "wildfire_burn", DamageEvent.Kind.STATUS, OwnTuning.BURN_DAMAGE);
            }
            if (target.isAlive()) return true;
            flare(attacker, target, burn);
            return false;
        });
    }

    /** Once per target: teal fire bursts out of it and lights everyone near. Their own deaths flare later, so a pack goes up in a chain. */
    private static void flare(LivingEntity attacker, LivingEntity target, Burn burn) {
        if (burn.flared) return;
        burn.flared = true;
        BURNING.remove(target, burn);
        ServerLevel level = (ServerLevel) target.level();
        Vec3 at = target.getBoundingBox().getCenter();
        KitFx.particles(level, ParticleTypes.SOUL_FIRE_FLAME, at, 40, 0.3, 0.16);
        KitFx.particles(level, KitFx.TEAL_BIG, at, 14, 0.7, 0.05);
        KitFx.sound(level, at, SoundEvents.FIRECHARGE_USE, 0.9f, 0.8f + level.random.nextFloat() * 0.3f);
        for (LivingEntity near : enemiesNear(attacker, at, OwnTuning.FLARE_RADIUS)) {
            if (near == target) continue;
            ignite(attacker, near);
            secondary(attacker, near, "wildfire_flare", DamageEvent.Kind.AREA, OwnTuning.FLARE_DAMAGE);
        }
    }

    private record Ignite() implements PostHitEffect {
        @Override
        public void postHit(ServerLevel level, Bullet bullet, HitResult hitResult, Entity entity) {
            if (!(bullet.getOwner() instanceof LivingEntity shooter) || !(entity instanceof LivingEntity target) || !KitTargeting.isValidTarget(shooter, target) && target.isAlive()) return;
            ignite(shooter, target);
            Burn burn = BURNING.get(target);
            if (target.isDeadOrDying() && burn != null) flare(shooter, target, burn);
        }
    }

    // --- Breaking Change: kickback --------------------------------------------------------------------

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
        double push = thrown ? OwnTuning.KICK_AIR : OwnTuning.KICK_GROUND;
        Vec3 flat = new Vec3(motion.x - look.x * push, 0, motion.z - look.z * push);
        double speed = flat.length(), before = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        double cap = Math.max(before, OwnTuning.KICK_MAX_SPEED);
        if (speed > cap) flat = flat.scale(cap / speed);
        double y = motion.y;
        // A fall is stopped before it is reversed, so a blast at the floor always lifts by the same amount.
        if (thrown) y = look.y < 0 ? Math.max(y, 0) * 0.5 - look.y * push : y - look.y * push * 0.5;
        return new Vec3(flat.x, y, flat.z);
    }

    // --- Full Stop: punctuation -----------------------------------------------------------------------

    /** Shots in a row that have not missed, the one in the air counted, and whether that one is still on its way. */
    private static final class Row {
        int shots, serial;
        boolean open;
    }

    private static final Map<UUID, Row> ROWS = new HashMap<>();

    /** How many rounds of Full Stop this shooter has sent in a row without a miss. The next is the big one at {@link OwnTuning#PUNCTUATION_ROW} - 1. */
    public static int row(LivingEntity shooter) {
        Row row = ROWS.get(shooter.getUUID());
        return row == null ? 0 : row.shots;
    }

    private static void missed(LivingEntity shooter, Row row, boolean big) {
        boolean lost = big || row.shots > 0;
        row.shots = 0;
        row.open = false;
        if (lost && shooter instanceof ServerPlayer player) player.playNotifySound(SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.7f, 0.55f);
    }

    /** The clicks count the row, not the magazine: it goes on through a reload, and a miss starts it again. */
    private record CountDown() implements OnShotEffect {
        @Override
        public void onShot(ServerLevel level, LivingEntity shooter, ShotProfile profile) {
            Row row = ROWS.computeIfAbsent(shooter.getUUID(), id -> new Row());
            // A bullet flies 12 blocks a tick, so one that has met nobody by the next shot has gone into the sky.
            if (row.open) missed(shooter, row, false);
            row.open = true;
            profile.components().set(COUNTED, Value.of(++row.serial));
            if (row.shots < OwnTuning.PUNCTUATION_ROW - 1) {
                KitFx.sound(shooter, SoundEvents.NOTE_BLOCK_BIT.value(), 0.5f, 0.7f + 0.25f * row.shots);
                row.shots++;
                return;
            }
            row.shots = 0;
            profile.components().set(LAST_SHOT, true);
            scaleDamage(profile, OwnTuning.PUNCTUATION_LAST);
            KitFx.sound(shooter, SoundEvents.WARDEN_SONIC_BOOM, 0.45f, 1.6f);
        }
    }

    /** Whether this bullet is the last one this shooter sent, and nothing is known of it yet. */
    private static @org.jetbrains.annotations.Nullable Row waitingFor(LivingEntity shooter, ShotProfile profile) {
        Row row = ROWS.get(shooter.getUUID());
        return row != null && row.open && profile.components().has(COUNTED) && (int) profile.value(COUNTED) == row.serial ? row : null;
    }

    private record Landed() implements PostHitEffect {
        @Override
        public void postHit(ServerLevel level, Bullet bullet, HitResult hitResult, Entity entity) {
            if (!(bullet.getOwner() instanceof LivingEntity shooter) || !(entity instanceof LivingEntity target)) return;
            if (!KitTargeting.isValidTarget(shooter, target) && target.isAlive()) return;
            Row row = waitingFor(shooter, bullet.getProfile());
            if (row == null) return;
            row.open = false;
            // As many sparks as the row is long, so that the count can be seen where one aims.
            if (row.shots > 0) KitFx.particles(level, KitFx.TEAL_BIG, hitResult.getLocation().add(0, 0.4, 0), row.shots, 0.18, 0);
        }
    }

    /** A round of Full Stop that is gone and met nobody was a miss, whatever it hit instead. */
    private static void onBulletGone(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Bullet bullet) || bullet.getProfile() == null) return;
        if (!(bullet.getOwner() instanceof LivingEntity shooter)) return;
        Row row = waitingFor(shooter, bullet.getProfile());
        if (row != null) missed(shooter, row, bullet.getProfile().peek(LAST_SHOT));
    }

    private record Shockwave() implements OnHitEffect {
        @Override
        public void onHit(ServerLevel level, Bullet bullet, HitResult hitResult, HitEntityAccumulator accumulator) {
            // Only on an enemy: the big round at a wall is a miss like any other.
            if (!bullet.getProfile().peek(LAST_SHOT) || !(hitResult instanceof EntityHitResult) || !(bullet.getOwner() instanceof LivingEntity shooter)) return;
            Vec3 at = SableBridge.toWorld(level, hitResult.getLocation());
            Push.blast(level, at, OwnTuning.PUNCTUATION_RADIUS, LooseHits.FULL_STOP, shooter instanceof ServerPlayer player ? player : null);
            for (int i = 0; i < 32; i++) {
                double a = i * Math.PI / 16;
                level.sendParticles(KitFx.TEAL_BIG, at.x + Math.cos(a) * 1.2, at.y, at.z + Math.sin(a) * 1.2, 0, Math.cos(a), 0, Math.sin(a), 0.5);
            }
            KitFx.particles(level, ParticleTypes.EXPLOSION, at, 1, 0, 0);
            KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 1.5f);
            for (LivingEntity near : enemiesNear(shooter, at, OwnTuning.PUNCTUATION_RADIUS)) {
                if (!accumulator.contains(near)) secondary(shooter, near, "punctuation_wave", DamageEvent.Kind.AREA, OwnTuning.PUNCTUATION_WAVE);
            }
        }
    }

    private record ReloadOnLastKill() implements PostHitEffect {
        @Override
        public void postHit(ServerLevel level, Bullet bullet, HitResult hitResult, Entity entity) {
            if (!bullet.getProfile().peek(LAST_SHOT) || !(entity instanceof LivingEntity target) || !target.isDeadOrDying()) return;
            if (!(bullet.getOwner() instanceof LivingEntity shooter)) return;
            ItemStack held = OwnModifiers.stillHeld(shooter, bullet);
            if (held == null) return;
            GunItem.setMagazine(held, GunItem.getMagazine(held).with(((GunItem) held.getItem()).magazineCapacity()));
            KitFx.sound(shooter, SoundEvents.PLAYER_LEVELUP, 0.5f, 1.9f);
        }
    }

    // --- Edge Case and Long Context: a bullet that grows ----------------------------------------------

    private static void onImpact(BulletImpactEvent event) {
        Bullet bullet = event.getBullet();
        if (bullet.level().isClientSide || !(bullet.getOwner() instanceof LivingEntity shooter)) return;
        ShotProfile profile = bullet.getProfile();
        if (event.getRayTraceResult() instanceof BlockHitResult && profile.peek(BANK_SHOT)) {
            int bounce = (int) profile.value(STEPS) + 1;
            if (bounce > (int) profile.value(ShotComponents.RICOCHET)) return;
            grow(profile, bounce, 1 + Math.min(OwnTuning.BANK_MAX, OwnTuning.BANK_PER_BOUNCE * bounce));
            bullet.clearPierced();
            Vec3 at = SableBridge.toWorld(bullet.level(), event.getRayTraceResult().getLocation());
            KitFx.sound((ServerLevel) bullet.level(), at, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 0.8f + 0.2f * bounce);
            KitFx.particles((ServerLevel) bullet.level(), KitFx.TEAL_BIG, at, 6, 0.1, 0.05);
            // The bounce itself happens after this event, so aim it once it has turned.
            DelayedHits.later(1, () -> bank(shooter, bullet));
        } else if (event.getRayTraceResult() instanceof EntityHitResult hit && profile.peek(LINE_SHOT) && hit.getEntity() instanceof LivingEntity) {
            int read = (int) profile.value(STEPS);
            grow(profile, read + 1, 1 + Math.min(OwnTuning.LINE_MAX, OwnTuning.LINE_PER_ENEMY * read));
        }
    }

    /** The bullet's component map is its own; the values in it are shared between pellets, so replace, never edit. */
    private static void grow(ShotProfile profile, int steps, double factor) {
        ShotComponentMap components = profile.components();
        if (!components.has(STEP_BASE)) components.set(STEP_BASE, Value.of(profile.value(ShotComponents.DAMAGE)));
        components.set(STEPS, Value.of(steps));
        components.set(ShotComponents.DAMAGE, Value.of(profile.value(STEP_BASE) * factor));
    }

    /** Turns a bullet that has just bounced toward the nearest enemy it can see. */
    private static void bank(LivingEntity shooter, Bullet bullet) {
        if (bullet.isRemoved()) return;
        Vec3 from = bullet.position();
        LivingEntity best = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity enemy : enemiesNear(shooter, from, OwnTuning.BANK_RANGE)) {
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

    private record Reveal() implements PostHitEffect {
        @Override
        public void postHit(ServerLevel level, Bullet bullet, HitResult hitResult, Entity entity) {
            if (!(entity instanceof LivingEntity target)) return;
            if (target.isAlive()) target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
            int read = (int) bullet.getProfile().value(STEPS);
            KitFx.sound(level, hitResult.getLocation(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, Math.min(2f, 0.7f + 0.2f * read));
            KitFx.particles(level, KitFx.TEAL_BIG, hitResult.getLocation(), 10, 0.15, 0.1);
        }
    }
}
