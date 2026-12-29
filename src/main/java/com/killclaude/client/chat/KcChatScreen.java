package com.killclaude.client.chat;

import com.killclaude.client.hud.Ui;
import com.killclaude.mixin.client.ChatScreenAccess;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Style;

/**
 * The chat while somebody types (HUD_AND_UI §2t). It is Minecraft's chat screen, so history, commands with their suggestions, links
 * and every key work as they always did; it only looks like ours and stands where the player put the chat.
 *
 * <p>Minecraft's typing row and its list of commands are fixed to the bottom of the screen. So they stay there as far as they know,
 * and are drawn, and clicked, through a shift (and the part's size) to where the row really is.
 */
public final class KcChatScreen extends ChatScreen {
    /** Where the typed text starts in the row: after the star. */
    private static final int TEXT_X = 14, TEXT_Y = -11;
    private static final int LIST = 0xF01F1E1D;

    private KcChat.Place place;

    public KcChatScreen(String initial) {
        super(initial);
    }

    private ChatScreenAccess access() {
        return (ChatScreenAccess) (Object) this;
    }

    @Override
    protected void init() {
        super.init();
        place = KcChat.Place.now(width, height);
        input.setX(TEXT_X);
        input.setWidth(place.wide() - TEXT_X - KcChat.PAD);
        input.setTextColor(Ui.IVORY);
        // The same list of commands, in our dark.
        CommandSuggestions suggestions = new CommandSuggestions(minecraft, this, input, font, false, false, 1, 10, true, LIST);
        suggestions.setAllowHiding(false);
        suggestions.setAllowSuggestions(!input.getValue().equals(access().killclaude$initial()));
        access().killclaude$suggestions(suggestions);
        suggestions.updateCommandInfo();
    }

    /** From the screen to where Minecraft thinks its typing row is. */
    private double theirX(double mouseX) {
        return place.x(mouseX);
    }

    private double theirY(double mouseY) {
        return place.y(mouseY) - TEXT_Y + height - 12;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // The layout screen may have moved it since.
        place = KcChat.Place.now(width, height);
        int theirX = (int) theirX(mouseX), theirY = (int) theirY(mouseY);
        g.pose().pushPose();
        g.pose().translate(place.left(), place.bottom(), 0);
        g.pose().scale(place.size(), place.size(), 1);
        KcChat.open(g, place);
        Ui.panel(g, 0, -KcChat.ROW, place.wide(), KcChat.ROW, Ui.CLAY);
        Ui.star(g, 4, -10, 3, Ui.CLAY);
        g.pose().translate(0, TEXT_Y - (height - 12), 0);
        input.render(g, theirX, theirY, partialTick);
        g.pose().translate(0, 0, 200);
        access().killclaude$suggestions().render(g, theirX, theirY);
        g.pose().popPose();
        Style style = KcChat.styleAt(place, mouseX, mouseY);
        if (style != null && style.getHoverEvent() != null) g.renderComponentHoverEffect(font, style, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = theirX(mouseX), y = theirY(mouseY);
        if (access().killclaude$suggestions().mouseClicked((int) x, (int) y, button)) return true;
        if (button == 0) {
            Style style = KcChat.styleAt(place, mouseX, mouseY);
            if (style != null && handleComponentClicked(style)) {
                access().killclaude$initial(input.getValue());
                return true;
            }
        }
        return input.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (access().killclaude$suggestions().mouseScrolled(Math.clamp(scrollY, -1, 1))) return true;
        if (scrollY != 0) KcChat.scroll((scrollY > 0 ? 1 : -1) * (hasShiftDown() ? 1 : 3));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        // Page up and page down. Everything else is Minecraft's.
        if (key == 266 || key == 267) {
            KcChat.scroll(key == 266 ? KcChat.page(place) : -KcChat.page(place));
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void removed() {
        super.removed();
        KcChat.closed();
    }
}
