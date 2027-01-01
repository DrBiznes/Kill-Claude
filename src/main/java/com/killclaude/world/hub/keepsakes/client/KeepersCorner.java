package com.killclaude.world.hub.keepsakes.client;

import com.killclaude.client.SpeechBubble;
import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.KeeperEntity;
import com.killclaude.layout.FinalBoss;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.meta.Branches;
import com.killclaude.meta.Worlds;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.rooms.content.hub.HubKeepers;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.world.hub.keepsakes.Bestiary;
import com.killclaude.world.hub.keepsakes.Keepsakes;
import com.killclaude.world.hub.keepsakes.RunLog;
import com.killclaude.world.hub.study.client.Holo;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Keepers this player has freed (docs/HUB.md §4d). Each has a bay with a piece of their world in it ({@link KeeperBays}),
 * wears one thing from home, and has the Guardian that held them beside them, small and itself again. A bay whose Keeper is
 * still away holds boxes. They talk to whoever stands near, one at a time, about what that player did in their world, and to
 * each other.
 *
 * <p>Another world: a bay in {@code HubKeepers.BAYS}, its piece in {@link KeeperBays}, its lines in {@code hub_keepers.json}.
 * Without them its Keeper stands by the hearth and is still unpacking.
 */
final class KeepersCorner {
    private KeepersCorner() {}

    private static final double SEEN_FROM = 40, HEARD_FROM = 4, LOOKS_FROM = 6;
    private static final int SAYS_FOR = 110, WAITS = 50;
    private static final String KEY = "killclaude.keeper.";

    /** A Keeper who has moved in. {@code bay} is null for one by the hearth. */
    private record Home(Layer layer, @Nullable HubKeepers.Bay bay, Vec3 at, BlockPos block) {
        String world() {
            return layer.id();
        }
    }

    /** What is in a bubble now, and what another Keeper answers when it is over. */
    private record Said(String who, String text, int since, @Nullable String answers, @Nullable String answer) {}

    /** One thing a Keeper can say, with the Keeper who answers it and what they answer. */
    record Line(String text, @Nullable String answers, @Nullable String answer) {
        Line(String text) {
            this(text, null, null);
        }
    }

    /** How many lines each has begun, so that the next is another one. */
    private static final Map<String, Integer> TURN = new HashMap<>();
    private static @Nullable Said said;
    private static int ticks, quietSince = -WAITS;

