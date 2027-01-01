package com.killclaude.combat.melee.kit;

import com.killclaude.KcIds;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** S2C: draw one melee effect. Looks only: damage was decided on the server. What the fields mean is up to the shape, see {@link Fx}. */
public record MeleeFxPayload(Shape shape, Palette palette, int owner, Vec3 a, Vec3 b, float size, int ticks, int variant, String art)
        implements CustomPacketPayload {
    public enum Shape { SLASH, THRUST, RING, BURST, PILLAR, SPIKES, CRACK, BOLT, BEAM, LINKS, ORBIT, FLY, FLOOR_ART, SPRITE, PLANE, STORM, GLOOM, HAND, SPIN, CIRCLE, LASH, HOVER, RUBBLE, TREE, ROOT, LEAVES, SWIPE }

    /** At the head of {@code art}: sent by {@link RareFx}. Only on the shapes that it draws anew; the rest look as they always did. */
    public static final char RARE = '*';

    MeleeFxPayload rare() {
        boolean anew = switch (shape) {
            case SLASH, THRUST, RING, BURST, PILLAR, SPIKES, CRACK, BOLT, BEAM, LINKS, PLANE, STORM, SPIN, CIRCLE, LASH -> true;
            case ORBIT -> art.isEmpty();
            default -> false;
        };
        return anew ? new MeleeFxPayload(shape, palette, owner, a, b, size, ticks, variant, RARE + art) : this;
    }

    public static final Type<MeleeFxPayload> TYPE = new Type<>(KcIds.id("melee_fx"));
    public static final StreamCodec<FriendlyByteBuf, MeleeFxPayload> CODEC = StreamCodec.ofMember(MeleeFxPayload::write, MeleeFxPayload::new);

    /** Set by the client. */
    public static volatile Consumer<MeleeFxPayload> onClient = payload -> {};

    private MeleeFxPayload(FriendlyByteBuf buf) {
        this(buf.readEnum(Shape.class), buf.readEnum(Palette.class), buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readFloat(), buf.readVarInt(), buf.readVarInt(), buf.readUtf());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeEnum(shape);
        buf.writeEnum(palette);
        buf.writeVarInt(owner);
        buf.writeVec3(a);
        buf.writeVec3(b);
        buf.writeFloat(size);
        buf.writeVarInt(ticks);
        buf.writeVarInt(variant);
        buf.writeUtf(art);
    }

    @Override
    public Type<MeleeFxPayload> type() {
        return TYPE;
    }
}
