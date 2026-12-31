package com.killclaude.camera.client;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.net.FilmPayload;
import com.killclaude.net.KcNetwork;
import com.killclaude.world.hub.gate.client.GateClient;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.leawind.perspectiveapi.api.PerspectiveAPI;
import io.github.leawind.perspectiveapi.api.PerspectiveBehavior.BaseType;
import io.github.leawind.perspectiveapi.api.PerspectiveInfo;
import io.github.leawind.perspectiveapi.api.PerspectiveSwitcher;
import java.util.Set;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

/** Wires our camera into Perspective API, and is what the rest of the client asks and tells about it (docs/CAMERA.md). */
public final class CameraClient {
    private CameraClient() {}

    /** The only key of ours that works in a run (docs/COMBAT_AND_ITEMS.md §2). */
    public static final KeyMapping VIEW = new KeyMapping("key.killclaude.shoulder", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_V, "key.categories.killclaude");

    private static final ResourceLocation BARS = KcIds.id("film_bars");
    /** What a film leaves on the screen. */
    private static final Set<ResourceLocation> KEPT = Set.of(VanillaGuiLayers.CHAT, VanillaGuiLayers.TITLE, BARS, GateClient.VEIL);
    /** Between Minecraft's view and ours. */
    private static final double SWITCH_MILLIS = 260;
    /** Closer to their eyes than this, the camera would see the inside of the player's head. */
    private static final double HEAD = 1.3;
    /** A sensitivity that comes to nothing in the game's own formula. */
    private static final double NO_TURN = -1 / 3.0;

    /** Blocks nearer or farther for one notch of the wheel while V is held. */
    private static final double NOTCH = 0.2;

    private static boolean ready, chosen;
    /** False for a robot, whose key presses should not become what the next person finds. */
    private static boolean keeps = true, robotBehind;
    /** V: it is down, a press waits for its release, and the wheel was turned meanwhile. */
    private static boolean wasDown, pressed, wheeled;

