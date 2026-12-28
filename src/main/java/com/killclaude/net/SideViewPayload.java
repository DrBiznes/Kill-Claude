package com.killclaude.net;

import com.killclaude.KcIds;
import com.killclaude.camera.SideZone;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** S2C: the places near this player that are seen from the side ({@code camera.Films#sideViews}). It replaces what was sent before. */
public record SideViewPayload(List<SideZone> zones) implements CustomPacketPayload {
    public static final Type<SideViewPayload> TYPE = new Type<>(KcIds.id("side_view"));
    private static final int MOST = 64;
    public static final StreamCodec<RegistryFriendlyByteBuf, SideViewPayload> CODEC = StreamCodec.of((buf, payload) -> {
        buf.writeVarInt(Math.min(MOST, payload.zones.size()));
        for (SideZone zone : payload.zones.subList(0, Math.min(MOST, payload.zones.size()))) {
            AABB b = zone.box();
            for (double v : new double[] {b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, zone.eye().x, zone.eye().y, zone.eye().z}) buf.writeDouble(v);
            buf.writeByte(zone.looks().get2DDataValue());
            buf.writeFloat(zone.fov());
        }
    }, buf -> {
        int n = Math.min(MOST, buf.readVarInt());
        List<SideZone> zones = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            AABB box = new AABB(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble());
            Vec3 eye = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
            zones.add(new SideZone(box, eye, Direction.from2DDataValue(buf.readByte()), buf.readFloat()));
        }
        return new SideViewPayload(zones);
    });

    @Override
    public Type<SideViewPayload> type() {
        return TYPE;
    }
}
