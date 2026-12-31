package com.killclaude.combat.gun.own.tokenstream;

import static com.killclaude.combat.gun.own.ShotMath.*;
import static com.killclaude.combat.gun.own.tokenstream.TokenStreamTuning.*;

import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.physics.SableBridge;
import io.redspace.irons_artifice.client.sounds.GunShotSoundSettings;
import io.redspace.irons_artifice.data.FireMode;
import io.redspace.irons_artifice.data.PlayableSound;
import io.redspace.irons_artifice.data.RecoilProfile;
import io.redspace.irons_artifice.data.ReloadCue;
import io.redspace.irons_artifice.data.ReloadCueStack;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponentTemplate;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.gun.ArmPoseKind;
import io.redspace.irons_artifice.gun.GunProfile;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.modifier.OnShotEffect;
import io.redspace.irons_artifice.modifier.PostHitEffect;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Token Stream. An SMG: weak, fast, a wide spread. Hits in a row climb in damage and pitch. */
public final class TokenStream extends OwnGun {
    public static final TokenStream GUN = new TokenStream();

    private TokenStream() {
        super("token_stream", Tier.COMMON, 0x1AF2D9, BuildTag.RAPID);
    }

    @Override
    public String fact() {
        return "gun, fast stream of weak bullets";
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(TOKEN_STREAM_MAGAZINE, TOKEN_STREAM_SLOTS, TOKEN_STREAM_RELOAD_TICKS,
                        FireMode.AUTO, ArmPoseKind.RIFLE,
                        ShotComponentTemplate.builder(TOKEN_STREAM_DAMAGE, TOKEN_STREAM_SPREAD, 0,
                                        TOKEN_STREAM_FIRE_DELAY, RecoilProfile.of(3.0f, .5f, 1.3f, 4096))
                                .knockback(TOKEN_STREAM_KNOCKBACK)
                                .gunshotSound(
                                        GunShotSoundSettings.standardShot(IronsArtificeSounds.CLOCKWORK_RIFLE_SHOOT, 1.5f),
                                        GunShotSoundSettings.standardEcho(IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 1.4f),
                                        PlayableSound.holder(SoundEvents.DISPENSER_FAIL))
                                .set(ShotComponents.MUZZLE_FLASH, OwnGun::smallFlash)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.30f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EJECT_MAG, 1.25f, 1.15f, 1.3f)),
                        new ReloadCue(1.00f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_INSERT_MAG, 1.25f, 1.15f, 1.3f))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EQUIP, 0.75f, 1.2f, 1.3f))
                .build();
    }

    @Override
    protected String modifier() {
        return "streaming";
    }

    @Override
    protected Object[] numbers() {
        return new Object[] {percent(STREAM_PER_HIT * STREAM_MAX_HITS), STREAM_MAX_HITS};
    }

    @Override
    protected void shape(ShotComponentMap c) {
        c.getOrCreate(ShotComponents.ON_SHOT).add(new StreamDamage());
        c.getOrCreate(ShotComponents.POST_HIT_EFFECTS).add(new StreamHit());
    }

    @Override
    protected void init(IEventBus gameBus) {
        gameBus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> STREAMS.remove(event.getEntity().getUUID()));
        gameBus.addListener((ServerStoppedEvent event) -> STREAMS.clear());
    }

    private record Stream(int hits, long at) {}

    private static final Map<UUID, Stream> STREAMS = new HashMap<>();

    /** Hits in a row this shooter has going, 0 once it has gone quiet. */
    public static int streak(LivingEntity shooter) {
        Stream stream = STREAMS.get(shooter.getUUID());
        return stream == null || shooter.level().getGameTime() - stream.at() > STREAM_GAP_TICKS ? 0 : stream.hits();
    }

    private record StreamDamage() implements OnShotEffect {
        @Override
        public void onShot(ServerLevel level, LivingEntity shooter, ShotProfile profile) {
            scaleDamage(profile, 1 + STREAM_PER_HIT * streak(shooter));
        }
    }

    private record StreamHit() implements PostHitEffect {
        @Override
        public void postHit(ServerLevel level, Bullet bullet, HitResult hitResult, Entity entity) {
            if (!(bullet.getOwner() instanceof LivingEntity shooter) || !(entity instanceof LivingEntity)) return;
            int before = streak(shooter), hits = Math.min(STREAM_MAX_HITS, before + 1);
            STREAMS.put(shooter.getUUID(), new Stream(hits, level.getGameTime()));
            float full = hits / (float) STREAM_MAX_HITS;
            if (shooter instanceof ServerPlayer player) {
                player.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.35f, 0.8f + 1.1f * full);
                if (hits == STREAM_MAX_HITS && before < hits) player.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 1.6f);
            }
            // Tokens knocked out of them: one now and then at first, a jingle of them once the row is long.
            Vec3 at = SableBridge.toWorld(level, hitResult.getLocation()).subtract(bullet.getDeltaMovement().normalize().scale(0.2));
            if (level.random.nextFloat() < 0.2f + 0.8f * full)
                GunFx.show(level, GunSprite.of(GUN, "coin", 7, 0.13f + 0.07f * full), at, hits == STREAM_MAX_HITS ? 2 : 1, 0.12, 0.09);
        }
    }
}
