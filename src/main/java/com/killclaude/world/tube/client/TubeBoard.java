package com.killclaude.world.tube.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.world.tube.TubeMap;
import com.killclaude.world.tube.TubeNet;
import com.killclaude.world.tube.TubeNets;
import com.killclaude.world.tube.TubePath;
import com.killclaude.world.tube.TubePickPayload;
import com.killclaude.world.tube.TubeStation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * The map on a station's wall, in the dark look of our menus: the island, the tubes with messages running through them, every
 * station and whoever of the party is in sight. Look at a place and the way there lights up, click it and you are going there.
 */
final class TubeBoard {
    private TubeBoard() {}

    /** From how far its writing and lamps are drawn. Further off it is a dark board. */
    private static final double READ = 26;
    private static final int LAND = 0xFF48473F, TUBE = 0xFF8A5744, DIM = 0xFF9A978E;
    /** Between two layers, in blocks, so that they don't flicker. */
    private static final double LAYER = 0.004;
    /** Squares across the board for the land. */
    private static final int CELLS = 94;

    /** The land as flat bars, x0 y0 x1 y1. */
    private record Drawn(TubeNet net, TubeMap map, List<double[][]> tubes, List<Boolean> towardsTo, CompletableFuture<List<double[]>> land) {}

    private static @Nullable Drawn drawn;
    /** What this player clicked last, where and when. */
    private static int pickedAt = -1, picked = -1;
    private static long pickedTime;

    private static Drawn of(TubeNet net) {
        if (drawn != null && drawn.net == net) return drawn;
        TubeMap map = new TubeMap(net);
        List<double[][]> tubes = new ArrayList<>();
        List<Boolean> forward = new ArrayList<>();
        for (TubeNet.Line line : net.lines()) {
            TubePath pipe = TubePath.pipe(net, line);
            double[][] points = new double[17][];
            for (int i = 0; i < points.length; i++) {
                Vec3 at = pipe.at(pipe.length * i / (points.length - 1));
                points[i] = new double[] {map.right(at.x), map.up(at.z)};
            }
            tubes.add(points);
            forward.add(net.route(line.from(), net.home()).contains(line.to()));
        }
        pickedAt = picked = -1;
        return drawn = new Drawn(net, map, tubes, forward, CompletableFuture.supplyAsync(() -> land(net, map), Util.backgroundExecutor()));
    }

    /** Which parts of the board are land, a bar for every run of squares. Worked out beside the game: the island takes a moment. */
    private static List<double[]> land(TubeNet net, TubeMap map) {
        TubeNets.Ground ground = TubeNets.ground(net);
        List<double[]> out = new ArrayList<>();
        if (ground == null) return out;
        double cell = TubeStation.WIDE / CELLS;
        int rows = (int) (TubeStation.TALL / cell);
        for (int row = 0; row < rows; row++) {
            double y = -TubeStation.TALL / 2 + row * cell;
            int from = -1;
            for (int i = 0; i <= CELLS; i++) {
                double x = -TubeStation.WIDE / 2 + (i + 0.5) * cell;
                boolean land = i < CELLS && ground.dry(map.x(x), map.z(y + cell / 2));
                if (land && from < 0) from = i;
                if (land || from < 0) continue;
                out.add(new double[] {-TubeStation.WIDE / 2 + from * cell, y, -TubeStation.WIDE / 2 + i * cell, y + cell});
                from = -1;
            }
        }
        return out;
    }

    // ---- Clicking -------------------------------------------------------------------------------

