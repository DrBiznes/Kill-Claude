package com.killclaude.combat.gun.own.breakingchange.client;

import static com.killclaude.combat.gun.own.breakingchange.BreakingChangeTuning.*;

import com.killclaude.combat.gun.own.OwnGuns;
import com.killclaude.combat.gun.own.breakingchange.BreakingChange;
import com.killclaude.combat.gun.own.client.GunDraw;
import com.killclaude.combat.gun.own.client.GunModel;
import com.killclaude.combat.gun.own.client.GunVisuals;
import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.net.GunFxPayload;
import com.mojang.math.Axis;
import io.redspace.irons_artifice.item.GunItem;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import software.bernie.geckolib.event.GeoRenderEvent;

/** The crack of Breaking Change gapes wider with every shell that is gone, and its front half flies through the room and back. */
public final class BreakingChangeClient extends OwnGunClient {
    private static final int CRACKS_LAST = 24;
    /** Whose front half is on its way, by entity id, and the game time it is back. */
    private static final Map<Integer, Long> AWAY = new HashMap<>();

    private final GunModel front = new GunModel(BreakingChange.GUN, "front");

    public BreakingChangeClient() {
        super(BreakingChange.GUN);
        NeoForge.EVENT_BUS.addListener(BreakingChangeClient::pose);
    }

    private static void pose(GeoRenderEvent.Item.Pre event) {
        ItemStack stack = event.getItemStack();
        if (OwnGuns.of(stack) != BreakingChange.GUN) return;
        int gone = MAGAZINE - GunItem.getMagazine(stack).count();
        boolean away = away(stack);
        event.getModel().getBone("front").ifPresent(bone -> {
            bone.setHidden(away);
            bone.setPosZ(-0.55f * gone);
            bone.setRotX(-0.035f * gone);
            bone.setRotZ(0.03f * gone);
        });
    }

    private static boolean away(ItemStack stack) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || AWAY.isEmpty()) return false;
        AWAY.values().removeIf(back -> back <= level.getGameTime() || back > level.getGameTime() + FRONT_TICKS);
        for (int id : AWAY.keySet()) if (level.getEntity(id) instanceof LivingEntity shooter && shooter.getMainHandItem() == stack) return true;
        return false;
    }

    @Override
    protected void show(ClientLevel level, GunFxPayload fx) {
        if (fx.what() == BreakingChange.SHOW_CRACKS) cracks(level, fx);
        else if (level.getEntity(fx.shooter()) instanceof LivingEntity shooter) fly(level, shooter, fx);
    }

    /** Out, end over end, and back to wherever the gun is by then. */
    private void fly(ClientLevel level, LivingEntity shooter, GunFxPayload fx) {
        AWAY.put(shooter.getId(), level.getGameTime() + FRONT_TICKS);
        Vec3 way = fx.to().normalize(), start = fx.at();
        HitResult wall = level.clip(new ClipContext(start, start.add(way.scale(FRONT_FAR + 0.5)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        double far = Math.max(0.3, wall.getLocation().distanceTo(start) - 0.5);
        GunVisuals.add(start, FRONT_TICKS, (pose, buffers, camera, eye, age) -> {
            float partial = age - (int) age, f = age / FRONT_TICKS;
            Vec3 look = shooter.getViewVector(partial), side = new Vec3(-look.z, 0, look.x).normalize();
            Vec3 hand = shooter.getEyePosition(partial).add(look.scale(1.1)).add(side.scale(0.35)).add(0, -0.3, 0);
            // Swings a little wide to the outside, so that it never stands in the middle of the view.
            Vec3 now = hand.add(way.scale(far * Mth.sin(f * Mth.PI))).add(side.scale(0.5 * Mth.sin(f * Mth.PI))).subtract(start);
            pose.translate(now.x, now.y, now.z);
            pose.mulPose(Axis.YP.rotation((float) Mth.atan2(-look.x, -look.z)));
            pose.mulPose(Axis.XP.rotationDegrees(-720 * f * f * (3 - 2 * f)));
            float size = 0.75f;
            pose.scale(size, size, size);
            front.draw(pose, buffers, LightTexture.FULL_BRIGHT);
        });
    }

    /** Gold in the floor, that opens in three ticks and goes out from its ends. */
    private static void cracks(ClientLevel level, GunFxPayload fx) {
        float turned = level.random.nextFloat() * 360;
        GunVisuals.add(fx.at(), CRACKS_LAST, (pose, buffers, camera, eye, age) -> {
            float open = Mth.clamp(age / 3, 0.25f, 1), left = Mth.clamp((CRACKS_LAST - age) / 14, 0, 1);
            pose.mulPose(Axis.YP.rotationDegrees(turned));
            GunDraw.floor(pose, GunDraw.solid(buffers, GunDraw.texture(BreakingChange.GUN, "fissure")), fx.size() * open, Mth.ceil(255 * left) << 24 | 0xFFFFFF);
            pose.translate(0, 0.01, 0);
            GunDraw.floor(pose, GunDraw.lit(buffers, GunDraw.texture(BreakingChange.GUN, "fissure_glow")), fx.size() * open, Mth.ceil(255 * Mth.clamp((14 - age) / 12, 0, 1)) << 24 | 0xFFFFFF);
        });
    }
}
