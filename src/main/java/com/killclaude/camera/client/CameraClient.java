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

    private static boolean ready, chosen;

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
            ShoulderView.INSTANCE.set(false);
            SideView.INSTANCE.reset();
        });
        bus.addListener((ClientPlayerNetworkEvent.Clone event) -> SideView.INSTANCE.reset());
        bus.addListener(EventPriority.LOW, (MovementInputUpdateEvent event) -> {
            if (event.getEntity() == Minecraft.getInstance().player && side()) SideView.INSTANCE.steer(event.getInput(), event.getEntity().getYRot());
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
            if (Projector.locked()) event.setMouseSensitivity(NO_TURN);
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
        while (VIEW.consumeClick()) if (Projector.playing() == null) ShoulderView.INSTANCE.set(!ShoulderView.INSTANCE.on());
        // Out of ours into whatever F5 was on, with one press.
        if (ShoulderView.INSTANCE.on() && mc.options.keyTogglePerspective.consumeClick()) ShoulderView.INSTANCE.set(false);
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

    // ---- What others ask and say ----------------------------------------------------------------

    /** How far off what the crosshair of the view over the shoulder sits on is, from the eyes. */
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
            case SHOULDER -> ShoulderView.INSTANCE.set(!ShoulderView.INSTANCE.on());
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
