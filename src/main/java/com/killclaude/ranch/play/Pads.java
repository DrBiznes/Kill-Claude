package com.killclaude.ranch.play;

import com.killclaude.KcIds;
import com.killclaude.net.KcNetwork;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.subagent.Ranch;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * What throws people up again: the mats of the trampolines and the ends of the springboards and diving boards. A player's own game moves them
 * ({@code client/Bouncing}), as it does every jump. The server hears of it and tells the others, who see the mat go down.
 */
public final class Pads {
    private Pads() {}

    /**
     * @param top   what one lands on, in level coordinates; its upper side is the floor
     * @param most  the fastest it throws anybody, in blocks a tick: 0.95 is about five blocks high, 1.35 about nine
     * @param board a springboard, which bends at its end, and not a mat
     */
    public record Pad(AABB top, double most, boolean board) {}

    private static final double X = HubRanch.MIDDLE.x - 0.5, F = HubRanch.MIDDLE.y, Z = HubRanch.MIDDLE.z - 0.5;

    private static final List<List<Pad>> TRAMPOLINE = List.of(List.of(), List.of(mat(-9, -12, 4, 3, 0.95)), List.of(mat(-11, -12, 2, 3, 0.95), mat(-8, -12, 2, 3, 0.95), mat(-5, -12, 2, 3, 0.95)),
            List.of(mat(-8, -13, 5, 5, 1.35), board(-9, -10, 2, 1, PlaySpots.LOW_SPRINGBOARD), board(-9, -12, 2, 1, PlaySpots.HIGH_SPRINGBOARD)));
    private static final List<List<Pad>> POOL = List.of(List.of(), List.of(), List.of(), List.of(board(-10, 9, 1, 2, PlaySpots.LOW_BOARD), board(-8, 9, 1, 2, PlaySpots.HIGH_BOARD)));

    /** @param x its lowest corner, from the meadow's middle block, and how many blocks to the east and south */
    private static Pad mat(int x, int z, int wide, int deep, double most) {
        return new Pad(new AABB(X + x, F + PlaySpots.MAT - 0.1, Z + z, X + x + wide, F + PlaySpots.MAT, Z + z + deep), most, false);
    }

    private static Pad board(int x, int z, int wide, int deep, double high) {
        return new Pad(new AABB(X + x, F + high - 0.1, Z + z, X + x + wide, F + high, Z + z + deep), 0.8, true);
    }

    /** Those of this building at that level, mats first. */
    public static List<Pad> of(Building building, int level) {
        return building == Building.TRAMPOLINE ? TRAMPOLINE.get(level) : building == Building.SWIMMING_POOL ? POOL.get(level) : List.of();
    }

    /** The one whoever has their feet there stands on, or null. {@code feet} is a place in the world. */
    public static @org.jetbrains.annotations.Nullable Bounce under(Level level, Vec3 feet) {
        for (Building building : new Building[] {Building.TRAMPOLINE, Building.SWIMMING_POOL}) {
            List<Pad> pads = of(building, RanchLook.level(level, building));
            for (int i = 0; i < pads.size(); i++) {
                AABB top = HubLayout.LAND.world(pads.get(i).top());
                if (Math.abs(feet.y - top.maxY) < 0.1 && feet.x > top.minX - 0.2 && feet.x < top.maxX + 0.2 && feet.z > top.minZ - 0.2 && feet.z < top.maxZ + 0.2) return new Bounce(-1, building, i, feet, 0);
            }
        }
        return null;
    }

    /**
     * Somebody bounced. From a client that it was them, and to the others.
     *
     * @param who  their entity id. The server puts it in
     * @param at   where their feet were, in the world
     * @param fast how fast they go up, in blocks a tick
     */
    public record Bounce(int who, Building building, int pad, Vec3 at, float fast) implements CustomPacketPayload {
        public static final Type<Bounce> TYPE = new Type<>(KcIds.id("ranch_bounce"));
        public static final StreamCodec<FriendlyByteBuf, Bounce> CODEC = StreamCodec.ofMember((payload, buf) -> {
            buf.writeVarInt(payload.who);
            buf.writeEnum(payload.building);
            buf.writeByte(payload.pad);
            buf.writeVec3(payload.at);
            buf.writeFloat(payload.fast);
        }, buf -> new Bounce(buf.readVarInt(), buf.readEnum(Building.class), buf.readByte(), buf.readVec3(), buf.readFloat()));

        @Override
        public Type<Bounce> type() {
            return TYPE;
        }

        public Pad of(Level level) {
            List<Pad> pads = Pads.of(building, RanchLook.level(level, building));
            return pad >= 0 && pad < pads.size() ? pads.get(pad) : null;
        }

        public Bounce by(int entity, float speed) {
            return new Bounce(entity, building, pad, at, speed);
        }
    }

    /** Wired by {@code client/Bouncing}. */
    public static volatile java.util.function.Consumer<Bounce> onBounce = bounce -> {};

    static void register(PayloadRegistrar registrar) {
        registrar.playBidirectional(Bounce.TYPE, Bounce.CODEC, (payload, ctx) -> {
            if (ctx.flow().isClientbound()) onBounce.accept(payload);
            else if (ctx.player() instanceof ServerPlayer player) bounced(player, payload);
        });
    }

    private static void bounced(ServerPlayer player, Bounce bounce) {
        Pad pad = Ranch.at(player) && player.isAlive() && !player.isSpectator() ? bounce.of(player.level()) : null;
        if (pad == null || !HubLayout.LAND.world(pad.top()).inflate(4, 12, 4).contains(bounce.at()) || bounce.at().distanceTo(player.position()) > 8 || !Float.isFinite(bounce.fast())) return;
        player.resetFallDistance();
        Bounce told = bounce.by(player.getId(), (float) Math.clamp(bounce.fast(), 0, pad.most()));
        for (ServerPlayer other : player.serverLevel().players()) if (other != player && other.distanceToSqr(player) < 48 * 48) KcNetwork.sendToPlayer(other, told);
        sound(player.level(), player, told, pad);
    }

    /** With somebody given only the others hear it, as they made it themselves. */
    public static void sound(Level level, @org.jetbrains.annotations.Nullable ServerPlayer by, Bounce bounce, Pad pad) {
        level.playSound(by, bounce.at().x, bounce.at().y, bounce.at().z, pad.board() ? SoundEvents.BAMBOO_WOOD_HIT : SoundEvents.SLIME_BLOCK_FALL, SoundSource.PLAYERS, 0.3f + bounce.fast() * 0.4f, pad.board() ? 0.7f : 0.7f + bounce.fast() * 0.5f);
    }
}
