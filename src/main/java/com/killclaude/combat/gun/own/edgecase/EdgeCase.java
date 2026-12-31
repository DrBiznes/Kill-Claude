package com.killclaude.combat.gun.own.edgecase;

import static com.killclaude.combat.gun.own.ShotMath.*;
import static com.killclaude.combat.gun.own.edgecase.EdgeCaseTuning.*;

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
import io.redspace.irons_artifice.data.FireMode;
import io.redspace.irons_artifice.data.HandOccupancy;
import io.redspace.irons_artifice.data.PlayableSound;
import io.redspace.irons_artifice.data.RecoilProfile;
import io.redspace.irons_artifice.data.ReloadCueStack;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponentTemplate;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.gun.ArmPoseKind;
import io.redspace.irons_artifice.gun.GunProfile;
import io.redspace.irons_artifice.gun.GunState;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

/**
 * Edge Case: a briefcase that unfolds into a gun and rolls dice. A die turns off every wall at an enemy and gets stronger, and each straight piece of its way
 * stays in the air as a line of light. Every sixth shot the web they have drawn snaps shut on everybody who touches it. Whoever dies of it is packed: a case shuts on them.
 */
public final class EdgeCase extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("edge_case", "shoot"), ROLL = sound("edge_case", "roll"), BOUNCE = sound("edge_case", "bounce"),
            TIGHT = sound("edge_case", "tight"), SNAP = sound("edge_case", "snap"), CLOSED = sound("edge_case", "closed");
    public static final ShotKind<DieShot> DIE = ShotModule.kind("edge_case_die", DieShot::new);

    public static final EdgeCase GUN = new EdgeCase();

    /** What {@code EdgeCaseClient} draws. */
    public static final int LINE = 0, SHUT = 1, PACKED = 2;

    private record Line(Vec3 from, Vec3 to, long until) {
        boolean touches(LivingEntity e) {
            AABB box = e.getBoundingBox().inflate(WEB_WIDE);
            return box.contains(from) || box.clip(from, to).isPresent();
        }
    }

    /** The lines that hang in the air, by who drew them, the oldest first. */
    private static final Map<UUID, Deque<Line>> WEBS = new HashMap<>();

    private EdgeCase() {
        super("edge_case", Tier.LEGENDARY, 0x7CFF5A, BuildTag.AREA, BuildTag.RAPID);
    }

    @Override
    public String fact() {
        return "briefcase that shoots dice; they bounce off walls toward enemies and leave lines of light that snap shut on whoever they touch";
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
        return WEB_EVERY;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(MAGAZINE, SLOTS, RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.PISTOL,
                        sounds(ShotComponentTemplate.builder(DAMAGE, SPREAD, BLOWBACK, FIRE_DELAY, RecoilProfile.of(25, .33f, 1.7f, 0)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 0.9f)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        cue(0.2, IronsArtificeSounds.BLUNDERBUSS_RELOAD_OPEN, 1, 1.4f),
                        cue(1.1, ROLL, 1, 0.9f),
                        cue(1.45, CLOSED, 1, 1.2f)))
                .equipSound(PlayableSound.of(CLOSED, 0.6f, 1.2f, 1.4f))
                .occupancy(GunState.RELOAD, HandOccupancy.BOTH)
                .build();
    }

    @Override
    protected String modifier() {
        return "bank";
    }

    @Override
    protected Object[] numbers() {
        return new Object[] {percent(BANK_PER_BOUNCE), WEB_EVERY};
    }

    @Override
    protected List<ResourceLocation> extras() {
        return List.of(GunMods.HAIR_TRIGGER);
    }

    @Override
    protected void shape(ShotComponentMap c) {
        shoots(c, DIE);
        multiply(c, ShotComponents.RELOAD_SPEED_MULTIPLIER, BANK_RELOAD);
        c.getOrCreate(ShotComponents.ON_SHOT).add((level, shooter, profile) -> KitFx.sound(shooter, ROLL.get(), 0.8f, 0.9f + shooter.getRandom().nextFloat() * 0.3f));
    }

    @Override
    protected void dress(ShotProfile shot) {
        shot.components().set(ShotComponents.MUZZLE_FLASH, GunFx.flash(GunSprite.of(this, "flash", 5, 1.1f).growing(1.4f)));
    }

    @Override
    protected void onKill(ServerPlayer shooter, LivingEntity target, DamageEvent hit) {
        Vec3 middle = target.getBoundingBox().getCenter();
        GunFx.tell(shooter, this, PACKED, middle, middle, Math.max(target.getBbHeight(), target.getBbWidth()), null);
        DelayedHits.later(PACK_TICKS, () -> {
            GunFx.sound(shooter.serverLevel(), middle, CLOSED, 1.1f, 0.85f);
            GunFx.show(shooter.serverLevel(), GunSprite.of(this, "shards", 8, 2.2f), middle);
        });
    }

    @Override
    protected void init(IEventBus gameBus) {
        gameBus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> WEBS.remove(event.getEntity().getUUID()));
        gameBus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> WEBS.remove(event.getEntity().getUUID()));
        gameBus.addListener((ServerStoppedEvent event) -> WEBS.clear());
    }

    // --- The web --------------------------------------------------------------------------------------

    private static Deque<Line> web(ServerPlayer owner) {
        Deque<Line> web = WEBS.computeIfAbsent(owner.getUUID(), id -> new ArrayDeque<>());
        long now = owner.level().getGameTime();
        web.removeIf(line -> line.until < now);
        return web;
    }

    /** How many lines this shooter has in the air. */
    static int lines(ServerPlayer owner) {
        return web(owner).size();
    }

    /** A die has come to a corner of its way. */
    static void line(ServerPlayer owner, Vec3 from, Vec3 to) {
        Deque<Line> web = web(owner);
        if (web.size() >= WEB_LINES) web.removeFirst();
        web.addLast(new Line(from, to, owner.level().getGameTime() + WEB_LIFE));
        GunFx.tell(owner, GUN, LINE, from, to, WEB_LIFE, null);
    }

    static boolean caught(ServerPlayer owner, LivingEntity enemy) {
        return web(owner).stream().anyMatch(line -> line.touches(enemy));
    }

    /** The last die is on its way. When it has drawn its lines too, the web goes tight, and then it shuts. */
    static void shut(ServerPlayer owner, ItemStack gun, double shot) {
        ServerLevel level = owner.serverLevel();
        DelayedHits.later(WEB_WAIT, () -> {
            if (owner.isRemoved() || owner.level() != level) return;
            List<Line> lines = List.copyOf(web(owner));
            WEBS.remove(owner.getUUID());
            if (lines.isEmpty()) return;
            Vec3 middle = middle(owner, lines);
            GunFx.tell(owner, GUN, SHUT, middle, middle, WEB_SHUT, null);
            GunFx.sound(level, middle, TIGHT, 1.2f, 1);
            DelayedHits.later(WEB_SHUT, () -> {
                if (!owner.isRemoved() && owner.level() == level) snap(level, owner, gun, shot, lines, middle);
            });
        });
    }

    /** Everybody the lines touch, and how many of them do. */
    private static Map<LivingEntity, Long> held(ServerPlayer owner, List<Line> lines) {
        Map<LivingEntity, Long> held = new LinkedHashMap<>();
        AABB all = lines.stream().map(line -> new AABB(line.from, line.to)).reduce(AABB::minmax).orElseThrow().inflate(2);
        for (LivingEntity e : owner.level().getEntitiesOfClass(LivingEntity.class, all, e -> e.isAlive() && KitTargeting.isValidTarget(owner, e))) {
            long on = lines.stream().filter(line -> line.touches(e)).count();
            if (on > 0) held.put(e, on);
        }
        return held;
    }

    private static @Nullable LivingEntity knot(Map<LivingEntity, Long> held) {
        return held.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
    }

    /** The one with the most lines. With nobody in it, the middle of the web itself. */
    private static Vec3 middle(ServerPlayer owner, List<Line> lines) {
        LivingEntity knot = knot(held(owner, lines));
        if (knot != null) return knot.getBoundingBox().getCenter();
        return lines.stream().map(line -> line.from.add(line.to).scale(0.5)).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / lines.size());
    }

    private static void snap(ServerLevel level, ServerPlayer owner, ItemStack gun, double shot, List<Line> lines, Vec3 middle) {
        Map<LivingEntity, Long> held = held(owner, lines);
        LivingEntity knot = knot(held);
        for (LivingEntity e : held.keySet()) {
            Vec3 in = middle.subtract(e.getBoundingBox().getCenter()).multiply(1, 0, 1);
            Vec3 pull = e == knot || in.length() < 1 ? Vec3.ZERO : in.normalize().scale(WEB_PULL * Math.min(1, in.length() / 4)).add(0, 0.12, 0);
            Combat.api().damage(DamageEvent.of(owner, e, GUN.itemId(), DamageEvent.Kind.AREA, shot * (e == knot ? WEB_KNOT : WEB_EACH))
                    .weapon(gun).noCrit().hitStop(2).knockback(pull).proc(GunTuning.SECONDARY_PROC_COEFFICIENT, 0));
            GunFx.show(level, GunSprite.of(GUN, "shards", 9, 1.9f), e.getBoundingBox().getCenter());
        }
        LooseHits.pull(level, middle, 6, LooseHits.WINDOWS, owner);
        GunFx.show(level, GunSprite.of(GUN, "face_6", 16, 0.9f).growing(1.5f), middle.add(0, 1.7, 0));
        GunFx.show(level, GunSprite.of(GUN, "flash", 7, 3.2f).growing(1.6f), middle);
        GunFx.show(level, GunSprite.kit("ring", 9, 1.5f).tint(GUN.colour()).growing(5).glowing().onFloor(), middle.add(0, -0.8, 0));
        GunFx.show(level, GunSprite.kit("spark", 14, 0.16f).tint(GUN.colour()).glowing(), middle, 24, 0.3, 0.45);
        GunFx.sound(level, middle, SNAP, 1.5f, 1);
        GunFx.sound(level, middle, CLOSED, 1.3f, 0.6f);
        GunFx.shake(owner, GUN.tier(), 0.8f);
    }
}
