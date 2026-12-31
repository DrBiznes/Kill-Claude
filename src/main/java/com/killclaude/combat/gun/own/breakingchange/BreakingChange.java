package com.killclaude.combat.gun.own.breakingchange;

import static com.killclaude.combat.gun.own.breakingchange.BreakingChangeTuning.*;

import com.killclaude.KcIds;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.gun.GunMods;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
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
import io.redspace.irons_artifice.gun.ArmPoseKind;
import io.redspace.irons_artifice.gun.GunProfile;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Breaking Change. A shotgun whose blast throws the shooter the other way. */
public final class BreakingChange extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("breaking_change", "shoot");
    private static final ComponentType<Boolean> KICKBACK_SHOT = new ComponentType<>(KcIds.id("kickback"), () -> false);

    public static final BreakingChange GUN = new BreakingChange();

    private BreakingChange() {
        super("breaking_change", Tier.RARE, 0xFFC23A, BuildTag.HEAVY, BuildTag.AIR, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "shotgun with a kick that throws you back";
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
                                .muzzleFlash(MuzzleFlashType.LARGE)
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
        return List.of(GunMods.BLACKPOWDER, GunMods.LEAD_CORE);
    }

    @Override
    protected void shape(ShotComponentMap c) {
        c.set(KICKBACK_SHOT, true);
        // Iron's Arms' own blowback is sent from the server and would overwrite the speed a player has built up.
        c.set(ShotComponents.CHARACTER_BLOWBACK, Value.of(0));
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
