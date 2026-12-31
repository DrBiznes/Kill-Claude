package com.killclaude.ranch.play.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.RanchLook;
import com.killclaude.ranch.client.Holo;
import com.killclaude.ranch.play.PlayModule;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.subagent.Ranch;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** What floats at the play things (docs/RANCH.md §8): what one would look like and its price while nothing stands there, and its level and boost for whoever looks at one. */
final class PlayHolo {
    private PlayHolo() {}

    /** From how far one is looked at, and from how far the outline of one shows. */
    private static final double LOOKS = 13, NEAR = 24;
    private static final ItemStack TIMBER = new ItemStack(Items.OAK_LOG);

    static void render(RenderLevelStageEvent event) {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || player == null || game.level == null || game.options.hideGui || !Ranch.at(player)) return;
        Vec3 eye = player.getEyePosition(event.getPartialTick().getGameTimeDeltaPartialTick(false)), end = eye.add(player.getViewVector(1).scale(LOOKS));
        Building looked = null;
        double near = Double.MAX_VALUE;
        for (Building one : PlayModule.THINGS) {
            AABB box = HubLayout.LAND.world(box(one));
            int level = RanchLook.level(game.level, one);
            if (level == 0 && one.open() && box.getCenter().distanceTo(eye) < NEAR) {
                Holo.outline(event, PlayModule.outline(one).stream().map(HubLayout.LAND::world).toList(), Ui.CLAY & 0xFFFFFF);
                Holo.panel(event, HubLayout.LAND.world(over(one, 0)), unbuilt(one));
            }
            if (level == 0 || box.contains(eye)) continue;
            double far = box.clip(eye, end).map(eye::distanceTo).orElse(Double.MAX_VALUE);
            if (far >= near) continue;
            near = far;
            looked = one;
        }
        if (looked != null) Holo.panel(event, HubLayout.LAND.world(over(looked, RanchLook.level(game.level, looked))), built(looked, RanchLook.level(game.level, looked)));
    }

    private static Holo.Panel unbuilt(Building one) {
        return Holo.Panel.of(one.title()).row(one.does(1)).row(one.boost().says(one.boost().at(1))).icon(TIMBER, "" + one.price(1));
    }

    /** What stands there is the host's, and the boost everybody's own. */
    private static Holo.Panel built(Building one, int level) {
        int mine = MyProfile.get(Built.PART).level(one);
        Holo.Panel panel = Holo.Panel.of(one.title()).row(Component.translatable("killclaude.ranch.play.level", level, one.does(level)));
        if (mine == 0) return panel.row(Component.translatable("killclaude.ranch.play.none"));
        Component gives = one.boost().says(one.boost().at(mine));
        return panel.row(mine == level ? Component.translatable("killclaude.ranch.play.yours", gives) : Component.translatable("killclaude.ranch.play.yours.other", mine, gives));
    }

    /** Where one looks at it. The railway goes all round, so it is its station. */
    private static AABB box(Building one) {
        if (one == Building.RAILWAY) {
            Vec3 m = HubRanch.MIDDLE;
            return new AABB(m.x - 9, m.y, m.z + 14.5, m.x + 9, m.y + 5, m.z + 21);
        }
        AABB all = AABB.of(RanchSites.of(one).box());
        double feet = RanchSites.of(one).feet();
        return new AABB(all.minX, feet, all.minZ, all.maxX, feet + 7, all.maxZ);
    }

    /** Over its front edge, low enough to read. */
    private static Vec3 over(Building one, int level) {
        if (one == Building.RAILWAY) return new Vec3(HubRanch.MIDDLE.x, HubRanch.MIDDLE.y + 2.4, HubRanch.MIDDLE.z + 14.5);
        return RanchSites.of(one).before(level == 0 ? -2 : 0.4).add(0, 2.3, 0);
    }
}
