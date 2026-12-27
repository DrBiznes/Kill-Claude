package com.killclaude.client.dev;

import com.killclaude.KillClaude;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.items.worn.Worn;
import com.killclaude.world.Playground;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Pictures of every item as it is worn ({@code KC_WORN_SHOTS=1 scripts/cloud-client.sh}, docs/m2b/items.md): all at once
 * from six sides on both player models and over armour, then each item alone, then the real player in the playground.
 * Saved as {@code run/screenshots/worn_*.png}; the game closes itself.
 */
public final class WornShots {
    private WornShots() {}

    private static final int SETTLE_TICKS = 6;

    private record Figure(RemotePlayer player, float yaw, String label) {}

    private record Page(String name, int columns, List<Figure> figures) {}

    private static List<Page> pages;
    private static int ticks;
    private static int page;
    private static int after;

    public static void init() {
        if (!Boolean.getBoolean("killclaude.dev.wornShots")) return;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick(Minecraft.getInstance()));
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || !Playground.isPlayground(mc.player.level()) || ++ticks < 60) return;
        mc.options.pauseOnLostFocus = false;
        if (pages == null) {
            pages = pages(mc);
            mc.setScreen(new Sheet());
            ticks = 60;
            return;
        }
        if (page < pages.size()) {
            if (ticks % SETTLE_TICKS != 0) return;
            grab(mc, pages.get(page).name());
            page++;
            return;
        }
        after++;
        if (after == 1) {
            mc.setScreen(null);
            mc.options.hideGui = true;
            for (String items : new String[] {"passives", "accessories"}) mc.player.connection.sendCommand("killclaude playground items " + items);
        } else if (after == 40) {
            // Some stay on the ground: there are more kinds than the pack has room for.
            check(count(mc, Passive.HEADROOM) == 1 && Arrays.stream(Passive.values()).allMatch(p -> count(mc, p) == mc.player.getInventory().countItem(ItemModule.item(p))), "what is carried is worn");
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        } else if (after == 50) {
            grab(mc, "real_front");
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (after == 60) {
            grab(mc, "real_back");
            mc.player.connection.sendCommand("killclaude playground items reset");
        } else if (after == 80) {
            check(Arrays.stream(Passive.values()).allMatch(p -> count(mc, p) == 0), "nothing is worn once the items are gone");
            mc.options.hideGui = false;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.stop();
        }
    }

    private static int count(Minecraft mc, Passive passive) {
        List<Integer> counts = Worn.of(mc.player);
        return passive.ordinal() < counts.size() ? counts.get(passive.ordinal()) : 0;
    }

    private static void check(boolean ok, String what) {
        if (ok) KillClaude.LOGGER.info("[worn] PASS {}", what);
        else KillClaude.LOGGER.error("[worn] FAIL {}", what);
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "worn_" + name + ".png", mc.getMainRenderTarget(), message -> {});
    }

    private static List<Page> pages(Minecraft mc) {
        int[] all = new int[Passive.values().length];
        Arrays.fill(all, 2);
        List<Page> out = new ArrayList<>();
        for (PlayerSkin.Model skin : PlayerSkin.Model.values()) out.add(around(skin.id(), figure(mc, skin, all)));
        RemotePlayer armored = figure(mc, PlayerSkin.Model.WIDE, all);
        Item[] iron = {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS};
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < slots.length; i++) armored.setItemSlot(slots[i], new ItemStack(iron[i]));
        out.add(around("armor", armored));

        List<Figure> single = new ArrayList<>();
        for (Passive passive : Passive.values()) {
            int[] one = new int[all.length];
            one[passive.ordinal()] = 1;
            float yaw = passive == Passive.WARM_CACHE ? 150 : passive == Passive.AUTOCOMPLETE || passive == Passive.LAZY_LOADING ? 40 : -40;
            single.add(new Figure(figure(mc, PlayerSkin.Model.WIDE, one), yaw, new ItemStack(ItemModule.item(passive)).getHoverName().getString()));
        }
        for (int i = 0; i < single.size(); i += 8) out.add(new Page("each_" + (i / 8 + 1), 4, single.subList(i, Math.min(single.size(), i + 8))));
        return out;
    }

    private static Page around(String name, RemotePlayer player) {
        List<Figure> figures = new ArrayList<>();
        for (int yaw : new int[] {0, -45, -90, 180, 90, 45}) figures.add(new Figure(player, yaw, yaw + ""));
        return new Page(name, 3, figures);
    }

    /** A player only this client knows, whose id gives it the wanted default skin. */
    private static RemotePlayer figure(Minecraft mc, PlayerSkin.Model skin, int[] counts) {
        UUID id = UUID.randomUUID();
        while (DefaultPlayerSkin.get(id).model() != skin) id = UUID.randomUUID();
        RemotePlayer player = new RemotePlayer(mc.level, new GameProfile(id, "Worn"));
        Worn.set(player, counts);
        return player;
    }

    private static final class Sheet extends Screen {
        Sheet() {
            super(Component.empty());
        }

        @Override
        public void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
            gui.fill(0, 0, width, height, 0xFF6E7681);
        }

        @Override
        public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
            super.render(gui, mouseX, mouseY, partialTick);
            if (page >= pages.size()) return;
            Page p = pages.get(page);
            int rows = Mth.positiveCeilDiv(p.figures().size(), p.columns());
            int w = width / p.columns(), h = height / rows;
            for (int i = 0; i < p.figures().size(); i++) {
                Figure f = p.figures().get(i);
                f.player().yBodyRot = f.player().yBodyRotO = f.player().yHeadRot = f.player().yHeadRotO = 180 + f.yaw();
                int x = i % p.columns() * w, y = i / p.columns() * h;
                InventoryScreen.renderEntityInInventory(gui, x + w / 2f, y + h * 0.95f, h / 2.75f, new Vector3f(),
                        new Quaternionf().rotateZ(Mth.PI).rotateX(-0.15f), null, f.player());
                gui.drawString(font, f.label(), x + 4, y + 4, 0xFFFFFFFF);
            }
        }
    }
}
