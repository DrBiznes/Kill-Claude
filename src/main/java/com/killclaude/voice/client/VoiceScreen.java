package com.killclaude.voice.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.KeyCaps;
import com.killclaude.client.hud.Ui;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

/**
 * Our voice menu, where Simple Voice Chat would show its own (docs/VOICE.md §3): voice on or off, the microphone, how you talk, how loud
 * the others are together and each by themselves, and which microphone and speakers. One page; what it sets is the mod's own settings.
 */
public final class VoiceScreen extends Screen {
    private static final int HALF = 152, GAP = 6, WIDE = HALF * 2 + GAP, ROW = 23, FRIEND = 20, MOST_FRIENDS = 4;

    private final @Nullable Screen parent;
    private final List<PlayerInfo> friends = new ArrayList<>();
    private int top, friendsY;

    public VoiceScreen(@Nullable Screen parent) {
        super(text("title"));
        // Never on top of itself: its key works while it is open.
        this.parent = parent instanceof VoiceScreen ? null : parent;
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("killclaude.voice." + key, with);
    }

    private int left() {
        return (width - WIDE) / 2;
    }

    private int right() {
        return left() + HALF + GAP;
    }

    @Override
    protected void init() {
        friends.clear();
        if (minecraft.getConnection() != null && minecraft.player != null) {
            for (PlayerInfo info : minecraft.getConnection().getOnlinePlayers()) {
                if (!info.getProfile().getId().equals(minecraft.player.getUUID()) && friends.size() < MOST_FRIENDS) friends.add(info);
            }
        }
        int high = 34 + 4 * ROW + (friends.isEmpty() ? 0 : 14 + friends.size() * FRIEND) + 8;
        top = Math.max(4, (height - 28 - high) / 2);
        int y = top + 34;
        addRenderableWidget(CycleButton.onOffBuilder(!Voice.off()).withTooltip(on -> Tooltip.create(text("on.tip"))).create(left(), y, HALF, 20, text("on"), (b, on) -> {
            Voice.off(!on);
            rebuildWidgets();
        }));
        CycleButton<Boolean> mic = addRenderableWidget(CycleButton.booleanBuilder(text("mic.on"), text("mic.muted")).withInitialValue(!Voice.muted())
                .withTooltip(on -> Tooltip.create(text("mic.tip", cap(Voice.muteKey())))).create(right(), y, HALF, 20, text("mic"), (b, on) -> Voice.muted(!on)));
        mic.active = !Voice.off();
        y += ROW;
        CycleButton<Boolean> talk = addRenderableWidget(CycleButton.booleanBuilder(text("talk.open"), text("talk.hold", key(Voice.talkKey()))).withInitialValue(Voice.openMic())
                .withTooltip(open -> Tooltip.create(text(open ? "talk.open.tip" : "talk.hold.tip", cap(Voice.talkKey())))).create(left(), y, WIDE, 20, text("talk"), (b, open) -> Voice.openMic(open)));
        talk.active = !Voice.off();
        y += ROW;
        double most = Voice.volumeMax();
        addRenderableWidget(new Slider(left(), y, WIDE, Voice.volume() / most, share -> text("volume", Math.round(share * most * 100)), share -> Voice.volume(share * most)));
        y += ROW;
        device(left(), y, "microphone", Voice.microphones(), Voice.microphone(), Voice::microphone);
        device(right(), y, "speakers", Voice.speakers(), Voice.speaker(), Voice::speaker);
        y += ROW;
        friendsY = y + 14;
        for (int i = 0; i < friends.size(); i++) {
            UUID id = friends.get(i).getProfile().getId();
            addRenderableWidget(new Slider(right(), friendsY + i * FRIEND, HALF, Voice.volume(id) / 2, share -> text("friend", Math.round(share * 200)), share -> Voice.volume(id, share * 2)));
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 - HALF / 2, Math.min(height - 24, friendsY + friends.size() * FRIEND + 12), HALF, 20).build());
    }

    private void device(int x, int y, String id, List<String> names, String chosen, java.util.function.Consumer<String> choose) {
        CycleButton<String> button = addRenderableWidget(CycleButton.<String>builder(name -> name.isEmpty() ? text("device.default") : Component.literal(Ui.fit(font, Voice.shortName(name), HALF - 70)))
                .withValues(names).withInitialValue(names.contains(chosen) ? chosen : "").withTooltip(name -> Tooltip.create(text(id + ".tip"))).create(x, y, HALF, 20, text(id), (b, name) -> choose.accept(name)));
        button.active = names.size() > 1;
    }

    private static Component key(@Nullable KeyMapping key) {
        return key == null || key.isUnbound() ? text("key.none") : key.getTranslatedKeyMessage();
    }

    /** The same in a line of words, where it is drawn as a cap: a button keeps the name. */
    private static Component cap(@Nullable KeyMapping key) {
        return key == null || key.isUnbound() ? text("key.none") : KeyCaps.of(key);
    }

    /** What stands under the title: whether voices pass, and if not, why. */
    private Component status() {
        if (Voice.off()) return text("status.off");
        if (minecraft.level == null) return text("status.menu");
        if (!Voice.connected()) return text(minecraft.hasSingleplayerServer() && !minecraft.getSingleplayerServer().isPublished() ? "status.alone" : "status.none");
        if (Voice.muted()) return text("status.muted", cap(Voice.muteKey()));
        return Voice.openMic() ? text("status.open") : text("status.hold", cap(Voice.talkKey()));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        Ui.panel(g, left() - 10, top, WIDE + 20, Math.min(height - 4, friendsY + friends.size() * FRIEND + 38) - top, Ui.EDGE);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, Fonts.display(title), width / 2, top + 8, Ui.IVORY);
        boolean me = minecraft.player != null && Voice.talking(minecraft.player.getUUID());
        Component status = status();
        int wide = Math.min(WIDE - 12, font.width(status)), x = width / 2 - (wide + 11) / 2;
        if (me) VoiceMark.talking(g, x, top + 20, Ui.HEALTH);
        else if (Voice.off() || Voice.muted() || !Voice.connected()) VoiceMark.silent(g, x, top + 20, Ui.OAT_DARK);
        else Ui.star(g, x, top + 20, 0, Ui.OAT_DARK);
        Ui.fitted(g, font, status, x + 11, top + 20, WIDE - 12, 1, me ? Ui.HEALTH : Ui.OAT, false);
        if (friends.isEmpty()) return;
        g.drawString(font, Fonts.small(text("friends")), left(), friendsY - 13, Ui.OAT_DARK, false);
        for (int i = 0; i < friends.size(); i++) {
            UUID id = friends.get(i).getProfile().getId();
            int y = friendsY + i * FRIEND;
            Ui.face(g, id, left(), y + 2, 16);
            boolean talks = Voice.talking(id), deaf = Voice.deaf(id);
            if (talks) VoiceMark.talking(g, left() + 20, y + 6, Ui.HEALTH);
            else if (deaf) VoiceMark.silent(g, left() + 20, y + 6, Ui.OAT_DARK);
            g.drawString(font, Ui.fit(font, friends.get(i).getProfile().getName(), HALF - 34), left() + 31, y + 6, deaf ? Ui.OAT_DARK : Ui.IVORY, false);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** A slider that says what it is at and sets it when it is let go of or moved. */
    private static final class Slider extends AbstractSliderButton {
        private final DoubleFunction<Component> says;
        private final DoubleConsumer set;

        Slider(int x, int y, int w, double share, DoubleFunction<Component> says, DoubleConsumer set) {
            super(x, y, w, 20, Component.empty(), Math.clamp(share, 0, 1));
            this.says = says;
            this.set = set;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(says.apply(value));
        }

        @Override
        protected void applyValue() {
            set.accept(value);
        }
    }
}
