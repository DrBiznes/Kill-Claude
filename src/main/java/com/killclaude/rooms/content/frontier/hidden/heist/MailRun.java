package com.killclaude.rooms.content.frontier.hidden.heist;

import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The mail run, The Heist's puzzle (The Frontier's README §5e): a flat car, half a car and a ledge, and two gaps of sixteen blocks, one more than the fastest player jumps.
 *
 * <p>A mail scale lies in the flat car's floor. <b>With nothing on it</b> the signal is yellow and posts with sacks go by. <b>With a weight on it</b> the
 * signal is green, and bridges go by instead with a hook over the middle of the line that carries whoever hooks it. Never both. A
 * sack has to get into the hopper on the ledge. So one weight has to stay behind on the scale, and a sack has to cross the gaps before
 * whoever throws it. In the hopper it opens the door, and planks lie over the gaps for everybody else.
 *
 * <p>Nothing here can be lost: a weight on the scale can be hooked out again, the hooks go by both ways round (hold on, and they
 * carry you back), and more mail always comes.
 */
public final class MailRun {
    private MailRun() {}

    /** The middle of the scale and of the hopper. */
    static final int SCALE_X = 0, SCALE_Z = 76, HOPPER_X = -1, HOPPER_Z = 124;
    private static final int FROM = 152, TO = 20, POST_EVERY = 64, HOOK_EVERY = 50, STEP = 2;
    /** For the first gap two more bridges come in between, 14 blocks apart: as one gets too near to carry anybody over, the next is in reach. */
    private static final int[] BETWEEN = {17, 34};
    private static final int HALF_CAR = 96;
    private static final int LIFE = (int) ((FROM - TO) / Passing.SPEED);
    /** So many sacks may lie about, and one more for each player. */
    private static final int SACKS = 4;

    static boolean done(LiveSite live) {
        return live.facts().has("heist", "mail");
    }

    static void build(Site site, Sculpt s, int f) {
        // Half a car between the gaps, and the ledge before the dining car.
        deck(s, f, -2, 96, 2, 103);
        deck(s, f, -3, 120, 3, 128);
        Heist.hole(s, SCALE_X, SCALE_Z, Blocks.WEATHERED_CUT_COPPER, Blocks.YELLOW_CONCRETE);
        Heist.hole(s, HOPPER_X, HOPPER_Z, Blocks.GRAY_WOOL, Blocks.WHITE_CONCRETE);
        s.text(5, f + 2, 78, "killclaude.text.heist.scale");
        s.text(HOPPER_X, f + 1, HOPPER_Z, "killclaude.text.heist.hopper");
        // The signal, on the scale's own car, on the half car and on the ledge.
        int[][] signals = {{-3, 79}, {2, 103}, {3, 128}};
        for (int[] at : signals) {
            s.box(at[0], f, at[1], at[0], f + 2, at[1], Blocks.DARK_OAK_FENCE);
            s.set(at[0], f + 3, at[1], Blocks.OCHRE_FROGLIGHT);
        }
        site.stage("mail_green", o -> {
            for (int[] at : signals) o.set(at[0], f + 3, at[1], Blocks.VERDANT_FROGLIGHT);
            o.box(SCALE_X - 1, f - 2, SCALE_Z - 1, SCALE_X + 1, f - 2, SCALE_Z + 1, Blocks.VERDANT_FROGLIGHT);
        });
        site.stage("mail_planks", o -> {
            o.box(-1, f - 1, 80, 1, f - 1, 95, Blocks.SPRUCE_PLANKS);
            o.box(-1, f - 1, 104, 1, f - 1, 119, Blocks.SPRUCE_PLANKS);
        });
        int[][] crates = {{-2, 66}, {1, 70}};
        for (int i = 0; i < crates.length; i++) Halls.crate(site, s, "flat_" + i, crates[i][0], f, crates[i][1]);
        // What the Hookshot is for.
        site.link(0, f, 79, 0, f, 96).link(0, f, 103, 0, f, 120);
        site.arrival("mail_run", 0.5, f, 64.5, 0);
        site.onSetup.add(live -> {
            if (done(live)) open(live);
            else live.after(STEP, () -> new Going(live, f).step());
        });
    }

    private static void deck(Sculpt s, int f, int x0, int z0, int x1, int z1) {
        s.box(x0, f - 1, z0, x1, f - 1, z1, Blocks.SPRUCE_PLANKS);
        s.box(x0 + 1, f - 2, z0 + 1, x1 - 1, f - 2, z1 - 1, Blocks.POLISHED_DEEPSLATE);
        s.clear(x0, f, z0, x1, f + 9, z1);
        for (int x : new int[] {x0, x1}) for (int z : new int[] {z0 + 1, z1 - 1}) s.set(x, f - 2, z, Blocks.IRON_BLOCK);
    }

