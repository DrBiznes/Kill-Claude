package com.killclaude.world.hub.study.client;

import com.killclaude.ai.model.Paid;
import com.killclaude.ai.model.Money;
import com.killclaude.ai.model.Setup;
import com.killclaude.client.hud.KeyCaps;
import com.killclaude.client.hud.Ui;
import com.killclaude.client.menu.ClaudeScreen;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.StudyPayload;
import com.killclaude.net.StudyPayload.Bell;
import com.killclaude.net.StudyPayload.KeyState;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubStudy;
import com.killclaude.rooms.content.hub.HubStudy.Control;
import com.killclaude.world.hub.study.Study;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/**
 * Everything that floats in Claude's study (docs/HUB.md §10): over the table his star with the graphs below it, and over each console what
 * it is set to. Drawn from what the server sent, so a friend sees the host's numbers and never their own.
 */
public final class StudyClient {
    private StudyClient() {}

    private enum Page { DAYS, RUNS, WORDS }

    private static final double SEEN_FROM = 22, HALF = 2.05;
    private static final int GOOD = Ui.HEALTH, BAR = Ui.CLAY;

    private static @Nullable StudyPayload now;
    private static Page page = Page.DAYS;
    /** When the page was turned: the bars grow from the ground. */
    private static long turned;

