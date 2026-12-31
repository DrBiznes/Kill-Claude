package com.killclaude.ranch.food.client;

import com.killclaude.camera.client.CameraClient;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.food.Garden;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Kitchen;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchGarden;
import com.killclaude.subagent.Ranch;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Client side of the garden and the kitchen: what a click there means. What is ripe draws {@link GardenArt}. */
public final class FoodClient {
    private FoodClient() {}

    /** How far one can cast. */
    private static final double CAST = 14;

    public static void init() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, FoodClient::onClick);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> KitchenScreen.offers = List.of());
        Kitchen.onTable = table -> {
            KitchenScreen.offers = table.offers();
            Minecraft game = Minecraft.getInstance();
            if (table.open() && game.screen == null) game.setScreen(new KitchenScreen());
        };
        GardenArt.init(NeoForge.EVENT_BUS);
        TableArt.init();
        KitchenArt.init();
        BasketArt.init();
    }

    /** Before anything in the hand takes the button for itself, as with everything else at the ranch. */
    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        if (!event.isUseItem() || event.isCanceled() || player == null || player.isSpectator() || !Ranch.at(player)) return;
        // While the line is out a click does nothing else: what is in the hand would carry one off the dock.
        if (GardenArt.casting()) {
            swallow(event);
            return;
        }
        BlockHitResult stove = game.hitResult instanceof BlockHitResult hit && Kitchen.stoveAt(game.level, hit.getBlockPos()) ? hit : null;
        Vec3 water = stove == null ? cast(player) : null;
        Ingredient ripe = stove != null ? null : water != null ? Ingredient.FISH : aimed();
        if (stove == null && ripe == null) return;
        swallow(event);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        player.swing(InteractionHand.MAIN_HAND);
        if (stove != null) game.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, stove);
        else if (ripe == Ingredient.FISH) GardenArt.cast(water);
        else PacketDistributor.sendToServer(new Garden.Pick(ripe));
    }

    private static void swallow(InputEvent.InteractionKeyMappingTriggered event) {
        event.setCanceled(true);
        event.setSwingHand(false);
        // The weapons read the button itself, so for them this press is over.
        if (event.getHand() == InteractionHand.MAIN_HAND) event.getKeyMapping().setDown(false);
    }

    /** What is ripe under the crosshair, or null. Fish are not picked but caught, see {@link #cast}. */
    static @Nullable Ingredient aimed() {
        Minecraft game = Minecraft.getInstance();
        if (!(game.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK || game.player == null) return null;
        Vec3 at = Vec3.atCenterOf(hit.getBlockPos()).subtract(HubLayout.LAND.world(Vec3.ZERO));
        for (Ingredient one : Ingredient.values()) {
            if (one != Ingredient.FISH && MyProfile.get(Pantry.PART).ripe(one) > 0 && RanchGarden.bed(one).contains(at) && Garden.near(game.player, one)) return one;
        }
        return null;
    }

    /** Where on the water a cast would land, from the dock, or null if there is no fish to be had. */
    static @Nullable Vec3 cast(LocalPlayer player) {
        if (MyProfile.get(Pantry.PART).ripe(Ingredient.FISH) == 0 || !Garden.near(player, Ingredient.FISH) || GardenArt.casting()) return null;
        Vec3 eye = player.getEyePosition(), from = eye, way = player.getViewVector(1);
        if (CameraClient.shoulder()) {
            // From behind, the crosshair is the camera's. The player's look is turned onto what lies under the water there, and would cross the surface somewhere else.
            Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
            way = new Vec3(camera.getLookVector());
            from = camera.getPosition().add(way.scale(Math.max(0, eye.subtract(camera.getPosition()).dot(way))));
        }
        Vec3 to = from.add(way.scale(CAST));
        BlockHitResult hit = player.level().clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        // The unseen block that keeps one out of the rod's stand is in the way of the camera, which looks over that shoulder: on through it.
        for (int i = 0; i < 20 && hit.getType() == HitResult.Type.BLOCK && player.level().getBlockState(hit.getBlockPos()).is(Blocks.BARRIER); i++) {
            hit = player.level().clip(new ClipContext(hit.getLocation().add(way.scale(0.1)), to, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        }
        AABB water = RanchGarden.water().move(HubLayout.LAND.world(Vec3.ZERO));
        return hit.getType() == HitResult.Type.BLOCK && !player.level().getFluidState(hit.getBlockPos()).isEmpty() && water.contains(hit.getLocation()) ? hit.getLocation() : null;
    }
}