    /** The station whose map this player looks at, and the stop they mean, or null. The stop is -1 where there is none. */
    private static int @Nullable [] aimed(TubeNet net, float partial) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || player.isSpectator() || player.isPassenger() || mc.screen != null || mc.hitResult instanceof EntityHitResult) return null;
        for (int i = 0; i < net.stops().size(); i++) {
            TubeNet.Stop stop = net.stops().get(i);
            if (stop.feet().distanceToSqr(player.position()) > 81) continue;
            Vec3 at = TubeMap.meets(stop, player.getEyePosition(partial), player.getViewVector(partial));
            if (at != null) return new int[] {i, of(net).map.aimedAt(at.x, at.y, i)};
        }
        return null;
    }

    /** Seen from behind: the point of a station's map that the middle of the picture is on, for the player to look at (docs/CAMERA.md §3). */
    static @Nullable Vec3 lookFor(net.minecraft.client.player.LocalPlayer player, Vec3 camera, Vec3 way, @Nullable BlockPos on, boolean somebody, double far) {
        Minecraft mc = Minecraft.getInstance();
        TubeNet net = mc.level == null || mc.screen != null || somebody || player.isSpectator() || player.isPassenger() ? null : TubeNets.of(mc.level);
        if (net == null) return null;
        for (TubeNet.Stop stop : net.stops()) {
            if (stop.feet().distanceToSqr(player.position()) > 81) continue;
            Vec3 at = TubeMap.meets(stop, camera, way);
            if (at == null) continue;
            Vec3 there = TubeStation.map(stop).add(stop.right().scale(at.x)).add(0, at.y, 0);
            // Not through a wall. What the map hangs on is right behind it.
            if (there.distanceTo(camera) < far + 0.5) return there;
        }
        return null;
    }

    /** Before the weapons, which would swing or shoot instead. */
    static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        TubeNet net = mc.level == null || !event.isUseItem() && !event.isAttack() ? null : TubeNets.of(mc.level);
        int[] at = net == null ? null : aimed(net, 1);
        if (at == null || at[1] < 0) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        event.getKeyMapping().setDown(false);
        mc.player.swing(InteractionHand.MAIN_HAND);
        pickedAt = at[0];
        picked = at[1];
        pickedTime = mc.level.getGameTime();
        PacketDistributor.sendToServer(new TubePickPayload(picked));
    }

    /** Nobody sees what keeps them from walking through a cabin's glass, so no outline shows round it. */
    static void onOutline(RenderHighlightEvent.Block event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && TubeNets.of(mc.level) != null && mc.level.getBlockState(event.getTarget().getBlockPos()).is(Blocks.BARRIER)) event.setCanceled(true);
    }

    // ---- Drawing --------------------------------------------------------------------------------

    static void draw(TubeNet net, Vec3 camera, double time, float partial, PoseStack pose, MultiBufferSource.BufferSource buffers) {
        Minecraft mc = Minecraft.getInstance();
        int[] aimed = aimed(net, partial);
        // A ride or half a minute, and what was clicked is forgotten, as on the server.
        if (picked >= 0 && (mc.player.isPassenger() || time - pickedTime > 20 * 30)) pickedAt = picked = -1;
        for (int i = 0; i < net.stops().size(); i++) {
            TubeNet.Stop stop = net.stops().get(i);
            Vec3 middle = TubeStation.map(stop);
            if (middle.distanceToSqr(camera) > 100 * 100 || camera.subtract(middle).dot(Vec3.atLowerCornerOf(stop.faces().getNormal())) < 0) continue;
            pose.pushPose();
            pose.translate(middle.x - camera.x, middle.y - camera.y, middle.z - camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(-stop.faces().toYRot()));
            boolean near = middle.distanceToSqr(camera) < READ * READ;
            new Board(net, of(net), i, aimed != null && aimed[0] == i ? aimed[1] : -1, i == pickedAt ? picked : -1, time, pose, buffers, mc.font, new ArrayList<>()).draw(near);
            pose.popPose();
            if (near) lamps(stop, camera, time, pose, buffers);
        }
        buffers.endBatch(RenderType.textBackground());
        buffers.endLastBatch();
    }

    private record Board(TubeNet net, Drawn drawn, int here, int aimed, int picked, double time, PoseStack pose, MultiBufferSource buffers, Font font, List<Runnable> writing) {
        void draw(boolean near) {
            VertexConsumer out = buffers.getBuffer(RenderType.textBackground());
            double w = TubeStation.WIDE / 2, h = TubeStation.TALL / 2;
            rect(out, -w, -h, w, h, -1, Ui.CLAY);
            rect(out, -w + 0.03, -h + 0.03, w - 0.03, h - 0.03, 0, Ui.SLATE);
            if (!near) return;
            if (drawn.land.isDone() && !drawn.land.isCompletedExceptionally()) for (double[] bar : drawn.land.join()) rect(out, Math.max(bar[0], -w + 0.03), Math.max(bar[1], -h + 0.03), Math.min(bar[2], w - 0.03), Math.min(bar[3], h - 0.03), 1, LAND);
            // The text stands on plain ground.
            rect(out, -w + 0.03, h - 0.33, w - 0.03, h - 0.03, 2, Ui.SLATE);
            rect(out, -w + 0.03, -h + 0.03, w - 0.03, -h + 0.45, 2, Ui.SLATE);

            int to = aimed >= 0 ? aimed : picked;
            Set<Integer> way = to < 0 ? Set.of() : new HashSet<>(net.route(here, to));
            for (int i = 0; i < drawn.tubes.size(); i++) tube(out, i, way.contains(net.lines().get(i).from()) && way.contains(net.lines().get(i).to()));
            for (int i = 0; i < net.stops().size(); i++) mark(out, i, to, way.contains(i));
            for (Player player : Minecraft.getInstance().level.players()) {
                double x = drawn.map.right(player.getX()), y = drawn.map.up(player.getZ());
                if (player == Minecraft.getInstance().player || player.isSpectator() || Math.abs(x) > w - 0.1 || y > h - 0.4 || y < -h + 0.5) continue;
                diamond(out, x, y, 0.05, 8, Ui.SLATE);
                diamond(out, x, y, 0.035, 9, Ui.HEALTH);
                text(Component.literal(player.getGameProfile().getName()), x, y + 0.13, 0.007, Ui.HEALTH);
            }

            text(Fonts.display(Component.translatable("killclaude.tube.board.title")), 0, h - 0.09, 0.02, Ui.IVORY);
            if (to < 0) text(Component.translatable("killclaude.tube.board.pick"), 0, -h + 0.32, 0.0135, Ui.OAT);
            else {
                text(Fonts.display(Component.translatable(TubeStation.name(net, to) + ".1")), 0, -h + 0.42, 0.018, Ui.CLAY_LIGHT);
                int seconds = Math.max(1, Math.round(TubePath.ride(net, net.route(here, to)).ticks() / 20f));
                text(to == picked ? Component.translatable("killclaude.tube.board.step") : Component.translatable("killclaude.tube.board.about", Component.translatable(TubeStation.name(net, to) + ".2"), seconds),
                        0, -h + 0.21, 0.0115, Ui.OAT);
            }
            // Letters come out of another buffer, and asking for that one closes the one for the shapes.
            writing.forEach(Runnable::run);
        }

        /** One tube, with a few lights running along it the way the messages go. */
        private void tube(VertexConsumer out, int line, boolean lit) {
            double[][] points = drawn.tubes.get(line);
            for (int i = 0; i + 1 < points.length; i++) stroke(out, points[i], points[i + 1], lit ? 0.028 : 0.015, lit ? 4 : 3, lit ? Ui.CLAY : TUBE);
            for (int k = 0; k < 3; k++) {
                double at = Mth.frac(time / 90 + k / 3.0 + line * 0.21) * (points.length - 1);
                if (!drawn.towardsTo.get(line)) at = points.length - 1 - at;
                int i = Math.min((int) at, points.length - 2);
                double x = Mth.lerp(at - i, points[i][0], points[i + 1][0]), y = Mth.lerp(at - i, points[i][1], points[i + 1][1]);
                rect(out, x - 0.018, y - 0.014, x + 0.018, y + 0.014, 5, Ui.IVORY);
            }
        }

        private void mark(VertexConsumer out, int stop, int to, boolean onWay) {
            Vec3 at = drawn.map.stop(stop);
            boolean chosen = stop == to, you = stop == here;
            double size = chosen ? 0.085 + 0.012 * Math.sin(time * 0.25) : 0.062;
            diamond(out, at.x, at.y, size + 0.025, 6, Ui.SLATE);
            diamond(out, at.x, at.y, size, 7, you ? Ui.IVORY : chosen || onWay ? Ui.CLAY_LIGHT : Ui.CLAY);
            if (you) diamond(out, at.x, at.y, size * 0.5, 8, Ui.CLAY);
            Component name = Component.translatable(TubeStation.name(net, stop) + ".1");
            text(name, at.x, at.y - TubeMap.NAME, 0.0105, chosen ? Ui.CLAY_LIGHT : Ui.IVORY);
            if (you) text(Component.translatable("killclaude.tube.board.here"), at.x, at.y - TubeMap.NAME - 0.1, 0.0085, DIM);
        }

        /** Written once all shapes are drawn. {@code x} is its middle, {@code y} the top of the letters. */
        private void text(Component line, double x, double y, double pixel, int colour) {
            writing.add(() -> write(line, x, y, pixel, colour));
        }

        private void write(Component line, double x, double y, double pixel, int colour) {
            // No name runs over the edge.
            double half = font.width(line) * pixel / 2, most = TubeStation.WIDE / 2 - 0.08 - half;
            pose.pushPose();
            pose.translate(Mth.clamp(x, -most, most) - half, y, LAYER * 11);
            pose.scale((float) pixel, (float) -pixel, (float) pixel);
            font.drawInBatch(line, 0, 0, colour, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }

        private void rect(VertexConsumer out, double x0, double y0, double x1, double y1, int layer, int colour) {
            quad(out, layer, colour, x0, y0, x1, y0, x1, y1, x0, y1);
        }

        private void diamond(VertexConsumer out, double x, double y, double r, int layer, int colour) {
            quad(out, layer, colour, x, y - r, x + r, y, x, y + r, x - r, y);
        }

        private void stroke(VertexConsumer out, double[] a, double[] b, double half, int layer, int colour) {
            double dx = b[0] - a[0], dy = b[1] - a[1], far = Math.max(1e-6, Math.hypot(dx, dy)), nx = -dy / far * half, ny = dx / far * half;
            // A little longer than it is, so that no bend shows a gap.
            double ex = dx / far * half * 0.4, ey = dy / far * half * 0.4;
            quad(out, layer, colour, a[0] - ex - nx, a[1] - ey - ny, b[0] + ex - nx, b[1] + ey - ny, b[0] + ex + nx, b[1] + ey + ny, a[0] - ex + nx, a[1] - ey + ny);
        }

        private void quad(VertexConsumer out, int layer, int colour, double... p) {
            for (int i = 0; i < 8; i += 2) out.addVertex(pose.last(), (float) p[i], (float) p[i + 1], (float) (layer * LAYER)).setColor(colour).setLight(LightTexture.FULL_BRIGHT);
        }
    }

    /** The lamps on the racks beside a cabin: each for one line of what is asked, on and off as it is answered. */
    private static void lamps(TubeNet.Stop stop, Vec3 camera, double time, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer out = buffers.getBuffer(RenderType.textBackground());
        Direction towards = stop.faces().getClockWise();
        Vec3 n = Vec3.atLowerCornerOf(towards.getNormal()), along = Vec3.atLowerCornerOf(stop.faces().getNormal());
        for (BlockPos rack : TubeStation.racks(stop)) {
            Vec3 face = rack.getCenter().add(n.scale(0.505)).subtract(camera);
            for (int row = 0; row < 3; row++) for (int k = 0; k < 6; k++) {
                int seed = (rack.hashCode() * 31 + row * 7 + k) * 0x9E3779B1 >>> 8, beat = (int) (time / (6 + seed % 17)) + seed;
                boolean on = (beat * 0x45D9F3B >>> 12) % 5 > 1;
                int colour = !on ? 0xFF2A2F2C : seed % 9 == 0 ? Ui.IVORY : seed % 3 == 0 ? Ui.CLAY : Ui.HEALTH;
                Vec3 at = face.add(along.scale((k - 2.5) * 0.14)).add(0, (row - 1) * 0.28, 0);
                double w = 0.035, h = 0.025;
                for (int[] c : new int[][] {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}) {
                    Vec3 p = at.add(along.scale(c[0] * w)).add(0, c[1] * h, 0);
                    out.addVertex(pose.last(), (float) p.x, (float) p.y, (float) p.z).setColor(colour).setLight(LightTexture.FULL_BRIGHT);
                }
            }
        }
    }
}
