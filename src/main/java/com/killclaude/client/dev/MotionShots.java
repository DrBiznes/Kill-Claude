package com.killclaude.client.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.reply.ReplyModule;
import com.killclaude.combat.spell.staff.Staffs;
import com.killclaude.combat.spell.tome.Tomes;
import com.killclaude.combat.spell.wand.Wands;
import com.killclaude.combat.thrown.ThrownModule;
import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.motion.client.MotionClient;
import com.killclaude.world.Playground;
import com.mojang.authlib.GameProfile;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranimcore.animation.Animation;
import java.io.File;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Each of the player's animations moment by moment, from behind and from the side ({@code KC_MOTION_SHOTS=1
 * scripts/cloud-client.sh}, docs/MOTION.md). Saved as {@code run/screenshots/motion_*.png}; then the game closes. With
 * {@code KC_MOTION_SHOTS=watch} it stays, and starts over with fresh files whenever {@code run/motion_again} appears.
 */
public final class MotionShots {
    private MotionShots() {}

    private static final int MOMENTS = 7;
    private static final float[] SIDES = {155, 80};
    private static final String MODE = System.getProperty("killclaude.dev.motionShots", "");

    private static List<String> names;
    private static int ticks, page;
    private static RemotePlayer[] figures;

    public static void init() {
        if (!MODE.isEmpty()) NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick(Minecraft.getInstance()));
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.getOverlay() != null || !Playground.isPlayground(mc.player.level()) || ++ticks < 60) return;
        mc.options.pauseOnLostFocus = false;
        if (names == null) {
            names = PlayerAnimResources.getModAnimations(KillClaude.MODID).keySet().stream().sorted().toList();
            page = -1;
            mc.setScreen(new Sheet());
        } else if (page < names.size()) {
            if (ticks % 4 != 0) return;
            if (page >= 0) Screenshot.grab(mc.gameDirectory, "motion_" + names.get(page) + ".png", mc.getMainRenderTarget(), message -> {});
            if (++page < names.size()) pose(mc, names.get(page));
            else KillClaude.LOGGER.info("[motion] DONE {}", names.size());
        } else if (!MODE.equals("watch")) {
            mc.stop();
        } else if (new File(mc.gameDirectory, "motion_again").delete()) {
            mc.reloadResourcePacks().thenRunAsync(() -> names = null, mc);
        }
    }

    /** The same player at even moments of the move, each on a clock of its own that stands still. */
    private static void pose(Minecraft mc, String name) {
        Animation animation = PlayerAnimResources.getAnimation(KcIds.id(name));
        figures = new RemotePlayer[MOMENTS];
        for (int i = 0; i < MOMENTS; i++) {
            RemotePlayer figure = figures[i] = new RemotePlayer(mc.level, new GameProfile(UUID.nameUUIDFromBytes(new byte[] {4}), "Motion"));
            ItemStack held = name.startsWith("reply") ? new ItemStack(ReplyModule.REPLY_ALL.get()) : name.startsWith("blade") ? new ItemStack(KitRegistry.BLADE.get()) : name.startsWith("chain_") ? new ItemStack(chained(name)) : name.startsWith("magic_") ? new ItemStack(cast(name)) : ItemStack.EMPTY;
            figure.setItemSlot(EquipmentSlot.MAINHAND, held);
            MotionClient.hold(figure, animation, animation.length() * i / (MOMENTS - 1));
        }
    }

    /** A spell of the pose's style, one that makes that move. */
    private static Item cast(String name) {
        if (name.startsWith("magic_wand")) return Wands.SPARK_WAND.get();
        if (name.startsWith("magic_tome")) return Tomes.BOOK_OF_FULL_ATTENTION.get();
        return (name.endsWith("lift") ? Staffs.HEAVY_LOAD : name.endsWith("spin") ? Staffs.SPIN_LOCK : name.endsWith("sweep") ? Staffs.CUTTING_EDGE
                : name.endsWith("slam") ? Staffs.FLOATING_POINT : name.endsWith("thrust") ? Staffs.EMBER_WAND : Staffs.EXTENDED_THINKING).get();
    }

    private static Item chained(String name) {
        if (name.contains("pick")) return ThrownModule.CHERRY_PICKS.get();
        if (name.endsWith("aim") || name.endsWith("javelin") || name.endsWith("vault")) return ThrownModule.THROW_EXCEPTION.get();
        return (name.endsWith("thrust") || name.endsWith("skewer") ? MeleeModule.POINTER : name.contains("cut") || name.endsWith("dance") ? MeleeModule.TAB_AND_SHIFT : name.contains("pole") || name.endsWith("hook") ? MeleeModule.GIT_PULL
                : name.endsWith("_ban") ? MeleeModule.BAN_HAMMER : name.contains("draw") || name.endsWith("sheathe") ? MeleeModule.ZERO_LATENCY : MeleeModule.LEGACY_CODE).get();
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
            if (names == null || page < 0 || page >= names.size()) return;
            int w = width / MOMENTS, h = height / SIDES.length;
            for (int row = 0; row < SIDES.length; row++) for (int i = 0; i < MOMENTS; i++) {
                RemotePlayer f = figures[i];
                f.yBodyRot = f.yBodyRotO = f.yHeadRot = f.yHeadRotO = SIDES[row];
                InventoryScreen.renderEntityInInventory(gui, i * w + w / 2f, row * h + h * 0.8f, h / 3.6f, new Vector3f(), new Quaternionf().rotateZ(Mth.PI).rotateX(-0.2f), null, f);
            }
            gui.drawString(font, names.get(page), 4, 4, 0xFFFFFFFF);
        }
    }
}