    public static void init() {
        KcNetwork.onStudy = payload -> {
            if (now == null) turned = Util.getMillis();
            now = payload;
        };
        KcNetwork.onStudyOffer = offer -> Minecraft.getInstance().setScreen(new StudyOfferScreen());
        Study.onUseHere = StudyClient::used;
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> now = null);
        // Before the weapons, which would swing or shoot instead.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, StudyClient::onClick);
        NeoForge.EVENT_BUS.addListener(StudyClient::render);
    }

    // ---- Using things ---------------------------------------------------------------------------

    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isUseItem() || mc.player == null || mc.player.isSpectator() || HubLayout.of(mc.level) != HubLayout.LAND) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK || !thing(hit.getBlockPos())) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        event.getKeyMapping().setDown(false);
        mc.player.swing(InteractionHand.MAIN_HAND);
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
    }

    private static boolean thing(BlockPos pos) {
        return Study.control(pos) != null || Study.table(pos);
    }

    private static void used(@Nullable Control control) {
        Minecraft mc = Minecraft.getInstance();
        if (control == null) {
            page = Page.values()[(page.ordinal() + 1) % Page.values().length];
            turned = Util.getMillis();
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
        } else if (mc.isLocalServer() && (control == Control.KEY || control == Control.MODEL && Setup.get().provider != Setup.Provider.ANTHROPIC)) {
            // What has to be typed is typed on the page, on this screen and nowhere else.
            mc.setScreen(new ClaudeScreen(null));
        }
    }

    // ---- Drawing --------------------------------------------------------------------------------

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("killclaude.study." + key, with);
    }

    /** A line saying how something is worked, with the buttons for it: use, then sneak. */
    private static MutableComponent how(String key) {
        Options options = Minecraft.getInstance().options;
        return text(key, KeyCaps.of(options.keyUse), KeyCaps.of(options.keyShift));
    }

    private static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        StudyPayload p = now;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || p == null || HubLayout.of(mc.level) != HubLayout.LAND) return;
        Vec3 camera = event.getCamera().getPosition();
        BlockPos table = HubLayout.LAND.world(HubStudy.TABLE);
        // From above ground nobody sees it, and the stairs show the room only from halfway down.
        if (!table.closerToCenterThan(camera, SEEN_FROM) || camera.y > table.getY() + 9) return;
        Holo h = new Holo(event.getPoseStack(), mc.renderBuffers().bufferSource(), camera);
        double time = Util.getMillis() / 1000.0;
        BlockPos aim = mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : null;
        Control aimed = aim == null ? null : Study.control(aim);
        for (Control c : Control.values()) if (c.cap()) glass(h, p, c);
        // The far ones first: nothing here hides what is behind it by itself.
        List<Runnable> all = new ArrayList<>();
        List<Vec3> where = new ArrayList<>();
        for (Control c : Control.values()) {
            Vec3 at = Vec3.atBottomCenterOf(HubLayout.LAND.world(c.at));
            // A sheet right before the eyes only hides the room.
            if (at.distanceToSqr(camera.x, camera.y - 1, camera.z) < 1.5) continue;
            where.add(at);
            all.add(() -> console(h, p, c, at, c == aimed, time));
        }
        Vec3 middle = Vec3.atBottomCenterOf(table.above());
        where.add(middle);
        all.add(() -> middle(h, p, middle, new Vec3(event.getCamera().getLookVector()), aim != null && Study.table(aim), time));
        java.util.stream.IntStream.range(0, all.size()).boxed().sorted((a, b) -> Double.compare(where.get(b).distanceToSqr(camera), where.get(a).distanceToSqr(camera))).forEach(i -> {
            all.get(i).run();
            h.flush();
        });
    }

    /** The money in the glass behind a cap's console. */
    private static void glass(Holo h, StudyPayload p, Control c) {
        double cap = c == Control.CAP_RUN ? p.capRun() : p.capMonth(), spent = c == Control.CAP_RUN ? p.run() : p.month();
        double share = cap <= 0 ? 1 : Math.min(1, spent / cap);
        h.still(Vec3.atBottomCenterOf(HubLayout.LAND.world(c.glass)));
        if (share > 0) h.solid(-0.36, 0.02, -0.36, 0.36, 0.02 + Math.max(0.04, share * (HubStudy.GLASS - 0.04)), 0.36, share > 0.9 ? Ui.RED : BAR);
        h.end();
        h.flush();
    }

    private static void console(Holo h, StudyPayload p, Control c, Vec3 at, boolean aimed, double time) {
        boolean host = Minecraft.getInstance().isLocalServer();
        Component value, more = null, how = how(c.name().toLowerCase(Locale.ROOT) + ".how");
        int colour = Ui.IVORY;
        switch (c) {
            case KEY -> {
                value = text("key." + p.key().name().toLowerCase(Locale.ROOT));
                colour = p.key() == KeyState.NONE ? Ui.OAT_DARK : GOOD;
                how = how(!host ? "key.how.guest" : p.key() == KeyState.THERE ? "key.how.there" : "key.how");
            }
            case PROVIDER -> value = text(p.other() ? "provider.other" : "provider.anthropic");
            case MODEL -> {
                if (p.other()) {
                    value = p.thinks().isEmpty() ? text("model.unnamed") : Component.literal(p.thinks());
                    if (!p.talks().isEmpty() && !p.talks().equals(p.thinks())) more = Component.literal(p.talks());
                    how = how("model.how.other");
                } else {
                    Setup.Choice choice = Setup.Choice.values()[Math.floorMod(p.choice(), Setup.Choice.values().length)];
                    value = text("model." + choice.ordinal());
                    more = text("model.cost", choice.layer);
                }
            }
            case SWITCH -> {
                value = text(p.on() ? "switch.on" : "switch.off");
                colour = p.on() ? GOOD : Ui.OAT_DARK;
            }
            case CAP_RUN, CAP_MONTH -> {
                value = Component.literal(Money.text(c == Control.CAP_RUN ? p.capRun() : p.capMonth()));
                more = text("cap.spent", Money.text(c == Control.CAP_RUN ? p.run() : p.month()));
                how = how("cap.how");
            }
            case BELL -> {
                value = text("bell.how");
                how = text("bell.cost");
            }
            default -> value = text("back.how");
        }
        boolean plain = c == Control.BELL || c == Control.BACK;
        if (c == Control.BACK) how = null;
        Component name = text(c.name().toLowerCase(Locale.ROOT));
        double small = 0.13, big = plain ? 0.13 : 0.24, wide = Math.max(h.width(name, small), h.width(value, big));
        if (more != null) wide = Math.max(wide, h.width(more, small));
        if (aimed && how != null) wide = Math.max(wide, h.width(how, small));
        wide = wide / 2 + 0.1;
        double low = c == Control.KEY || c == Control.MODEL || c == Control.BELL ? 1.05 : 0.72, y = low + 0.12;
        h.facing(at);
        List<Runnable> words = new ArrayList<>();
        double z = 0.012;
        if (aimed && how != null) {
            Component line = how;
            double here = y;
            words.add(() -> h.text(line, 0, here, z, small, Ui.CLAY_LIGHT));
            y += 0.18;
        }
        if (more != null) {
            Component line = more;
            double here = y;
            words.add(() -> h.text(line, 0, here, z, small, Ui.OAT));
            y += 0.18;
        }
        double at2 = y + big / 2 - 0.06;
        int ink = colour;
        words.add(() -> h.text(value, 0, at2, z, big, ink));
        y = at2 + big / 2 + 0.1;
        double at3 = y;
        words.add(() -> h.text(name, 0, at3, z, small, Ui.OAT_DARK));
        h.panel(-wide, low, wide, y + 0.13, 0, aimed ? Ui.CLAY_LIGHT : Holo.alpha(Ui.EDGE, 0.55));
        h.flush();
        words.forEach(Runnable::run);
        h.flush();
        if (c == Control.MODEL && !p.other()) {
            // Three stars, the one that is set lit up. More rays for more head.
            for (int i = 0; i < 3; i++) {
                boolean lit = i == p.choice();
                h.pose.pushPose();
                h.pose.translate((i - 1) * 0.42, 0.6, 0);
                star(h, 5 + i * 3, 0.13 + 0.03 * i + (lit ? 0.02 * Math.sin(time * 3) : 0), lit ? time * 0.4 : 0, lit ? BAR : Ui.PLATE);
                h.pose.popPose();
            }
        }
        h.end();
        if (c == Control.KEY && p.key() != KeyState.NOT_NEEDED) key(h, at, p.key() == KeyState.THERE, time);
    }

    /** It turns over its lock while there is none, and stands in it once there is one. Never anything of the key itself. */
    private static void key(Holo h, Vec3 at, boolean there, double time) {
        Minecraft mc = Minecraft.getInstance();
        h.still(at.add(0, there ? 0.4 : 0.6 + Math.sin(time * 2) * 0.05, 0));
        h.pose.mulPose(com.mojang.math.Axis.YP.rotation((float) (there ? 0 : time)));
        h.pose.scale(0.6f, 0.6f, 0.6f);
        mc.getItemRenderer().renderStatic(new ItemStack(there ? Items.OMINOUS_TRIAL_KEY : Items.TRIAL_KEY), ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, h.pose,
                mc.renderBuffers().bufferSource(), mc.level, 0);
        h.end();
    }

    private static void star(Holo h, int rays, double r, double turn, int colour) {
        for (int i = 0; i < rays; i++) {
            // Not all as long as each other, as in his mark.
            double length = r * (0.84 + 0.16 * Math.sin(i * 2.4 + 1));
            h.ray(turn + i * Math.PI * 2 / rays, 0, length, r * 0.17, r * 0.17, i % 2 == 0 ? colour : Holo.dim(colour, 0.94f));
        }
    }

    // ---- Over the table -------------------------------------------------------------------------

    private static void middle(Holo h, StudyPayload p, Vec3 at, Vec3 look, boolean aimed, double time) {
        // A cone of light out of the table.
        h.still(at);
        for (int i = 0; i < 4; i++) {
            double r = 0.32 + i * 0.16;
            h.light(-r, i * 0.09, -r, r, i * 0.09 + 0.09, r, Holo.alpha(p.awake() ? BAR : Ui.PLATE, 0.16 - i * 0.035));
        }
        h.end();
        h.flush();

        // Him. Awake he breathes, thinking he turns, off he hangs there gray.
        boolean thinking = p.bell() == Bell.THINKING;
        h.facing(at.add(0, 4.05 + Math.sin(time * 0.9) * 0.06, 0));
        double r = 0.8 + (thinking ? 0.1 * Math.sin(time * 7) : p.awake() ? 0.05 * Math.sin(time * 1.6) : 0);
        star(h, 12, r, thinking ? time * 2.2 : p.awake() ? time * 0.12 : 0.2, p.awake() || thinking ? BAR : 0xFF6A6864);
        h.end();

        h.facing(at);
        says(h, p);
        double low = 0.42, high = 2.62;
        h.panel(-HALF - 0.2, low, HALF + 0.2, high, -0.16, aimed ? Ui.CLAY_LIGHT : Holo.alpha(Ui.EDGE, 0.7));
        h.flush();
        Component title = switch (page) {
            case DAYS -> text("page.days");
            case RUNS -> text("page.runs", p.runs().size());
            case WORDS -> text("page.words");
        };
        h.textFrom(title, -HALF, high - 0.18, 0, 0.15, Ui.IVORY);
        if (p.example()) h.textTo(text("example"), HALF, high - 0.38, 0, 0.12, Ui.CLAY_LIGHT);
        Component sum = switch (page) {
            case DAYS -> text("month", Money.text(p.month()), Money.text(p.total()));
            case RUNS -> text("run", Money.text(p.run()));
            case WORDS -> text("calls", p.calls(), p.failed());
        };
        h.textFrom(sum, -HALF, high - 0.38, 0, 0.12, Ui.OAT);
        if (aimed) h.text(how("page.how"), 0, low + 0.09, 0, 0.1, Ui.CLAY_LIGHT);
        double grown = 1 - Math.pow(1 - Math.min(1, (Util.getMillis() - turned) / 600.0), 3);
        double[] eye = h.pointed(at, look);
        if (page == Page.WORDS) words(h, p, grown);
        else bars(h, p, page == Page.DAYS ? p.days() : p.runs(), grown, eye);
        h.end();
    }

    /** Between him and the graphs: how things stand, or what he said when the bell was rung. */
    private static void says(Holo h, StudyPayload p) {
        if (p.bell() == Bell.ANSWERED || p.bell() == Bell.FAILED) {
            answer(h, p);
            return;
        }
        Component state = p.on() && !p.example() && !Paid.allowed() ? text("locked") : p.awake() ? text("awake") : !p.on() ? text("asleep") : p.key() == KeyState.NONE ? text("no_key") : text("no_model");
        if (p.bell() == Bell.THINKING) state = text("thinking");
        double w = h.width(state, 0.14) / 2 + 0.1;
        h.panel(-w, 2.76, w, 3.0, 0, Holo.alpha(p.awake() ? GOOD : Ui.PLATE, 0.8));
        h.flush();
        h.text(state, 0, 2.88, 0.012, 0.14, p.awake() ? GOOD : Ui.OAT);
    }

    private static void answer(Holo h, StudyPayload p) {
        Component line = p.bell() == Bell.ANSWERED ? Component.literal(p.line()) : Component.translatable(p.line());
        double size = 0.15;
        List<FormattedCharSequence> lines = h.split(line, 3.4, size);
        double tall = lines.size() * 0.2 + 0.16;
        h.panel(-1.85, 2.76, 1.85, 2.76 + tall, 0.3, p.bell() == Bell.ANSWERED ? GOOD : Ui.RED);
        h.flush();
        for (int i = 0; i < lines.size(); i++) h.line(lines.get(i), 2.76 + tall - 0.18 - i * 0.2, 0.312, size, Ui.IVORY);
        h.flush();
    }

    /** One bar for each day or run, all of one colour, on one scale from nothing. The one looked at says how much. */
    private static void bars(Holo h, StudyPayload p, List<Double> values, double grown, double @Nullable [] eye) {
        double most = values.stream().mapToDouble(v -> v).max().orElse(0), ground = 0.74, tall = 1.12;
        h.sheet(-HALF, ground - 0.012, HALF, ground, 0, Ui.OAT_DARK);
        if (most <= 0) {
            h.flush();
            h.text(text("empty"), 0, ground + 0.5, 0, 0.14, Ui.OAT);
            return;
        }
        int n = Math.max(values.size(), 6);
        double step = HALF * 2 / n, wide = Math.min(0.2, step * 0.62);
        int over = eye == null || eye[1] < ground - 0.1 || eye[1] > ground + tall + 0.15 || Math.abs(eye[0]) > HALF ? -1 : (int) ((eye[0] + HALF) / step);
        int top = values.indexOf(most), shown = over >= 0 && over < values.size() ? over : top;
        for (int i = 0; i < values.size(); i++) {
            double x = -HALF + (i + 0.5) * step, y = values.get(i) / most * tall * grown;
            if (values.get(i) > 0) h.solid(x - wide / 2, ground, -wide / 2, x + wide / 2, ground + Math.max(0.015, y), wide / 2, i == over ? Ui.CLAY_LIGHT : BAR);
        }
        h.flush();
        double x = -HALF + (shown + 0.5) * step, y = ground + values.get(shown) / most * tall * grown + 0.1;
        Component label = Component.literal(Money.text(values.get(shown)));
        if (page == Page.DAYS && shown == over) label = text("day", date(values.size() - 1 - shown), label);
        double half = h.width(label, 0.13) / 2, held = Math.clamp(x, -HALF + half, HALF - half);
        h.sheet(held - half - 0.04, y - 0.08, held + half + 0.04, y + 0.09, 0.14, 0xD01F1E1D);
        h.flush();
        h.text(label, held, y, 0.15, 0.13, Ui.IVORY);
        double under = ground - 0.1;
        if (page == Page.DAYS) h.textFrom(date(values.size() - 1), -HALF, under, 0, 0.11, Ui.OAT_DARK);
        h.textTo(text(page == Page.DAYS ? "today" : "newest"), page == Page.DAYS ? HALF : Math.min(HALF, -HALF + values.size() * step + 0.1), under, 0, 0.11, Ui.OAT_DARK);
    }

    private static Component date(int ago) {
        if (ago == 0) return text("today");
        LocalDate day = LocalDate.now().minusDays(ago);
        return Component.literal(day.getDayOfMonth() + " " + day.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
    }

    /** Tokens, in three rows on one scale. */
    private static void words(Holo h, StudyPayload p, double grown) {
        long[] values = {p.read(), p.cached(), p.wrote()};
        String[] names = {"read", "cached", "wrote"};
        long most = Math.max(1, Math.max(values[0], Math.max(values[1], values[2])));
        double from = -HALF + 0.95, room = HALF - 0.5 - from;
        if (p.calls() == 0) {
            h.text(text("empty"), 0, 1.24, 0, 0.14, Ui.OAT);
            return;
        }
        for (int i = 0; i < 3; i++) {
            double y = 1.8 - i * 0.42, end = from + Math.max(0.015, (double) values[i] / most * room * grown);
            h.solid(from, y - 0.1, -0.1, end, y + 0.1, 0.1, BAR);
        }
        h.sheet(from - 0.012, 0.8, from, 2.0, 0, Ui.OAT_DARK);
        h.flush();
        for (int i = 0; i < 3; i++) {
            double y = 1.8 - i * 0.42;
            h.textTo(text(names[i]), from - 0.08, y, 0, 0.13, Ui.OAT);
            h.textFrom(Component.literal(count(values[i])), from + (double) values[i] / most * room * grown + 0.08, y, 0.1, 0.13, Ui.IVORY);
        }
    }

    private static String count(long n) {
        return n < 1000 ? String.valueOf(n) : n < 1_000_000 ? String.format(Locale.ROOT, n < 10_000 ? "%.1fk" : "%.0fk", n / 1e3) : String.format(Locale.ROOT, "%.1fM", n / 1e6);
    }

    /** For the robot. */
    public static @Nullable StudyPayload shown() {
        return now;
    }
}