    static void tick() {
        ticks++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || HubLayout.of(mc.level) != HubLayout.LAND) {
            said = null;
            return;
        }
        if (said != null) {
            if (ticks - said.since() < SAYS_FOR) return;
            said = said.answers() == null ? null : new Said(said.answers(), said.answer(), ticks, null, null);
            quietSince = ticks;
            if (said != null) return;
        }
        // One of them at a time, only to somebody who stands with them, and never over a screen (ROOM_KIT §4c).
        if (ticks - quietSince < WAITS || mc.screen != null) return;
        List<Home> home = home();
        Home nearest = null;
        double best = HEARD_FROM;
        for (Home each : home) {
            double far = each.at().distanceTo(mc.player.position());
            if (far < best) {
                best = far;
                nearest = each;
            }
        }
        if (nearest == null) return;
        List<Line> lines = lines(nearest.layer(), home.stream().map(Home::world).toList(), MyProfile.get(Worlds.PART), MyProfile.get(Branches.PART), MyProfile.get(RunLog.PART));
        Line line = lines.get(Math.floorMod(TURN.merge(nearest.world(), 1, Integer::sum) - 1, lines.size()));
        said = new Said(nearest.world(), line.text(), ticks, line.answers(), line.answer());
    }

    /** The worlds whose Keeper is free, in the game's order, each where they live. */
    private static List<Home> home() {
        Worlds mine = MyProfile.get(Worlds.PART);
        List<Home> out = new ArrayList<>();
        int spare = 0;
        for (Layer layer : Layers.ALL) {
            if (!mine.hasBeaten(layer.id())) continue;
            HubKeepers.Bay bay = bay(layer.id());
            if (bay != null) out.add(new Home(layer, bay, HubLayout.LAND.world(bay.point(2.5, 0, 2.5)), HubLayout.LAND.world(bay.keeper())));
            else if (spare < HubKeepers.SPARE.size()) {
                BlockPos spot = HubLayout.LAND.world(HubKeepers.SPARE.get(spare++));
                out.add(new Home(layer, null, Vec3.atBottomCenterOf(spot), spot));
            }
        }
        return out;
    }

    private static @Nullable HubKeepers.Bay bay(String world) {
        for (HubKeepers.Bay bay : HubKeepers.BAYS) if (bay.world().equals(world)) return bay;
        return null;
    }

    // ---- What they say --------------------------------------------------------------------------

    /**
     * Everything this world's Keeper has to say to this player, in the order they say it: a line of their own, then one about
     * what the player did, and so on round. Never empty.
     *
     * @param home the worlds whose Keepers have moved in
     */
    static List<Line> lines(Layer layer, List<String> home, Worlds worlds, Branches branches, RunLog log) {
        String world = layer.id();
        List<Line> own = new ArrayList<>(), about = new ArrayList<>();
        String from = KEY + (I18n.exists(KEY + world + ".1") ? world : "any") + ".";
        for (int n = 1; I18n.exists(from + n); n++) own.add(new Line(I18n.get(from + n)));
        // The branches of their world this player has finished.
        int finished = 0;
        for (Wings.Wing branch : layer.branches()) {
            if (!branches.has(branch.id())) continue;
            finished++;
            if (I18n.exists(KEY + "branch." + branch.id())) about.add(new Line(I18n.get(KEY + "branch." + branch.id())));
        }
        if (finished > 0 && finished == layer.branches().size()) about.add(new Line(I18n.get(KEY + "any.every_branch")));
        // How often their Guardian sent this player home, as far as the log goes back.
        int lost = 0, party = 1;
        for (RunLog.Entry run : log.entries()) {
            if (run.end() == RunLog.End.LOST && layer.finals().stream().anyMatch(boss -> boss.id().equals(run.by()))) lost++;
            if (through(run, world)) party = Math.max(party, run.party());
        }
        if (lost == 1) about.add(new Line(I18n.get(KEY + "any.lost_once")));
        else if (lost > 1) about.add(new Line(I18n.get(I18n.exists(KEY + world + ".lost") ? KEY + world + ".lost" : KEY + "any.lost", lost)));
        if (party > 1) about.add(new Line(I18n.get(KEY + "any.party", party)));
        if (worlds.get(world).beaten() > 1) about.add(new Line(I18n.get(KEY + "any.again", worlds.get(world).beaten())));
        // The others who live here.
        for (String other : home) {
            String talk = KEY + "talk." + world + "." + other + ".";
            if (!other.equals(world) && I18n.exists(talk + 1)) about.add(new Line(I18n.get(talk + 1), other, I18n.get(talk + 2)));
        }
        // The same order every time for one Keeper, another for the next.
        Collections.shuffle(about, new Random(world.hashCode()));
        List<Line> out = new ArrayList<>();
        for (int i = 0; i < Math.max(own.size(), about.size()); i++) {
            if (!own.isEmpty()) out.add(own.get(i % own.size()));
            if (i < about.size()) out.add(about.get(i));
        }
        return out.isEmpty() ? List.of(new Line(I18n.get(KEY + "any.1"))) : out;
    }

    /** Whether this run crossed this world: it ended there, or went past a layer that is always this one. */
    private static boolean through(RunLog.Entry run, String world) {
        if (run.world().equals(world)) return true;
        for (int i = 0; i < Layers.ROUTE.size(); i++) if (Layers.ROUTE.get(i).equals(List.of(world))) return run.layer() > i + 1;
        return false;
    }

    // ---- What a player sees ---------------------------------------------------------------------

    static void render(Holo h, MultiBufferSource.BufferSource buffers, Vec3 camera, float partial) {
        if (!KeepsakesClient.near(HubKeepers.MIDDLE, camera, SEEN_FROM)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level.isEmptyBlock(HubLayout.LAND.world(HubKeepers.MIDDLE).below())) return;
        List<Home> home = home();
        for (HubKeepers.Bay bay : HubKeepers.BAYS) {
            KeeperBays.Scene scene = home.stream().anyMatch(each -> each.bay() == bay) ? KeeperBays.of(bay.world()) : null;
            KeeperBays.draw(h, buffers, bay, scene == null ? KeeperBays.BOXES : scene);
        }
        Vec3 middle = Vec3.atBottomCenterOf(HubLayout.LAND.world(HubKeepers.MIDDLE));
        for (Home each : home) {
            // Out of their bay, or towards the middle for one by the hearth.
            Vec3 at = each.at(), in = each.bay() != null ? Vec3.atLowerCornerOf(each.bay().faces().getNormal()) : middle.subtract(at).multiply(1, 0, 1).normalize();
            int light = KeepsakesClient.light(each.block());
            if (each.bay() != null) guardian(each, in, h, buffers, camera, partial);
            Mob figure = KeepsakesClient.FIGURES.of("keeper_" + each.world(), EnemyEntities.KEEPER);
            if (!(figure instanceof KeeperEntity keeper)) continue;
            keeper.world(each.world());
            Vec3 to = mc.player.position().distanceTo(at) < LOOKS_FROM ? mc.player.position().subtract(at) : in;
            Figures.draw(keeper, at, yaw(to), 1.2f, partial, h.pose, buffers, camera, light);
            Said now = said;
            if (now == null || !now.who().equals(each.world())) continue;
            buffers.endBatch();
            h.still(at);
            SpeechBubble.draw(keeper, keeper.getBbHeight() * 1.2, now.text(), SpeechBubble.Look.KEEPER, ticks - now.since() + partial, partial, h.pose, buffers, mc.getEntityRenderDispatcher(), mc.font);
            h.end();
        }
        buffers.endBatch();
    }

    /** The one that held them, at their left hand and no taller than they can look in the eye. The one this player beat, if the world has several. */
    private static void guardian(Home home, Vec3 in, Holo h, MultiBufferSource buffers, Vec3 camera, float partial) {
        Bestiary met = MyProfile.get(Bestiary.PART);
        List<FinalBoss> finals = home.layer().finals();
        if (finals.isEmpty()) return;
        FinalBoss mine = finals.stream().filter(boss -> met.beaten(boss.id()) > 0).findFirst().orElse(finals.getFirst());
        Enemy<?> kind = Keepsakes.bosses().stream().filter(boss -> boss.id().equals(mine.entity())).findFirst().orElse(null);
        Mob figure = kind == null ? null : KeepsakesClient.FIGURES.of("guardian_" + mine.id(), kind);
        if (figure == null) return;
        Vec3 at = HubLayout.LAND.world(home.bay().point(0.9, 0, 1.5));
        Figures.draw(figure, at, yaw(in), Figures.fit(kind, 1.5f, 1.7f), partial, h.pose, buffers, camera, KeepsakesClient.light(BlockPos.containing(at)));
    }

    private static float yaw(Vec3 to) {
        return Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
    }
}