    private static void open(LiveSite live) {
        live.stage("mail_planks");
        live.stage("mail_green");
        live.openDoor("flats_out");
    }

    /** The room while it is being solved. */
    private static final class Going {
        private final LiveSite live;
        private final int f;
        private final List<Passer> hooks = new ArrayList<>();
        private boolean green;
        private int next;

        Going(LiveSite live, int f) {
            this.live = live;
            this.f = f;
        }

        void step() {
            if (live.playersHere().stream().noneMatch(player -> !player.isSpectator() && along(player.position()) > 58 && along(player.position()) < 132)) {
                live.after(10, this::step);
                return;
            }
            List<MailSackEntity> in = Heist.inHole(live, HOPPER_X, HOPPER_Z);
            if (!in.isEmpty()) {
                in.getFirst().vanish(live.level);
                live.facts().mark("heist", "mail");
                hooks.forEach(hook -> hook.light(true));
                open(live);
                live.sound(new BlockPos(HOPPER_X, f, HOPPER_Z), SoundEvents.BUNDLE_INSERT, 1.8f, 0.7f);
                live.sound(new BlockPos(0, f, 100), SoundEvents.WOOD_PLACE, 2, 0.7f);
                live.run.say(Component.translatable("killclaude.heist.mail.done"));
                return;
            }
            live.after(STEP, this::step);
            boolean weighed = weighed();
            if (weighed != green) {
                green = weighed;
                next = Math.min(next, 8);
                if (green) live.stage("mail_green");
                else live.unstage("mail_green");
                live.sound(new BlockPos(SCALE_X, f, SCALE_Z), green ? SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON : SoundEvents.STONE_PRESSURE_PLATE_CLICK_OFF, 2, 0.6f);
                live.sound(new BlockPos(0, f, 100), SoundEvents.BELL_BLOCK, 3, green ? 1.4f : 0.9f);
            }
            hooks.removeIf(Passer::isRemoved);
            hooks.forEach(hook -> hook.light(green));
            if ((next -= STEP) > 0) return;
            next = green ? HOOK_EVERY : POST_EVERY;
            if (green) {
                bridge();
                if (live.playersHere().stream().anyMatch(player -> !player.isSpectator() && along(player.position()) > 58 && along(player.position()) < HALF_CAR - 1)) {
                    for (int later : BETWEEN) live.after(later, this::bridge);
                }
            } else {
                Passer.mail(live.level, live.site.world(new Vec3(-5.8, f + 3.6, FROM)), Heist.GOES, -1, 9.6, LIFE, live.site.world(new Vec3(0, f - 2.5, 0)).y);
                tidy();
            }
        }

        private void bridge() {
            if (done(live) || !green) return;
            hooks.add(Passer.send(live.level, Passer.Kind.HOOKS, live.site.world(new Vec3(0.5, f + 8, FROM)), Heist.GOES, 1, 14, LIFE));
        }

        private double along(Vec3 at) {
            return at.z - live.site.origin.getZ();
        }

        /** A sack, a crate, or somebody who stands on it. */
        private boolean weighed() {
            if (!Heist.inHole(live, SCALE_X, SCALE_Z).isEmpty()) return true;
            AABB in = new AABB(live.site.world(new Vec3(SCALE_X - 1, f - 1.2, SCALE_Z - 1)), live.site.world(new Vec3(SCALE_X + 2, f - 0.2, SCALE_Z + 2)));
            if (live.playersHere().stream().anyMatch(player -> !player.isSpectator() && in.contains(player.position()))) return true;
            for (int i = 0; i < 2; i++) {
                java.util.UUID body = live.bodyId("flat_" + i);
                Vec3 at = body == null ? null : SableBridge.position(live.level, body);
                if (at != null && in.contains(at)) return true;
            }
            return false;
        }

        /** The oldest go first, and never the one on the scale. */
        private void tidy() {
            List<MailSackEntity> weighs = Heist.inHole(live, SCALE_X, SCALE_Z);
            List<MailSackEntity> lie = new ArrayList<>(MailSackEntity.in(live.level, new AABB(live.site.world(new Vec3(-12, f - 4, 60)), live.site.world(new Vec3(12, f + 14, 131)))));
            lie.removeIf(sack -> sack.mode() != MailSackEntity.Mode.LOOSE || weighs.contains(sack));
            lie.sort(Comparator.comparingInt(sack -> -sack.since()));
            for (int i = 0; i < lie.size() - SACKS - live.playersHere().size(); i++) lie.get(i).vanish(live.level);
        }
    }
}
