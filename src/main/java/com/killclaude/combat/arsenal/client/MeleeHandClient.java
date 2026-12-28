package com.killclaude.combat.arsenal.client;

import com.killclaude.combat.CombatZones;
import com.killclaude.combat.reply.ReplyModule;
import com.killclaude.combat.weapon.KitRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The melee weapons in first person (docs/m1b/arsenal.md §3a). A swing turns the weapon about the hand that holds it,
 * through a few poses, on a clock of its own; the next one sets out from wherever the last one had got to, so the Blade's
 * combo is one movement. At rest a weapon stands as its model's first-person pose says ({@code art/items/melee_models.py}).
 */
public final class MeleeHandClient {
    private MeleeHandClient() {}

    /** Where the hand is, in blocks from vanilla's place for a held item. The models' first-person poses put their grip here. */
    private static final float GRIP_Y = 1.6f / 16;

    /** Keys are the right hand's. A swing stays in its last one until {@code hold} and is back at rest by {@code end}, in ticks. */
    public enum Swing {
        /** The Blade's first hit: from the right, down. */
        DOWN(5.5f, 11, 1, key(0.8f, 0, 0.12f, 0, -50, -55, 70), key(2, -0.35f, 0.05f, -0.12f, 5, -62, 90), key(3.4f, -0.85f, -0.02f, 0.05f, 70, -95, 95)),
        /** Its second: back again, up. */
        BACK(5.5f, 11, 1, key(0.8f, -0.8f, -0.05f, 0, 65, -100, -80), key(2, -0.4f, 0.03f, -0.12f, 0, -64, -90), key(3.4f, 0.05f, 0.2f, 0.05f, -65, -60, -90)),
        /** Its third: out on the left, round behind, and in again on the right. */
        SPIN(5.5f, 11, 1, round()),
        /** The rising slash, from below. */
        RISE(5.5f, 11, 1, key(0.8f, -0.1f, -0.15f, 0, 10, -130, 180), key(2, -0.2f, 0.05f, -0.15f, 10, -80, 180), key(3.4f, -0.1f, 0.4f, 0, 5, -10, 180)),
        /** Reply All, slower: it is a long pole. */
        SWEEP(6.5f, 13, 1.4f, DOWN.keys),
        ROUND(9, 16, 1.6f, round());

        private final float hold, end;
        private final Key[] keys;

        Swing(float hold, float end, float slower, Key... keys) {
            this.hold = hold;
            this.end = end;
            this.keys = new Key[keys.length];
            for (int i = 0; i < keys.length; i++) this.keys[i] = new Key(keys[i].at * slower, keys[i].move, keys[i].turn);
        }

        private static Key[] round() {
            return new Key[] {key(0.8f, 0.1f, 0, 0, -70, -85, 90), key(1.8f, -0.3f, -0.02f, -0.15f, 0, -68, 90), key(2.8f, -0.8f, -0.05f, 0.05f, 80, -95, 90),
                    key(3.6f, -1.1f, -0.5f, 0.2f, 130, -95, 90), key(4, 0.5f, -0.5f, 0.2f, -100, -95, 90), key(5.2f, 0.05f, 0, 0, -25, -75, 60)};
        }
    }

    /** The weapon at one moment: how far the hand has moved, and which way the upright model is turned. */
    private record Key(float at, Vector3f move, Quaternionf turn) {
        Key toward(Key other, float part) {
            return new Key(0, new Vector3f(move).lerp(other.move, part), new Quaternionf(turn).slerp(other.turn, part));
        }
    }

    /** Leaned by {@code pitch} from upright (-90 points ahead), then to the side by {@code yaw} (positive is left), with its edge turned by {@code edge}. */
    private static Key key(float at, float x, float y, float z, float yaw, float pitch, float edge) {
        return new Key(at, new Vector3f(x, y, z), new Quaternionf().rotateY(yaw * Mth.DEG_TO_RAD).rotateX(pitch * Mth.DEG_TO_RAD).rotateY(edge * Mth.DEG_TO_RAD));
    }

    private static @Nullable Swing swing;
    private static @Nullable Item swung;
    private static float since;
    /** Where the weapon was when the swing began; null is at rest. */
    private static @Nullable Key from;
    private static @Nullable Swing next;
    private static int nextTick;

    /** A swing the server has just made with the weapon in the main hand. */
    public static void start(Swing which) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        // It begins with the next frame, so that no part of it is missed.
        next = which;
        nextTick = player.tickCount;
    }

    static void reset() {
        swing = next = null;
        swung = null;
        from = null;
    }

    /** The Blade says which hit it is itself ({@code KitInputClient}); outside of a fight, and for Reply All, vanilla's swing tells. */
    static void postTick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !player.swinging || player.swingTime != 0) return;
        ItemStack held = player.getMainHandItem();
        if (held.is(ReplyModule.REPLY_ALL.get())) start(ActionInputClient.secondaryLast() ? Swing.ROUND : Swing.SWEEP);
        else if (held.is(KitRegistry.BLADE.get()) && !CombatZones.isCombatZone(player)) start(Swing.DOWN);
    }

    static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                                   float partialTick, float equipProcess, float swingProcess) {
                transform(pose, player, arm, stack, player.tickCount + partialTick, equipProcess);
                return true;
            }
        }, KitRegistry.BLADE.get(), ReplyModule.REPLY_ALL.get());
    }

    private static void transform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack, float now, float equip) {
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        // Vanilla's place for a held item, with its dip when it is drawn.
        pose.translate(side * 0.56f, -0.52f + equip * -0.6f, -0.72f);
        if (arm != player.getMainArm()) return;

        Key rest = rest(stack);
        if (next != null) {
            if (player.tickCount - nextTick <= 3) {
                from = moment(rest, stack, now);
                swing = next;
                swung = stack.getItem();
                since = now;
            }
            next = null;
        }
        Key at = moment(rest, stack, now);
        if (at == null) return;
        Quaternionf turn = new Quaternionf(at.turn).mul(new Quaternionf(rest.turn).conjugate());
        if (side < 0) turn.set(turn.x, -turn.y, -turn.z, turn.w);
        pose.translate(side * at.move.x, at.move.y + GRIP_Y, at.move.z);
        pose.mulPose(turn);
        pose.translate(0, -GRIP_Y, 0);
    }

    private static Key rest(ItemStack stack) {
        Vector3f turned = Minecraft.getInstance().getItemRenderer().getModel(stack, null, null, 0).getTransforms().firstPersonRightHand.rotation;
        return new Key(0, new Vector3f(), new Quaternionf().rotationXYZ(turned.x * Mth.DEG_TO_RAD, turned.y * Mth.DEG_TO_RAD, turned.z * Mth.DEG_TO_RAD));
    }

    private static @Nullable Key moment(Key rest, ItemStack stack, float now) {
        float t = now - since;
        if (swing == null || !stack.is(swung) || t < 0 || t >= swing.end) return null;
        Key last = swing.keys[swing.keys.length - 1];
        if (t >= swing.hold) {
            float back = (t - swing.hold) / (swing.end - swing.hold);
            return last.toward(rest, back * back * (3 - 2 * back));
        }
        Key before = from == null ? rest : from;
        for (Key key : swing.keys) {
            if (t < key.at) return before.toward(key, (t - before.at) / (key.at - before.at));
            before = key;
        }
        return last;
    }
}
