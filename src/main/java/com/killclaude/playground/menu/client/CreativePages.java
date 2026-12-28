package com.killclaude.playground.menu.client;

import com.killclaude.KillClaude;
import com.killclaude.playground.menu.MenuPayload;
import com.killclaude.playground.menu.MenuPayload.Button;
import com.killclaude.playground.menu.MenuPayload.Page;
import com.killclaude.playground.menu.PressPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;

/** Minecraft's own creative tabs as pages at the end of the menu, for fight mode, where there is no creative inventory. Made here, because only the client has them. */
final class CreativePages {
    private CreativePages() {}

    static final String PAGE = "creative_";

    static MenuPayload add(MenuPayload menu) {
        Minecraft mc = Minecraft.getInstance();
        CreativeModeTabs.tryRebuildTabContents(mc.level.enabledFeatures(), false, mc.level.registryAccess());
        List<Page> pages = new ArrayList<>(menu.pages());
        String part = Component.translatable("killclaude.playground.menu.minecraft").getString();
        for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
            if (tab.getType() != CreativeModeTab.Type.CATEGORY || !tab.shouldDisplay()) continue;
            // One button for an item, without its variants. Our own have pages already.
            List<Button> buttons = tab.getDisplayItems().stream().map(ItemStack::getItem).distinct().filter(item -> !BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(KillClaude.MODID))
                    .map(item -> new Button(BuiltInRegistries.ITEM.getKey(item).toString(), new ItemStack(item).getHoverName().getString(), "", false, new ItemStack(item))).toList();
            String id = Objects.requireNonNull(BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab)).getPath();
            if (!buttons.isEmpty()) pages.add(new Page(PAGE + id, tab.getDisplayName().getString(), part, tab.getIconItem(), 0, false, buttons));
        }
        return new MenuPayload(menu.here(), menu.away(), pages);
    }

    /** What the server is asked for: an item by its own id, whatever tab it was on. */
    static String key(Page page, Button button) {
        return page.id().startsWith(PAGE) ? PressPayload.GIVE + button.id() : page.id() + "/" + button.id();
    }
}
