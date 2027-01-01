package com.killclaude.rooms.chest.client;

import com.killclaude.client.hud.KeyCaps;
import com.killclaude.client.hud.ItemLine;
import com.killclaude.client.hud.Ui;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.block.LootBlock;
import com.killclaude.rooms.chest.ChestBlock;
import com.killclaude.rooms.chest.ChestPartBlock;
import com.killclaude.rooms.chest.ChestPayload;
import com.killclaude.rooms.chest.ChestUsePayload;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.Optional;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** Our hand on a chest: what we point at over it, one press for one thing, holding for everything, and the card of what we look at. */
final class ChestHand {
    private ChestHand() {}

    private static final double REACH = 5.5;
    /** Held this long, the button means everything. */
    private static final int HOLD = 9;

    record Pointed(ChestView view, ChestPayload.Item item) {}

    private static @Nullable Pointed pointed;
    /** The chest the button went down on and hasn't come up since. */
    private static @Nullable BlockPos holding;
    private static int held;

    static boolean pointsAt(ChestView view, ChestPayload.Item item) {
        return pointed != null && pointed.view() == view && pointed.item().id() == item.id();
    }

    private static @Nullable Pointed look() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator() || mc.screen != null) return null;
        Pointed out = look(mc, mc.player.getEyePosition(1));
        // Sneaking, to read the card, lowers the eyes: what they were on before still counts.
        if (out == null && mc.player.isShiftKeyDown()) out = look(mc, mc.player.position().add(0, mc.player.getEyeHeight(Pose.STANDING), 0));
        return out;
    }

    private static @Nullable Pointed look(Minecraft mc, Vec3 eye) {
        double now = ChestViews.now(), best = REACH;
        Vec3 to = eye.add(mc.player.getViewVector(1).scale(REACH));
        // Not through a wall. The chest itself is no wall: its lid may stand in front of them.
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK && chest(hit) == null) best = SableBridge.toWorld(mc.level, hit.getLocation()).distanceTo(eye);
        Pointed out = null;
        for (ChestView view : ChestViews.all()) {
            if (!view.open || view.items.isEmpty()) continue;
            // One that stands on something that moves has its items in the grid of that.
            Vec3 from = SableBridge.seenFrom(mc.level, view.pos, eye, 1), far = SableBridge.seenFrom(mc.level, view.pos, to, 1);
            if (!view.pos.closerToCenterThan(from, REACH + 3)) continue;
            for (ChestPayload.Item item : view.items) {
                if (!view.shows(item, now)) continue;
                Vec3 at = view.at(item, now);
                double half = view.size(item) * 0.52;
                Optional<Vec3> on = new AABB(at, at).inflate(half).clip(from, far);
                if (on.isEmpty() || on.get().distanceTo(from) > best) continue;
                best = on.get().distanceTo(from);
                out = new Pointed(view, item);
            }
        }
        return out;
    }

    /** Seen from behind: the item of an open chest that the middle of the picture is on, for the player to look at (docs/CAMERA.md §3). */
    static @Nullable Vec3 lookFor(net.minecraft.client.player.LocalPlayer player, Vec3 camera, Vec3 way, @Nullable BlockPos on, boolean somebody, double far) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.screen != null || player.isSpectator()) return null;
        // The chest itself is no wall: its lid may stand in front of them.
        BlockState state = on == null ? null : mc.level.getBlockState(on);
        double now = ChestViews.now(), best = state != null && (state.getBlock() instanceof ChestPartBlock || state.getBlock() instanceof ChestBlock) ? far + 3 : far;
        Vec3 out = null;
        for (ChestView view : ChestViews.all()) {
            if (!view.open || view.items.isEmpty() || !view.pos.closerToCenterThan(camera, REACH + 8)) continue;
            for (ChestPayload.Item item : view.items) {
                if (!view.shows(item, now)) continue;
                Vec3 at = view.at(item, now), in = com.killclaude.camera.client.CameraClient.into(new AABB(at, at).inflate(view.size(item) * 0.52), camera, way, best);
                if (in == null || in.distanceTo(camera) > best) continue;
                best = in.distanceTo(camera);
                out = in;
            }
        }
        return out;
    }

    /** Where the chest is that this points at, or null. */
    private static @Nullable BlockPos chest(BlockHitResult hit) {
        Minecraft mc = Minecraft.getInstance();
        if (hit.getType() != HitResult.Type.BLOCK || mc.level == null) return null;
        BlockState state = mc.level.getBlockState(hit.getBlockPos());
        if (state.getBlock() instanceof ChestPartBlock) return ChestPartBlock.chest(state, hit.getBlockPos());
        return state.getBlock() instanceof ChestBlock ? hit.getBlockPos() : null;
    }

    /** Before the weapons, which would swing or shoot instead. */
    static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isUseItem() || mc.level == null || mc.player == null || mc.player.isSpectator()) return;
        pointed = look();
        BlockPos chest = pointed != null ? pointed.view().pos : mc.hitResult instanceof BlockHitResult hit ? chest(hit) : null;
        boolean other = chest == null && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && mc.level.getBlockState(hit.getBlockPos()).getBlock() instanceof LootBlock;
        if (chest == null && !other) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        // The weapons read the button itself, so for them this press is over.
        event.getKeyMapping().setDown(false);
        mc.player.swing(InteractionHand.MAIN_HAND);
        if (other) {
            // Shrines and shops: as ever, but with a weapon in hand too.
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, (BlockHitResult) mc.hitResult);
            return;
        }
        // Not on the press that opens it, or whoever lets go late never sees what was in it.
        ChestView view = ChestViews.at(chest);
        // Where we choose one there is no taking everything.
        holding = view != null && view.open && !view.kind.chooseOne() ? chest : null;
        held = 0;
        if (pointed != null) {
            pointed.view().chosen = pointed.item().id();
            send(chest, pointed.item().id());
        } else {
            if (view == null || !view.open || view.items.isEmpty()) send(chest, ChestUsePayload.OPEN);
            else if (view.kind.chooseOne() && view.items.size() > 1) mc.player.displayClientMessage(Component.translatable("killclaude.chest.choose"), true);
            else {
                // On the chest itself, once they are up: the next one, the best last.
                ChestPayload.Item next = view.items.get(0);
                view.chosen = next.id();
                if (view.shows(next, ChestViews.now())) send(chest, next.id());
            }
        }
    }

    private static void send(BlockPos chest, int what) {
        PacketDistributor.sendToServer(new ChestUsePayload(chest, what));
    }

    static void tick() {
        pointed = look();
        if (holding == null) return;
        if (!buttonDown() || Minecraft.getInstance().screen != null) {
            holding = null;
            return;
        }
        if (++held != HOLD) return;
        send(holding, ChestUsePayload.ALL);
        holding = null;
    }

    /** The button itself: for the game the press is over. */
    private static boolean buttonDown() {
        Minecraft mc = Minecraft.getInstance();
        InputConstants.Key key = mc.options.keyUse.getKey();
        long window = mc.getWindow().getWindow();
        return key.getType() == InputConstants.Type.MOUSE ? GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS
                : key.getValue() > 0 && InputConstants.isKeyDown(window, key.getValue());
    }

    private static Component hint(Pointed at) {
        return Component.translatable(at.view().kind.chooseOne() ? "killclaude.chest.hint.choose" : "killclaude.chest.hint", KeyCaps.of(Minecraft.getInstance().options.keyUse));
    }

    /** What it does, in a sentence above the hotbar. */
    static void line(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.screen != null || pointed == null || mc.options.keyShift.isDown()) return;
        ItemLine.draw(g, pointed.item().stack(), pointed.item().count(),
                ItemLine.more(hint(pointed)));
    }

    /** While sneaking, all of it: the card the game shows for an item everywhere, beside the crosshair. */
    static void card(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.screen != null) return;
        if (holding != null && held > 2) Ui.line(g, g.guiWidth() / 2 - 10, g.guiHeight() / 2 + 9, 20, 2, held / (float) HOLD, Ui.CLAY, Ui.SLATE);
        if (pointed == null || !mc.options.keyShift.isDown()) return;
        if (com.killclaude.world.hub.opening.Practice.isPractice(pointed.item().stack()))
            com.killclaude.world.hub.opening.client.PracticeCard.did(com.killclaude.world.hub.opening.Practice.Step.READ);
        ItemLine.card(g, pointed.item().stack(), pointed.item().count(), hint(pointed));
    }
}
