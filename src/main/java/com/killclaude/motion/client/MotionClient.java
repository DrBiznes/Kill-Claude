package com.killclaude.motion.client;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.motion.Motions;
import com.killclaude.motion.client.emf.EmfBody;
import com.killclaude.motion.client.emf.EmfSitters;
import com.killclaude.motion.client.emf.EtfSkins;
import com.killclaude.net.KcNetwork;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.net.MotionPayload;
import com.killclaude.net.PushingPayload;
import com.killclaude.rooms.zip.ZipTrolleyEntity;
import com.killclaude.world.tube.TubeRideEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zigythebird.playeranim.animation.PlayerAnimManager;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.animation.layered.modifier.MirrorIfLeftHandModifier;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.RawAnimation;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.AdjustmentModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.SpeedModifier;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.enums.PlayState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The player's body (docs/MOTION.md), in three layers, each over the one before: the steps ({@link Footwork}), what lasts
 * as long as something is so (a ride through a tube), and single moves the server names.
 */
public final class MotionClient {
    private MotionClient() {}

    private static final ResourceLocation STEPS = KcIds.id("steps"), STATE = KcIds.id("state"), MOVE = KcIds.id("move");
    /** Ticks from one pose into the next. A blow must not lose its first moment to it. */
    private static final int INTO_MOVE = 2, INTO_STATE = 5, OUT = 4;

    public static void init(IEventBus modBus) {
        PlayerPacks.init(modBus);
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(STEPS, 500, Footwork::new);
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(STATE, 1000, StateLayer::new);
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(MOVE, 1500, player -> new PlayerAnimationController(player, (controller, data, setter) -> PlayState.STOP));
        KcNetwork.onMotion = MotionClient::receive;
        KcNetwork.onPushing = payload -> Minecraft.getInstance().execute(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (payload.on() && mc.level != null) PUSHING.put(payload.player(), mc.level.getGameTime());
            else PUSHING.remove(payload.player());
        });
        EmfBody.register();
        EmfSitters.register();
        EtfSkins.register(modBus);
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Pre event) -> {
            if (!(event.getEntity() instanceof AbstractClientPlayer player)) return;
            TubePose.face(player, event.getPartialTick());
            // On a zipline the body faces down the cable, wherever they look.
            if (player.getVehicle() instanceof ZipTrolleyEntity zip) player.yBodyRot = player.yBodyRotO = zip.getYRot();
        });
    }

    /** Who pushes a loose body, by entity id, and when the server last said so (physics.PlayerPush). */
    private static final java.util.Map<Integer, Long> PUSHING = new java.util.HashMap<>();

    /**
     * Leant into a crate, both hands on it. Not with a gun up or while using something: those arms are busy, and the crate goes on
     * all the same. A blow plays over it, as over any state.
     */
    private static boolean pushes(AbstractClientPlayer player) {
        Long heard = PUSHING.get(player.getId());
        if (heard == null) return false;
        if (Math.abs(player.level().getGameTime() - heard) > PushingPayload.EVERY * 2 + 5) {
            PUSHING.remove(player.getId());
            return false;
        }
        return !player.isUsingItem() && !player.isSwimming() && !player.isFallFlying() && !GunKit.isGun(player.getMainHandItem());
    }

    private static void receive(MotionPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(payload.player()) instanceof AbstractClientPlayer player) play(player, payload.motion(), payload.ticks());
    }

    /** Told of every move the server names, the empty one too: magic draws your own view from them (combat/spell/client/style). */
    public static Heard heard = (player, motion, ticks) -> {};

    public interface Heard {
        void heard(AbstractClientPlayer player, String motion, int ticks);
    }

    public static void play(AbstractClientPlayer player, String motion, int ticks) {
        heard.heard(player, motion, ticks);
        if (!(PlayerAnimationAccess.getPlayerAnimationLayer(player, MOVE) instanceof PlayerAnimationController layer)) return;
        layer.removeModifierIf(modifier -> modifier instanceof SpeedModifier || modifier instanceof MirrorIfLeftHandModifier);
        // A cast is drawn right-handed; whoever casts with the left gets it the other way round.
        if (motion.startsWith("magic_")) layer.addModifierLast(new MirrorIfLeftHandModifier());
        if (motion.isEmpty()) {
            rest(layer);
            return;
        }
        Animation animation = PlayerAnimResources.getAnimation(KcIds.id(motion));
        if (animation == null) {
            KillClaude.LOGGER.warn("No player animation {}", motion);
            return;
        }
        if (ticks > 0) layer.addModifierLast(new SpeedModifier(animation.length() / ticks));
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(INTO_MOVE, EasingType.EASE_OUT_SINE), animation, true);
    }

    /** Back into what is below. "rest" moves nothing: only while something plays does the library fade. */
    private static void rest(PlayerAnimationController layer) {
        Animation rest = PlayerAnimResources.getAnimation(KcIds.id("rest"));
        if (layer.isActive() && rest != null) layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(OUT, EasingType.EASE_IN_OUT_SINE), rest, true);
    }

    /** The library turns what vanilla draws in the hands. For what we draw there ourselves, this does, once the pose stands in the hand as vanilla puts it. */
    public static void tipItem(AbstractClientPlayer player, HumanoidArm arm, PoseStack pose) {
        PlayerAnimManager all = PlayerAnimationAccess.getPlayerAnimManager(player);
        if (!all.isActive()) return;
        PlayerAnimBone bone = all.get3DTransform(new PlayerAnimBone(arm == HumanoidArm.LEFT ? "left_item" : "right_item"));
        // The move to keep the grip in the hand, as the library's own: before the turn.
        pose.translate(-bone.getPosX() / 16, -bone.getPosZ() / 16, bone.getPosY() / 16);
        pose.mulPose(Axis.ZP.rotation(-bone.getRotY()));
        pose.mulPose(Axis.YP.rotation(bone.getRotZ()));
        pose.mulPose(Axis.XP.rotation(-bone.getRotX()));
    }

    /** For pictures: one moment of a move, on a player who doesn't tick. */
    public static void hold(AbstractClientPlayer player, Animation animation, float at) {
        if (PlayerAnimationAccess.getPlayerAnimationLayer(player, MOVE) instanceof PlayerAnimationController layer) layer.triggerAnimation(RawAnimation.begin().thenPlayAndHold(animation), at);
    }

    /** What is so right now, and lasts. */
    private static final class StateLayer extends PlayerAnimationController {
        private String playing = "";

        StateLayer(AbstractClientPlayer player) {
            super(player, (controller, data, setter) -> PlayState.STOP);
            addModifierLast(new AdjustmentModifier(bone -> bone.equals("body") ? TubePose.body(player, getAnimationData()) : java.util.Optional.empty()));
        }

        @Override
        public void tick(com.zigythebird.playeranimcore.animation.AnimationData data) {
            String now = player.getVehicle() instanceof TubeRideEntity ? Motions.TUBE : player.getVehicle() instanceof ZipTrolleyEntity ? Motions.ZIP : player.getVehicle() instanceof com.killclaude.world.plane.PaperPlaneEntity ? Motions.PLANE
                    : player.getVehicle() == null && pushes(player) ? Motions.PUSH : "";
            if (!now.equals(playing)) {
                playing = now;
                Animation animation = now.isEmpty() ? null : PlayerAnimResources.getAnimation(KcIds.id(now));
                if (animation == null) rest(this);
                else replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(INTO_STATE, EasingType.EASE_IN_OUT_SINE), animation, true);
            }
            super.tick(data);
        }
    }
}
