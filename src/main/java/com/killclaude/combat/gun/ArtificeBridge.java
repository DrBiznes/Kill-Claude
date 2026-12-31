package com.killclaude.combat.gun;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.shot.ShotKind;
import com.killclaude.items.Passive;
import com.killclaude.items.ProcFeed;
import com.killclaude.items.fx.ItemFx;
import io.redspace.irons_artifice.api.AmmoEvent;
import io.redspace.irons_artifice.api.GunShootEvent;
import io.redspace.irons_artifice.damage.DamageSources;
import io.redspace.irons_artifice.api.BulletImpactEvent;
import io.redspace.irons_artifice.data.ComponentType;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.data.ValueModifier;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.item.GunItem;
import io.redspace.irons_artifice.item.GunplayManager;
import io.redspace.irons_artifice.item.MagazineContents;
import io.redspace.irons_artifice.menu.GunContainer;
import io.redspace.irons_artifice.menu.GunModifierMenu;
import io.redspace.irons_artifice.modifier.ModifierItem;
import io.redspace.irons_artifice.registry.IronsArtificeEntities;
import java.util.List;
import java.util.HashMap;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The bridge to Iron's Arms 'n Artifice (TECH §1 thin-wrapper rule). Only this class, {@link OwnModifiers}
 * and our own guns ({@code own}) import it, and on the client {@code GunGlowLayer}. Iron's Arms is a port branch on 1.21.1; when its API moves,
 * those files are what change.
 *
 * <ul>
 *   <li>Bullet (and modifier side-effect) damage in a combat zone is cancelled and re-issued as a
 *       {@link DamageEvent}, so stats, crits, triggers, hit-stop and damage numbers apply to guns.</li>
 *   <li>The client-sent fire direction is clamped to the server's view of the look.</li>
 *   <li>Shots, empty magazines and finished reloads fire ON_SHOT / ON_EMPTY / ON_RELOAD.</li>
 *   <li>The modifier screen (G) is closed by {@link GunLock} (packet mixin, plus a menu-open backstop here).</li>
 *   <li>Gun builds are baked into the gun's own modifier container ({@link #bakeModifiers}).</li>
 * </ul>
 * Server side only, except {@link #isGun} and {@link #isScoping}.
 */
public final class ArtificeBridge {
    private ArtificeBridge() {}

    public static final String MODID = io.redspace.irons_artifice.IronsArtifice.MODID;

    /** Magazine count when a reload started, per player, to fire ON_RELOAD when it finishes. */
    private static final HashMap<UUID, Integer> RELOAD_START = new HashMap<>();

    static void register(IEventBus gameBus) {
        // Above ZoneRules (NORMAL), which cancels every non-pipeline damage type in a zone.
        gameBus.addListener(EventPriority.HIGH, ArtificeBridge::onIncomingDamage);
        gameBus.addListener(ArtificeBridge::onImpact);
        gameBus.addListener(ArtificeBridge::onShootPre);
        gameBus.addListener(ArtificeBridge::onShootPost);
        gameBus.addListener(EventPriority.LOWEST, true, ArtificeBridge::onConsume);
        gameBus.addListener(ArtificeBridge::onBulletJoins);
        gameBus.addListener(ArtificeBridge::onContainerOpen);
        gameBus.addListener(ArtificeBridge::onPlayerTick);
        gameBus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> RELOAD_START.remove(event.getEntity().getUUID()));
        gameBus.addListener((ServerStoppedEvent event) -> RELOAD_START.clear());
    }

    // --- Items ----------------------------------------------------------------------------------------

    public static boolean isModifier(ItemStack stack) {
        return stack.getItem() instanceof ModifierItem;
    }

    public static boolean isGun(ItemStack stack) {
        return stack.getItem() instanceof GunItem;
    }

    /** Whether they look through the scope of a gun. On both sides. */
    public static boolean isScoping(LivingEntity entity) {
        return GunItem.isScoping(entity);
    }

    // --- Our own shots --------------------------------------------------------------------------------

    /** On a shot that isn't a bullet: what flies instead ({@code combat/gun/shot}). */
    public static final ComponentType<ShotKind<?>> OWN_SHOT = new ComponentType<>(KcIds.id("own_shot"), () -> null);

    /** Iron's Arms has no way to shoot something else, so its bullet is stopped at the door and ours takes its place, its way and its damage. */
    private static void onBulletJoins(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof Bullet bullet) || !(bullet.getOwner() instanceof ServerPlayer shooter)) return;
        ShotProfile profile = bullet.getProfile();
        ShotKind<?> kind = profile == null || !profile.components().has(OWN_SHOT) ? null : profile.peek(OWN_SHOT);
        if (kind == null || !CombatZones.isCombatZone(shooter)) return;
        event.setCanceled(true);
        com.killclaude.combat.gun.shot.OwnShot shot = kind.shoot(shooter, profile.itemStack(), bullet.resolveDamage() * GunPower.of(profile.itemStack()), bullet.position(), bullet.getDeltaMovement());
        if (shot != null) shot.proc(procCoefficient(profile));
    }

    /** How readily a hit of this shot sets items off: by the gun as it fired, modifiers included. */
    static double procCoefficient(ShotProfile profile) {
        double pellets = profile.components().has(ShotComponents.PROJECTILE_COUNT) ? profile.value(ShotComponents.PROJECTILE_COUNT) : 1;
        return GunTuning.procCoefficient(profile.itemStack(), profile.fireDelayTicks(), pellets, profile.gun().magazineCapacity(), profile.gun().reloadTimeTicks());
    }

    /** Puts rounds back into the gun that shot, if it is still in the hand and not being reloaded. */
    public static boolean giveBack(LivingEntity shooter, ItemStack fired, int rounds) {
        ItemStack held = shooter.getMainHandItem();
        if (!(held.getItem() instanceof GunItem gun) || !held.is(fired.getItem()) || !java.util.Objects.equals(GunBuilds.buildId(held), GunBuilds.buildId(fired)) || GunItem.isReloading(held)) return false;
        MagazineContents magazine = GunItem.getMagazine(held);
        GunItem.setMagazine(held, magazine.with(Math.min(gun.magazineCapacity(), magazine.count() + rounds)));
        return true;
    }

    // --- Damage ---------------------------------------------------------------------------------------

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || !CombatZones.isCombatZone(target)) return;
        DamageSource source = event.getSource();
        if (!source.is(GunTuning.CONVERTED_DAMAGE)) return;
        // The original hit never lands in a zone; the pipeline hit below replaces it.
        event.setCanceled(true);
        // Player-caused only, and no friendly fire outside the hub's arena. Enemy gunmen would need their own rule (none in M1b).
        if (!(source.getEntity() instanceof Player shooter) || target instanceof Player other && !com.killclaude.combat.weapon.KitTargeting.duel.test(shooter, other)) return;

        Entity direct = source.getDirectEntity();
        boolean bullet = source.is(DamageSources.BULLET_DAMAGE_TYPE);
        ItemStack gun = direct instanceof Bullet b && !b.getProfile().itemStack().isEmpty() ? b.getProfile().itemStack() : GunKit.heldGun(shooter);
        // Only what the bullet itself does: a modifier's blast or chain stays as Iron's Arms made it.
        DamageEvent hit = DamageEvent.of(shooter, target, attackId(source, direct),
                        bullet ? DamageEvent.Kind.RANGED : DamageEvent.Kind.AREA, event.getAmount() * (bullet ? GunPower.of(gun) : 1))
                .direct(direct).weapon(gun);
        if (bullet) {
            hit.hitStop(direct instanceof Bullet b ? hitStopFor(b.getProfile().fireDelayTicks()) : GunTuning.SLOW_HIT_STOP_TICKS).proc(direct instanceof Bullet b ? procCoefficient(b.getProfile()) : 1, 0);
        } else {
            hit.noCrit().hitStop(0).proc(GunTuning.SECONDARY_PROC_COEFFICIENT, 0);
            if (source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) hit.tag(com.killclaude.combat.HitTag.EXPLOSION);
        }
        // Iron's Arms applies its own bullet knockback after hurt(); hit-stop parks it, so no knockback here.
        Combat.api().damage(hit);
    }

    /** A bullet that hits something loose moves it. */
    private static void onImpact(BulletImpactEvent event) {
        Bullet bullet = event.getBullet();
        if (!(bullet.level() instanceof ServerLevel level) || !(bullet.getOwner() instanceof ServerPlayer shooter) || !CombatZones.isCombatZone(shooter)) return;
        LooseHits.shot(level, event.getRayTraceResult(), bullet.getDeltaMovement(), LooseHits.byDamage(bullet.resolveDamage()), shooter);
    }

    private static int hitStopFor(int fireDelayTicks) {
        if (fireDelayTicks <= GunTuning.NO_HIT_STOP_DELAY_TICKS) return 0;
        return fireDelayTicks <= GunTuning.FAST_FIRE_DELAY_TICKS ? GunTuning.FAST_HIT_STOP_TICKS : GunTuning.SLOW_HIT_STOP_TICKS;
    }

    /** The gun's item id for bullets ("which gun hit"), otherwise the damage type id. */
    private static ResourceLocation attackId(DamageSource source, @Nullable Entity direct) {
        if (direct instanceof Bullet bullet && !bullet.getProfile().itemStack().isEmpty()) {
            return BuiltInRegistries.ITEM.getKey(bullet.getProfile().itemStack().getItem());
        }
        return source.typeHolder().unwrapKey().map(k -> k.location())
                .orElse(ResourceLocation.fromNamespaceAndPath(MODID, "unknown"));
    }

    // --- Aim ------------------------------------------------------------------------------------------

    private static void onShootPre(GunShootEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !CombatZones.isCombatZone(player)) return;
        event.setDirection(clampDirection(event.getDirection(), player.getLookAngle(), Math.toRadians(GunTuning.AIM_TOLERANCE_DEGREES)));
    }

    /** {@code wanted} rotated toward {@code look} until it is at most {@code maxAngle} radians away. */
    static Vec3 clampDirection(Vec3 wanted, Vec3 look, double maxAngle) {
        if (wanted.lengthSqr() < 1.0e-8) return look;
        Vec3 a = look.normalize();
        Vec3 b = wanted.normalize();
        double cos = Math.max(-1.0, Math.min(1.0, a.dot(b)));
        double angle = Math.acos(cos);
        if (angle <= maxAngle) return wanted;
        // Slerp from the look toward the wanted direction, stopping at maxAngle.
        double sin = Math.sin(angle);
        if (sin < 1.0e-6) return a; // opposite: no defined plane, fall back to the look
        double t = maxAngle / angle;
        double wa = Math.sin((1.0 - t) * angle) / sin;
        double wb = Math.sin(t * angle) / sin;
        return a.scale(wa).add(b.scale(wb)).normalize().scale(wanted.length());
    }

    // --- Triggers -------------------------------------------------------------------------------------

    private static void onShootPost(GunShootEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !CombatZones.isCombatZone(player)) return;
        fire(TriggerType.ON_SHOT, player);
        ItemStack gun = event.getShotProfile().itemStack();
        // The magazine was depleted before the shot was spawned, so this is the post-shot count.
        if (gun.getItem() instanceof GunItem && GunItem.getMagazine(gun).isEmpty()) fire(TriggerType.ON_EMPTY, player);
    }

    /** A shot that costs nothing: Iron's Arms rolls that itself, off the player's attribute, and cancels this. */
    private static void onConsume(AmmoEvent.Consume event) {
        if (event.isCanceled() && event.getEntity() instanceof ServerPlayer player) {
            ProcFeed.show(player, Passive.RETRY);
            ItemFx.spot(player, Passive.RETRY);
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        UUID id = player.getUUID();
        ItemStack held = player.getMainHandItem();
        boolean reloading = CombatZones.isCombatZone(player) && held.getItem() instanceof GunItem && GunItem.isReloading(held);
        Integer start = RELOAD_START.get(id);
        if (reloading) {
            if (start == null) RELOAD_START.put(id, GunItem.getMagazine(held).count());
            return;
        }
        if (start == null) return;
        RELOAD_START.remove(id);
        // Only a reload that actually loaded rounds counts (a weapon swap cancels it).
        if (held.getItem() instanceof GunItem && GunItem.getMagazine(held).count() > start) fire(TriggerType.ON_RELOAD, player);
    }

    private static void fire(TriggerType type, LivingEntity owner) {
        Combat.api().fireTrigger(new TriggerContext(type, owner, null, null, 1.0, 0));
    }

    // --- Modifier screen ------------------------------------------------------------------------------

    /**
     * Backstop for {@link GunLock}: the open-menu packet is already cancelled by a mixin, but if anything
     * else opens the modifier menu, close it again.
     */
    private static void onContainerOpen(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getContainer() instanceof GunModifierMenu)) return;
        player.closeContainer();
        GunLock.tellLocked(player);
    }

    /**
     * Fills the gun's modifier slots with these modifier items, the same way the modifier screen does
     * (Iron's Arms' own container: same component, same patch rebuild).
     *
     * @return false if the stack isn't a gun, an id isn't a modifier, or there are more modifiers than slots
     */
    public static boolean bakeModifiers(ItemStack gun, List<ResourceLocation> modifierIds) {
        if (!(gun.getItem() instanceof GunItem)) return false;
        GunContainer container = new GunContainer(gun);
        if (modifierIds.size() > container.getContainerSize()) {
            KillClaude.LOGGER.warn("{} modifiers for a gun with {} slots", modifierIds.size(), container.getContainerSize());
            return false;
        }
        for (int i = 0; i < modifierIds.size(); i++) {
            var item = BuiltInRegistries.ITEM.getOptional(modifierIds.get(i)).orElse(null);
            if (!(item instanceof ModifierItem)) {
                KillClaude.LOGGER.warn("{} is not an Iron's Arms modifier", modifierIds.get(i));
                return false;
            }
            container.setItem(i, new ItemStack(item));
        }
        container.setChanged();
        return true;
    }

    /** The modifier item ids baked into a gun, slot order, empties skipped. For tests and tooltips. */
    public static List<ResourceLocation> bakedModifiers(ItemStack gun) {
        if (!(gun.getItem() instanceof GunItem)) return List.of();
        GunContainer container = new GunContainer(gun);
        java.util.ArrayList<ResourceLocation> out = new java.util.ArrayList<>();
        for (ItemStack item : container.getItems()) {
            if (!item.isEmpty()) out.add(BuiltInRegistries.ITEM.getKey(item.getItem()));
        }
        return out;
    }

    /** Opens the modifier menu exactly like Iron's Arms' G packet would, mixin included. For game tests. */
    public static void pressModifierKeyForTest(ServerPlayer player) {
        io.redspace.irons_artifice.network.packets.ServerboundOpenModifierMenuPacket.handle(
                io.redspace.irons_artifice.network.packets.ServerboundOpenModifierMenuPacket.INSTANCE,
                fakeContext(player));
    }

    /** A payload context that only knows its player (everything else returns null). */
    private static net.neoforged.neoforge.network.handling.IPayloadContext fakeContext(ServerPlayer player) {
        return (net.neoforged.neoforge.network.handling.IPayloadContext) java.lang.reflect.Proxy.newProxyInstance(
                ArtificeBridge.class.getClassLoader(),
                new Class<?>[] {net.neoforged.neoforge.network.handling.IPayloadContext.class},
                (proxy, method, args) -> method.getName().equals("player") ? player : null);
    }

    public static boolean isModifierMenuOpen(ServerPlayer player) {
        return player.containerMenu instanceof GunModifierMenu;
    }

    // --- Dev / tests ----------------------------------------------------------------------------------

    /**
     * Hits {@code target} exactly the way an Iron's Arms bullet from {@code shooter} does (vanilla
     * {@code hurt} with {@code irons_artifice:bullet}), without spawning a projectile. For game tests.
     *
     * @return what vanilla {@code hurt} returned (false when the zone rules took over)
     */
    public static boolean hurtAsBullet(Player shooter, LivingEntity target, float amount) {
        Bullet bullet = new Bullet(io.redspace.irons_artifice.registry.IronsArtificeEntities.BULLET.get(), shooter.level());
        bullet.setOwner(shooter);
        bullet.setPos(shooter.getEyePosition());
        return target.hurt(DamageSources.bullet(shooter.level(), bullet, shooter), amount);
    }

    /** Pulls the trigger of the held gun as if the client sent a fire packet. For game tests. */
    public static boolean fireForTest(ServerPlayer shooter, Vec3 direction) {
        return io.redspace.irons_artifice.item.GunplayManager.tryFire(shooter, direction) == io.redspace.irons_artifice.item.FireOutcome.FIRED;
    }

    /**
     * Forgets the wait after an earlier shot: it only runs out while a gun is held, and a gun made for a test shares it with the
     * last one. And makes the shooter stand still: a teleport in this tick counts as running, which sends the shot up to 20 degrees wide.
     */
    public static void readyForTest(ServerPlayer shooter) {
        io.redspace.irons_artifice.item.FireDelayState.clear(shooter);
        shooter.setOldPosAndRot();
    }

    /** Stands still and has no recoil, whatever the last shot did, so that every shot of a test goes where it is aimed. */
    public static void steadyForTest(ServerPlayer shooter) {
        shooter.setData(io.redspace.irons_artifice.registry.DataAttachmentRegistry.RECOIL, io.redspace.irons_artifice.data.RecoilState.NONE);
        shooter.setOldPosAndRot();
    }

    /** Whether the wait after the last shot is over. */
    public static boolean restedForTest(ServerPlayer shooter) {
        return io.redspace.irons_artifice.item.FireDelayState.remaining(shooter) == 0;
    }

    public static boolean isReloading(ItemStack gun) {
        return gun.getItem() instanceof GunItem && GunItem.isReloading(gun);
    }

    /** Starts a reload as if the player pressed the key. */
    public static void reloadForTest(ServerPlayer player) {
        io.redspace.irons_artifice.item.GunplayManager.attemptStartReload(player, player.getMainHandItem());
    }

    /** A copy of this gun with this many rounds loaded. */
    public static ItemStack loadedForTest(ItemStack gun, int rounds) {
        ItemStack out = gun.copy();
        GunItem.setMagazine(out, GunItem.getMagazine(out).with(rounds));
        return out;
    }

    static void fill(ItemStack gun) {
        if (gun.getItem() instanceof GunItem item) GunItem.setMagazine(gun, GunItem.getMagazine(gun).with(item.magazineCapacity()));
    }

    /**
     * What a gun's plain frame does to one enemy in a second when every bullet lands, emptied and reloaded over and over, with
     * {@link GunPower} counted in and its modifiers left out. 0 for anything that isn't a gun.
     */
    public static double perSecond(ItemStack gun) {
        if (!(gun.getItem() instanceof GunItem item)) return 0;
        var frame = item.getGun();
        var shot = frame.baseProfile();
        double damage = shot.getOrDefault(io.redspace.irons_artifice.data.ShotComponents.DAMAGE).compute();
        double delay = shot.getOrDefault(io.redspace.irons_artifice.data.ShotComponents.FIRE_DELAY).compute();
        int rounds = frame.magazineCapacity();
        return rounds * damage * GunPower.of(gun) * 20 / (rounds * delay + frame.reloadTimeTicks());
    }

    public static int magazineCapacity(ItemStack gun) {
        return gun.getItem() instanceof GunItem item ? item.magazineCapacity() : 0;
    }

    public static int magazineCount(ItemStack gun) {
        return gun.getItem() instanceof GunItem ? GunItem.getMagazine(gun).count() : -1;
    }
}
