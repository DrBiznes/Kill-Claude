package com.killclaude.combat.gun;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.gun.shot.ShotModule;
import com.killclaude.items.ItemText;
import io.redspace.irons_artifice.api.BulletImpactEvent;
import io.redspace.irons_artifice.client.particle.ColorTransitionParticleOption;
import io.redspace.irons_artifice.data.ComponentType;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.data.Value;
import io.redspace.irons_artifice.data.ValueModifier;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.item.GunItem;
import io.redspace.irons_artifice.modifier.GunModifier;
import io.redspace.irons_artifice.modifier.ModifierItem;
import io.redspace.irons_artifice.modifier.OnShotEffect;
import io.redspace.irons_artifice.modifier.PostHitEffect;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Our own gun modifiers (COMBAT §2.2, docs/m1b/arsenal.md §2b). Like Iron's Arms' own, they are items,
 * because a gun's modifier slots hold items; but players never see one loose. They exist to be baked
 * into {@link GunBuilds}, are in no loot table and no creative tab, and show up only as a line in a
 * gun's tooltip. Part of the Iron's Arms wrapper with {@link ArtificeBridge} and {@link OwnGuns}.
 */
public final class OwnModifiers {
    private OwnModifiers() {}

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    /** Set on shots with Far Lookup. Value unused; presence is the flag. */
    private static final ComponentType<Boolean> FAR_LOOKUP_SHOT = new ComponentType<>(KcIds.id("far_lookup"), () -> false);
    /** The bullet's damage before Far Lookup, kept so a piercing bullet's second hit doesn't compound. */
    private static final ComponentType<Value> FAR_LOOKUP_BASE = new ComponentType<>(KcIds.id("far_lookup_base"), () -> Value.of(0));

    public static final DeferredItem<ModifierItem> HIGH_TEMPERATURE = modifier("high_temperature", new OwnModifier("high_temperature",
            c -> c.getOrCreate(ShotComponents.ON_SHOT).add(new RandomDamage()),
            percent(OwnTuning.TEMPERATURE_MIN), percent(OwnTuning.TEMPERATURE_MAX)));

    public static final DeferredItem<ModifierItem> FIRST_TOKEN = modifier("first_token", new OwnModifier("first_token",
            c -> c.getOrCreate(ShotComponents.ON_SHOT).add(new MagazineShot(true, OwnTuning.FIRST_TOKEN_MULTIPLIER)),
            percent(OwnTuning.FIRST_TOKEN_MULTIPLIER)));

    public static final DeferredItem<ModifierItem> STOP_SEQUENCE = modifier("stop_sequence", new OwnModifier("stop_sequence",
            c -> c.getOrCreate(ShotComponents.ON_SHOT).add(new MagazineShot(false, OwnTuning.STOP_SEQUENCE_MULTIPLIER)),
            percent(OwnTuning.STOP_SEQUENCE_MULTIPLIER)));

    public static final DeferredItem<ModifierItem> FAR_LOOKUP = modifier("far_lookup", new OwnModifier("far_lookup",
            c -> c.set(FAR_LOOKUP_SHOT, true),
            percent(OwnTuning.FAR_LOOKUP_MAX), (int) Math.round(OwnTuning.FAR_LOOKUP_START + OwnTuning.FAR_LOOKUP_MAX / OwnTuning.FAR_LOOKUP_PER_BLOCK)));

    public static final DeferredItem<ModifierItem> CACHE_HIT = modifier("cache_hit", new OwnModifier("cache_hit",
            c -> c.getOrCreate(ShotComponents.POST_HIT_EFFECTS).add(new RefundOnKill()),
            OwnTuning.CACHE_HIT_ROUNDS));

    /** What our own guns shoot instead of bullets ({@code combat/gun/shot}). */
    public static final DeferredItem<ModifierItem> RUBBER_DUCKS = ownShot("rubber_ducks", ShotModule.Kind.DUCK, OwnTuning.DUCK_BOUNCES);
    public static final DeferredItem<ModifierItem> WINDOWS = ownShot("windows", ShotModule.Kind.WINDOW, OwnTuning.WINDOWS, (int) Math.round(OwnTuning.WINDOW_DAMAGE * OwnTuning.WINDOW_BANG));
    public static final DeferredItem<ModifierItem> LOST = ownShot("lost", ShotModule.Kind.LOST, (int) OwnTuning.LOST_RANGE);

    public static final DeferredItem<ModifierItem> SHELLS = ownShot("shells", ShotModule.Kind.SHELL, percent(OwnTuning.PANIC_AGAIN));
    public static final DeferredItem<ModifierItem> BEAMS = ownShot("beams", ShotModule.Kind.BEAM, OwnTuning.BEAM_FORKS);
    public static final DeferredItem<ModifierItem> ROCKETS = ownShot("rockets", ShotModule.Kind.ROCKET, OwnTuning.SHIP_HOTFIXES);
    public static final DeferredItem<ModifierItem> UPLINK = ownShot("uplink", ShotModule.Kind.PILLAR, OwnTuning.UPLINK_LOCK / 20.0);

