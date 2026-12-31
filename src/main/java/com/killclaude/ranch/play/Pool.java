package com.killclaude.ranch.play;

import com.killclaude.KillClaude;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.subagent.Ranch;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Going down the slide, and what a dive does to the water. */
public final class Pool {
    private Pool() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    /** Both sides know where it is, so the position is never sent. */
    public static final DeferredHolder<EntityType<?>, EntityType<PoolSlideEntity>> RIDE = ENTITIES.register("ranch_pool_slide",
            () -> EntityType.Builder.<PoolSlideEntity>of(PoolSlideEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).passengerAttachments(0f).clientTrackingRange(8).updateInterval(Integer.MAX_VALUE).noSave().noSummon().fireImmune().build("ranch_pool_slide"));

    /** How near the top of the slide one sits down, and ticks between two who go, and before the same one goes again. */
    private static final double NEAR = 0.7;
    private static final int APART = 10, AGAIN = 40;
    /** A dive from less than this is only the game's own splash. */
    private static final double DIVE = 2;

    private static final Map<UUID, Long> WENT = new HashMap<>();
    /** How high whoever is in the air over the pool has been. */
    private static final Map<UUID, Double> PEAK = new HashMap<>();
    private static long last = Long.MIN_VALUE / 2;

    static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            int level = Ranch.at(player) ? RanchLook.level(player.level(), Building.SWIMMING_POOL) : 0;
            if (level >= 2) tryBoard(player);
            if (level >= 1) dive(player, level);
            else PEAK.remove(player.getUUID());
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            WENT.clear();
            PEAK.clear();
            last = Long.MIN_VALUE / 2;
        });
    }

    // ---- The slide ---------------------------------------------------------------------------------

    /** Whoever stands on the top of the slide and doesn't sneak sits down and is off. Also for tests, which have no hub. */
    public static boolean tryBoard(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isShiftKeyDown() || player.isPassenger()) return false;
        Vec3 top = HubLayout.LAND.world(PlaySpots.slide(0)), feet = player.position();
        if (Math.abs(feet.y - top.y) > 0.6 || feet.subtract(top).horizontalDistance() > NEAR) return false;
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        Long went = WENT.get(player.getUUID());
        // The clock of another world may be behind this one's.
        if (went != null && now >= went && now - went < AGAIN || now >= last && now - last < APART) return false;
        PoolSlideEntity ride = new PoolSlideEntity(RIDE.get(), level);
        ride.start(now);
        level.addFreshEntity(ride);
        if (!player.startRiding(ride, true)) {
            ride.discard();
            return false;
        }
        WENT.put(player.getUUID(), now);
        last = now;
        player.displayClientMessage(Component.translatable("killclaude.ranch.play.pool.sliding", Component.keybind("key.sneak")), true);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.3f, 1.6f);
        return true;
    }

    // ---- Diving ------------------------------------------------------------------------------------

    /** The water of the pool and its tub, in level coordinates, with all the air over it. */
    private static final AABB OVER = new AABB(HubRanch.MIDDLE.x - 12.5, HubRanch.MIDDLE.y - 4, HubRanch.MIDDLE.z + 4.5, HubRanch.MIDDLE.x - 6.5, HubRanch.MIDDLE.y + 20, HubRanch.MIDDLE.z + 11.5);

    private static void dive(ServerPlayer player, int level) {
        UUID id = player.getUUID();
        if (player.isPassenger() || player.isSpectator() || player.getAbilities().flying || !HubLayout.LAND.world(OVER).contains(player.position())) {
            PEAK.remove(id);
        } else if (player.isInWater()) {
            Double peak = PEAK.remove(id);
            if (peak == null || peak - player.getY() < DIVE) return;
            double surface = HubLayout.LAND.world(HubRanch.MIDDLE).y + (level == 1 ? PlaySpots.TUB : PlaySpots.WATER);
            splashed(player.serverLevel(), new Vec3(player.getX(), surface, player.getZ()), peak - surface);
        } else if (player.onGround()) {
            PEAK.remove(id);
        } else {
            PEAK.merge(id, player.getY(), Math::max);
        }
    }

    /** One drop: what, where, and how it flies. */
    public interface Drops {
        void add(ParticleOptions what, double x, double y, double z, double dx, double dy, double dz);
    }

    /**
     * A splash as big as the fall was high: a ring over the water and drops that stand up out of it, four blocks high off the top board.
     * The same for the server and for a client that makes one for itself.
     *
     * @param at   on the water
     * @param fell blocks
     */
    public static void splash(Vec3 at, double fell, Drops out) {
        double big = Math.clamp(fell / 11, 0, 1), high = fell > 9 ? 4 : 0.3 + fell * 0.25;
        int around = 14 + (int) (big * 30);
        for (int i = 0; i < around; i++) {
            double a = i * Math.PI * 2 / around, r = 0.4 + big * 0.9;
            out.add(ParticleTypes.SPLASH, at.x + Math.cos(a) * r, at.y + 0.05, at.z + Math.sin(a) * r, Math.cos(a) * 0.3, 0, Math.sin(a) * 0.3);
            if (i % 2 == 0) out.add(ParticleTypes.BUBBLE_POP, at.x + Math.cos(a) * r * 0.6, at.y + 0.1, at.z + Math.sin(a) * r * 0.6, 0, 0.05, 0);
        }
        int drops = 8 + (int) (big * 50);
        for (int i = 0; i < drops; i++) {
            double a = i * 2.4, r = 0.15 + (i % 5) * 0.12 * (0.5 + big), up = (i + 0.5) / drops * high;
            out.add(ParticleTypes.FALLING_WATER, at.x + Math.cos(a) * r, at.y + up, at.z + Math.sin(a) * r, 0, 0, 0);
            out.add(ParticleTypes.SPLASH, at.x + Math.cos(a) * r * 0.5, at.y + 0.1 + up * 0.2, at.z + Math.sin(a) * r * 0.5, 0, 0, 0);
        }
        if (fell > 9) for (int i = 0; i < 6; i++) out.add(ParticleTypes.CLOUD, at.x, at.y + 0.2, at.z, Math.cos(i) * 0.1, 0.05, Math.sin(i) * 0.1);
    }

    private static void splashed(ServerLevel level, Vec3 at, double fell) {
        // With a count of 0 the spread is the way it flies.
        splash(at, fell, (what, x, y, z, dx, dy, dz) -> level.sendParticles(what, x, y, z, 0, dx, dy, dz, 1));
        float big = (float) Math.clamp(fell / 11, 0, 1);
        level.playSound(null, at.x, at.y, at.z, fell > 6 ? SoundEvents.PLAYER_SPLASH_HIGH_SPEED : SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.6f + big, 1.15f - 0.4f * big);
    }
}
