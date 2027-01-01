package com.killclaude.combat.arsenal.client;

import com.killclaude.KcIds;
import com.killclaude.client.fx.ImpactFx;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.melee.Move;
import com.killclaude.combat.melee.MeleePayload;
import com.killclaude.combat.reply.ReplyModule;
import com.killclaude.combat.thrown.ThrownModule;
import com.killclaude.combat.weapon.KitRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The melee weapons in first person (docs/m1b/arsenal.md §3a). A swing turns the weapon about the hand that holds it,
 * through a few poses, on a clock of its own; the next one sets out from wherever the last one had got to, so the Blade's
 * combo is one movement. Tab and Shift is one item and two swords, so the other hand has a clock too. At rest a weapon stands as its model's first-person pose says ({@code art/items/melee_models.py}).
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
        ROUND(9, 16, 1.6f, round()),
        /** The spear: a short pull, and out. Any farther and one sees that nobody holds its foot. */
        THRUST(4, 8.5f, 1, key(0.6f, 0.04f, -0.04f, 0.4f, 6, -78, 0), key(1.8f, -0.2f, 0.02f, -0.3f, 9, -86, 0)),
        LONG_THRUST(6.5f, 12, 1, key(1, 0.08f, -0.06f, 0.6f, 6, -76, -60), key(2.4f, -0.26f, 0.03f, -0.42f, 10, -87, 90)),
        SKEWER(9.5f, 15, 1, key(1.2f, -0.2f, 0, -0.2f, 8, -88, 0), key(9, -0.24f, 0.02f, -0.32f, 8, -88, 40)),
        /** One of the two swords, and the same mirrored for the other. */
        CUT(4, 8, 1, key(0.6f, 0.1f, 0.15f, 0, -45, -45, 70), key(1.6f, -0.3f, 0.02f, -0.15f, 10, -65, 90), key(2.8f, -0.6f, -0.15f, 0, 60, -100, 95)),
        CROSS(5.5f, 11, 1, key(1, 0.15f, 0.3f, 0.1f, -40, -20, 40), key(2.2f, -0.3f, 0.05f, -0.3f, 15, -70, 70), key(3.4f, -0.65f, -0.2f, -0.05f, 55, -110, 80)),
        /** Comes again before it is over, so it never stops while the dance lasts. */
        DANCE(4.5f, 9, 1, key(1.2f, 0.2f, 0.05f, 0, -70, -80, 90), key(2.6f, -0.1f, 0.05f, -0.2f, -5, -75, 90), key(4, -0.55f, 0, 0, 65, -90, 90)),
        /** The slab: up on one shoulder, a moment there, and through. It lands at 6. */
        SLAB(11, 18, 1, key(4.6f, 0.2f, 0.25f, 0.15f, -55, -12, 70), key(6.2f, -0.3f, 0.05f, -0.2f, 0, -65, 90), key(8, -0.95f, -0.05f, 0, 75, -95, 95)),
        SLAB_BACK(11, 18, 1, key(4.6f, -0.95f, 0.15f, 0.1f, 60, -30, -75), key(6.2f, -0.4f, 0.03f, -0.2f, 5, -66, -90), key(8, 0.15f, 0, 0, -70, -85, -90)),
        /** Over the head, until it comes down. */
        RAISE(70, 76, 1, key(5, -0.3f, 0.5f, 0.15f, 8, 18, 0)),
        SMASH(9, 17, 1, key(1.2f, -0.35f, 0.3f, -0.3f, 6, -50, 0), key(2.4f, -0.35f, -0.3f, -0.4f, 6, -100, 0)),
        /** The halberd, there and back. */
        POLE(6, 13, 1.2f, DOWN.keys),
        POLE_BACK(6, 13, 1.2f, BACK.keys),
        /** The hook goes out as a thrust does, and is drawn in. */
        HOOK(9, 14, 1, key(1, 0.05f, 0, 0.4f, 6, -76, 0), key(2.6f, -0.24f, 0.04f, -0.45f, 10, -88, 0), key(7, -0.05f, 0.05f, 0.35f, 6, -70, 0)),
        /** The hammer from behind and below, up and over. It lands at 7. */
        BAN(12, 20, 1, key(5, 0.25f, -0.35f, 0.25f, -60, -120, 180), key(7, -0.25f, -0.05f, -0.3f, 0, -85, 180), key(9, -0.45f, 0.45f, -0.05f, 20, -15, 180)),
        /** The katana: narrower than the Blade, and over sooner. */
        KATANA(5, 10, 0.9f, DOWN.keys),
        KATANA_BACK(5, 10, 0.9f, BACK.keys),
        KATANA_DOWN(6.5f, 13, 1, key(1.2f, -0.2f, 0.45f, 0.1f, 5, 10, 0), key(2.6f, -0.3f, 0.05f, -0.3f, 8, -70, 0), key(3.8f, -0.32f, -0.3f, -0.2f, 8, -110, 0)),
        /** Low across the body, the hilt in view: one waits for its glint. */
        SHEATHE(90, 96, 1, key(5, -0.3f, 0.06f, -0.2f, 65, -104, 90)),
        /** A flick, and the hand is empty for a moment. */
        PICK(3.6f, 6, 1, key(0.6f, 0.05f, 0.2f, 0.25f, -10, 5, 0), key(1.8f, -0.25f, 0.05f, -0.45f, 5, -75, 0), key(2.2f, -0.1f, -0.9f, 0, 0, -60, 0)),
        /** The open hand held out, and they come. */
        PICK_BACK(8, 12, 1, key(1, -0.2f, 0.15f, -0.35f, 15, -20, 0), key(5, -0.2f, 0.15f, -0.35f, 15, -10, 0), key(7, 0, 0, 0.2f, 0, -25, 0)),
        /** Beside the head, the point at whoever it is for. */
        AIM(194, 200, 1, key(5, 0.02f, 0.42f, 0.25f, 5, -84, 0)),
        JAVELIN(5, 11, 1, key(1.4f, -0.25f, 0.2f, -0.9f, 6, -90, 0), key(2.2f, -0.2f, -1.4f, -0.4f, 6, -80, 0)),
        VAULT(12, 18, 1, key(4, 0.02f, 0.45f, 0.3f, 5, -88, 0), key(6.4f, -0.25f, 0.1f, -0.9f, 6, -100, 0), key(7.4f, -0.2f, -1.4f, -0.4f, 6, -80, 0)),
        QUICKDRAW(9, 16, 1, key(1.5f, -0.1f, 0.05f, -0.2f, -20, -75, -90), key(2.8f, 0.3f, 0.12f, 0, -80, -80, -90)),
        /** A short straight punch, for what is worn on the fist. */
        JAB(3, 7, 1, key(0.5f, 0.05f, -0.02f, 0.2f, 4, -70, 0), key(1.6f, -0.3f, 0.08f, -0.45f, 8, -88, 0)),
        /** Raised upright in front, high, and held there: the magic is called. */
        CAST(11, 16, 1, key(2.5f, -0.28f, 0.28f, -0.05f, 8, -4, 90), key(9, -0.28f, 0.34f, -0.05f, 8, 2, 90)),
        /** Up in both hands and driven down into the floor, point first. */
        PLANT(12, 18, 1, key(3.5f, -0.35f, 0.4f, -0.2f, 5, -170, 0), key(5, -0.35f, -0.15f, -0.35f, 5, -172, 0));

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

    /** One hand's clock. */
    private static final class Hand {
        private @Nullable Swing swing;
        private @Nullable Item swung;
        private float since, speed;
        /** Where the weapon was when the swing began; null is at rest. */
        private @Nullable Key from;
        private @Nullable Swing next;
        private float nextSpeed;
        private int nextTick;

        void reset() {
            swing = next = null;
            swung = null;
            from = null;
        }
    }

    static final ModelResourceLocation SHIFT = ModelResourceLocation.standalone(KcIds.id("item/shift"));

    /** The other hand's model of a twin weapon of the kit. */
    static ModelResourceLocation off(String id) {
        return ModelResourceLocation.standalone(KcIds.id("item/" + id + "_off"));
    }

    private static final Hand MAIN = new Hand(), OTHER = new Hand();
    /** Where a weapon carries the player, and for how many ticks more. */
    private static Vec3 glide = Vec3.ZERO;
    private static int glideLeft;

    /** A swing the server has just made with the weapon in the main hand. */
    public static void start(Swing which) {
        start(MAIN, which, 1);
    }

    private static void start(Hand hand, Swing which, float speed) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        // It begins with the next frame, so that no part of it is missed.
        hand.next = which;
        hand.nextSpeed = speed;
        hand.nextTick = player.tickCount;
    }

    static void reset() {
        MAIN.reset();
        OTHER.reset();
        glideLeft = 0;
    }

    /** A weapon with a chain says what the hands do and where it carries the player. */
    static void onMove(MeleePayload payload) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        float speed = payload.speed();
        Move move = payload.move();
        Swing swing = swing(move);
        if (swing != null) {
            switch (move) {
                case CUT_LEFT, JAB_LEFT, DAGGER_LEFT -> start(OTHER, swing, speed);
                case CUT_BOTH, DAGGER_BOTH, PUNCH_BOTH, DANCE -> both(swing, speed);
                default -> start(MAIN, swing, speed);
            }
        }
        switch (move) {
            case SLAB_DOWN -> ImpactFx.kick(1.5f, 2);
            case QUICKDRAW -> ImpactFx.kick(1.2f, 2);
            case LANDED -> ImpactFx.kick(3.5f, 4);
            default -> {}
        }
        if (payload.glide() > 0) {
            glide = payload.push();
            glideLeft = payload.glide();
            glide(player);
        } else {
            player.setDeltaMovement(player.getDeltaMovement().add(payload.push()));
        }
    }

    /** What the hand does for a move of the body. */
    private static @Nullable Swing swing(Move move) {
        return switch (move) {
            case THRUST, STAB, LUNGE -> Swing.THRUST;
            case LONG_THRUST, DEEP_STAB, LONG_LUNGE -> Swing.LONG_THRUST;
            case SKEWER -> Swing.SKEWER;
            case CUT_RIGHT, CUT_LEFT, DAGGER_RIGHT, DAGGER_LEFT -> Swing.CUT;
            case CUT_BOTH, DAGGER_BOTH, PUNCH_BOTH -> Swing.CROSS;
            case DANCE -> Swing.DANCE;
            case SLAB_RIGHT -> Swing.SLAB;
            case SLAB_LEFT -> Swing.SLAB_BACK;
            case SLAB_RAISE, LEAP -> Swing.RAISE;
            case PLUNGE, SLAB_DOWN -> Swing.SMASH;
            case POLE_RIGHT, FLAIL_RIGHT -> Swing.POLE;
            case POLE_LEFT, FLAIL_LEFT -> Swing.POLE_BACK;
            case POLE_ROUND, FLAIL_ROUND -> Swing.ROUND;
            case HOOK -> Swing.HOOK;
            case BAN -> Swing.BAN;
            case DRAW_RIGHT, SWORD_RIGHT, SLASH_RIGHT, LASH_RIGHT, LASH_BOTH -> Swing.KATANA;
            case DRAW_LEFT, SWORD_LEFT, SLASH_LEFT, LASH_LEFT -> Swing.KATANA_BACK;
            case DRAW_DOWN, SWORD_DOWN, SLASH_DOWN, LASH_DOWN -> Swing.KATANA_DOWN;
            case SHEATHE -> Swing.SHEATHE;
            case QUICKDRAW -> Swing.QUICKDRAW;
            case PICK -> Swing.PICK;
            case PICK_BACK -> Swing.PICK_BACK;
            case AIM -> Swing.AIM;
            case JAVELIN -> Swing.JAVELIN;
            case VAULT -> Swing.VAULT;
            case JAB_RIGHT, JAB_LEFT -> Swing.JAB;
            case CAST -> Swing.CAST;
            case PLANT -> Swing.PLANT;
            case WHIRL -> Swing.ROUND;
            case LANDED -> null;
        };
    }

    private static void both(Swing swing, float speed) {
        start(MAIN, swing, speed);
        start(OTHER, swing, speed);
    }

    private static void glide(LocalPlayer player) {
        // The last tick lets go, so that nobody slides on.
        double part = --glideLeft > 0 ? 1 : 0.3;
        player.setDeltaMovement(glide.x * part, player.getDeltaMovement().y, glide.z * part);
    }

    /** In a fight the server says which hit it is; outside of one, and for Reply All, vanilla's swing tells. */
    static void postTick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        if (glideLeft > 0) glide(player);
        if (!player.swinging || player.swingTime != 0) return;
        ItemStack held = player.getMainHandItem();
        if (held.is(ReplyModule.REPLY_ALL.get())) start(ActionInputClient.secondaryLast() ? Swing.ROUND : Swing.SWEEP);
        else if (CombatZones.isCombatZone(player)) return;
        else if (held.is(KitRegistry.BLADE.get())) start(Swing.DOWN);
        else if (held.getItem() instanceof MeleeItem weapon) {
            Swing first = swing(weapon.chain.hits().getFirst().move);
            if (first != null) start(first);
        }
        else if (held.is(ThrownModule.CHERRY_PICKS.get())) start(Swing.PICK);
        else if (held.is(ThrownModule.THROW_EXCEPTION.get())) start(Swing.THRUST);
    }

    static void register(RegisterClientExtensionsEvent event) {
        List<Item> weapons = new ArrayList<>(List.of(KitRegistry.BLADE.get(), ReplyModule.REPLY_ALL.get()));
        MeleeModule.ALL.forEach(item -> weapons.add(item.get()));
        weapons.add(ThrownModule.CHERRY_PICKS.get());
        weapons.add(ThrownModule.THROW_EXCEPTION.get());
        event.registerItem(new IClientItemExtensions() {
            @Override
            public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                                   float partialTick, float equipProcess, float swingProcess) {
                transform(pose, player, arm, arm == player.getMainArm() ? MAIN : null, stack, player.tickCount + partialTick, equipProcess);
                return true;
            }
        }, weapons.toArray(Item[]::new));
    }

    /** Whether somebody holds a pair with the other hand free. With something in it, the second one isn't shown. */
    static boolean second(LivingEntity holder) {
        return holder.getOffhandItem().isEmpty() && hasOther(holder.getMainHandItem());
    }

    /** A sword with another sword ({@link #other}), or a weapon worn on both fists ({@code MeleeWeapon.pair}). */
    private static boolean hasOther(ItemStack stack) {
        var weapon = kit(stack);
        return other(stack) != null || weapon != null && weapon.pair();
    }

    private static @Nullable com.killclaude.combat.melee.kit.MeleeWeapon kit(ItemStack stack) {
        return stack.getItem() instanceof MeleeItem item ? com.killclaude.combat.melee.kit.MeleeWeapons.get(item.id().getPath()) : null;
    }

    /** The other one of a pair where it has a model of its own, or null: alone, or both alike. */
    private static @Nullable ModelResourceLocation other(ItemStack stack) {
        if (stack.is(MeleeModule.TAB_AND_SHIFT.get())) return SHIFT;
        var weapon = kit(stack);
        return weapon != null && weapon.twin() ? off(weapon.id()) : null;
    }

    /** The second sword in your own hand. */
    static void onHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.getHand() != InteractionHand.MAIN_HAND || player == null || !second(player) || !hasOther(event.getItemStack())) return;
        HumanoidArm arm = player.getMainArm().getOpposite();
        boolean left = arm == HumanoidArm.LEFT;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        transform(pose, player, arm, OTHER, event.getItemStack(), player.tickCount + event.getPartialTick(), event.getEquipProgress());
        drawSecond(event.getItemStack(), left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, left, pose, event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();
    }

    /** Where the weapon in your main hand is now, for what is drawn on it. */
    static void mainHand(PoseStack pose, LocalPlayer player, ItemStack stack, float partial, float equip) {
        transform(pose, player, player.getMainArm(), MAIN, stack, player.tickCount + partial, equip);
    }

    /** The second of a pair. The item's own model is the first. */
    static void drawSecond(ItemStack stack, ItemDisplayContext where, boolean left, PoseStack pose, MultiBufferSource buffers, int light) {
        Minecraft mc = Minecraft.getInstance();
        ModelResourceLocation own = other(stack);
        var model = own != null ? mc.getModelManager().getModel(own) : mc.getItemRenderer().getModel(stack, mc.level, null, 0);
        mc.getItemRenderer().render(stack, where, left, pose, buffers, light, OverlayTexture.NO_OVERLAY, model);
    }

    private static void transform(PoseStack pose, LocalPlayer player, HumanoidArm arm, @Nullable Hand hand, ItemStack stack, float now, float equip) {
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        // Vanilla's place for a held item, with its dip when it is drawn.
        pose.translate(side * 0.56f, -0.52f + equip * -0.6f, -0.72f);
        if (hand == null) return;

        Key rest = rest(stack);
        if (hand.next != null) {
            if (player.tickCount - hand.nextTick <= 3) {
                hand.from = moment(hand, rest, stack, now);
                hand.swing = hand.next;
                hand.swung = stack.getItem();
                hand.speed = hand.nextSpeed;
                hand.since = now;
            }
            hand.next = null;
        }
        Key at = moment(hand, rest, stack, now);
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

    private static @Nullable Key moment(Hand hand, Key rest, ItemStack stack, float now) {
        Swing swing = hand.swing;
        float t = (now - hand.since) * hand.speed;
        if (swing == null || !stack.is(hand.swung) || t < 0 || t >= swing.end) return null;
        Key last = swing.keys[swing.keys.length - 1];
        if (t >= swing.hold) {
            float back = (t - swing.hold) / (swing.end - swing.hold);
            return last.toward(rest, back * back * (3 - 2 * back));
        }
        Key before = hand.from == null ? rest : hand.from;
        for (Key key : swing.keys) {
            if (t < key.at) return before.toward(key, (t - before.at) / (key.at - before.at));
            before = key;
        }
        return last;
    }
}
