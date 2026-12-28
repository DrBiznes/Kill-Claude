package com.killclaude.playground.menu;

import com.killclaude.KcIds;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/**
 * S2C: open the menu.
 *
 * @param here the page of the place the player is in, or empty
 * @param away whether they are in a run or the hub, so that most buttons lead back to the playground first
 */
public record MenuPayload(String here, boolean away, List<Page> pages) implements CustomPacketPayload {
    /**
     * @param tab     the district's name, as the menu shows it
     * @param columns buttons side by side, 0 for as many as fit
     * @param place   whether there is somewhere to go to
     */
    public record Page(String id, String title, String tab, ItemStack icon, int columns, boolean place, List<Button> buttons) {
        static final StreamCodec<RegistryFriendlyByteBuf, Page> CODEC = StreamCodec.ofMember((page, buf) -> {
            buf.writeUtf(page.id);
            buf.writeUtf(page.title);
            buf.writeUtf(page.tab);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, page.icon);
            buf.writeVarInt(page.columns);
            buf.writeBoolean(page.place);
            Button.CODEC.apply(ByteBufCodecs.list()).encode(buf, page.buttons);
        }, buf -> new Page(buf.readUtf(), buf.readUtf(), buf.readUtf(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readBoolean(),
                Button.CODEC.apply(ByteBufCodecs.list()).decode(buf)));
    }

    /** @param isSwitch whether {@code sub} says what it is set to */
    public record Button(String id, String label, String sub, boolean isSwitch, ItemStack icon) {
        static final StreamCodec<RegistryFriendlyByteBuf, Button> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Button::id, ByteBufCodecs.STRING_UTF8, Button::label,
                ByteBufCodecs.STRING_UTF8, Button::sub, ByteBufCodecs.BOOL, Button::isSwitch, ItemStack.OPTIONAL_STREAM_CODEC, Button::icon, Button::new);
    }

    public static final Type<MenuPayload> TYPE = new Type<>(KcIds.id("playground_menu"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MenuPayload> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, MenuPayload::here, ByteBufCodecs.BOOL,
            MenuPayload::away, Page.CODEC.apply(ByteBufCodecs.list()), MenuPayload::pages, MenuPayload::new);

    @Override
    public Type<MenuPayload> type() {
        return TYPE;
    }
}