    private static DeferredItem<ModifierItem> ownShot(String id, ShotModule.Kind kind, Object... args) {
        return modifier(id, new OwnModifier(id, c -> c.set(ArtificeBridge.OWN_SHOT, kind), args));
    }

    static void init(IEventBus modBus, IEventBus gameBus) {
        ITEMS.register(modBus);
        gameBus.addListener(OwnModifiers::onImpact);
        Signatures.init(gameBus); // loads its modifiers into ITEMS too
    }

    static DeferredItem<ModifierItem> modifier(String id, GunModifier modifier) {
        return ITEMS.registerItem(id + "_modifier", properties -> new ModifierItem(properties.stacksTo(1), modifier));
    }

    private static int percent(double fraction) {
        return (int) Math.round(fraction * 100);
    }

    /** One of ours: what it does to a shot, a teal bullet trail, and one description line. */
    record OwnModifier(String id, Consumer<ShotComponentMap> effect, List<Object> args) implements GunModifier {
        OwnModifier(String id, Consumer<ShotComponentMap> effect, Object... args) {
            this(id, effect, List.of(args));
        }

        @Override
        public void apply(ShotComponentMap components) {
            effect.accept(components);
            components.getOrCreate(ShotComponents.PARTICLE_TRAIL).add(ColorTransitionParticleOption.bulletTrail(OwnGuns.TEAL, OwnGuns.TEAL_DARK));
        }

        @Override
        public void getDescriptionText(Consumer<Component> builder) {
            builder.accept(ItemText.line("killclaude.modifier." + id, args.toArray()).withStyle(ChatFormatting.AQUA));
        }
    }

    // --- Effects --------------------------------------------------------------------------------------

    private static void scaleDamage(ShotProfile profile, double multiplier) {
        profile.modifyValue(ShotComponents.DAMAGE, new ValueModifier(multiplier - 1.0, ValueModifier.Operation.MULTIPLY_TOTAL));
    }

    /** One roll per trigger pull, so every pellet of a shotgun blast agrees. */
    private record RandomDamage() implements OnShotEffect {
        @Override
        public void onShot(ServerLevel level, LivingEntity shooter, ShotProfile profile) {
            scaleDamage(profile, Mth.lerp(shooter.getRandom().nextDouble(), OwnTuning.TEMPERATURE_MIN, OwnTuning.TEMPERATURE_MAX));
        }
    }

    /** The profile's magazine is the count before this shot. */
    private record MagazineShot(boolean first, double multiplier) implements OnShotEffect {
        @Override
        public void onShot(ServerLevel level, LivingEntity shooter, ShotProfile profile) {
            int count = profile.magazineContents().count();
            if (first ? count >= profile.gun().magazineCapacity() : count == 1) scaleDamage(profile, multiplier);
        }
    }

    /** Runs after the hit's damage, so a dead target is one this bullet killed. */
    private record RefundOnKill() implements PostHitEffect {
        @Override
        public void postHit(ServerLevel level, Bullet bullet, HitResult hitResult, Entity entity) {
            if (!(entity instanceof LivingEntity target) || !target.isDeadOrDying()) return;
            if (!(bullet.getOwner() instanceof LivingEntity shooter)) return;
            ArtificeBridge.giveBack(shooter, bullet.getProfile().itemStack(), OwnTuning.CACHE_HIT_ROUNDS);
        }
    }

    /** The gun this bullet came from, if it is still in hand and not reloading: swapping guns before the bullet lands forfeits a refund. */
    static @org.jetbrains.annotations.Nullable ItemStack stillHeld(LivingEntity shooter, Bullet bullet) {
        ItemStack held = shooter.getMainHandItem();
        ItemStack fired = bullet.getProfile().itemStack();
        boolean same = held.getItem() instanceof GunItem && held.is(fired.getItem())
                && java.util.Objects.equals(GunBuilds.buildId(held), GunBuilds.buildId(fired)) && !GunItem.isReloading(held);
        return same ? held : null;
    }

    /** Fires before the bullet deals its damage. The pellet's component map is its own; the values in it are shared, so replace, never edit. */
    private static void onImpact(BulletImpactEvent event) {
        Bullet bullet = event.getBullet();
        if (bullet.level().isClientSide || !(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        ShotProfile profile = bullet.getProfile();
        Entity owner = bullet.getOwner();
        if (owner == null || !profile.peek(FAR_LOOKUP_SHOT)) return;
        ShotComponentMap components = profile.components();
        if (!components.has(FAR_LOOKUP_BASE)) components.set(FAR_LOOKUP_BASE, Value.of(profile.value(ShotComponents.DAMAGE)));
        double base = profile.value(FAR_LOOKUP_BASE);
        components.set(ShotComponents.DAMAGE, Value.of(base * (1.0 + farLookupBonus(owner.distanceTo(hit.getEntity())))));
    }

    /** Extra damage at this distance, as a fraction (0 up close, {@link OwnTuning#FAR_LOOKUP_MAX} at most). */
    public static double farLookupBonus(double distance) {
        return Mth.clamp((distance - OwnTuning.FAR_LOOKUP_START) * OwnTuning.FAR_LOOKUP_PER_BLOCK, 0.0, OwnTuning.FAR_LOOKUP_MAX);
    }
}
