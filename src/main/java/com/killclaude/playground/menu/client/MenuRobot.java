package com.killclaude.playground.menu.client;

import com.killclaude.dev.PlaygroundSelfTest;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Works the menu for {@link com.killclaude.dev.MenuScript}: its key, a click on a button, words in the search. */
public final class MenuRobot {
    private MenuRobot() {}

    /** What a switch says in the open menu, or nothing. */
    public static String shown(String key) {
        return Minecraft.getInstance().screen instanceof MenuScreen menu ? menu.shown(key) : "";
    }

    public static void tick(Minecraft mc) {
        MenuScreen menu = mc.screen instanceof MenuScreen screen ? screen : null;
        PlaygroundSelfTest.menuShows = menu == null ? "" : menu.chosen();
        String todo = PlaygroundSelfTest.menuDo;
        if (todo.isEmpty()) return;
        PlaygroundSelfTest.menuDo = "";
        if (todo.equals("key")) {
            var key = MenuClient.key().getKey();
            if (menu == null) KeyMapping.click(key);
            else menu.keyPressed(key.getValue(), 0, 0);
        } else if (menu == null) {
            PlaygroundSelfTest.menuShows = "closed, could not " + todo;
        } else if (todo.startsWith("type ")) {
            menu.keyPressed(GLFW.GLFW_KEY_TAB, 0, 0);
            for (char c : todo.substring(5).toCharArray()) menu.charTyped(c, 0);
        } else if (todo.equals("enter")) {
            menu.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
        } else {
            menu.clickOn(todo);
        }
    }
}