    public static void init(IEventBus modBus, ModContainer container) {
        CameraOptions.register(container);
        PerspectiveAPI.runWhenReady(KillClaude.MODID, CameraClient::register);
        KcNetwork.onFilm = CameraClient::accept;
        com.killclaude.client.hud.Titles.hold = CameraClient::crossing;
        KcNetwork.onSideView = payload -> Minecraft.getInstance().execute(() -> SideView.INSTANCE.zones(payload.zones()));
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(VIEW));
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerBelow(VanillaGuiLayers.TITLE, BARS, (g, delta) -> {
            Projector.bars(g);
            Crossing.veil(g);
        }));

        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.HIGHEST, (ClientTickEvent.Pre event) -> keys(Minecraft.getInstance()));
        bus.addListener((ClientTickEvent.Post event) -> tick(Minecraft.getInstance()));
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            Projector.stop();
            Crossing.reset();
            BossCard.reset();
            Shake.reset();
            Feel.INSTANCE.reset();
            ShipRoll.INSTANCE.reset();
            ShoulderAim.release();
            SideView.INSTANCE.reset();
        });
        bus.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> ShoulderView.INSTANCE.set(keeps ? CameraOptions.behind() : robotBehind));
        bus.addListener((ClientPlayerNetworkEvent.Clone event) -> {
            SideView.INSTANCE.reset();
            ShoulderAim.release();
        });
        bus.addListener(EventPriority.LOW, (MovementInputUpdateEvent event) -> {
            if (event.getEntity() != Minecraft.getInstance().player) return;
            if (side()) SideView.INSTANCE.steer(event.getInput(), event.getEntity().getYRot());
            else if (ShoulderAim.held()) ShoulderAim.steer(event.getInput(), event.getEntity().getYRot());
        });
        bus.addListener(EventPriority.HIGH, (InputEvent.MouseScrollingEvent event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen != null || !VIEW.isDown() || !shoulder() || event.getScrollDeltaY() == 0) return;
            CameraOptions.farther(-Math.signum(event.getScrollDeltaY()) * NOTCH);
            wheeled = true;
            event.setCanceled(true);
        });
        bus.addListener((PlayLevelSoundEvent.AtPosition event) -> Shake.onSound(event));
        bus.addListener((PlayLevelSoundEvent.AtEntity event) -> Shake.onSound(event));
        bus.addListener(CameraScreen::onOptions);
        bus.addListener(EventPriority.LOWEST, ShoulderAim::onLayerPre);
        bus.addListener(EventPriority.HIGHEST, ShoulderAim::onLayerPost);
        bus.addListener(ShoulderAim::onGuiPost);
        filming(bus);
        bus.addListener(EventPriority.LOWEST, Crossing::before);
        bus.addListener(EventPriority.HIGHEST, Crossing::after);
        bus.addListener((RenderPlayerEvent.Pre event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (event.getEntity() == mc.player && mc.screen == null && (Projector.playing() != null || ShoulderView.INSTANCE.on())
                    && mc.gameRenderer.getMainCamera().getPosition().distanceTo(mc.player.getEyePosition(event.getPartialTick())) < HEAD) event.setCanceled(true);
        });
    }

    /** The screen and the controls while a film runs. */
    private static void filming(IEventBus bus) {
        bus.addListener((RenderHandEvent event) -> {
            if (Projector.playing() != null) event.setCanceled(true);
        });
        bus.addListener((RenderNameTagEvent event) -> {
            if (Projector.playing() != null) event.setCanRender(TriState.FALSE);
        });
        bus.addListener(EventPriority.HIGH, (RenderGuiLayerEvent.Pre event) -> {
            if (Projector.playing() != null && (!KEPT.contains(event.getName()) || event.getName().equals(VanillaGuiLayers.TITLE) && plays(BossFilm.class))) event.setCanceled(true);
            // A title over the light could not be read. Its time starts when the light opens.
            else if (event.getName().equals(VanillaGuiLayers.TITLE) && Crossing.covered()) event.setCanceled(true);
        });
        bus.addListener(EventPriority.LOWEST, (MovementInputUpdateEvent event) -> {
            if (!Projector.locked() || event.getEntity() != Minecraft.getInstance().player) return;
            Input input = event.getInput();
            input.forwardImpulse = input.leftImpulse = 0;
            input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        });
        bus.addListener(EventPriority.LOWEST, (CalculatePlayerTurnEvent event) -> {
            // From the side the mouse moves the pointer, and the look follows that (SideAim).
            if (Projector.locked() || side() && SideView.INSTANCE.zone() != null) event.setMouseSensitivity(NO_TURN);
        });
        bus.addListener(EventPriority.HIGHEST, (InputEvent.InteractionKeyMappingTriggered event) -> {
            if (!Projector.locked()) return;
            event.setSwingHand(false);
            event.setCanceled(true);
        });
    }

    private static void register() {
        var registry = PerspectiveAPI.getRegistry();
        registry.register(PerspectiveInfo.builder(VanillaView.ID, Component.translatable("killclaude.camera.view.vanilla")).baseType(BaseType.FIRST_PERSON).switchable(false).build(), VanillaView.INSTANCE);
        registry.register(PerspectiveInfo.builder(ShoulderView.ID, Component.translatable("key.killclaude.shoulder")).baseType(BaseType.THIRD_PERSON_BACK).switchable(false).build(), ShoulderView.INSTANCE);
        registry.register(PerspectiveInfo.builder(Projector.ID, Component.translatable("killclaude.camera.view.film")).baseType(BaseType.THIRD_PERSON_BACK).switchable(false).build(), Projector.INSTANCE);
        PerspectiveAPI.getOverrideChain().register(20_000, () -> Projector.playing() == null ? null : Projector.ID);
        registry.register(PerspectiveInfo.builder(SideView.ID, Component.translatable("killclaude.camera.view.side")).baseType(BaseType.THIRD_PERSON_BACK).switchable(false).build(), SideView.INSTANCE);
        PerspectiveAPI.getOverrideChain().register(15_000, () -> SideView.INSTANCE.wanted() ? SideView.ID : null);
        PerspectiveAPI.getOverrideChain().register(10_000, () -> ShoulderView.INSTANCE.wanted() ? ShoulderView.ID : null);
        PerspectiveAPI.getModifierChain().register(ShipRoll.ID, 900, ShipRoll.INSTANCE);
        PerspectiveAPI.getModifierChain().register(Feel.ID, 1000, Feel.INSTANCE);
        PerspectiveAPI.getModifierChain().register(Shake.ID, 2000, Shake.INSTANCE);
        ready = true;
    }

    /** Perspective API reads what it had last time after the game has started, so ours is put in place after that. */
    private static void choose() {
        chosen = true;
        PerspectiveAPI.setEnabled(true);
        PerspectiveAPI.getTransition().setDurationMs(SWITCH_MILLIS);
        for (PerspectiveSwitcher switcher : PerspectiveAPI.getSwitcherManager().getAvailableSwitchers()) {
            if (!switcher.id().equals(OwnSwitcher.ID)) continue;
            PerspectiveAPI.getSwitcherManager().setSelectedSwitcher(switcher);
            return;
        }
        KillClaude.LOGGER.error("Perspective API did not find our switcher: F5 is not Minecraft's own");
    }

    private static void keys(Minecraft mc) {
        if (ready && !chosen) choose();
        ShoulderAim.reset();
        if (mc.player == null) return;
        // V changes the view when it is let go, unless the wheel was turned while it was down: that is how far off the camera stands.
        boolean down = VIEW.isDown();
        while (VIEW.consumeClick()) {
            if (down) pressed = true;
            else change();
        }
        if (wasDown && !down) {
            if (wheeled && keeps) CameraOptions.save();
            else if (pressed) change();
            pressed = wheeled = false;
        }
        wasDown = down;
        // Out of ours into whatever F5 was on, with one press.
        if (ShoulderView.INSTANCE.on() && mc.options.keyTogglePerspective.consumeClick()) view(false);
        // Whatever this tick does goes by where the player looks.
        if (!ShoulderView.INSTANCE.wanted() || SideView.INSTANCE.wanted()) ShoulderAim.release();
        else if (!mc.isPaused()) ShoulderView.INSTANCE.aim(mc.player);
        if (side() && !mc.isPaused() && Projector.playing() == null) SideView.INSTANCE.aim(mc.player, 1);
        if (!Projector.locked()) return;
        while (mc.options.keyJump.consumeClick()) Projector.skip();
        if (!Projector.locked()) return;
        mc.options.keyAttack.setDown(false);
        mc.options.keyUse.setDown(false);
    }

    private static void tick(Minecraft mc) {
        Crossing.tick(mc);
        if (mc.level == null || mc.player == null) return;
        Projector.tick(mc);
        BossCard.tick(mc);
        if (mc.isPaused()) return;
        ShoulderView.INSTANCE.tick(mc.player);
        SideView.INSTANCE.tick(mc.player);
        Feel.INSTANCE.tick(mc.player);
    }

    private static void change() {
        if (Projector.playing() == null) view(!ShoulderView.INSTANCE.on());
    }

    // ---- What others ask and say ----------------------------------------------------------------

    /** From behind, over the shoulder, or through the player's own eyes. It is what they find next time too. */
    public static void view(boolean behind) {
        ShoulderView.INSTANCE.set(behind);
        if (!keeps || CameraOptions.behind() == behind) return;
        CameraOptions.BEHIND.set(behind);
        CameraOptions.save();
    }

    /** Something that must be seen from behind for as long as it lasts, whatever the player chose: a Dragon Subagent's fireball. */
    public static void forceBehind(boolean force) {
        ShoulderView.INSTANCE.force(force);
    }

    /** Whether the game is played from behind, whatever has the camera just now. */
    public static boolean behind() {
        return ShoulderView.INSTANCE.on();
    }

    /** From behind, the camera is over the left shoulder and not the right one. */
    public static boolean leftShoulder() {
        return CameraOptions.left();
    }

    /** A robot plays: in the view its script was written for until it presses V, and nothing it changes is kept. */
    public static void robot(boolean behind) {
        keeps = false;
        robotBehind = behind;
        ShoulderView.INSTANCE.set(behind);
    }

    /** The server has turned the player to look somewhere. Seen from behind, the crosshair goes onto that. */
    public static void told() {
        ShoulderAim.told();
    }

    /**
     * Something that isn't aimed at the plain way. The Hookshot takes the anchor nearest the crosshair, not only one right under it. A chest's
     * items and the map of the mail tubes float where nothing stops a shot. Seen from behind, the player's look is what everything aims and clicks
     * by, so whoever is like that says here where the look should go.
     */
    @FunctionalInterface
    public interface Pull {
        /**
         * @param camera   where the camera is, and {@code way} the way it looks
         * @param on       the block the middle of the picture is on, if any
         * @param somebody whether it is on somebody
         * @param far      how far from the camera that is
         * @return where the player should look instead, or null. Of several the one nearest the middle of the picture counts
         */
        @org.jetbrains.annotations.Nullable Vec3 at(LocalPlayer player, Vec3 camera, Vec3 way, @org.jetbrains.annotations.Nullable net.minecraft.core.BlockPos on, boolean somebody, double far);
    }

    /** Where the camera's line goes into a box that floats in the world, a little inside it, or null if something is before it. */
    public static @org.jetbrains.annotations.Nullable Vec3 into(net.minecraft.world.phys.AABB box, Vec3 camera, Vec3 way, double far) {
        Vec3 in = box.contains(camera) ? camera : box.clip(camera, camera.add(way.scale(far))).orElse(null);
        return in == null ? null : in.lerp(box.getCenter(), 0.25);
    }

    /**
     * Physics bodies the crosshair's line goes through: what Tool Use holds floats between the player and what they aim at, and with the line
     * ending on it nothing behind it could be thrown at.
     */
    public static void through(java.util.function.Predicate<java.util.UUID> body) {
        ShoulderAim.THROUGH.add(body);
    }

    public static void pull(Pull pull) {
        ShoulderAim.PULLS.add(pull);
    }

    /**
     * Blocks that take a click. Seen from the side a shot at nothing flies along the picture, and a solid block behind the pointer is only
     * looked at for real, so that the click lands on it, if somebody here says it is one of these. Levers and buttons need no saying.
     */
    public static void clicked(java.util.function.BiPredicate<net.minecraft.world.level.Level, net.minecraft.core.BlockPos> block) {
        SideAim.CLICKED.add(block);
    }

    /** Seen from the side: what the pointer is on, in the world. Null in any other view. */
    public static @org.jetbrains.annotations.Nullable Vec3 pointer() {
        return side() ? SideAim.on() : null;
    }

    /** For the robots, which have no mouse: as if it had been moved this far, in the window's pixels. */
    public static void mouse(double dx, double dy) {
        if (side() && SideAim.placed()) SideAim.moved(Minecraft.getInstance(), dx, dy);
    }

    /** For the robots: the pointer of the view from the side onto this place of the world. False if it isn't in the picture, or in another view. */
    public static boolean point(Vec3 world) {
        return side() && SideAim.point(world);
    }

    /** Which way the picture looks: not always quite where the player does ({@link ShoulderAim}). */
    static float lookYaw(LocalPlayer player, float partialTick) {
        return ShoulderAim.held() ? ShoulderAim.yaw() : player.getViewYRot(partialTick);
    }

    /** How far off what the crosshair is on is, from the eyes, in the view over the shoulder or from the side. */
    public static double aim() {
        return ShoulderAim.distance();
    }

    /** Whether the view over the shoulder is what you see. */
    public static boolean shoulder() {
        return PerspectiveAPI.isCurrent(ShoulderView.ID);
    }

    /** Whether a place is seen from the side just now (§3b). */
    public static boolean side() {
        return PerspectiveAPI.isCurrent(SideView.ID);
    }

    /** What F5 is on. Not the game's own option, which one of our views may have changed. */
    public static CameraType vanilla() {
        return VanillaView.INSTANCE.type();
    }

    public static void vanilla(CameraType type) {
        VanillaView.INSTANCE.set(type);
    }

    public static void play(Film film) {
        Projector.play(film);
    }

    /** Whether any film is on. */
    public static boolean filming() {
        return Projector.playing() != null;
    }

    /** Whether a film of this kind is on. */
    public static boolean plays(Class<? extends Film> kind) {
        return kind.isInstance(Projector.playing());
    }

    /** For the robots: what stands in the corner about skipping, or null without a film. */
    public static @org.jetbrains.annotations.Nullable String skipHint() {
        return Projector.playing() == null ? null : Projector.playing().hint(Minecraft.getInstance()).getString();
    }

    /** Whether the light between two layers is over the screen. What is written on it then should wait (docs/CAMERA.md §4d). */
    public static boolean crossing() {
        return Crossing.covered();
    }

    /** @param strength 0 to 1 */
    public static void shake(double strength) {
        Shake.add(strength);
    }

    private static void accept(FilmPayload payload) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || payload.kind() < 0 || payload.kind() >= FilmPayload.Kind.values().length) return;
        Vec3 look = Vec3.directionFromRotation(new Vec2(0, player.getYRot())), eye = player.getEyePosition();
        switch (FilmPayload.Kind.values()[payload.kind()]) {
            case BOSS -> {
                if (CameraOptions.bosses() && !player.isSpectator()) {
                    play(new BossFilm(payload.entity()));
                    // After play, which ends any film before it: the fight's song waits for the cut to the boss (docs/SOUND.md §3c).
                    com.killclaude.sound.client.GameMusic.entrance(com.killclaude.sound.client.GameMusic.Entrance.PLACE);
                }
                else BossFilm.without(payload.entity());
            }
            case SHAKE -> shake(payload.amount() / 100.0);
            case SHOULDER -> view(!ShoulderView.INSTANCE.on());
            case DISTANCE -> {
                CameraOptions.farther(payload.amount() / 10.0);
                if (keeps) CameraOptions.save();
            }
            case ENTRANCE -> play(new EntranceFilm(eye.add(look.scale(-9)).add(0, 0.3, 0), 5, player.getYRot(), 35));
            case GATE -> play(new GateFilm(eye.add(look.scale(22)).add(0, 3, 0), look.scale(-1), () -> false));
            case ARRIVAL -> play(new ArrivalFilm());
            case ROLL -> ShipRoll.INSTANCE.start(payload.amount(), payload.entity());
            case VOTES -> {
                if (Projector.playing() instanceof BossFilm film) film.votes(payload.entity(), payload.amount() / 100, payload.amount() % 100);
            }
            case LEAVE -> Crossing.leave(Minecraft.getInstance(), payload.entity(), payload.amount() / 1000, payload.amount() % 1000);
            case LAND -> Crossing.land(Minecraft.getInstance(), payload.entity(), payload.amount());
            case SKIP -> {
                if (Projector.playing() instanceof BossFilm film && film.shows(payload.entity())) Projector.cut();
            }
        }
    }
}
