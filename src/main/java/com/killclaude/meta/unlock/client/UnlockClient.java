package com.killclaude.meta.unlock.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.meta.unlock.Catalogue;
import com.killclaude.meta.unlock.Ledger;
import com.killclaude.meta.unlock.UnlockModule;
import com.killclaude.meta.unlock.Unlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;

public final class UnlockClient {
    private UnlockClient() {}

    public static void init() {
        UnlockModule.onUnlocked = payload -> {
            Catalogue.Shown shown = Catalogue.byId(payload.item());
            if (shown != null) Minecraft.getInstance().getToasts().addToast(new Earned(Unlocks.title(shown.id()), Component.translatable("killclaude.achievement.toast", shown.name()), shown, shown.stack().get()));
        };
        UnlockModule.onShow = () -> showAchievements(Minecraft.getInstance().screen);
        Ledger.onOpen = () -> Minecraft.getInstance().setScreen(new LedgerScreen());
        NeoForge.EVENT_BUS.addListener(Collection::render);
    }

    /** The list of all achievements (docs/ACHIEVEMENTS.md). Closing it leads back to {@code from}. */
    public static void showAchievements(Screen from) {
        Minecraft.getInstance().setScreen(new AchievementsScreen(from));
    }

    /** How many achievements this player has, and how many there are. */
    public static Component achievementCount() {
        return Component.translatable("killclaude.achievement.count", AchievementsScreen.earned(), AchievementsScreen.all().size());
    }

    /** The achievement by its name, and under it what it gave, now that they may know. */
    private record Earned(Component title, Component gave, Catalogue.Shown shown, ItemStack stack) implements Toast {
        private static final int LASTS = 6000, TEXT = 30;

        @Override
        public int width() {
            var font = Minecraft.getInstance().font;
            return Math.max(160, TEXT + Math.max(font.width(title) + 10, font.width(gave)) + 8);
        }

        @Override
        public Visibility render(GuiGraphics g, ToastComponent toasts, long age) {
            Ui.panel(g, 0, 0, width(), height(), 0xFF000000 | shown.tier().color);
            var font = toasts.getMinecraft().font;
            Ui.star(g, TEXT, 7, 3, Ui.CLAY);
            g.drawString(font, title, TEXT + 10, 7, Ui.IVORY, false);
            g.drawString(font, gave, TEXT, 18, Ui.OAT_DARK, false);
            g.renderFakeItem(stack, 8, 8);
            if (age == 0) toasts.getMinecraft().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.3f, 0.5f));
            return age >= LASTS * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
        }
    }
}
