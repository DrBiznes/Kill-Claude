package com.killclaude.combat.gun;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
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
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The bridge to Iron's Arms 'n Artifice (TECH §1 thin-wrapper rule). Only this class, {@link OwnGuns}
 * and {@link OwnModifiers} import it. Iron's Arms is a port branch on 1.21.1; when its API moves,
 * those three files are what change.
 *
 * <ul>
 *   <li>Bullet (and modifier side-effect) damage in a combat zone is cancelled and re-issued as a
 *       {@link DamageEvent}, so stats, crits, triggers, hit-stop and damage numbers apply to guns.</li>
 *   <li>The client-sent fire direction is clamped to the server's view of the look.</li>
 *   <li>Shots, empty magazines and finished reloads fire ON_SHOT / ON_EMPTY / ON_RELOAD.</li>
 *   <li>The modifier screen (G) is closed by {@link GunLock} (packet mixin, plus a menu-open backstop here).</li>
 *   <li>Gun builds are baked into the gun's own modifier container ({@link #bakeModifiers}).</li>
 * </ul>
 * Server side only, except {@link #isGun}.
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

    // --- Damage ---------------------------------------------------------------------------------------

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || !CombatZones.isCombatZone(target)) return;
        DamageSource source = event.getSource();
        if (!source.is(GunTuning.CONVERTED_DAMAGE)) return;
        // The original hit never lands in a zone; the pipeline hit below replaces it.
        event.setCanceled(true);
        // Player-caused only, and no friendly fire. Enemy gunmen would need their own rule (none in M1b).
        if (!(source.getEntity() instanceof Player shooter) || target instanceof Player) return;

        Entity direct = source.getDirectEntity();
        boolean bullet = source.is(DamageSources.BULLET_DAMAGE_TYPE);
        DamageEvent hit = DamageEvent.of(shooter, target, attackId(source, direct),
                        bullet ? DamageEvent.Kind.RANGED : DamageEvent.Kind.AREA, event.getAmount())
                .direct(direct);
        if (bullet) {
            hit.hitStop(direct instanceof Bullet b ? hitStopFor(b.getProfile().fireDelayTicks()) : GunTuning.SLOW_HIT_STOP_TICKS);
        } else {
            hit.noCrit().hitStop(0).proc(GunTuning.SECONDARY_PROC_COEFFICIENT, 0);
        }
        if (direct instanceof Bullet b && b.getProfile().peek(ALONG)) hit.hitStop(0).proc(GunTuning.SECONDARY_PROC_COEFFICIENT, 1);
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

    // --- Firing along -----------------------------------------------------------------------------------

    /** On a bullet nobody pulled the trigger for: items count it as an item's hit, not as the player's own. */
    private static final ComponentType<Boolean> ALONG = new ComponentType<>(KcIds.id("along"), () -> false);

    /** See {@link GunKit#fireAlong}. */
    static int fireAlong(ServerPlayer player, ItemStack gun, double share, Vec3 from, Vec3 at) {
        if (!(gun.getItem() instanceof GunItem item)) return 0;
        ShotProfile held = GunplayManager.compose(player, item.getGun(), gun);
        // As if full: a gun put away empty would otherwise fire its last round for ever.
        ShotProfile shot = new ShotProfile(gun, item.getGun(), GunItem.getMagazine(gun).with(item.magazineCapacity()), held.components());
        shot.components().set(ALONG, true);
        shot.modifyValue(ShotComponents.DAMAGE, new ValueModifier(share - 1, ValueModifier.Operation.MULTIPLY_TOTAL));
        Vec3 way = at.subtract(from).normalize();
        for (int i = 0, n = Math.max(1, (int) Math.round(shot.value(ShotComponents.PROJECTILE_COUNT))); i < n; i++) {
            Bullet bullet = new Bullet(IronsArtificeEntities.BULLET.get(), player.level());
            bullet.setOwner(player);
            bullet.applyProfile(shot.copy());
            bullet.setPos(from);
            bullet.shoot(way.x, way.y, way.z, (float) shot.value(ShotComponents.BULLET_SPEED), (float) shot.value(ShotComponents.SPREAD));
            player.level().addFreshEntity(bullet);
        }
        double reload = item.getGun().reloadTimeTicks() / Math.max(0.1, shot.value(ShotComponents.RELOAD_SPEED_MULTIPLIER));
        return Math.max(1, (int) Math.round(shot.fireDelayTicks() + reload / Math.max(1, item.magazineCapacity())));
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

    public static int magazineCapacity(ItemStack gun) {
        return gun.getItem() instanceof GunItem item ? item.magazineCapacity() : 0;
    }

    public static int magazineCount(ItemStack gun) {
        return gun.getItem() instanceof GunItem ? GunItem.getMagazine(gun).count() : -1;
    }
}
