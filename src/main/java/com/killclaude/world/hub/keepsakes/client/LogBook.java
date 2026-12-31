package com.killclaude.world.hub.keepsakes.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.meta.Worlds;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubLighthouse;
import com.killclaude.world.hub.keepsakes.Bestiary;
import com.killclaude.world.hub.keepsakes.RunLog;
import com.killclaude.world.hub.keepsakes.RunLog.End;
import com.killclaude.world.hub.keepsakes.RunLog.Entry;
import com.killclaude.world.hub.study.client.Holo;
import com.mojang.math.Axis;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What of the log stands in the lighthouse (docs/HUB.md §4c), each player's own: a book on the shelves for every run, a lamp for every
 * win, and the big numbers over their plinths. The pages are {@link LogScreen}, which the keeper opens.
 */
final class LogBook {
    private LogBook() {}

    private static final double SEEN_FROM = 20;

    /**
     * The sums over everything a player has done.
     *
     * @param wins    won runs among those still in the book
     * @param fastest the shortest of them in seconds, or 0 with none
     */
    record Totals(int runs, int wins, long seconds, int kills, int fastest) {
        static Totals mine() {
            RunLog log = MyProfile.get(RunLog.PART);
            long seconds = MyProfile.get(Worlds.PART).visited().values().stream().mapToLong(Worlds.World::seconds).sum();
            int kills = MyProfile.get(Bestiary.PART).kinds().values().stream().mapToInt(Bestiary.Seen::beaten).sum();
            int wins = (int) log.entries().stream().filter(e -> e.end() == End.WON).count();
            int fastest = log.entries().stream().filter(e -> e.end() == End.WON).mapToInt(Entry::seconds).min().orElse(0);
            return new Totals(log.total(), wins, seconds, kills, fastest);
        }

        /** One of them as it is shown, by the exhibit's id. */
        String shown(String id) {
            return switch (id) {
                case "runs" -> Integer.toString(runs);
                case "wins" -> Integer.toString(wins);
                case "time" -> time(seconds);
                case "kills" -> Integer.toString(kills);
                default -> fastest == 0 ? "-" : time(fastest);
            };
        }
    }

    static Component label(String id) {
        return Component.translatable("killclaude.log.big." + id);
    }

    static ItemStack icon(String id) {
        return new ItemStack(switch (id) {
            case "runs" -> Items.WRITABLE_BOOK;
            case "wins" -> Items.LANTERN;
            case "time" -> Items.CLOCK;
            case "kills" -> Items.IRON_SWORD;
            default -> Items.FEATHER;
        });
    }

    static String time(long seconds) {
        return seconds >= 3600 ? String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60) : String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    /** Over the empty shelves that really stand there. */
    static void renderShelves(Holo h, MultiBufferSource.BufferSource buffers, Vec3 camera) {
        if (!KeepsakesClient.near(HubLighthouse.LOG, camera, SEEN_FROM)) return;
        int books = MyProfile.get(RunLog.PART).total();
        // Eye level first.
        for (int row : new int[] {1, 0, 2}) for (int i = 0; i < 3 && books > 0; i++) {
            BlockPos at = HubLayout.LAND.world(HubLighthouse.BOOKS.get(row * 3 + i));
            BlockState shelf = Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST);
            for (int slot = 0; slot < 6 && books > 0; slot++, books--) shelf = shelf.setValue(ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES.get(slot), true);
            if (!Minecraft.getInstance().level.getBlockState(at).is(Blocks.CHISELED_BOOKSHELF)) return;
            // Lit from in front of it: inside a block it is dark.
            KeepsakesClient.block(h, buffers, shelf, Vec3.atBottomCenterOf(at).add(0, -0.001, 0), 1.004f, 1.002f, KeepsakesClient.light(at.east()));
        }
        buffers.endBatch();
    }

    /** Over each plinth its thing, turning, and over that the number. */
    static void renderTotals(Holo h, MultiBufferSource.BufferSource buffers, Vec3 camera, float partial) {
        if (!KeepsakesClient.near(HubLighthouse.LOG, camera, SEEN_FROM)) return;
        Minecraft mc = Minecraft.getInstance();
        Totals mine = Totals.mine();
        float turn = (mc.level.getGameTime() % 360 + partial) * 2;
        for (HubLighthouse.Exhibit exhibit : HubLighthouse.EXHIBITS) {
            BlockPos at = HubLayout.LAND.world(exhibit.plinth());
            if (!mc.level.getBlockState(at).is(Blocks.CHISELED_STONE_BRICKS)) return;
            Vec3 over = Vec3.atBottomCenterOf(at).add(0, 1.35, 0);
            h.still(over);
            h.pose.mulPose(Axis.YP.rotationDegrees(turn));
            h.pose.scale(0.7f, 0.7f, 0.7f);
            mc.getItemRenderer().renderStatic(icon(exhibit.id()), ItemDisplayContext.FIXED, KeepsakesClient.light(at.above()), OverlayTexture.NO_OVERLAY, h.pose, buffers, mc.level, 0);
            h.end();
            h.facing(over.add(0, 0.55, 0));
            h.text(Component.literal(mine.shown(exhibit.id())), 0, 0.25, 0, 0.34, Ui.IVORY);
            h.text(label(exhibit.id()), 0, 0, 0, 0.13, Ui.CLAY_LIGHT);
            h.end();
        }
        // The books' number, beside the shelves: over them the lamps would hide it.
        Vec3 shelves = Vec3.atCenterOf(HubLayout.LAND.world(HubLighthouse.BOOKS.get(5))).add(0.65, -0.1, 1.5);
        h.facing(shelves);
        h.text(Component.literal(mine.shown("runs")), 0, 0.25, 0, 0.34, Ui.IVORY);
        h.text(label("runs"), 0, 0, 0, 0.13, Ui.CLAY_LIGHT);
        h.end();
        h.flush();
        BlockState lamp = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        for (int i = 0; i < Math.min(mine.wins(), HubLighthouse.WIN_LAMPS.size()); i++) {
            BlockPos at = HubLayout.LAND.world(HubLighthouse.WIN_LAMPS.get(i));
            KeepsakesClient.block(h, buffers, lamp, Vec3.atBottomCenterOf(at), 1, 1, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT);
        }
        buffers.endBatch();
    }
}
