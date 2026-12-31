package com.killclaude.ranch.play.client;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.play.Pads;
import com.killclaude.subagent.Ranch;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Being thrown up by a {@link Pads.Pad}, in the game of whoever stands on it: as fast as they came down, less a little, and more with the jump
 * key held, up to what the pad can do. Sneaking stops it. And how far each pad is pushed down right now, for whoever draws it.
 */
public final class Bouncing {
    private Bouncing() {}

    private static final double KEEPS = 0.86, LEAST = 0.2;
    /** What a held jump key adds, as a share of the most a pad can do: enough to get there in a few bounces. */
    private static final double JUMP = 0.36;
    /** How long a pad swings after a bounce, in ticks. */
    private static final int SWINGS = 14;

    private record Pushed(long at, float fast, Vec3 where) {}

    private static final Map<Integer, Pushed> PUSHED = new HashMap<>();
    /** How fast the player here moved before this tick. */
    private static double fell;

    static void init(IEventBus bus) {
        Pads.onBounce = Bouncing::pushed;
        bus.addListener((PlayerTickEvent.Pre event) -> {
            if (event.getEntity() instanceof LocalPlayer player) fell = player.getDeltaMovement().y;
        });
        bus.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof LocalPlayer player) tick(player);
        });
    }

    private static void tick(LocalPlayer player) {
        if (!player.onGround() || player.isPassenger() || player.isSpectator() || player.isShiftKeyDown() || !Ranch.at(player)) return;
        Pads.Bounce on = Pads.under(player.level(), player.position());
        Pads.Pad pad = on == null ? null : on.of(player.level());
        if (pad == null) return;
        boolean jumps = player.input.jumping;
        double fast = Math.min(Math.max(0, -fell) * KEEPS + (jumps ? JUMP * pad.most() : 0), pad.most());
        if (jumps) fast = Math.max(fast, 0.55);
        if (fast < LEAST) return;
        player.setDeltaMovement(player.getDeltaMovement().x, fast, player.getDeltaMovement().z);
        // Or a held key would jump off it in the next tick, which is slower.
        player.setOnGround(false);
        player.resetFallDistance();
        Pads.Bounce bounce = on.by(player.getId(), (float) fast);
        PacketDistributor.sendToServer(bounce);
        pushed(bounce);
        player.level().playLocalSound(player, pad.board() ? net.minecraft.sounds.SoundEvents.BAMBOO_WOOD_HIT : net.minecraft.sounds.SoundEvents.SLIME_BLOCK_FALL, net.minecraft.sounds.SoundSource.PLAYERS, 0.3f + (float) fast * 0.4f, 0.7f + (float) fast * 0.5f);
    }

    /**
     * A pad goes down and swings out. Also for the pets that are only in this game ({@code who} is -1).
     *
     * @param bounce {@link Pads#under} finds the pad for a place, {@code by} adds the speed: 0.6 is a pet's hop
     */
    public static void pushed(Pads.Bounce bounce) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return;
        PUSHED.put(key(bounce.building(), bounce.pad()), new Pushed(level.getGameTime(), bounce.fast(), bounce.at()));
        if (bounce.fast() > 0.7) for (int i = 0; i < 6; i++) level.addParticle(ParticleTypes.POOF, bounce.at().x, bounce.at().y + 0.1, bounce.at().z, Mth.cos(i) * 0.12, 0.02, Mth.sin(i) * 0.12);
    }

    private static int key(Building building, int pad) {
        return building.ordinal() * 16 + pad;
    }

    /** How far down this pad is now, 1 for all the way, a little below 0 while it swings back over. */
    public static float down(Building building, int pad, float partialTick) {
        Level level = Minecraft.getInstance().level;
        Pushed last = PUSHED.get(key(building, pad));
        if (level == null || last == null) return 0;
        float t = (level.getGameTime() - last.at + partialTick) / SWINGS;
        if (t < 0 || t >= 1) return 0;
        return Math.min(1, last.fast) * Mth.cos(t * Mth.PI * 3) * (1 - t) * (1 - t);
    }

    /** When somebody last landed on it, in game time: another number is another bounce. -1 if nobody has yet. */
    public static long at(Building building, int pad) {
        Pushed last = PUSHED.get(key(building, pad));
        return last == null ? -1 : last.at;
    }

    /** Where on it the last one stood, in the world, or null if nobody has yet. */
    public static @org.jetbrains.annotations.Nullable Vec3 where(Building building, int pad) {
        Pushed last = PUSHED.get(key(building, pad));
        return last == null ? null : last.where;
    }
}
